package com.joyalgeorge.watt.domain

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * All estimation lives here as pure functions over measured samples, so the numbers on screen can be
 * unit tested without a device. Every function returns null when the inputs cannot support an
 * honest figure; callers render that as "not measured".
 */
object Estimates {

    private const val MIN_SESSION_GAIN_PCT = 15

    /** Drain intervals can be coarser than session samples: a two hour gap still measures a rate. */
    private const val MAX_RATE_GAP_MS = 120 * 60 * 1000L

    fun median(values: List<Double>): Double? {
        if (values.isEmpty()) return null
        val sorted = values.sorted()
        val mid = sorted.size / 2
        return if (sorted.size % 2 == 0) (sorted[mid - 1] + sorted[mid]) / 2.0 else sorted[mid]
    }

    /**
     * Splits a sample stream into charge sessions. The rules live in [SessionMachine]: a session
     * survives a charger blip of 60 s or less, splits when the charger is away longer than that,
     * and stops where the phone holds at a charge limit.
     */
    fun sessions(samples: List<Sample>, config: SessionConfig = SessionConfig()): List<ChargeSession> =
        SessionMachine.sessions(samples, config)

    /** Full-pack capacity implied by one session: charge moved divided by the level it moved. */
    /**
     * Stretches of time off the charger, built the same way as charge sessions: a gap longer than
     * the rate limit, or a plug state change, closes the session.
     */
    fun dischargeSessions(samples: List<Sample>, limit: Int = 40): List<DischargeSession> {
        val out = mutableListOf<DischargeSession>()
        val ordered = samples.sortedBy { it.ts }
        var start: Sample? = null
        var last: Sample? = null
        var mah = 0.0
        var mahKnown = true
        var onMinutes = 0.0
        var offMinutes = 0.0
        fun close() {
            val first = start
            val endSample = last
            if (first != null && endSample != null && endSample.ts > first.ts) {
                val used = if (mahKnown && mah > 0) mah else null
                out += DischargeSession(
                    startTs = first.ts,
                    endTs = endSample.ts,
                    startLevel = first.level,
                    endLevel = endSample.level,
                    usedMah = used,
                    minutesOn = onMinutes,
                    minutesOff = offMinutes,
                )
            }
            start = null
            last = null
            mah = 0.0
            mahKnown = true
            onMinutes = 0.0
            offMinutes = 0.0
        }
        for (sample in ordered) {
            if (sample.plugged != 0) {
                close()
                continue
            }
            val previous = last
            if (previous != null && sample.ts - previous.ts > MAX_RATE_GAP_MS) close()
            if (start == null) {
                start = sample
            } else if (previous != null) {
                val hours = (sample.ts - previous.ts) / 3_600_000.0
                if (previous.screenOn) onMinutes += hours * 60.0 else offMinutes += hours * 60.0
                if (previous.counterKnown && sample.counterKnown && previous.counterUah >= sample.counterUah) {
                    mah += (previous.counterUah - sample.counterUah) / 1000.0
                } else {
                    mahKnown = false
                }
            }
            last = sample
        }
        close()
        return out.filter { it.durationMin >= 5 && it.droppedPct >= 1 }.takeLast(limit).reversed()
    }

    /**
     * One dot per charge session: the capacity it implies, or a rejected dot when the session cannot
     * support an estimate. Rejected sessions are kept so the chart can show what was thrown away.
     */
    fun capacityPoints(sessions: List<ChargeSession>): List<com.joyalgeorge.watt.ui.CapacityPoint> =
        sessions.map { session ->
            val mah = capacityFrom(session)
            com.joyalgeorge.watt.ui.CapacityPoint(ts = session.startTs, mah = mah, rejected = mah == null)
        }.sortedBy { it.ts }

    /**
     * Efficiency: percent charged divided by the wear it cost. A charge that puts 50 points in for
     * 0.5 of a cycle is 100% efficient; the same 50 points for a full cycle is 50%.
     */
    fun efficiencyPct(sessions: List<ChargeSession>, sinceTs: Long, capacityMah: Double?): Double? {
        if (capacityMah == null || capacityMah <= 0) return null
        var gained = 0.0
        var cycles = 0.0
        for (session in sessions) {
            if (session.startTs < sinceTs) continue
            val added = session.addedMah ?: continue
            if (session.gainedPct <= 0) continue
            gained += session.gainedPct
            cycles += added / capacityMah
        }
        if (cycles <= 0.01 || gained <= 0) return null
        return gained / (cycles * 100.0) * 100.0
    }

