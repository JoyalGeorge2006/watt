package com.joyalgeorge.watt.data

import android.content.Context
import com.joyalgeorge.watt.domain.AppAttribution
import com.joyalgeorge.watt.domain.ChargeCurve
import com.joyalgeorge.watt.domain.ChargerKey
import com.joyalgeorge.watt.domain.CurveSource
import com.joyalgeorge.watt.domain.EstimateConfidence
import com.joyalgeorge.watt.domain.Estimates
import com.joyalgeorge.watt.domain.Sample
import com.joyalgeorge.watt.ui.CurvePoint
import com.joyalgeorge.watt.ui.SessionRow
import com.joyalgeorge.watt.ui.WattUi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToLong

/**
 * Turns stored measurements into the state the six pages render. Pure derivation on top of
 * [WattDb] plus the live snapshot from [BatteryReader]; no figure is invented here.
 */
class Repository(
    private val context: Context,
    val db: WattDb,
    val prefs: Prefs,
    val reader: BatteryReader,
) {

    private val usage = UsageStatsReader(context)

    private val usageEvents = UsageEventsReader(context)

    /** Usage records for a whole day are expensive to query, so they are reused for a few minutes. */
    private var spanCache: Pair<Long, List<com.joyalgeorge.watt.domain.ForegroundSpan>>? = null
    private val labelCache = mutableMapOf<String, String>()

    companion object {
        const val RETENTION_DAYS = 120L
        const val DRAIN_WINDOW_MS = 24 * 3_600_000L
        private const val SPAN_CACHE_MS = 5 * 60_000L

        /** A window shorter than this is not "since unplugging", it is the same charge. */
        private const val MIN_UNPLUG_WINDOW_MS = 10 * 60_000L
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

        // Time to full comes from the curve learned on this charger, not one rate for every charger.
        val chargeEstimate = current?.let {
            ChargeCurve.minutesToFull(sessions, it.level, ChargerKey.of(it))
        }
        val pack = reader.pack()
        val platform = reader.platformState()
        // "Since unplugging" is the window the Use page asks about: it starts where the phone came off
        // the charger, and falls back to the last 24 h when the phone has not been on a charger.
        val lastPluggedTs = samples.lastOrNull { it.plugged != 0 }?.ts
        val sinceUnplug = lastPluggedTs != null && now - lastPluggedTs >= MIN_UNPLUG_WINDOW_MS
        val attributionWindow = if (sinceUnplug && lastPluggedTs != null) now - lastPluggedTs else DRAIN_WINDOW_MS
        val spans = foregroundSpans(now)
        val attribution = AppAttribution.attribute(
            samples = samples,
            spans = spans,
            now = now,
            windowMs = attributionWindow,
            labels = labelsFor(spans.map { it.packageName }.distinct()),
            capacityMah = capacity?.mah ?: design,
        ).copy(sinceUnplug = sinceUnplug)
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

        WattUi(
            level = current?.level,
            charging = (current?.plugged ?: 0) != 0,
            pluggedLabel = pluggedLabel(current?.plugged ?: 0),
            counterMah = current?.takeIf { it.counterKnown }?.let { it.counterUah / 1000.0 },
            temperatureC = current?.tempC?.takeIf { it.isFinite() },

            timeLeftMin = timeLeft?.minutes,
            timeLeftErrorMin = timeLeft?.errorMinutes,
            timeLeftConfidence = Estimates.timeLeftConfidence(rates),
            drainOnConfidence = Estimates.drainConfidence(
                rates.screenOn, rates.onIntervals, rates.onSpread, rates.onHours,
            ),
            drainOffConfidence = Estimates.drainConfidence(
                rates.screenOff, rates.offIntervals, rates.offSpread, rates.offHours,
            ),
            drainScreenOn = rates.screenOn,
            drainScreenOff = rates.screenOff,
            drainOverall = rates.overall,
            drainHoursObserved = rates.hoursObserved,
            learnedCharges = sessions.count { it.gainedPct >= 20 },

            capacityMah = capacity?.mah,
            capacityErrorPct = capacity?.errorPct,
            capacityConfidence = capacity?.confidence,
            capacityBasis = capacity?.let {
                "${it.sampleCount} ${if (it.sampleCount == 1) "charge" else "charges"} moved at least 15%"
            },
            designMah = design,
            designFromPhone = override == null && designFromPhone != null,
            lostPct = lostPct,
            cyclesUsed = cycles,
            ratedCycles = prefs.ratedCycles,
            trend = Estimates.capacityTrend(sessions),
            yearsTo80 = yearsTo80,
            yearsConfidence = Estimates.yearsConfidence(cycles, capacity?.errorPct),
            chargesPerMonth = chargesPerMonth,

            minutesToFull = chargeEstimate?.minutes,
            fullByTs = chargeEstimate?.let { now + (it.minutes * 60_000).roundToLong() },
            chargeSessionsLearned = chargeEstimate?.sessions ?: 0,
            minutesToFullSource = chargeEstimate?.let { sourceLabel(it.source) },
            minutesToFullConfidence = chargeEstimate?.let { ChargeCurve.confidence(it) },

            hourlyDrain = Estimates.hourlyDrain(samples, now),
            deepSleep = deepSleep,
            deepSleepLabel = if (deepSleep != null) "in the last 24 h" else null,

            apps = usage.topApps(now, DRAIN_WINDOW_MS),
            usageAccessGranted = usage.hasAccess(),
            attribution = attribution,

            pack = pack,
            platformHealth = platform.health,
            platformCycleCount = platform.cycleCount,
            platformCycleSource = platform.cycleSource,
            platformSoh = platform.gaugeSohPct,

            sessions = toRows(sessions, capacity?.mah ?: design).take(24),
            sessionsTotal = sessions.size,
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
            endedBy = session.endedBy,
            limitHold = session.limitHold,
            pauseCount = session.pauseCount,
            fullCoverage = session.fullCoverage,
        )
    }

    /** Every recorded session, for exports. */
    suspend fun sessionRows(now: Long = System.currentTimeMillis()): List<SessionRow> =
        withContext(Dispatchers.IO) {
            val samples = db.allSamples()
            val capacity = Estimates.capacityEstimate(Estimates.sessions(samples))
            toRows(Estimates.sessions(samples), capacity?.mah ?: prefs.designCapacityOverride)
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

    private fun foregroundSpans(now: Long): List<com.joyalgeorge.watt.domain.ForegroundSpan> {
        val cached = spanCache
        if (cached != null && now - cached.first < SPAN_CACHE_MS) return cached.second
        val fresh = usageEvents.spans(now, DRAIN_WINDOW_MS)
        spanCache = now to fresh
        return fresh
    }

    private fun labelsFor(packages: List<String>): Map<String, String> {
        val missing = packages.filterNot { labelCache.containsKey(it) }
        if (missing.isNotEmpty()) labelCache.putAll(usageEvents.labels(missing))
        return labelCache
    }

    private fun sourceLabel(source: CurveSource): String = when (source) {
        CurveSource.THIS_CHARGER -> "this charger"
        CurveSource.ANY_CHARGER -> "other chargers"
        CurveSource.OVERALL_RATE -> "one measured rate"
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
