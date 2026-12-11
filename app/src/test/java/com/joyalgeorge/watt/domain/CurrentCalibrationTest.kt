package com.joyalgeorge.watt.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The current property is not standardised across phones. These tests pin the two faults that were
 * live in 0.1.2: a phone reporting milliamps, and a phone reporting charging as negative.
 */
class CurrentCalibrationTest {

    /** A phone that reports microamps, positive while charging. */
    @Test
    fun `microamp phone keeps factor one and positive sign`() {
        val raw = listOf(1_800_000.0, 1_850_000.0, 1_790_000.0, 1_820_000.0, 1_800_000.0)
        val counter = listOf(1_810_000.0, 1_840_000.0, 1_800_000.0, 1_815_000.0, 1_805_000.0)
        val result = CurrentCalibration.infer(raw, counter)!!
        assertEquals(1.0, result.factor, 1e-9)
        assertEquals(1, result.sign)
        assertEquals(5, result.pairs)
    }

    /** A phone that reports milliamps: 1800 instead of 1,800,000. */
    @Test
    fun `milliamp phone is scaled by a thousand`() {
        val raw = listOf(1_800.0, 1_850.0, 1_790.0, 1_820.0, 1_800.0)
        val counter = listOf(1_810_000.0, 1_840_000.0, 1_800_000.0, 1_815_000.0, 1_805_000.0)
        val result = CurrentCalibration.infer(raw, counter)!!
        assertEquals(1000.0, result.factor, 1e-9)
        assertEquals(1, result.sign)
        // The bug this fixes: 1800 was being read as 1800 µA, so every watt figure was 1000x too small.
        assertEquals(1.8, CurrentCalibration.apply(1_800.0, result.factor, result.sign) / 1_000_000, 1e-9)
    }

    /** A phone that reports charging as negative. */
    @Test
    fun `inverted sign is learned`() {
        val raw = listOf(-1_800_000.0, -1_850_000.0, -1_790_000.0, -1_820_000.0, -1_800_000.0)
        val counter = listOf(1_810_000.0, 1_840_000.0, 1_800_000.0, 1_815_000.0, 1_805_000.0)
        val result = CurrentCalibration.infer(raw, counter)!!
        assertEquals(1.0, result.factor, 1e-9)
        assertEquals(-1, result.sign)
        assertTrue(CurrentCalibration.apply(-1_800_000.0, result.factor, result.sign) > 0)
    }

    /** A milliamp phone that also inverts its sign. */
    @Test
    fun `milliamp and inverted together`() {
        val raw = listOf(-1_800.0, -1_850.0, -1_790.0, -1_820.0, -1_800.0)
        val counter = listOf(1_810_000.0, 1_840_000.0, 1_800_000.0, 1_815_000.0, 1_805_000.0)
        val result = CurrentCalibration.infer(raw, counter)!!
        assertEquals(1000.0, result.factor, 1e-9)
        assertEquals(-1, result.sign)
        assertEquals(1_800_000.0, CurrentCalibration.apply(-1_800.0, result.factor, result.sign), 1e-6)
    }

    @Test
    fun `too few comparisons means no calibration`() {
        val raw = listOf(1_800_000.0, 1_850_000.0)
        val counter = listOf(1_810_000.0, 1_840_000.0)
        assertNull(CurrentCalibration.infer(raw, counter))
    }

    @Test
    fun `a ratio that matches no phone is rejected rather than guessed`() {
        val raw = listOf(7.0, 7.1, 6.9, 7.0, 7.0)
        val counter = listOf(1_810_000.0, 1_840_000.0, 1_800_000.0, 1_815_000.0, 1_805_000.0)
        assertNull(CurrentCalibration.infer(raw, counter))
    }

    @Test
    fun `spikes above twenty five amps are rejected`() {
        assertFalse(CurrentCalibration.isPlausible(30_000_000.0, plugged = true))
        assertTrue(CurrentCalibration.isPlausible(2_000_000.0, plugged = true))
    }

    @Test
    fun `a stuck zero while charging is rejected`() {
        assertFalse(CurrentCalibration.isPlausible(0.0, plugged = true))
        assertTrue(CurrentCalibration.isPlausible(0.0, plugged = false))
    }

    @Test
    fun `power from a calibrated milliamp phone matches the counter`() {
        val raw = -2_000.0
        val calibratedUa = CurrentCalibration.apply(raw, 1000.0, -1)
        val sample = Sample(
            ts = 0,
            level = 50,
            counterUah = 1_000_000,
            currentUa = calibratedUa.toInt(),
            voltageMv = 4_400,
            tempC = 30.0,
            plugged = 1,
            screenOn = false,
            uptimeMs = 0,
            elapsedMs = 0,
        )
        assertEquals(8.8, sample.powerW!!, 1e-6)
    }
}
