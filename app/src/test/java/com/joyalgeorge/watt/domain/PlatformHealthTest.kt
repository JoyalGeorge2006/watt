package com.joyalgeorge.watt.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The platform health codes, and what the app says when the phone publishes nothing. */
class PlatformHealthTest {

    @Test
    fun `every platform health code maps to a state`() {
        assertEquals(PlatformHealthState.UNKNOWN, PlatformHealth.fromHealthCode(1))
        assertEquals(PlatformHealthState.GOOD, PlatformHealth.fromHealthCode(2))
        assertEquals(PlatformHealthState.OVERHEAT, PlatformHealth.fromHealthCode(3))
        assertEquals(PlatformHealthState.DEAD, PlatformHealth.fromHealthCode(4))
        assertEquals(PlatformHealthState.OVER_VOLTAGE, PlatformHealth.fromHealthCode(5))
        assertEquals(PlatformHealthState.UNSPECIFIED_FAILURE, PlatformHealth.fromHealthCode(6))
        assertEquals(PlatformHealthState.COLD, PlatformHealth.fromHealthCode(7))
    }

    @Test
    fun `an unknown code is not a state`() {
        assertNull(PlatformHealth.fromHealthCode(0))
        assertNull(PlatformHealth.fromHealthCode(8))
    }

    @Test
    fun `states read in plain words`() {
        assertEquals("Good", PlatformHealth.label(PlatformHealthState.GOOD))
        assertEquals("Overheating", PlatformHealth.label(PlatformHealthState.OVERHEAT))
        assertNull(PlatformHealth.label(null))
    }

    @Test
    fun `a phone that publishes nothing is described as such`() {
        val text = PlatformHealth.describe(PlatformBatteryState())
        assertTrue(text.contains("does not publish"))
    }

    @Test
    fun `what the phone reported is described`() {
        val text = PlatformHealth.describe(
            PlatformBatteryState(
                health = PlatformHealthState.GOOD,
                cycleCount = 312,
                cycleSource = "battery broadcast",
                gaugeSohPct = 91.4,
            ),
        )
        assertTrue(text.contains("Good"))
        assertTrue(text.contains("312 cycles"))
        assertTrue(text.contains("91%"))
    }
}