    /** True when nothing in the window started low and went to full, which is what calibration wants. */
    fun wantsFullChargeFromLow(sessions: List<ChargeSession>, sinceTs: Long): Boolean =
        sessions.none { it.startTs >= sinceTs && it.startLevel <= 15 && it.reachedFull }

    /**
     * Some phones report 100% while current is still going in. That is a top-off, not a full battery,
     * and it is worth saying so instead of showing 100% as finished.
     */
    fun topOffInProgress(level: Int?, currentMa: Double?, plugged: Boolean): Boolean {
        if (level == null || currentMa == null) return false
        return plugged && level >= 100 && abs(currentMa) >= 300.0
    }

    fun capacityFrom(session: ChargeSession): Double? {
        val added = session.addedMah ?: return null
        if (session.gainedPct < MIN_SESSION_GAIN_PCT) return null
        if (added <= 0) return null
        return added / (session.gainedPct / 100.0)
    }

    fun capacityEstimate(sessions: List<ChargeSession>, maxSessions: Int = 20): CapacityEstimate? {
        val estimates = sessions
            .take(maxSessions)
            .mapNotNull { capacityFrom(it) }
            .filter { it.isFinite() && it > 0 }
        if (estimates.isEmpty()) return null
        val centre = median(estimates) ?: return null
        val deviations = estimates.map { abs(it - centre) }
        val mad = median(deviations) ?: 0.0
        val errorPct = if (centre > 0) (mad / centre) * 100.0 else 0.0
        val confidence = when {
            estimates.size >= 10 -> Confidence.HIGH
            estimates.size >= 3 -> Confidence.MEDIUM
            else -> Confidence.LOW
        }
        return CapacityEstimate(centre, errorPct, confidence, estimates.size)
    }

    fun capacityTrend(sessions: List<ChargeSession>, maxPoints: Int = 30): List<TrendPoint> =
        sessions
            .sortedBy { it.startTs }
            .mapNotNull { s -> capacityFrom(s)?.let { TrendPoint(s.endTs, it) } }
            .takeLast(maxPoints)

    /**
     * A full charge is one that actually reached the top of the pack. The old rule counted any
     * session that gained 70%, which labelled a 40 to 80 top-up as a full charge.
     */
    fun fullCharges(sessions: List<ChargeSession>, sinceTs: Long): Int =
        sessions.count { it.startTs >= sinceTs && it.reachedFull }

    /** Sessions that actually produced a capacity estimate, for the "learned over" caption. */
    fun capacitySessions(sessions: List<ChargeSession>, maxSessions: Int = 20): Int =
        sessions.take(maxSessions).count { capacityFrom(it) != null }

    /** Equivalent full cycles moved through the pack, from measured charge-counter deltas. */
    fun cyclesUsed(sessions: List<ChargeSession>, capacityMah: Double): Double? {
        if (capacityMah <= 0) return null
        val totalUah = sessions.sumOf { it.addedUah }
        if (totalUah <= 0) return null
        return (totalUah / 1000.0) / capacityMah
    }

    /** What one session cost in cycles. */
    fun sessionCycles(session: ChargeSession, capacityMah: Double?): Double? {
        val added = session.addedMah ?: return null
        if (capacityMah == null || capacityMah <= 0) return null
        return added / capacityMah
    }

