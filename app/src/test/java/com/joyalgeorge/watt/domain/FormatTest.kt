package com.joyalgeorge.watt.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FormatTest {

    @Test
    fun `durations read like the design`() {
        assertEquals("3 hr 42 min", Format.duration(222.0))
        assertEquals("42 min", Format.duration(42.0))
        assertEquals("2 hr", Format.duration(120.0))
        assertEquals("under a minute", Format.duration(0.2))
        assertNull(Format.duration(null))
    }

    @Test
    fun `short durations pad minutes`() {
        assertEquals("52 min", Format.durationShort(52))
        assertEquals("1 h 08 m", Format.durationShort(68))
    }

    @Test
    fun `compact durations use h and m`() {
        assertEquals("8h 52m", Format.durationCompact(532))
        assertEquals("9m", Format.durationCompact(9))
    }

    @Test
    fun `mah uses thousands separator`() {
        assertEquals("2,844 mAh", Format.mah(2844.0))
        assertNull(Format.mah(null))
    }

    @Test
    fun `rates have one decimal`() {
        assertEquals("18.4", Format.rate(18.44))
        assertNull(Format.rate(Double.NaN))
    }

    @Test
    fun `years phrase`() {
        assertEquals("About 5 years", Format.years(4.6))
        assertEquals("About 1 year", Format.years(1.4))
        assertEquals("About 7 months", Format.years(0.6))
    }

    @Test
    fun `quiet hour range`() {
        assertEquals("22:00–07:00", Format.hourMinuteRange(22 * 60, 7 * 60))
        assertEquals("09:30", Format.hourMinute(9 * 60 + 30))
    }

    @Test
    fun `temperature follows units`() {
        assertEquals("30.0 °C", Format.temperature(30.0, Units.MILLIAMP))
        assertEquals("86.0 °F", Format.temperature(30.0, Units.PERCENT))
    }

    @Test
    fun `hour labels match the axis`() {
        assertEquals("12a", Format.hourLabel(0))
        assertEquals("6a", Format.hourLabel(6))
        assertEquals("12p", Format.hourLabel(12))
        assertEquals("6p", Format.hourLabel(18))
    }

    @Test
    fun capacityShareKeepsOneDenominatorPerUnitMode() {
        assertEquals("4,182 mAh", Format.capacityShare(4_182.0, 4_355.0, Units.MILLIAMP))
        assertEquals("96% of design", Format.capacityShare(4_182.0, 4_355.0, Units.PERCENT))
        assertNull(Format.capacityShare(4_182.0, null, Units.PERCENT))
    }
}
