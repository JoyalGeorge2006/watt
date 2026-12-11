package com.joyalgeorge.watt.service

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The battery-optimisation ask happens once, in place, and the rows state what Android reports. */
class PowerPolicyTest {

    @Test
    fun `the exemption is offered while it is missing and has not been asked for`() {
        assertTrue(PowerPolicy.shouldOfferExemption(exempt = false, asked = false))
    }

    @Test
    fun `the exemption is not offered again once it has been asked for`() {
        assertFalse(PowerPolicy.shouldOfferExemption(exempt = false, asked = true))
    }

    @Test
    fun `the exemption is not offered when watt already has it`() {
        assertFalse(PowerPolicy.shouldOfferExemption(exempt = true, asked = false))
        assertFalse(PowerPolicy.shouldOfferExemption(exempt = true, asked = true))
    }

    @Test
    fun `rows say what android reports, never a guess`() {
        assertEquals("Exempt", PowerPolicy.batteryRowValue(exempt = true))
        assertEquals("Not exempt", PowerPolicy.batteryRowValue(exempt = false))
        assertEquals("Allowed", PowerPolicy.dndRowValue(granted = true))
        assertEquals("Not allowed", PowerPolicy.dndRowValue(granted = false))
        assertEquals("Hidden", PowerPolicy.notificationRowValue(hidden = true))
        assertEquals("Shown", PowerPolicy.notificationRowValue(hidden = false))
    }
}