    /**
     * Discharge rates in %/h, measured over [windowMs] back from [now]. Screen-on and screen-off are
     * accumulated separately so the two figures are each their own measurement.
     */
    fun drainRates(samples: List<Sample>, now: Long, windowMs: Long): DrainRates {
        val window = samples.filter { it.ts in (now - windowMs)..now }.sortedBy { it.ts }
        var onPct = 0.0
        var onHours = 0.0
        var onMah = 0.0
        var offPct = 0.0
        var offHours = 0.0
        var offMah = 0.0
        val intervalRates = mutableListOf<Double>()
        val onRates = mutableListOf<Double>()
        val offRates = mutableListOf<Double>()
        for (i in 1 until window.size) {
            val a = window[i - 1]
            val b = window[i]
            if (a.plugged != 0 || b.plugged != 0) continue
            val dtMs = b.ts - a.ts
            if (dtMs <= 0 || dtMs > MAX_RATE_GAP_MS) continue
            val drop = (a.level - b.level).toDouble()
            if (drop < 0) continue
            val hours = dtMs / 3_600_000.0
            // Charge-counter delta is the measured charge moved; without it only the percent is known.
            // The charge counter falls while unplugged, so the charge moved is the earlier reading minus the later.
            val mah = if (a.counterKnown && b.counterKnown && a.counterUah >= b.counterUah) {
                (a.counterUah - b.counterUah) / 1000.0
            } else {
                null
            }
            if (a.screenOn) {
                onPct += drop
                onHours += hours
                if (mah != null) onMah += mah
            } else {
                offPct += drop
                offHours += hours
                if (mah != null) offMah += mah
            }
            if (hours >= 0.05) {
                val rate = drop / hours
                intervalRates += rate
                if (a.screenOn) onRates += rate else offRates += rate
            }
        }
        val overallPct = onPct + offPct
        val overallHours = onHours + offHours
        val overall = if (overallHours > 0.05) overallPct / overallHours else null
        return DrainRates(
            screenOn = if (onHours > 0.05) onPct / onHours else null,
            screenOff = if (offHours > 0.05) offPct / offHours else null,
            overall = overall,
            hoursObserved = overallHours,
            relativeSpread = relativeSpread(intervalRates),
            screenOnMah = onMah.takeIf { it > 0 }?.let { if (onHours > 0.05) it / onHours else null },
            screenOffMah = offMah.takeIf { it > 0 }?.let { if (offHours > 0.05) it / offHours else null },
            overallMah = (onMah + offMah).takeIf { it > 0 }?.let { if (overallHours > 0.05) it / overallHours else null },
            screenOnMinutes = onHours * 60.0,
            screenOffMinutes = offHours * 60.0,
            screenOnPctUsed = onPct,
            screenOffPctUsed = offPct,
            screenOnMahUsed = onMah.takeIf { it > 0 },
            screenOffMahUsed = offMah.takeIf { it > 0 },
            onIntervals = onRates.size,
            offIntervals = offRates.size,
            intervals = intervalRates.size,
            onSpread = relativeSpread(onRates),
            offSpread = relativeSpread(offRates),
            onHours = onHours,
            offHours = offHours,
        )
    }

    /** Spread of measured interval rates around their mean, as a share of it. Null under three. */
    fun relativeSpread(values: List<Double>): Double? {
        if (values.size < 3) return null
        val mean = values.average()
        if (mean <= 0) return null
        val sd = sqrt(values.sumOf { (it - mean) * (it - mean) } / (values.size - 1))
        return sd / mean
    }

    /**
     * The confidence beside time left: how many drain readings it was measured over, and how far
     * apart those readings were.
     */
    fun timeLeftConfidence(rates: DrainRates): EstimateConfidence? {
        if (rates.overall == null) return null
        return EstimateConfidence.of(
            samples = rates.intervals,
            spreadPct = rates.relativeSpread?.times(100.0),
            basis = "${rates.intervals} readings over ${hoursLabel(rates.hoursObserved)}",
        )
    }

    /** The confidence beside one drain rate: its own readings, its own spread. */
    fun drainConfidence(
        rate: Double?,
        intervals: Int,
        spread: Double?,
        hours: Double,
    ): EstimateConfidence? {
        if (rate == null) return null
        return EstimateConfidence.of(
            samples = intervals,
            spreadPct = spread?.times(100.0),
            basis = "$intervals readings over ${hoursLabel(hours)}",
        )
    }

    /**
     * The confidence beside the years-to-80 projection. It is a projection from measured capacity,
     * so it counts the cycles of history behind it and inherits the capacity figure's spread.
     */
    fun yearsConfidence(cyclesUsed: Double?, capacityErrorPct: Double?): EstimateConfidence? {
        if (cyclesUsed == null) return null
        val cycles = cyclesUsed.toInt()
        if (cycles < 5) return null
        return EstimateConfidence.of(
            samples = cycles,
            spreadPct = capacityErrorPct,
            basis = "$cycles cycles of history",
        )
    }

