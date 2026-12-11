package com.joyalgeorge.watt.domain

import kotlin.math.abs

/** One measured battery sample. Every field comes from the phone; nothing is synthesised. */
data class Sample(
    val ts: Long,
    val level: Int,
    val counterUah: Long,
    val currentUa: Int,
    val voltageMv: Int,
    val tempC: Double,
    val plugged: Int,
    val screenOn: Boolean,
    val uptimeMs: Long,
    val elapsedMs: Long,
) {
    val counterKnown: Boolean get() = counterUah > 0

    /** Instantaneous power in watts, from measured voltage and current. Null when unsupported. */
    val powerW: Double?
        get() = if (currentUa != 0 && voltageMv > 0) {
            (voltageMv.toDouble() / 1000.0) * (abs(currentUa).toDouble() / 1_000_000.0)
        } else {
            null
        }
}

data class ChargeSession(
    val startTs: Long,
    val endTs: Long,
    val startLevel: Int,
    val endLevel: Int,
    val addedUah: Long,
    val peakW: Double?,
    val curve: List<Sample>,
    /** Why the state machine closed this session. */
    val endedBy: SessionEnd = SessionEnd.END_OF_DATA,
    /** The charger held at a ceiling, so the session stops where the hold began. */
    val limitHold: Boolean = false,
    /** Charger blips of 60 s or less that the state machine folded into this session. */
    val pauseCount: Int = 0,
) {
    val durationMin: Long get() = (endTs - startTs) / 60_000L
    val gainedPct: Int get() = endLevel - startLevel
    val addedMah: Double? get() = if (addedUah > 0) addedUah / 1000.0 else null
    val reachedFull: Boolean get() = endLevel >= 95

    /** True when the charge covered the top of the curve, which is what a learned curve needs. */
    val fullCoverage: Boolean get() = endLevel >= SessionMachine.FULL_COVERAGE_PCT

    /** The charger this session was measured on, or null when it reported no current. */
    val charger: ChargerKey? get() = ChargerKey.of(curve)
}

enum class Confidence { LOW, MEDIUM, HIGH }

data class CapacityEstimate(
    val mah: Double,
    val errorPct: Double,
    val confidence: Confidence,
    val sampleCount: Int,
)

data class DrainRates(
    val screenOn: Double?,
    val screenOff: Double?,
    val overall: Double?,
    val hoursObserved: Double,
    val relativeSpread: Double?,
    // Added with the feature work: the same rates in mAh per hour, and the time behind each.
    val screenOnMah: Double? = null,
    val screenOffMah: Double? = null,
    val overallMah: Double? = null,
    val screenOnMinutes: Double = 0.0,
    val screenOffMinutes: Double = 0.0,
    // Totals for the window, not rates: how much was used in each screen state.
    val screenOnPctUsed: Double = 0.0,
    val screenOffPctUsed: Double = 0.0,
    val screenOnMahUsed: Double? = null,
    val screenOffMahUsed: Double? = null,
    /** Measured intervals behind each figure, which is what a confidence level counts. */
    val onIntervals: Int = 0,
    val offIntervals: Int = 0,
    val intervals: Int = 0,
    val onSpread: Double? = null,
    val offSpread: Double? = null,
    val onHours: Double = 0.0,
    val offHours: Double = 0.0,
)

/** One stretch of time off the charger, with what it cost. */
data class DischargeSession(
    val startTs: Long,
    val endTs: Long,
    val startLevel: Int,
    val endLevel: Int,
    val usedMah: Double?,
    val minutesOn: Double,
    val minutesOff: Double,
) {
    val durationMin: Long get() = (endTs - startTs) / 60_000L
    val droppedPct: Int get() = startLevel - endLevel
}

data class TimeLeft(val minutes: Double, val errorMinutes: Double?)

data class DeepSleep(val asleepMs: Long, val windowMs: Long) {
    val fraction: Double? get() = if (windowMs > 0) asleepMs.toDouble() / windowMs else null
}

data class TrendPoint(val ts: Long, val mah: Double)

data class AppUse(val label: String, val packageName: String, val foregroundMs: Long)
