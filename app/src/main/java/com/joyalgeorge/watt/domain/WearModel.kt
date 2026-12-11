package com.joyalgeorge.watt.domain

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.max

/** Where one charge session sits in the scatter, and why it was left out of the capacity figures. */
enum class SessionVerdict { MEASURED, TOO_SHORT, NOISY, NO_COUNTER }

/** One dot on the capacity scatter. [mah] is null when the phone did not report a charge counter. */
data class ScatterPoint(
    val ts: Long,
    val mah: Double?,
    val verdict: SessionVerdict,
) {
    val accepted: Boolean get() = verdict == SessionVerdict.MEASURED
}

/**
 * Every session in the window, drawn. Nothing is dropped silently: a session that is too short or
 * too noisy is still a dot, drawn grey, and counted in [rejected].
 */
data class ScatterPlot(
    val points: List<ScatterPoint> = emptyList(),
    val medianMah: Double? = null,
    val total: Int = 0,
) {
    private val plotted: List<ScatterPoint> get() = points.filter { it.mah != null }
    val measured: Int get() = plotted.count { it.accepted }
    val rejected: Int get() = plotted.count { !it.accepted }
    val unplottable: Int get() = points.count { it.mah == null }
    val hasDots: Boolean get() = plotted.isNotEmpty()
}

/** What one charge cost in wear, kept with the three measured terms it came from. */
data class SessionWear(
    val ts: Long,
    val depth: Double,
    val topVoltageMv: Double,
    val tempC: Double,
    val cycles: Double,
)

/** Percent of the pack a charge moved, per cycle of wear it cost. */
data class EfficiencyScore(
    val percentPerCycle: Double,
    val sessions: Int,
)

/** Wear cost of one charge, in cycles, at the middle of this phone's own charges. */
data class WearPerCharge(
    val cycles: Double,
    val sessions: Int,
)

/** Wear summed over one local day. [cycles] is null on a day with no measurable charge. */
data class DailyWear(val day: LocalDate, val cycles: Double?)

enum class AdviceState { NEEDED, DONE, NOT_MEASURED }

/** The once-a-month full charge, as this phone's own sessions show it. */
data class FullChargeAdvice(
    val state: AdviceState = AdviceState.NOT_MEASURED,
    val lastFullTs: Long? = null,
    val daysSince: Long? = null,
    val daysOfHistory: Long? = null,
    val windowDays: Int = 30,
)

enum class TopOffState { DETECTED, NOT_SEEN, NOT_MEASURED }

/** Whether this phone kept charging after it reported 100%, and how long for. */
data class TopOffReport(
    val state: TopOffState = TopOffState.NOT_MEASURED,
    val fullCharges: Int = 0,
    val keptCharging: Int = 0,
    val longestExtraMin: Long? = null,
)

/** Everything the Health page's wear cards render. All of it derived from measured samples. */
data class HealthReport(
    val scatter: ScatterPlot = ScatterPlot(),
    val efficiency: EfficiencyScore? = null,
    val wearPerCharge: WearPerCharge? = null,
    val dailyWear: List<DailyWear> = emptyList(),
    val advice: FullChargeAdvice = FullChargeAdvice(),
    val topOff: TopOffReport = TopOffReport(),
)

/**
 * The wear side of the Health page.
 *
 * Inputs are all measured on the phone: the level before and after a charge, the pack voltage and
 * temperature during it, and the charge counter. [VOLTAGE_KNEE_MV], [VOLTAGE_STRESS_PER_100_MV],
 * [ACTIVATION_J_PER_MOL] and [REFERENCE_TEMP_C] are published lithium-ion constants for how voltage
 * and heat multiply wear, named here so the page can say which model a figure came from. The model
 * never fills a gap: a charge without a measured voltage or temperature returns null and the page
 * reads "not measured" instead of a number.
 */
object WearModel {

    /** The pack level above which extra charge pressure starts to cost extra wear, in mV. */
    const val VOLTAGE_KNEE_MV = 4050.0

    /** Extra wear per 100 mV the charge is held above [VOLTAGE_KNEE_MV]. */
    const val VOLTAGE_STRESS_PER_100_MV = 0.18

    /** Arrhenius activation energy for cycle ageing of a lithium-ion cell, J/mol. */
    const val ACTIVATION_J_PER_MOL = 30_000.0

    const val GAS_CONSTANT = 8.314

    /** Every wear figure is quoted at this pack temperature. */
    const val REFERENCE_TEMP_C = 25.0

    /** Pack temperatures outside this range are a sensor artefact, not a reading. */
    const val TEMP_MIN_C = 5.0
    const val TEMP_MAX_C = 60.0

    /** A charge has to move this much level before it can measure capacity. Matches [Estimates]. */
    const val MIN_GAIN_FOR_CAPACITY = 15

    /** How far from the phone's own median a session has to sit before it is drawn grey as noisy. */
    const val NOISE_PCT = 25.0

    const val SCATTER_MAX_POINTS = 40
    const val WEAR_DAYS = 14

