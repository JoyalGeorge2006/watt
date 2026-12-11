package com.joyalgeorge.watt.domain

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.roundToLong

enum class Units(val label: String, val temperatureLabel: String) {
    MILLIAMP("mAh", "°C"),
    PERCENT("%", "°F"),
}

object Format {

    private val thousands = java.text.DecimalFormat("#,###")

    /** "3 hr 42 min", "42 min", "1 hr". */
    fun duration(minutes: Double?): String? {
        if (minutes == null || !minutes.isFinite()) return null
        val total = minutes.roundToLong().coerceAtLeast(0)
        if (total < 1) return "under a minute"
        val hours = total / 60
        val mins = total % 60
        return when {
            hours == 0L -> "$mins min"
            mins == 0L -> "$hours hr"
            else -> "$hours hr $mins min"
        }
    }

    /** "52 min", "1 h 08 m". */
    fun durationShort(minutes: Long): String {
        val hours = minutes / 60
        val mins = minutes % 60
        return if (hours == 0L) "$mins min" else "$hours h ${mins.toString().padStart(2, '0')} m"
    }

    /** "8h 52m". */
    fun durationCompact(minutes: Long): String {
        val hours = minutes / 60
        val mins = minutes % 60
        return if (hours == 0L) "${mins}m" else "${hours}h ${mins}m"
    }

    fun mah(value: Double?): String? {
        if (value == null || !value.isFinite()) return null
        return "${thousands.format(value.roundToLong())} mAh"
    }

    fun mahValue(value: Double?): String? {
        if (value == null || !value.isFinite()) return null
        return thousands.format(value.roundToLong())
    }

    fun rate(perHour: Double?): String? {
        if (perHour == null || !perHour.isFinite()) return null
        return String.format(Locale.US, "%.1f", perHour)
    }

    fun watts(value: Double?): String? {
        if (value == null || !value.isFinite()) return null
        return String.format(Locale.US, "%.1f W", value)
    }

    fun ampHours(value: Double?): String? {
        if (value == null || !value.isFinite()) return null
        return String.format(Locale.US, "%.1f Ah", value)
    }

    fun percent(value: Double?, decimals: Int = 0): String? {
        if (value == null || !value.isFinite()) return null
        return String.format(Locale.US, "%.${decimals}f%%", value)
    }

    fun cycles(value: Double?): String? {
        if (value == null || !value.isFinite()) return null
        return String.format(Locale.US, "%.2f", value)
    }

    fun years(value: Double?): String? {
        if (value == null || !value.isFinite() || value <= 0) return null
        return when {
            value < 1.0 -> "About ${(value * 12).roundToInt()} months"
            value < 2.0 -> "About 1 year"
            else -> "About ${value.roundToInt()} years"
        }
    }

    fun clock(epochMs: Long, zone: ZoneId = ZoneId.systemDefault()): String =
        DateTimeFormatter.ofPattern("h:mm a", Locale.US)
            .withZone(zone)
            .format(Instant.ofEpochMilli(epochMs))
            .lowercase(Locale.US)
            .replace(" ", " ")

    /** "Tue 9:12 pm" */
    fun dayClock(epochMs: Long, zone: ZoneId = ZoneId.systemDefault()): String =
        DateTimeFormatter.ofPattern("EEE h:mm a", Locale.US)
            .withZone(zone)
            .format(Instant.ofEpochMilli(epochMs))
            .lowercase(Locale.US)
            .replaceFirstChar { it.uppercase(Locale.US) }

    /** "6 Dec" */
    fun dayMonth(epochMs: Long, zone: ZoneId = ZoneId.systemDefault()): String =
        DateTimeFormatter.ofPattern("d MMM", Locale.US).withZone(zone).format(Instant.ofEpochMilli(epochMs))

    fun hourLabel(hourOfDay: Int): String = when {
        hourOfDay == 0 -> "12a"
        hourOfDay == 12 -> "12p"
        hourOfDay < 12 -> "${hourOfDay}a"
        else -> "${hourOfDay - 12}p"
    }

    fun temperature(celsius: Double?, units: Units): String? {
        if (celsius == null || !celsius.isFinite()) return null
        return when (units) {
            Units.MILLIAMP -> String.format(Locale.US, "%.1f °C", celsius)
            Units.PERCENT -> String.format(Locale.US, "%.1f °F", celsius * 9 / 5 + 32)
        }
    }

    fun chargeLevelLabel(level: Int?, counterMah: Double?, units: Units): String? {
        if (level == null) return null
        return when (units) {
            Units.PERCENT -> "$level%"
            Units.MILLIAMP -> if (counterMah != null) "${thousands.format(counterMah.roundToLong())} mAh" else "$level%"
        }
    }

    fun sign(value: Double): String = if (value < 0) "-" else ""

    fun absRounded(value: Double): Long = abs(value).roundToLong()

    /** "22:00" */
    fun hourMinute(minutesOfDay: Int): String =
        String.format(Locale.US, "%02d:%02d", (minutesOfDay / 60) % 24, minutesOfDay % 60)

    fun hourMinuteRange(startMinutes: Int, endMinutes: Int): String =
        "${hourMinute(startMinutes)}–${hourMinute(endMinutes)}"
}
