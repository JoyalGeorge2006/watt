package com.joyalgeorge.watt.data

import org.junit.Assert.assertEquals
import org.junit.Test

class HistoryTest {

    @Test
    fun `everything is on the page while it fits`() {
        assertEquals(150, History.shown(150))
        assertEquals(0, History.older(150))
        assertEquals("150 stored", History.label(150, 150))
    }

    @Test
    fun `the page stops at 150 cards and says how many are behind it`() {
        assertEquals(150, History.shown(412))
        assertEquals(262, History.older(412))
        assertEquals("showing 150 of 412", History.label(150, 412))
    }

    @Test
    fun `one session over the cap is still reported`() {
        assertEquals(150, History.shown(151))
        assertEquals(1, History.older(151))
        assertEquals("showing 150 of 151", History.label(History.shown(151), 151))
    }

    @Test
    fun `an empty history says so`() {
        assertEquals(0, History.shown(0))
        assertEquals(0, History.older(0))
        assertEquals("nothing stored", History.label(0, 0))
    }
}