    /** A full charge counted for the monthly advice: started at or below 15%, ended at or above 95%. */
    const val FULL_FROM_BELOW_PCT = 15
    const val FULL_AT_PCT = 95
    const val ADVICE_WINDOW_DAYS = 30

    /** Current still flowing after the phone says 100% that counts as charging, in µA. */
    const val TOP_OFF_CURRENT_UA = 100_000

    /** Charge added after 100%, as a share of the pack, that counts as charging. */
    const val TOP_OFF_COUNTER_FRACTION = 0.005

    private const val DAY_MS = 24 * 3_600_000L

    /** How much faster a cell ages at [tempC] than at [REFERENCE_TEMP_C]. Null when unmeasured. */
    fun temperatureAcceleration(tempC: Double?): Double? {
        if (tempC == null || !tempC.isFinite()) return null
        val celsius = tempC.coerceIn(TEMP_MIN_C, TEMP_MAX_C)
        val kelvin = celsius + 273.15
        val reference = REFERENCE_TEMP_C + 273.15
        val factor = exp(ACTIVATION_J_PER_MOL / GAS_CONSTANT * (1.0 / reference - 1.0 / kelvin))
        return if (factor.isFinite() && factor > 0) factor else null
    }

    /** Extra wear per unit of charge from holding the pack above [VOLTAGE_KNEE_MV]. */
    fun voltageStress(topVoltageMv: Double?): Double? {
        if (topVoltageMv == null || !topVoltageMv.isFinite() || topVoltageMv <= 0) return null
        val above = max(0.0, topVoltageMv - VOLTAGE_KNEE_MV)
        return 1.0 + (above / 100.0) * VOLTAGE_STRESS_PER_100_MV
    }

    /** Mean pack temperature during a session, over samples the phone actually reported. */
    fun chargeTemperature(session: ChargeSession): Double? {
        val values = session.curve
            .map { it.tempC }
            .filter { it.isFinite() && it >= TEMP_MIN_C && it <= TEMP_MAX_C }
        return if (values.isEmpty()) null else values.average()
    }

    /** Highest pack voltage the phone reported during the session. */
    fun topVoltage(session: ChargeSession): Double? {
        val values = session.curve
            .map { it.voltageMv.toDouble() }
            .filter { it.isFinite() && it > 0 }
        return if (values.isEmpty()) null else values.max()
    }

    /** Wear one session cost, in cycles: depth moved times voltage stress times heat. */
    fun wearOf(session: ChargeSession): SessionWear? {
        if (session.gainedPct <= 0) return null
        val temp = chargeTemperature(session) ?: return null
        val volts = topVoltage(session) ?: return null
        val heat = temperatureAcceleration(temp) ?: return null
        val stress = voltageStress(volts) ?: return null
        val depth = session.gainedPct / 100.0
        val cycles = depth * stress * heat
        if (!cycles.isFinite() || cycles <= 0) return null
        return SessionWear(session.startTs, depth, volts, temp, cycles)
    }

    /** Capacity a single session implies, before any judgement about whether to trust it. */
    fun impliedCapacity(session: ChargeSession): Double? {
        val added = session.addedMah ?: return null
        if (session.gainedPct <= 0) return null
        val capacity = added / (session.gainedPct / 100.0)
        return if (capacity.isFinite() && capacity > 0) capacity else null
    }

    /**
     * Every session as one dot. A session is measured when it moved at least 15% and its implied
     * capacity sits within [noisePct] of this phone's median; anything else is kept and labelled.
     */
    fun scatter(
        sessions: List<ChargeSession>,
        maxPoints: Int = SCATTER_MAX_POINTS,
        noisePct: Double = NOISE_PCT,
    ): ScatterPlot {
        val ordered = sessions.sortedBy { it.startTs }
        if (ordered.isEmpty()) return ScatterPlot()
        val implied = ordered.map { impliedCapacity(it) }
        val eligible = ordered.indices
            .filter { ordered[it].gainedPct >= MIN_GAIN_FOR_CAPACITY }
            .mapNotNull { implied[it] }
        val centre = Estimates.median(eligible)
        val points = ordered.mapIndexed { index, session ->
            val mah = implied[index]
            val verdict = when {
                session.gainedPct < MIN_GAIN_FOR_CAPACITY -> SessionVerdict.TOO_SHORT
                mah == null -> SessionVerdict.NO_COUNTER
                centre != null && centre > 0 && abs(mah - centre) / centre * 100.0 > noisePct ->
                    SessionVerdict.NOISY
                else -> SessionVerdict.MEASURED
            }
            ScatterPoint(session.startTs, mah, verdict)
        }
        return ScatterPlot(
            points = points.takeLast(maxPoints.coerceAtLeast(1)),
            medianMah = centre,
            total = ordered.size,
        )
    }

    /** Percent of the pack gained per cycle of wear, summed over the charges that measured both. */
    fun efficiency(sessions: List<ChargeSession>): EfficiencyScore? {
        var gained = 0.0
        var cycles = 0.0
        var counted = 0
        for (session in sessions) {
            val wear = wearOf(session) ?: continue
            gained += session.gainedPct
            cycles += wear.cycles
            counted++
        }
        if (counted == 0 || cycles <= 0) return null
        val score = gained / cycles
        return if (score.isFinite() && score > 0) EfficiencyScore(score, counted) else null
    }

