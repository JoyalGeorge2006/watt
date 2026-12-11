package com.joyalgeorge.watt.domain

/** Quiet hours, as minutes from midnight, with the window allowed to wrap past midnight. */
object QuietHours {

    fun contains(minuteOfDay: Int, startMinutes: Int, endMinutes: Int): Boolean {
        val m = ((minuteOfDay % 1440) + 1440) % 1440
        val start = ((startMinutes % 1440) + 1440) % 1440
        val end = ((endMinutes % 1440) + 1440) % 1440
        if (start == end) return false
        return if (start < end) {
            m >= start && m < end
        } else {
            m >= start || m < end
        }
    }
}