    /** "4.5 h" or "40 min": the measured time a confidence figure was counted over. */
    fun hoursLabel(hours: Double): String =
        if (hours >= 1.0) String.format(java.util.Locale.US, "%.1f h", hours)
        else "${(hours * 60).toInt()} min"

    fun timeLeft(level: Int, rates: DrainRates): TimeLeft? {
        val rate = rates.overall ?: return null
        if (rate <= 0.01 || level <= 0) return null
        val hours = level / rate
        val error = rates.relativeSpread?.let { hours * 60.0 * it } ?: 0.0
        return TimeLeft(hours * 60.0, if (error > 0) error else null)
    }

    /** Drain in each of the last 24 one-hour buckets, in % of battery. Null where nothing was measured. */
    fun hourlyDrain(samples: List<Sample>, now: Long): List<Double?> {
        val start = now - 24 * 3_600_000L
        val buckets = MutableList<Double?>(24) { null }
        val ordered = samples.filter { it.ts in start..now }.sortedBy { it.ts }
        for (i in 1 until ordered.size) {
            val a = ordered[i - 1]
            val b = ordered[i]
            if (a.plugged != 0 || b.plugged != 0) continue
            val dtMs = b.ts - a.ts
            if (dtMs <= 0 || dtMs > MAX_RATE_GAP_MS) continue
            val drop = (a.level - b.level).toDouble()
            if (drop < 0) continue
            val mid = (a.ts + b.ts) / 2
            val index = (((mid - start) / 3_600_000L).toInt()).coerceIn(0, 23)
            buckets[index] = (buckets[index] ?: 0.0) + drop
        }
        return buckets
    }

    /**
     * Deep sleep measured inside the sample window: elapsed realtime minus awake time. Both come
     * from the device clocks, so the difference is time the CPU was suspended.
     */
    fun deepSleep(samples: List<Sample>): DeepSleep? {
        if (samples.size < 2) return null
        val ordered = samples.sortedBy { it.ts }
        val first = ordered.first()
        val last = ordered.last()
        val elapsed = last.elapsedMs - first.elapsedMs
        val awake = last.uptimeMs - first.uptimeMs
        if (elapsed <= 0 || awake < 0) return null
        return DeepSleep(asleepMs = elapsed - awake, windowMs = elapsed)
    }

    /** Years until the pack reaches 80% of design, at the loss rate this phone has shown. */
    fun yearsTo80(
        capacityMah: Double?,
        designMah: Double?,
        cyclesUsed: Double?,
        chargesPerMonth: Double,
    ): Double? {
        if (capacityMah == null || designMah == null || cyclesUsed == null) return null
        if (cyclesUsed < 5 || designMah <= 0 || chargesPerMonth <= 0) return null
        val lost = designMah - capacityMah
        if (lost <= 0) return null
        val lossPerCycle = lost / cyclesUsed
        if (lossPerCycle <= 0) return null
        val cyclesTo80 = (designMah * 0.2) / lossPerCycle
        val months = cyclesTo80 / chargesPerMonth
        val years = months / 12.0
        return if (years.isFinite() && years > 0) years else null
    }

    fun chargesPerMonth(sessions: List<ChargeSession>, now: Long): Double? {
        val monthAgo = now - 30L * 24 * 3_600_000L
        val recent = sessions.count { it.startTs >= monthAgo }
        return if (sessions.isEmpty()) null else recent.toDouble()
    }

    /** Charge rate held before taper, as a share of peak: used for the session curve note. */
    fun taperStartPct(session: ChargeSession): Int? {
        val points = session.curve.filter { it.powerW != null }
        if (points.size < 4) return null
        val peak = points.mapNotNull { it.powerW }.maxOrNull() ?: return null
        if (peak <= 0) return null
        val firstDrop = points.firstOrNull { (it.powerW ?: peak) < peak * 0.9 }
        return firstDrop?.level
    }

