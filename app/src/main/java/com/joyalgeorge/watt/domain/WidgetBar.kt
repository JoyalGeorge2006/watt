package com.joyalgeorge.watt.domain

/**
 * The widget's bar, as arithmetic rather than layout, so the fill and the track can be tested to
 * add up. The old bar mixed a fixed-width fill with a weighted remainder, which is why a phone at
 * 100% drew a bar about a third full.
 */
object WidgetBar {

    /** Fill and track widths for a bar [total] wide. They always add up to [total]. */
    fun widths(fraction: Float?, total: Float): Pair<Float, Float> {
        val safeTotal = total.coerceAtLeast(0f)
        val f = (fraction ?: 0f).coerceIn(0f, 1f)
        val fill = safeTotal * f
        return fill to (safeTotal - fill)
    }
}
