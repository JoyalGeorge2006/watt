package com.joyalgeorge.watt.domain

import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * The charger a charge was measured on: the power source the phone reported and the peak it reached,
 * in whole 5 W steps. Two charges on the same charger share a key, so the curve learned on a slow
 * laptop port is never handed to a fast wall charger.
 */
data class ChargerKey(val kind: Int, val powerBucket: Int) {
    companion object {
        const val BUCKET_W = 5.0

        fun bucketOf(powerW: Double?): Int =
            if (powerW == null || !powerW.isFinite() || powerW <= 0.0) 0
            else (powerW / BUCKET_W).roundToInt().coerceIn(0, 20)

        /** The charger behind a whole session, from its measured peak. */
        fun of(curve: List<Sample>): ChargerKey? {
            val plugged = curve.firstOrNull { it.plugged != 0 } ?: return null
            val peak = curve.filter { it.plugged != 0 }.mapNotNull { it.powerW }.maxOrNull() ?: return null
            return ChargerKey(plugged.plugged, bucketOf(peak))
        }

        /** The charger behind a single live sample. */
        fun of(sample: Sample): ChargerKey? {
            if (sample.plugged == 0) return null
            return ChargerKey(sample.plugged, bucketOf(sample.powerW))
        }
    }

    /** Same power source and within one 5 W step of the same peak. */
    fun matches(other: ChargerKey?): Boolean =
        other != null && other.kind == kind && abs(other.powerBucket - powerBucket) <= 1
}

/** Where the rate behind a time-to-full figure came from. */
enum class CurveSource {
    /** Every level band came from charges on this charger. */
    THIS_CHARGER,

    /** Some bands came from charges on other chargers, because this one has not covered them. */
    ANY_CHARGER,

    /** No band data for part of the range, so one measured overall rate stands in. */
    OVERALL_RATE,
}

data class CurveEstimate(
    val minutes: Double,
    val buckets: Int,
    val sessions: Int,
    val source: CurveSource,
)

/**
 * A charging curve learned from measured sessions. Each 10% band of the battery gets its own
 * measured rate, so the taper near full is not averaged away with the fast middle. Nothing here is
 * modelled: a band with no measurement falls back to the charger's measured overall rate, and if
 * there is no measurement at all the answer is null, which the app renders as "not measured".
 */
object ChargeCurve {

    /** 10% bands: 0-10, 10-20, ... 90-100. */
    const val BANDS = 10

    private const val MAX_INTERVAL_MS = 60 * 60_000L

    fun bandOf(level: Int): Int = (level.coerceIn(0, 100)) / 10

    /** Measured %/min in each band, median across the sessions in scope. Null where nothing was measured. */
    fun bandRates(sessions: List<ChargeSession>, key: ChargerKey? = null): List<Double?> {
        val collected = MutableList(BANDS) { mutableListOf<Double>() }
        for (session in sessions) {
            if (key != null && !key.matches(session.charger)) continue
            val points = session.curve.filter { it.plugged != 0 }
            for (i in 1 until points.size) {
                val a = points[i - 1]
                val b = points[i]
                val dtMs = b.ts - a.ts
                if (dtMs <= 0 || dtMs > MAX_INTERVAL_MS) continue
                val rise = b.level - a.level
                if (rise <= 0) continue
                val rate = rise / (dtMs / 60_000.0)
                if (!rate.isFinite() || rate <= 0.0) continue
                val band = bandOf((a.level + b.level) / 2)
                collected[band] += rate
            }
        }
        return collected.map { Estimates.median(it) }
    }

    /** One measured rate for the whole charge, median over every interval in scope. */
    fun overallRate(sessions: List<ChargeSession>, key: ChargerKey? = null): Double? {
        val rates = mutableListOf<Double>()
        for (session in sessions) {
            if (key != null && !key.matches(session.charger)) continue
            val points = session.curve.filter { it.plugged != 0 }
            for (i in 1 until points.size) {
                val a = points[i - 1]
                val b = points[i]
                val dtMs = b.ts - a.ts
                if (dtMs <= 0 || dtMs > MAX_INTERVAL_MS) continue
                val rise = b.level - a.level
                if (rise <= 0) continue
                val rate = rise / (dtMs / 60_000.0)
                if (rate.isFinite() && rate > 0.0) rates += rate
            }
        }
        return Estimates.median(rates)
    }

    /**
     * Minutes from [level] to 100% on the charger behind [key], integrated band by band.
     * Null when no charge has been measured yet.
     */
    fun minutesToFull(
        sessions: List<ChargeSession>,
        level: Int,
        key: ChargerKey? = null,
    ): CurveEstimate? {
        if (level < 0) return null
        if (level >= 100) return CurveEstimate(0.0, 0, 0, CurveSource.THIS_CHARGER)

        val own = bandRates(sessions, key)
        val all = if (key == null) own else bandRates(sessions, null)
        val ownOverall = overallRate(sessions, key)
        val allOverall = if (key == null) ownOverall else overallRate(sessions, null)
        val ownSessions = if (key == null) sessions.size else sessions.count { key.matches(it.charger) }

        var minutes = 0.0
        var bands = 0
        var source = CurveSource.THIS_CHARGER
        var from = level
        for (band in bandOf(level) until BANDS) {
            val to = min(100, (band + 1) * 10)
            val span = to - from
            if (span <= 0) continue
            val ownRate = own.getOrNull(band)?.takeIf { it > 0.0 }
            val allRate = all.getOrNull(band)?.takeIf { it > 0.0 }
            val rate: Double
            when {
                ownRate != null -> rate = ownRate
                allRate != null -> {
                    rate = allRate
                    source = worse(source, CurveSource.ANY_CHARGER)
                }
                ownOverall != null -> {
                    rate = ownOverall
                    source = worse(source, CurveSource.OVERALL_RATE)
                }
                allOverall != null -> {
                    rate = allOverall
                    source = worse(source, CurveSource.OVERALL_RATE)
                }
                else -> return null
            }
            minutes += span / rate
            bands += 1
            from = to
        }
        if (bands == 0) return null
        if (!minutes.isFinite() || minutes < 0.0) return null
        val sessionsUsed = when (source) {
            CurveSource.THIS_CHARGER -> ownSessions
            CurveSource.ANY_CHARGER -> sessions.size
            CurveSource.OVERALL_RATE -> if (ownOverall != null) ownSessions else sessions.size
        }
        return CurveEstimate(minutes, bands, sessionsUsed, source)
    }

    private fun worse(a: CurveSource, b: CurveSource): CurveSource =
        if (a.ordinal >= b.ordinal) a else b

    /**
     * The confidence beside time to full: the charges the bands were learned from, and one level
     * down whenever the figure had to borrow measurements from another charger.
     */
    fun confidence(estimate: CurveEstimate): EstimateConfidence? {
        val basis = when (estimate.source) {
            CurveSource.THIS_CHARGER ->
                "${estimate.sessions} ${if (estimate.sessions == 1) "charge" else "charges"} on this charger"
            CurveSource.ANY_CHARGER ->
                "${estimate.sessions} ${if (estimate.sessions == 1) "charge" else "charges"}, some on other chargers"
            CurveSource.OVERALL_RATE ->
                "${estimate.sessions} ${if (estimate.sessions == 1) "charge" else "charges"}, one measured rate"
        }
        val base = EstimateConfidence.of(estimate.sessions, null, basis) ?: return null
        return if (estimate.source == CurveSource.THIS_CHARGER) base else base.demoted()
    }
}
