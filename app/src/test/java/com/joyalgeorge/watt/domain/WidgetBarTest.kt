package com.joyalgeorge.watt.domain

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * The bar's arithmetic. The shipped bug was a fixed-width fill beside a weighted remainder: at 100%
 * the fill was about a third of the bar. Fill and track must always add up to the whole.
 */
class WidgetBarTest {

    private val total = 240f

    @Test
    fun `full is full`() {
        val (fill, track) = WidgetBar.widths(1f, total)
        assertEquals(total, fill, 0.01f)
        assertEquals(0f, track, 0.01f)
    }

    @Test
    fun `empty draws no fill at all`() {
        val (fill, track) = WidgetBar.widths(0f, total)
        assertEquals(0f, fill, 0.01f)
        assertEquals(total, track, 0.01f)
    }

    @Test
    fun `nothing measured draws no fill`() {
        val (fill, track) = WidgetBar.widths(null, total)
        assertEquals(0f, fill, 0.01f)
        assertEquals(total, track, 0.01f)
    }

    @Test
    fun `half is half`() {
        val (fill, track) = WidgetBar.widths(0.5f, total)
        assertEquals(total / 2, fill, 0.01f)
        assertEquals(total / 2, track, 0.01f)
    }

    @Test
    fun `the two widths always add up to the bar`() {
        for (f in listOf(0f, 0.01f, 0.17f, 0.68f, 0.99f, 1f)) {
            val (fill, track) = WidgetBar.widths(f, total)
            assertEquals(total, fill + track, 0.01f)
        }
    }

    @Test
    fun `a fraction beyond the ends is clamped`() {
        assertEquals(total, WidgetBar.widths(1.4f, total).first, 0.01f)
        assertEquals(0f, WidgetBar.widths(-0.3f, total).first, 0.01f)
    }

    @Test
    fun `a bar with no room draws nothing`() {
        val (fill, track) = WidgetBar.widths(0.5f, 0f)
        assertEquals(0f, fill, 0.01f)
        assertEquals(0f, track, 0.01f)
    }

    @Test
    fun `the phone that showed a third at full now shows the whole bar`() {
        val face = WidgetFaces.face(
            size = WidgetSize.SMALL,
            level = 100,
            pluggedLabel = "discharging",
            charging = false,
            timeLeftMin = 995.0,
            minutesToFull = null,
            drainOverall = null,
            lastSampleTs = 1_800_000_000_000L,
            now = 1_800_000_000_000L,
        )
        val (fill, track) = WidgetBar.widths(face.fraction, 240f)
        assertEquals(240f, fill, 0.01f)
        assertEquals(0f, track, 0.01f)
    }
}
