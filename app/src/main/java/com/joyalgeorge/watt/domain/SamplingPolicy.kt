package com.joyalgeorge.watt.domain

/**
 * Decides when a sample is worth storing. The old build only stored a sample every four minutes
 * while charging and every fourteen while discharging, which is too coarse to see a screen change
 * or a charger change; this keeps a steady cadence and takes an extra sample on any change.
 */
object SamplingPolicy {

    /** Cadence while the phone is on a charger. */
    const val CHARGING_INTERVAL_MS = 20_000L

    /** Cadence while it is running on the battery. */
    const val DISCHARGING_INTERVAL_MS = 30_000L

    fun intervalFor(plugged: Boolean): Long = if (plugged) CHARGING_INTERVAL_MS else DISCHARGING_INTERVAL_MS

    /**
     * @param previous the last stored sample, or null when nothing has been stored yet
     * @param next the sample just read
     * @param lastPersistTs when the last sample was written
     */
    fun shouldPersist(previous: Sample?, next: Sample, lastPersistTs: Long): Boolean {
        if (previous == null) return true
        if (previous.plugged != next.plugged) return true
        if (previous.screenOn != next.screenOn) return true
        if (previous.level != next.level) return true
        val elapsed = next.ts - lastPersistTs
        return elapsed >= intervalFor(next.plugged != 0)
    }

    /** A reading is stored only if it is inside the believable range for this phone. */
    fun sanitizedCurrentUa(rawUa: Int, plugged: Boolean, factor: Double, sign: Int): Int {
        if (factor <= 0.0 || sign == 0) return 0
        val calibrated = rawUa * factor * sign
        return if (CurrentCalibration.isPlausible(calibrated, plugged)) calibrated.toInt() else 0
    }
}