    fun minOrNull(values: List<Double>): Double? = values.minOrNull()

    fun formatSpread(values: List<Double>): Double? {
        if (values.isEmpty()) return null
        val lo = values.min()
        val hi = values.max()
        return if (lo >= 0 && hi > lo) (hi - lo) / 2.0 else 0.0
    }

    fun weightedMean(values: List<Pair<Double, Double>>): Double? {
        val totalWeight = values.sumOf { it.second }
        if (totalWeight <= 0) return null
        return values.sumOf { it.first * it.second } / totalWeight
    }

    fun clampPct(value: Double): Double = min(100.0, max(0.0, value))

    // ---- Live figures and charge speed -------------------------------------------------------

    /** Time left at a specific rate, with the same ± band the mixed estimate carries. */
    fun timeLeftAt(level: Int, ratePerHour: Double?, relativeSpread: Double?): TimeLeft? {
        if (ratePerHour == null || ratePerHour <= 0.01 || level <= 0) return null
        val hours = level / ratePerHour
        val error = relativeSpread?.let { hours * 60.0 * it } ?: 0.0
        return TimeLeft(hours * 60.0, if (error > 0) error else null)
    }

    /**
     * A session split by what the screen was doing. Charge moved, minutes and rate are attributed to
     * the state the sample was taken in, so the two halves add up to the session.
     */
    data class Split(
        val addedMahOn: Double?,
        val addedMahOff: Double?,
        val minutesOn: Double,
        val minutesOff: Double,
        val gainedPctOn: Int,
        val gainedPctOff: Int,
        val ratePctPerHourOn: Double?,
        val ratePctPerHourOff: Double?,
    ) {
        val minutesTotal: Double get() = minutesOn + minutesOff
    }

    fun splitByScreen(session: ChargeSession): Split {
        var uahOn = 0.0
        var uahOff = 0.0
        var minOn = 0.0
        var minOff = 0.0
        var pctOn = 0
        var pctOff = 0
        val curve = session.curve.sortedBy { it.ts }
        for (i in 1 until curve.size) {
            val a = curve[i - 1]
            val b = curve[i]
            val dtMin = (b.ts - a.ts) / 60_000.0
            if (dtMin <= 0) continue
            val dPct = b.level - a.level
            val dUah = if (a.counterKnown && b.counterKnown) (b.counterUah - a.counterUah).toDouble() else 0.0
            if (a.screenOn) {
                uahOn += dUah
                minOn += dtMin
                pctOn += dPct
            } else {
                uahOff += dUah
                minOff += dtMin
                pctOff += dPct
            }
        }
        val known = session.curve.any { it.counterKnown }
        return Split(
            addedMahOn = if (known && minOn > 0) uahOn / 1000.0 else null,
            addedMahOff = if (known && minOff > 0) uahOff / 1000.0 else null,
            minutesOn = minOn,
            minutesOff = minOff,
            gainedPctOn = pctOn,
            gainedPctOff = pctOff,
            ratePctPerHourOn = if (minOn >= 1) pctOn / (minOn / 60.0) else null,
            ratePctPerHourOff = if (minOff >= 1) pctOff / (minOff / 60.0) else null,
        )
    }

    /** Charge speed of a session, in percent per hour and in mAh per hour. */
    fun chargeSpeedPctPerHour(session: ChargeSession): Double? {
        if (session.durationMin <= 0 || session.gainedPct <= 0) return null
        return session.gainedPct / (session.durationMin / 60.0)
    }

    fun chargeSpeedMaPerHour(session: ChargeSession): Double? {
        val added = session.addedMah ?: return null
        if (session.durationMin <= 0) return null
        return added / (session.durationMin / 60.0)
    }

    /**
     * What charging from [level] to [target] costs in cycles. Charge moved is the measured quantity,
     * so the cost is the fraction of a full pack the charge moves; a charge that stops at a target
     * costs the same fraction of a cycle whether it is 20 points from 60 or from 80.
     */
    fun wearCost(level: Int, target: Int): Double? {
        if (target <= level) return null
        return (target - level) / 100.0
    }

    /** Cycle cost of going to full, for the comparison line. */
    fun wearCostToFull(level: Int): Double? = wearCost(level, 100)
}
