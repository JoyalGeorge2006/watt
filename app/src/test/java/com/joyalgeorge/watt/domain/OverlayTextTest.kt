package com.joyalgeorge.watt.domain

import com.joyalgeorge.watt.overlay.OverlayReadings
import com.joyalgeorge.watt.overlay.chipState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OverlayTextTest {

    @Test
    fun currentKeepsItsSign() {
        assertEquals("+412 mA", OverlayText.current(412.0))
        assertEquals("\u2212412 mA", OverlayText.current(-412.0))
        assertEquals("\u2212413 mA", OverlayText.current(-412.6))
    }

    @Test
    fun currentSaysNotMeasuredRatherThanZero() {
        assertEquals("not measured", OverlayText.current(null))
        assertEquals("not measured", OverlayText.current(Double.NaN))
        assertNull(OverlayText.milliamps(0))
        assertNull(OverlayText.milliamps(null))
        assertEquals(-1500.0, OverlayText.milliamps(-1_500_000)!!, 0.0001)
    }

    @Test
    fun percentIsClampedToWhatACoreCanReport() {
        assertEquals("31%", OverlayText.percent(31.4))
        assertEquals("100%", OverlayText.percent(140.0))
        assertEquals("0%", OverlayText.percent(-5.0))
        assertEquals("not measured", OverlayText.percent(null))
    }

    @Test
    fun coreCountIsSaidInWords() {
        assertNull(OverlayText.coreCount(0))
        assertEquals("1 core", OverlayText.coreCount(1))
        assertEquals("8 cores", OverlayText.coreCount(8))
    }

    private val measured = OverlayReadings(
        currentMilliamps = -412.0,
        coresAveragePct = 31.0,
        coreCount = 8,
        processPct = 2.4,
        ts = 1_000L,
    )

    @Test
    fun everyOverlayShowsItsOwnMeasurement() {
        val current = chipState(OverlayId.CURRENT, measured, OverlaySize.REGULAR, showLabel = true)
        assertEquals("Battery current", current.label)
        assertEquals("\u2212412 mA", current.value)
        assertTrue(current.measured)
        assertNull(current.detail)

        val cores = chipState(OverlayId.CORES, measured, OverlaySize.REGULAR, showLabel = true)
        assertEquals("31%", cores.value)
        assertEquals("8 cores", cores.detail)
        assertTrue(cores.measured)

        val process = chipState(OverlayId.PROCESS, measured, OverlaySize.REGULAR, showLabel = true)
        assertEquals("2%", process.value)
        assertTrue(process.measured)
    }

    @Test
    fun anEmptyReadingSaysNotMeasuredEverywhere() {
        OverlayId.entries.forEach { id ->
            val chip = chipState(id, OverlayReadings.NONE, OverlaySize.COMPACT, showLabel = false)
            assertEquals(OverlayText.NOT_MEASURED, chip.value)
            assertFalse(chip.measured)
            assertFalse(chip.showLabel)
        }
    }

    @Test
    fun theThreeOverlaysKeepTheCornersHeAskedFor() {
        assertEquals(OverlayCorner.BOTTOM_LEFT, OverlayId.CURRENT.corner)
        assertEquals(OverlayCorner.BOTTOM_RIGHT, OverlayId.CORES.corner)
        assertEquals(OverlayCorner.TOP_RIGHT, OverlayId.PROCESS.corner)
    }
}
