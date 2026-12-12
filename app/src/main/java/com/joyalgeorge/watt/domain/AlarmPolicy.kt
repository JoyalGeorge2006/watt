package com.joyalgeorge.watt.domain

/** What the charge alarm should do on this sample. */
enum class AlarmAction {
    /** Post the alarm now. */
    FIRE,

    /** Quiet hours: keep the alarm owed and post it when they end. */
    HOLD,

    /** Quiet hours have ended and an alarm is owed: post it now, saying it was held. */
    DELIVER_HELD,

    /** Nothing to do; any owed alarm is cleared. */
    DROP,
}

/**
 * The charge alarm, as a decision that can be tested without a phone.
 *
 * The alarm is armed by a sample, not by a clock: the phone has to be plugged and at or above the
 * threshold. Quiet hours never throw an alarm away. They hold it, and it is delivered when the
 * window ends, provided the phone is still plugged in, because an alarm to unplug is only worth
 * anything while it is still charging.
 */
object AlarmPolicy {

    fun decide(
        plugged: Boolean,
        level: Int,
        threshold: Int,
        alarmEnabled: Boolean,
        quietEnabled: Boolean,
        quietStart: Int,
        quietEnd: Int,
        minuteOfDay: Int,
        firedThisSession: Boolean,
        heldLevel: Int?,
    ): AlarmAction {
        // An alarm the user has switched off, or one that has nothing left to ask for, is cleared.
        if (!alarmEnabled) return AlarmAction.DROP
        if (!plugged) return AlarmAction.DROP

        val quiet = quietEnabled && QuietHours.contains(minuteOfDay, quietStart, quietEnd)
        if (heldLevel != null) return if (quiet) AlarmAction.HOLD else AlarmAction.DELIVER_HELD

        val armed = level >= threshold && !firedThisSession
        if (!armed) return AlarmAction.DROP
        return if (quiet) AlarmAction.HOLD else AlarmAction.FIRE
    }
}

/** The words the alarm uses, kept beside the decision so a test can read them. */
object AlarmCopy {

    fun title(level: Int): String = "Battery at $level%"

    fun body(threshold: Int): String = "Time to unplug, if you are charging to $threshold%."

    /** The same alarm, delivered after quiet hours: it says why it is late and what to do now. */
    fun heldBody(threshold: Int, quietStart: String, quietEnd: String): String =
        "Held for quiet hours, $quietStart to $quietEnd. Still plugged in, so this is your " +
            "$threshold% alarm, late."

    fun freshTitle(): String = "Watt is measuring"

    fun freshBody(): String =
        "Nothing to report yet. Time left appears after one full discharge, usually within a day."
}
