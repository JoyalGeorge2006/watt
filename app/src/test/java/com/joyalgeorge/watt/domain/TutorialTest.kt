package com.joyalgeorge.watt.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TutorialTest {

    @Test
    fun theTutorialOpensWithWhatWattMeasures() {
        assertTrue(Tutorial.steps.first().title.contains("measures"))
        assertTrue(Tutorial.steps.size >= 4)
    }

    @Test
    fun exactlyOneStepAsksForTheOverlayPermission() {
        val asking = Tutorial.steps.filter { it.asksForOverlays }
        assertEquals(1, asking.size)
        assertTrue(asking.first().body.contains("bottom left"))
        assertTrue(asking.first().body.contains("top right"))
        assertTrue(asking.first().note!!.contains("stay off"))
    }

    @Test
    fun theTutorialSaysNothingLeavesThePhone() {
        assertTrue(Tutorial.steps.any { it.title.contains("Nothing leaves the phone") })
    }

    @Test
    fun everyStepIsWrittenOut() {
        Tutorial.steps.forEach { step ->
            assertTrue(step.title.isNotBlank())
            assertTrue(step.body.length > 40)
        }
    }

    @Test
    fun progressRunsFromTheFirstStepToTheLast() {
        assertEquals(1f / Tutorial.steps.size, Tutorial.progress(0), 0.0001f)
        assertEquals(1f, Tutorial.progress(Tutorial.steps.lastIndex), 0.0001f)
        assertFalse(Tutorial.isLast(0))
        assertTrue(Tutorial.isLast(Tutorial.steps.lastIndex))
    }
}
