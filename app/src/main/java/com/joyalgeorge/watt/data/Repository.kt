package com.joyalgeorge.watt.data

import android.content.Context
import com.joyalgeorge.watt.domain.Estimates
import com.joyalgeorge.watt.domain.Sample
import com.joyalgeorge.watt.domain.rollup.SessionSegment
import com.joyalgeorge.watt.ui.CurvePoint
import com.joyalgeorge.watt.ui.SessionRow
import com.joyalgeorge.watt.ui.WattUi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToLong

/**
 * Turns stored measurements into the state the six pages render. Pure derivation on top of
 * [WattDb] and the stored session segments plus the live snapshot from [BatteryReader]; no figure is
 * invented here.
 *
 * Charge sessions come from two places: the samples still stored, and the session rows kept in the
 * database, which outlive the samples. A session that is still in the sample window is taken from
 * the samples, because those are the fresher measurement.
 */
class Repository(
    private val context: Context,
    val db: WattDb,
    val prefs: Prefs,
    val reader: BatteryReader,
    val store: RollupStore = RollupStore(db.database),
) {

    private val usage = UsageStatsReader(context)

    companion object {
        const val RETENTION_DAYS = 120L
        const val DRAIN_WINDOW_MS = 24 * 3_600_000L
    }

    suspend fun ui(now: Long = System.currentTimeMillis()): WattUi = withContext(Dispatchers.IO) {
        val since = now - RETENTION_DAYS * 24 * 3_600_000L
        val samples = db.samplesSince(since)
        val live = reader.snapshot()
        val current: Sample? = live ?: samples.lastOrNull()

        val sessions = Estimates.sessions(samples)
        val capacity = Estimates.capacityEstimate(sessions)
        val designFromPhone = reader.designCapacityMah()
        val override = prefs.designCapacityOverride
        val design = override ?: designFromPhone

        val rates = Estimates.drainRates(samples, now, DRAIN_WINDOW_MS)
        val timeLeft = current?.let { Estimates.timeLeft(it.level, rates) }
        val cycles = capacity?.let { Estimates.cyclesUsed(sessions, it.mah) }

        val recentWindow = samples.filter { it.ts >= now - DRAIN_WINDOW_MS }
        val deepSleep = Estimates.deepSleep(recentWindow)

        val chargeEstimate = current?.let { Estimates.chargeRemaining(sessions, it.level) }
        val chargesPerMonth = Estimates.chargesPerMonth(sessions, now)
        val yearsTo80 = Estimates.yearsTo80(capacity?.mah, design, cycles, chargesPerMonth ?: 0.0)

        val lastMonth = sessions.filter { it.startTs >= now - 30L * 24 * 3_600_000L }
        val energyAdded = lastMonth.mapNotNull { it.addedMah }.takeIf { it.isNotEmpty() }?.sum()?.div(1000.0)
        val peaks = lastMonth.mapNotNull { it.peakW }
        val fullCharges = lastMonth.count { it.gainedPct >= 70 }

        val lostPct = if (capacity != null && design != null && design > 0) {
            ((design - capacity.mah) / design) * 100.0
        } else {
            null
        }

        val history = historyRows(sessions, capacity?.mah ?: design)
        val shown = history.take(History.CARDS)

        WattUi(
            level = current?.level,
            charging = (current?.plugged ?: 0) != 0,
            pluggedLabel = pluggedLabel(current?.plugged ?: 0),
            counterMah = current?.takeIf { it.counterKnown }?.let { it.counterUah / 1000.0 },
            temperatureC = current?.tempC?.takeIf { it.isFinite() },

            timeLeftMin = timeLeft?.minutes,
            timeLeftErrorMin = timeLeft?.errorMinutes,
            drainScreenOn = rates.screenOn,
            drainScreenOff = rates.screenOff,
            drainOverall = rates.overall,
            drainHoursObserved = rates.hoursObserved,
            learnedCharges = sessions.count { it.gainedPct >= 20 },

            capacityMah = capacity?.mah,
            capacityErrorPct = capacity?.errorPct,
            capacityConfidence = capacity?.confidence,
            designMah = design,
            designFromPhone = override == null && designFromPhone != null,
            lostPct = lostPct,
            cyclesUsed = cycles,
            ratedCycles = prefs.ratedCycles,
            trend = Estimates.capacityTrend(sessions),
            yearsTo80 = yearsTo80,
            chargesPerMonth = chargesPerMonth,

            minutesToFull = chargeEstimate?.minutes,
            fullByTs = chargeEstimate?.let { now + (it.minutes * 60_000).roundToLong() },
            chargeSessionsLearned = chargeEstimate?.sessionCount ?: 0,

            hourlyDrain = Estimates.hourlyDrain(samples, now),
            deepSleep = deepSleep,
            deepSleepLabel = if (deepSleep != null) "in the last 24 h" else null,

            apps = usage.topApps(now, DRAIN_WINDOW_MS),
            usageAccessGranted = usage.hasAccess(),

            sessions = shown,
            sessionsTotal = history.size,
            sessionsOlder = History.older(history.size),
            fullCharges = fullCharges,
            energyAddedAh = energyAdded,
            avgPeakW = if (peaks.isNotEmpty()) peaks.average() else null,

            alarmThreshold = prefs.alarmThreshold,
            alarmEnabled = prefs.alarmEnabled,
            quietStart = prefs.quietStart,
            quietEnd = prefs.quietEnd,
            quietEnabled = prefs.quietEnabled,
            theme = prefs.theme,
            units = prefs.units,
            designOverrideMah = override,
            lastCalibrationTs = prefs.lastCalibrationTs,

            sampleCount = samples.size,
            firstSampleTs = samples.firstOrNull()?.ts,
        )
    }

    /**
     * Every session Watt knows about, newest first: the ones the samples still hold, then the ones
     * kept in the database after their samples were pruned.
     */
    private fun historyRows(
        liveSessions: List<com.joyalgeorge.watt.domain.ChargeSession>,
        capacityMah: Double?,
    ): List<SessionRow> {
        val liveRows = toRows(liveSessions, capacityMah)
        val liveIds = liveRows.mapTo(HashSet()) { it.id }
        val storedRows = store.segments()
            .filter { it.sessionId !in liveIds }
            .map { it.toRow() }
        return (liveRows + storedRows).sortedByDescending { it.startTs }
    }

    private fun SessionSegment.toRow(): SessionRow = SessionRow(
        id = sessionId,
        startTs = startTs,
        endTs = endTs,
        startLevel = startLevel,
        endLevel = endLevel,
        addedMah = addedUah?.let { it / 1000.0 },
        durationMin = durationMin,
        cycles = cycles,
        peakW = peakW,
        curve = curve,
        taperStartPct = taperStartPct,
    )

    private fun toRows(
        sessions: List<com.joyalgeorge.watt.domain.ChargeSession>,
        capacityMah: Double?,
    ): List<SessionRow> = sessions.map { session ->
        SessionRow(
            id = session.startTs,
            startTs = session.startTs,
            endTs = session.endTs,
            startLevel = session.startLevel,
            endLevel = session.endLevel,
            addedMah = session.addedMah,
            durationMin = session.durationMin,
            cycles = Estimates.sessionCycles(session, capacityMah),
            peakW = session.peakW,
            curve = curveOf(session.curve),
            taperStartPct = Estimates.taperStartPct(session),
        )
    }

    /** Every recorded session, for exports. */
    suspend fun sessionRows(now: Long = System.currentTimeMillis()): List<SessionRow> =
        withContext(Dispatchers.IO) {
            val samples = db.allSamples()
            val sessions = Estimates.sessions(samples)
            val capacity = Estimates.capacityEstimate(sessions)
            historyRows(sessions, capacity?.mah ?: prefs.designCapacityOverride)
        }

    /**
     * The sessions the Charge page does not show, plus the stored days, for the history screen.
     */
    suspend fun history(now: Long = System.currentTimeMillis()): HistoryPage =
        withContext(Dispatchers.IO) {
            val samples = db.allSamples()
            val sessions = Estimates.sessions(samples)
            val capacity = Estimates.capacityEstimate(sessions)
            val rows = historyRows(sessions, capacity?.mah ?: prefs.designCapacityOverride)
            HistoryPage(
                rows = rows.drop(History.CARDS),
                total = rows.size,
                rollups = store.rollups(),
            )
        }

    suspend fun csvText(now: Long = System.currentTimeMillis()): String = withContext(Dispatchers.IO) {
        com.joyalgeorge.watt.export.Exporter.csv(db.allSamples(), sessionRows(now))
    }

    suspend fun jsonText(now: Long = System.currentTimeMillis()): String = withContext(Dispatchers.IO) {
        com.joyalgeorge.watt.export.Exporter.json(ui(now), sessionRows(now))
    }

    private fun curveOf(points: List<Sample>): List<CurvePoint> {
        if (points.isEmpty()) return emptyList()
        val start = points.first().ts
        return points.map {
            CurvePoint(
                minutes = (it.ts - start) / 60_000.0,
                level = it.level,
                watts = it.powerW,
            )
        }
    }

    private fun pluggedLabel(plugged: Int): String = when (plugged) {
        android.os.BatteryManager.BATTERY_PLUGGED_AC -> "charging on AC"
        android.os.BatteryManager.BATTERY_PLUGGED_USB -> "charging on USB"
        android.os.BatteryManager.BATTERY_PLUGGED_WIRELESS -> "charging wirelessly"
        else -> "discharging"
    }

    suspend fun clearHistory() = withContext(Dispatchers.IO) { db.deleteAll() }

    suspend fun recalibrate(now: Long = System.currentTimeMillis()) = withContext(Dispatchers.IO) {
        prefs.lastCalibrationTs = now
        Estimates.capacityEstimate(Estimates.sessions(db.samplesSince(0)))
    }
}
