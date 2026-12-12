package com.joyalgeorge.watt.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The charge alarm's decisions, without a phone: quiet hours hold it instead of dropping it, and it
 * is delivered when the window ends only while the phone is still plugged in.
 */
class AlarmPolicyTest {

    private fun decide(
        plugged: Boolean = true,
        level: Int = 84,
        threshold: Int = 80,
        alarmEnabled: Boolean = true,
        quietEnabled: Boolean = true,
        minuteOfDay: Int = 12 * 60,
        firedThisSession: Boolean = false,
        heldLevel: Int? = null,
        quietStart: Int = 22 * 60,
        quietEnd: Int = 7 * 60,
    ) = AlarmPolicy.decide(
        plugged = plugged,
        level = level,
        threshold = threshold,
        alarmEnabled = alarmEnabled,
        quietEnabled = quietEnabled,
        quietStart = quietStart,
        quietEnd = quietEnd,
        minuteOfDay = minuteOfDay,
        firedThisSession = firedThisSession,
        heldLevel = heldLevel,
    )

    @Test
    fun `fires on a plugged phone at the threshold in the day`() {
        assertEquals(AlarmAction.FIRE, decide())
    }

    @Test
    fun `does not fire below the threshold`() {
        assertEquals(AlarmAction.DROP, decide(level = 79))
    }

    @Test
    fun `does not fire a second time in the same charge session`() {
        assertEquals(AlarmAction.DROP, decide(firedThisSession = true))
    }

    @Test
    fun `holds instead of dropping inside quiet hours`() {
        assertEquals(AlarmAction.HOLD, decide(minuteOfDay = 23 * 60))
    }

    @Test
    fun `holds for every sample while quiet hours last`() {
        // Already owed, still quiet: it stays owed rather than being dropped or delivered.
        assertEquals(AlarmAction.HOLD, decide(minuteOfDay = 2 * 60, heldLevel = 80))
    }

    @Test
    fun `delivers the held alarm when quiet hours end`() {
        assertEquals(AlarmAction.DELIVER_HELD, decide(minuteOfDay = 7 * 60, heldLevel = 80))
    }

    @Test
    fun `drops a held alarm when the phone is unplugged before the window ends`() {
        assertEquals(AlarmAction.DROP, decide(plugged = false, minuteOfDay = 2 * 60, heldLevel = 80))
    }

    @Test
    fun `drops a held alarm when the alarm is switched off`() {
        assertEquals(AlarmAction.DROP, decide(alarmEnabled = false, minuteOfDay = 2 * 60, heldLevel = 80))
    }

    @Test
    fun `quiet hours switched off means the alarm fires at night`() {
        assertEquals(AlarmAction.FIRE, decide(quietEnabled = false, minuteOfDay = 23 * 60))
    }

    @Test
    fun `a window that wraps midnight holds on both sides of it`() {
        assertEquals(AlarmAction.HOLD, decide(minuteOfDay = 23 * 60))
        assertEquals(AlarmAction.HOLD, decide(minuteOfDay = 6 * 60 + 59))
        assertEquals(AlarmAction.DELIVER_HELD, decide(minuteOfDay = 7 * 60 + 1, heldLevel = 80))
    }

    @Test
    fun `the held alarm says why it is late and what it is for`() {
        val body = AlarmCopy.heldBody(threshold = 80, quietStart = "10:00 pm", quietEnd = "7:00 am")
        assertTrue(body.contains("Held for quiet hours"))
        assertTrue(body.contains("10:00 pm"))
        assertTrue(body.contains("7:00 am"))
        assertTrue(body.contains("80%"))
    }

    @Test
    fun `the normal alarm keeps its own words`() {
        assertEquals("Battery at 84%", AlarmCopy.title(84))
        assertEquals("Time to unplug, if you are charging to 80%.", AlarmCopy.body(80))
    }

    @Test
    fun `the fresh install notice says what Watt is waiting for`() {
        assertTrue(AlarmCopy.freshBody().contains("one full discharge"))
    }
}
