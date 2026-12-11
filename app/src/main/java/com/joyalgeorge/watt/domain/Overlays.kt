package com.joyalgeorge.watt.domain

/** Where an overlay sits on screen. The three overlays keep the corners he asked for. */
enum class OverlayCorner(val label: String) {
    BOTTOM_LEFT("bottom left"),
    BOTTOM_RIGHT("bottom right"),
    TOP_RIGHT("top right"),
}

/**
 * The three overlays Watt can draw over other apps. Each one shows a measurement the phone reports
 * and says "not measured" when the phone reports nothing.
 */
enum class OverlayId(val title: String, val corner: OverlayCorner, val detail: String) {
    CURRENT(
        title = "Battery current",
        corner = OverlayCorner.BOTTOM_LEFT,
        detail = "What the battery service reports right now.",
    ),
    CORES(
        title = "CPU cores",
        corner = OverlayCorner.BOTTOM_RIGHT,
        detail = "Busy time of every core, from the kernel's own counters.",
    ),
    PROCESS(
        title = "Process CPU",
        corner = OverlayCorner.TOP_RIGHT,
        detail = "Watt's own share of one core.",
    ),
}

/** Text size of an overlay chip. */
enum class OverlaySize(val label: String, val titleSp: Float, val bodySp: Float, val padDp: Int) {
    COMPACT("Compact", 10f, 13f, 10),
    REGULAR("Regular", 11f, 16f, 14),
    LARGE("Large", 13f, 19f, 18),
}

/** How often the overlays refresh. Every figure is re-read, never interpolated. */
enum class OverlayInterval(val label: String, val millis: Long) {
    FAST("Every second", 1_000L),
    NORMAL("Every 2 s", 2_000L),
    SLOW("Every 5 s", 5_000L),
}

/** The words an overlay draws. No figure here is invented: a missing measurement says so. */
object OverlayText {
    const val NOT_MEASURED = "not measured"

    /** Microamps from the battery service as milliamps; null when there is no reading. */
    fun milliamps(currentUa: Int?): Double? {
        if (currentUa == null || currentUa == 0) return null
        val value = currentUa / 1000.0
        return if (value.isFinite()) value else null
    }

    fun current(milliamps: Double?): String {
        if (milliamps == null || !milliamps.isFinite()) return NOT_MEASURED
        val rounded = Math.round(milliamps)
        val sign = if (rounded < 0) "\u2212" else "+"
        return "$sign${Math.abs(rounded)} mA"
    }

    /** A percentage of one core, clamped to what a core can report. */
    fun percent(value: Double?): String {
        if (value == null || !value.isFinite()) return NOT_MEASURED
        val clamped = value.coerceIn(0.0, 100.0)
        return String.format(java.util.Locale.US, "%.0f%%", clamped)
    }

    /** "8 cores", or null when the phone never told us how many. */
    fun coreCount(count: Int): String? = when {
        count <= 0 -> null
        count == 1 -> "1 core"
        else -> "$count cores"
    }
}
