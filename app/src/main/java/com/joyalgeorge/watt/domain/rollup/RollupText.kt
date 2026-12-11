package com.joyalgeorge.watt.domain.rollup

import com.joyalgeorge.watt.domain.Format
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * The words for one stored day. Every figure is either the measurement the day holds or the words
 * "not measured"; nothing is estimated to fill a gap.
 */
object RollupText {

    private val DAY_LABEL: DateTimeFormatter =
        DateTimeFormatter.ofPattern("EEE d MMM", Locale.US)

    private const val NOT_MEASURED = "not measured"

    /** "Sat 6 Dec" */
    fun dayLabel(day: String): String = runCatching {
        DAY_LABEL.format(LocalDate.parse(day))
    }.getOrDefault(day)

    /** "Charged 1 h 12 m · discharging 5 h 40 m" */
    fun durations(rollup: DailyRollup): String {
        val charged = rollup.chargedMs?.let { "Charged ${Format.durationCompact(it / 60_000L)}" }
            ?: "Charged: $NOT_MEASURED"
        val discharging = rollup.dischargeMs?.let { "discharging ${Format.durationCompact(it / 60_000L)}" }
            ?: "discharging: $NOT_MEASURED"
        return "$charged · $discharging"
    }

    /** "8,214 mAh added · peak 18.0 W" */
    fun energy(rollup: DailyRollup): String {
        val added = rollup.energyAddedUah
            ?.let { Format.mah(it / 1000.0) }
            ?.let { "$it added" }
            ?: "added: $NOT_MEASURED"
        val peak = rollup.peakW?.let { Format.watts(it) }?.let { "peak $it" } ?: "peak: $NOT_MEASURED"
        return "$added · $peak"
    }

    /** "screen on 2 h 10 m · deep sleep 6 h 4 m · 88 samples" */
    fun use(rollup: DailyRollup): String {
        val screen = rollup.screenOnMs?.let { "screen on ${Format.durationCompact(it / 60_000L)}" }
            ?: "screen on: $NOT_MEASURED"
        val sleep = rollup.deepSleepMs?.let { "deep sleep ${Format.durationCompact(it / 60_000L)}" }
            ?: "deep sleep: $NOT_MEASURED"
        return "$screen · $sleep · ${rollup.sampleCount} samples"
    }

    /** "12–94%" from the levels the day actually measured. */
    fun levels(rollup: DailyRollup): String {
        val low = rollup.minLevel ?: return "levels: $NOT_MEASURED"
        val high = rollup.maxLevel ?: return "levels: $NOT_MEASURED"
        return "$low–$high%"
    }
}
