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
    fun `the level column appears only where its pills are legible`() {
        assertFalse(WidgetTokens.showsTally(80))    // 4dp pills at the 2x1: the column is dropped
        assertTrue(WidgetTokens.showsTally(171))
    }

    @Test
    fun `the rate steps up one size only where the width pays for it`() {
        assertEquals(WidgetTokens.RATE_MEDIUM_SIZE_SP, WidgetTokens.rateSizeSp(331))
        assertEquals(WidgetTokens.RATE_SIZE_SP, WidgetTokens.rateSizeSp(139))
        assertEquals(WidgetTokens.RATE_MEDIUM_LINE_DP, WidgetTokens.rateLineDp(331))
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
