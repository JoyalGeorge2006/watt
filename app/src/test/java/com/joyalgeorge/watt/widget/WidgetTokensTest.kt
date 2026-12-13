package com.joyalgeorge.watt.widget

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The rules that stop one size drifting from another, pinned at the four boxes a launcher actually
 * hands the widget on his phone (1080x2400, five columns): 171x80, 363x80, 171x171, 363x171.
 */
class WidgetTokensTest {

    @Test
    fun `the one row class takes space-3 and the two row class takes space-4`() {
        assertEquals(12, WidgetTokens.paddingDp(80))
        assertEquals(16, WidgetTokens.paddingDp(171))
        assertEquals(56, WidgetTokens.contentHeightDp(80))
        assertEquals(139, WidgetTokens.contentHeightDp(171))
    }

    @Test
    fun `the level is ten deciles in every size, never five`() {
        assertEquals(10, WidgetTokens.pillCount())
        // the tight gap on the short class keeps ten pills inside 56dp
        assertEquals(1, WidgetTokens.tallyGapDp(56))
        assertEquals(2, WidgetTokens.tallyGapDp(139))
        val shortPills = WidgetTokens.pillHeightDp(56)
        assertTrue("1-row pill was ${shortPills}dp", shortPills * 10 + 9 * 1 <= 56)
        val tallPills = WidgetTokens.pillHeightDp(139)
        assertTrue("2-row pill was ${tallPills}dp", tallPills * 10 + 9 * 2 <= 139)
    }

    @Test
    fun `the short class reports that its ten pills are fine lined instead of hiding it`() {
        // 4dp pills at the 2x1 box: legible as a shape but thin, and the widget is told so
        assertFalse(WidgetTokens.tallyIsLegible(56))
        assertTrue(WidgetTokens.tallyIsLegible(139))
    }

    @Test
    fun `the hero takes the largest rung that fits`() {
        // 1-row: 56dp of content, no marks, so Display Medium's 52dp line fits and Display Large's 64dp does not
        assertEquals("Display Medium", WidgetTokens.heroRung(56, tall = false).name)
        assertEquals(45f, WidgetTokens.heroRung(56, tall = false).sizeSp)
        // 2-row with the sparkline: 139dp of content less the marks and the sparkline still leaves room
        assertEquals("Display Large", WidgetTokens.heroRung(139, tall = true).name)
        assertEquals("Display Large", WidgetTokens.heroRung(139, tall = true, range = true).name)
    }

    @Test
    fun `the level quantises to ten deciles and never shows a full column for an empty battery`() {
        assertEquals(9, WidgetTokens.filledPills(0.89f))
        assertEquals(0, WidgetTokens.filledPills(0f))
        assertEquals(0, WidgetTokens.filledPills(null))
        assertEquals(1, WidgetTokens.filledPills(0.01f))
        assertEquals(10, WidgetTokens.filledPills(1f))
    }

    @Test
    fun `the hour is drawn as a span on a fixed scale, not a bar per reading`() {
        // a six point drift near the top of the scale marks a short run near the top, not a cliff
        val gentle = WidgetTokens.rangeSegments(listOf(95, 94, 93, 92, 91, 90, 89))
        val marked = gentle.count { it }
        assertTrue("marked $marked of ${gentle.size}", marked in 1..4)
        // and the run sits at the top of the scale, not in the middle
        assertFalse(gentle.first())
        assertTrue(gentle.last())
        // a fall from full to empty marks the whole scale
        assertEquals(WidgetTokens.RANGE_SEGMENTS, WidgetTokens.rangeSegments(listOf(100, 0)).count { it })
        // nothing measured is nothing drawn, not a flat line
        assertTrue(WidgetTokens.rangeSegments(emptyList()).isEmpty())
    }

    @Test
    fun `the level column appears only where its pills are legible`() {
        assertFalse(WidgetTokens.showsTally(80))    // 4dp pills at the 2x1: the column is dropped
        assertTrue(WidgetTokens.showsTally(171))
    }

    @Test
    fun `the span appears only where the width carries it`() {
        assertTrue(WidgetTokens.showsRange(widthDp = 363, heightDp = 171))
        assertFalse(WidgetTokens.showsRange(widthDp = 171, heightDp = 171))
        assertFalse(WidgetTokens.showsRange(widthDp = 363, heightDp = 80))
    }

    @Test
    fun `the state mark fits beside the figure on the wide one row size and not on the small one`() {
        val rungOneRow = WidgetTokens.heroRung(56, tall = false)
        assertTrue(
            WidgetTokens.fitsInline(
                contentWidthDp = 363 - 2 * WidgetTokens.paddingDp(80),
                heroSp = rungOneRow.sizeSp,
                valueChars = 2,
                unitChars = 2,
                stateChars = "Discharging".length,
            ),
        )
        assertFalse(
            WidgetTokens.fitsInline(
                contentWidthDp = 171 - 2 * WidgetTokens.paddingDp(80),
                heroSp = rungOneRow.sizeSp,
                valueChars = 2,
                unitChars = 2,
                stateChars = "Discharging".length,
            ),
        )
    }

    @Test
    fun `every box the launcher can hand the widget still produces a drawable pill`() {
        for (height in 60..400 step 5) {
            val content = WidgetTokens.contentHeightDp(height)
            val h = WidgetTokens.pillHeightDp(content)
            assertTrue("height $height gave a ${h}dp pill", h >= 1)
            assertTrue(
                "height $height overflowed",
                h * 10 + 9 * WidgetTokens.tallyGapDp(content) <= content,
            )
        }
    }
}
