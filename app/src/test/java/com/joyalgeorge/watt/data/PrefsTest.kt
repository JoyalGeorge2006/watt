package com.joyalgeorge.watt.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** Settings that have to survive a restart, including the new theme choice and the two flags. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PrefsTest {

    private val context = RuntimeEnvironment.getApplication()

    @Test
    fun `the theme starts on system and the amoled choice survives a restart`() {
        assertEquals(ThemeChoice.SYSTEM, Prefs(context).theme)
        assertTrue(ThemeChoice.entries.contains(ThemeChoice.AMOLED))
        Prefs(context).theme = ThemeChoice.AMOLED
        assertEquals(ThemeChoice.AMOLED, Prefs(context).theme)
    }

    @Test
    fun `every theme choice has a label and round trips`() {
        for (choice in ThemeChoice.entries) {
            assertTrue(choice.label.isNotBlank())
            Prefs(context).theme = choice
            assertEquals(choice, Prefs(context).theme)
        }
        assertEquals(ThemeChoice.entries.size, ThemeChoice.entries.map { it.label }.toSet().size)
    }

    @Test
    fun `the recording notice is shown until it is hidden`() {
        assertFalse(Prefs(context).hideMonitorNotification)
        Prefs(context).hideMonitorNotification = true
        assertTrue(Prefs(context).hideMonitorNotification)
        Prefs(context).hideMonitorNotification = false
        assertFalse(Prefs(context).hideMonitorNotification)
    }

    @Test
    fun `the battery exemption is recorded as asked and stays asked`() {
        assertFalse(Prefs(context).batteryExemptionAsked)
        Prefs(context).batteryExemptionAsked = true
        assertTrue(Prefs(context).batteryExemptionAsked)
    }
}
