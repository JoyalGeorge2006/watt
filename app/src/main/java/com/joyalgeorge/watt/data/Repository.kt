package com.joyalgeorge.watt.data

import android.content.Context
import com.joyalgeorge.watt.domain.AppAttribution
import com.joyalgeorge.watt.domain.ChargeCurve
import com.joyalgeorge.watt.domain.ChargerKey
import com.joyalgeorge.watt.domain.CurveSource
import com.joyalgeorge.watt.domain.EstimateConfidence
import com.joyalgeorge.watt.domain.Estimates
import com.joyalgeorge.watt.domain.Sample
import com.joyalgeorge.watt.domain.rollup.SessionSegment
import com.joyalgeorge.watt.domain.WearModel
import com.joyalgeorge.watt.service.PowerPolicy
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
    private val store: RollupStore,
) {

    private val usage = UsageStatsReader(context)

    private val usageEvents = UsageEventsReader(context)

    /** Usage records for a whole day are expensive to query, so they are reused for a few minutes. */
    private var spanCache: Pair<Long, List<com.joyalgeorge.watt.domain.ForegroundSpan>>? = null
    private val labelCache = mutableMapOf<String, String>()

    companion object {
        const val RETENTION_DAYS = 120L
        const val DRAIN_WINDOW_MS = 24 * 3_600_000L
        const val SEVEN_DAY_MS = 7 * 24 * 3_600_000L

        /** A week of unplugged time is needed before the seven-day averages replace the 24 h ones. */
        const val SEVEN_DAY_MIN_HOURS = 6.0
        private const val SPAN_CACHE_MS = 5 * 60_000L

        /** A window shorter than this is not "since unplugging", it is the same charge. */
        private const val MIN_UNPLUG_WINDOW_MS = 10 * 60_000L
    }

    suspend fun ui(now: Long = System.currentTimeMillis()): WattUi = withContext(Dispatchers.IO) {
        val since = now - RETENTION_DAYS * 24 * 3_600_000L
        val samples = db.samplesSince(since)
        // Re-learn the current scale and sign whenever there is fresh charging history to compare.
        reader.learnCurrentCalibration(samples.takeLast(400))
        val live = reader.snapshot()
        val current: Sample? = live ?: samples.lastOrNull()

        val sessions = Estimates.sessions(samples)
        val capacity = Estimates.capacityEstimate(sessions)
        val designFromPhone = reader.designCapacityMah()
        val override = prefs.designCapacityOverride
        val design = override ?: designFromPhone

        val rates = Estimates.drainRates(samples, now, DRAIN_WINDOW_MS)
        val rates7 = Estimates.drainRates(samples, now, SEVEN_DAY_MS)
        // The estimates prefer the seven-day average when a week of unplugged time backs it.
        val estimateRates = if (rates7.hoursObserved >= SEVEN_DAY_MIN_HOURS) rates7 else rates
        val timeLeft = current?.let { Estimates.timeLeft(it.level, estimateRates) }
        val timeLeftOn = current?.let { Estimates.timeLeftAt(it.level, estimateRates.screenOn, estimateRates.relativeSpread) }
        val timeLeftOff = current?.let { Estimates.timeLeftAt(it.level, estimateRates.screenOff, estimateRates.relativeSpread) }
        val calibratedCurrentMa = current?.let { sample ->
            if (sample.currentUa == 0) null else sample.currentUa / 1000.0
        }?.takeIf {
            com.joyalgeorge.watt.domain.CurrentCalibration.isPlausible(
                it * 1000.0,
                plugged = (current?.plugged ?: 0) != 0,
            )
        }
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

        val health = WearModel.report(sessions, now)

        val lastMonth = sessions.filter { it.startTs >= now - 30L * 24 * 3_600_000L }
        val energyAdded = lastMonth.mapNotNull { it.addedMah }.takeIf { it.isNotEmpty() }?.sum()?.div(1000.0)
        val energyAddedPct = lastMonth.sumOf { it.gainedPct }
        val peaks = lastMonth.mapNotNull { it.peakW }
        val fullCharges = Estimates.fullCharges(sessions, now - 30L * 24 * 3_600_000L)

        val lostPct = if (capacity != null && design != null && design > 0) {
            ((design - capacity.mah) / design) * 100.0
        } else {
            null
        }

        val history = historyRows(sessions, capacity?.mah ?: design)

        WattUi(
            level = current?.level,
            charging = (current?.plugged ?: 0) != 0,
            pluggedLabel = pluggedLabel(current?.plugged ?: 0),
            counterMah = current?.takeIf { it.counterKnown }?.let { it.counterUah / 1000.0 },
            temperatureC = current?.tempC?.takeIf { it.isFinite() },
            currentMa = calibratedCurrentMa,
            currentCalibrated = reader.currentCalibrated(),
            currentCalibrationPairs = prefs.currentCalibrationPairs,
            voltageV = current?.let { reader.voltageVolts(it) },

            timeLeftMin = timeLeft?.minutes,
            timeLeftErrorMin = timeLeft?.errorMinutes,
            timeLeftScreenOnMin = timeLeftOn?.minutes,
            timeLeftScreenOffMin = timeLeftOff?.minutes,
            estimateRateOn = estimateRates.screenOn,
            estimateRateOff = estimateRates.screenOff,
            estimateRateOverall = estimateRates.overall,
            estimateFromSevenDays = estimateRates === rates7 && rates7.hoursObserved >= SEVEN_DAY_MIN_HOURS,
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
            drainMahOn = rates.screenOnMah,
            drainMahOff = rates.screenOffMah,
            drainMahOverall = rates.overallMah,
            screenOnMinutes = rates.screenOnMinutes,
            screenOffMinutes = rates.screenOffMinutes,
            screenOnPctUsed = rates.screenOnPctUsed,
            screenOffPctUsed = rates.screenOffPctUsed,
            screenOnMahUsed = rates.screenOnMahUsed,
            screenOffMahUsed = rates.screenOffMahUsed,
            capacityPoints = Estimates.capacityPoints(sessions),
            efficiencyPct = Estimates.efficiencyPct(sessions, now - 30L * 24 * 3_600_000L, capacity?.mah),
            wantsFullChargeFromLow = Estimates.wantsFullChargeFromLow(sessions, now - 30L * 24 * 3_600_000L),
            topOffInProgress = Estimates.topOffInProgress(
                level = current?.level,
                currentMa = calibratedCurrentMa,
                plugged = (current?.plugged ?: 0) != 0,
            ),
            dischargeSessions = Estimates.dischargeSessions(samples).map {
                com.joyalgeorge.watt.ui.DischargeRow(
                    startTs = it.startTs,
                    endTs = it.endTs,
                    startLevel = it.startLevel,
                    endLevel = it.endLevel,
                    usedMah = it.usedMah,
                    durationMin = it.durationMin,
                    minutesOn = it.minutesOn,
                    minutesOff = it.minutesOff,
                )
            },
            sevenDay = com.joyalgeorge.watt.ui.SevenDay(
                onPctPerHour = rates7.screenOn,
                offPctPerHour = rates7.screenOff,
                overallPctPerHour = rates7.overall,
                overallMahPerHour = rates7.overallMah,
                hoursObserved = rates7.hoursObserved,
            ),
            learnedCharges = Estimates.capacitySessions(sessions),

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

            sessions = history.take(History.CARDS),
            sessionsTotal = history.size,
            sessionsOlder = History.older(history.size),
            fullCharges = fullCharges,
            energyAddedAh = energyAdded,
            energyAddedPct = energyAddedPct,
            avgPeakW = if (peaks.isNotEmpty()) peaks.average() else null,

            alarmThreshold = prefs.alarmThreshold,
            alarmEnabled = prefs.alarmEnabled,
            quietStart = prefs.quietStart,
            quietEnd = prefs.quietEnd,
            quietEnabled = prefs.quietEnabled,
            theme = prefs.theme,
            appearance = prefs.appearance,
            units = prefs.units,
            designOverrideMah = override,
            lastCalibrationTs = prefs.lastCalibrationTs,

            hideMonitorNotification = prefs.hideMonitorNotification,
            batteryExempt = PowerPolicy.isBatteryExempt(context),
            batteryExemptionAsked = prefs.batteryExemptionAsked,
            dndAccessGranted = PowerPolicy.hasDndAccess(context),

            sampleCount = samples.size,
            firstSampleTs = samples.firstOrNull()?.ts,
            lastSampleTs = samples.lastOrNull()?.ts,

            health = health,
        )
    }

    /**
     * Every session the app can show: the ones the stored samples still describe, plus the segments
     * kept after their samples were pruned. Newest first, so the page can take the newest 150.
     */
    private fun historyRows(
        liveSessions: List<com.joyalgeorge.watt.domain.ChargeSession>,
        capacityMah: Double?,
    ): List<SessionRow> {
        val liveRows = toRows(liveSessions, capacityMah)
        val liveIds = liveRows.mapTo(HashSet()) { it.id }
        val storedRows = runCatching { store.segments() }.getOrDefault(emptyList())
            .filter { it.sessionId !in liveIds }
            .map { it.toRow() }
        return (liveRows + storedRows).sortedByDescending { it.startTs }
    }

    /** What the history screen shows: the sessions past the page budget, plus the stored days. */
    suspend fun history(): HistoryPage = withContext(Dispatchers.IO) {
        val samples = db.samplesSince(0)
        val capacity = Estimates.capacityEstimate(Estimates.sessions(samples))?.mah
        val all = historyRows(Estimates.sessions(samples), capacity)
        HistoryPage(
            rows = all.drop(History.CARDS),
            total = all.size,
            rollups = runCatching { store.rollups() }.getOrDefault(emptyList()),
        )
    }

    private fun SessionSegment.toRow() = SessionRow(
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
        val split = Estimates.splitByScreen(session)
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
            addedMahOn = split.addedMahOn,
            addedMahOff = split.addedMahOff,
            minutesOn = split.minutesOn,
            minutesOff = split.minutesOff,
            ratePctPerHourOn = split.ratePctPerHourOn,
            ratePctPerHourOff = split.ratePctPerHourOff,
            chargeSpeedPctPerHour = Estimates.chargeSpeedPctPerHour(session),
            chargeSpeedMaPerHour = Estimates.chargeSpeedMaPerHour(session),
            capacityMah = Estimates.capacityFrom(session),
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