    /** Median wear of one charge across the charges that measured it. */
    fun wearPerCharge(sessions: List<ChargeSession>): WearPerCharge? {
        val wears = sessions.mapNotNull { wearOf(it) }
        val median = Estimates.median(wears.map { it.cycles }) ?: return null
        return WearPerCharge(median, wears.size)
    }

    /** Wear per local day over the last [days] days, oldest first. Null where nothing was measured. */
    fun dailyWear(
        sessions: List<ChargeSession>,
        now: Long,
        days: Int = WEAR_DAYS,
        zone: ZoneId = ZoneId.systemDefault(),
    ): List<DailyWear> {
        val span = days.coerceAtLeast(1)
        val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
        val start = today.minusDays((span - 1).toLong())
        val sums = HashMap<LocalDate, Double>()
        for (session in sessions) {
            val wear = wearOf(session) ?: continue
            val day = Instant.ofEpochMilli(session.startTs).atZone(zone).toLocalDate()
            if (day.isBefore(start) || day.isAfter(today)) continue
            sums[day] = (sums[day] ?: 0.0) + wear.cycles
        }
        return (0 until span).map { offset ->
            val day = start.plusDays(offset.toLong())
            DailyWear(day, sums[day])
        }
    }

    /** Whether this phone has had a full charge from below 15% inside the window. */
    fun advice(
        sessions: List<ChargeSession>,
        now: Long,
        windowDays: Int = ADVICE_WINDOW_DAYS,
    ): FullChargeAdvice {
        if (sessions.isEmpty()) return FullChargeAdvice(windowDays = windowDays)
        val ordered = sessions.sortedBy { it.startTs }
        val historyDays = (now - ordered.first().startTs) / DAY_MS
        val windowStart = now - windowDays * DAY_MS
        val full = ordered.filter {
            it.startLevel <= FULL_FROM_BELOW_PCT && it.endLevel >= FULL_AT_PCT
        }
        val recent = full.lastOrNull { it.startTs >= windowStart }
        if (recent != null) {
            return FullChargeAdvice(
                state = AdviceState.DONE,
                lastFullTs = recent.startTs,
                daysSince = (now - recent.startTs) / DAY_MS,
                daysOfHistory = historyDays,
                windowDays = windowDays,
            )
        }
        val previous = full.lastOrNull()
        return FullChargeAdvice(
            state = if (historyDays >= windowDays) AdviceState.NEEDED else AdviceState.NOT_MEASURED,
            lastFullTs = previous?.startTs,
            daysSince = previous?.let { (now - it.startTs) / DAY_MS },
            daysOfHistory = historyDays,
            windowDays = windowDays,
        )
    }

    /**
     * Whether the phone reported 100% while the pack was still taking charge. Only sessions whose
     * samples carried a counter or a current can say anything; the rest are not measured.
     */
    fun topOff(sessions: List<ChargeSession>, capacityMah: Double? = null): TopOffReport {
        var full = 0
        var evidence = 0
        var kept = 0
        var longest = 0L
        val counterLimitUah = capacityMah?.takeIf { it > 0 }?.let { it * 1000.0 * TOP_OFF_COUNTER_FRACTION } ?: 0.0
        for (session in sessions) {
            val firstFull = session.curve.firstOrNull { it.level >= 100 } ?: continue
            full++
            val after = session.curve.filter { it.ts >= firstFull.ts }
            if (after.size < 2) continue
            val counterPair = firstFull.counterKnown && after.last().counterKnown
            val currentSeen = after.any { it.currentUa != 0 }
            if (!counterPair && !currentSeen) continue
            evidence++
            val riseUah = if (counterPair) {
                (after.last().counterUah - firstFull.counterUah).toDouble()
            } else {
                0.0
            }
            val drawing = after.any {
                it.plugged != 0 && abs(it.currentUa) >= TOP_OFF_CURRENT_UA
            }
            if (drawing || (counterLimitUah > 0 && riseUah > counterLimitUah)) {
                kept++
                val extra = (after.last().ts - firstFull.ts) / 60_000L
                if (extra > longest) longest = extra
            }
        }
        return when {
            full == 0 || evidence == 0 -> TopOffReport(TopOffState.NOT_MEASURED, full, 0, null)
            kept == 0 -> TopOffReport(TopOffState.NOT_SEEN, full, 0, null)
            else -> TopOffReport(TopOffState.DETECTED, full, kept, longest)
        }
    }

    /** The whole Health page wear block, from the stored sessions. */
    fun report(
        sessions: List<ChargeSession>,
        now: Long,
        zone: ZoneId = ZoneId.systemDefault(),
    ): HealthReport = HealthReport(
        scatter = scatter(sessions),
        efficiency = efficiency(sessions),
        wearPerCharge = wearPerCharge(sessions),
        dailyWear = dailyWear(sessions, now, zone = zone),
        advice = advice(sessions, now),
        topOff = topOff(sessions),
    )
}
