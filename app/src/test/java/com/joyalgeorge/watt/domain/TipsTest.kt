package com.joyalgeorge.watt.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TipsTest {

    private val nothingMeasured = TipFacts(
        timeLeftMeasured = false,
        usageAccessGranted = false,
        designCapacityKnown = false,
        learnedCharges = 0,
        overlaysAllowed = false,
    )

    @Test
    fun everyTipHasItsOwnIdAndAPage() {
        val ids = Tips.all.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
        assertEquals(TipPage.entries.toSet(), Tips.all.map { it.page }.toSet())
        Tips.all.forEach { tip ->
            assertTrue(tip.title.isNotBlank())
            assertTrue(tip.body.length > 40)
        }
    }

    @Test
    fun aPageOnlyShowsItsOwnTips() {
        Tips.forPage(TipPage.HEALTH, emptySet(), nothingMeasured).forEach {
            assertEquals(TipPage.HEALTH, it.page)
        }
        assertEquals(
            listOf(Tips.CAPACITY_CHARGES, Tips.DESIGN_CAPACITY),
            Tips.forPage(TipPage.HEALTH, emptySet(), nothingMeasured).map { it.id },
        )
    }

    @Test
    fun aTipStepsAsideOnceThePageHasTheMeasurement() {
        val facts = nothingMeasured.copy(timeLeftMeasured = true)
        assertTrue(Tips.forPage(TipPage.NOW, emptySet(), facts).none { it.id == Tips.TIME_LEFT })

        assertTrue(
            Tips.forPage(TipPage.NOW, emptySet(), nothingMeasured.copy(overlaysAllowed = true))
                .none { it.id == Tips.OVERLAY_PERMISSION },
        )
        assertTrue(
            Tips.forPage(TipPage.USE, emptySet(), nothingMeasured.copy(usageAccessGranted = true))
                .none { it.id == Tips.USAGE_ACCESS },
        )
        assertTrue(
            Tips.forPage(TipPage.HEALTH, emptySet(), nothingMeasured.copy(designCapacityKnown = true))
                .none { it.id == Tips.DESIGN_CAPACITY },
        )
        assertTrue(
            Tips.forPage(TipPage.HEALTH, emptySet(), nothingMeasured.copy(learnedCharges = 2))
                .none { it.id == Tips.CAPACITY_CHARGES },
        )
    }

    @Test
    fun puttingATipAwayKeepsItAway() {
        val dismissed = setOf(Tips.TIME_LEFT)
        val remaining = Tips.forPage(TipPage.NOW, dismissed, nothingMeasured)
        assertTrue(remaining.none { it.id == Tips.TIME_LEFT })
        assertTrue(remaining.isNotEmpty())
    }

    @Test
    fun unhidingBringsEveryTipBack() {
        val allDismissed = Tips.all.map { it.id }.toSet()
        TipPage.entries.forEach { page ->
            assertTrue(Tips.forPage(page, allDismissed, nothingMeasured).isEmpty())
            assertTrue(Tips.forPage(page, emptySet(), nothingMeasured).isNotEmpty())
        }
    }

    @Test
    fun anUnknownTipIsAlwaysRelevant() {
        assertTrue(Tips.applies("some_future_tip", nothingMeasured))
    }
}
