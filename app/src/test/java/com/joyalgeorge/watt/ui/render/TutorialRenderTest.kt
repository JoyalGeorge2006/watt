package com.joyalgeorge.watt.ui.render

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.joyalgeorge.watt.data.ThemeChoice
import com.joyalgeorge.watt.domain.Tutorial
import com.joyalgeorge.watt.ui.theme.WattTheme
import com.joyalgeorge.watt.ui.tutorial.TutorialScreen
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp-xhdpi")
class TutorialRenderTest {

    @get:Rule
    val compose = createComposeRule()

    private fun showTutorial(canDrawOverlays: Boolean = true, dynamic: Boolean = false) {
        compose.setContent {
            WattTheme(ThemeChoice.DARK) {
                if (dynamic) {
                    MaterialTheme(colorScheme = DynamicStandIn) {
                        TutorialScreen(Tutorial.steps, canDrawOverlays, {}, {})
                    }
                } else {
                    TutorialScreen(Tutorial.steps, canDrawOverlays, {}, {})
                }
            }
        }
    }

    @Test
    fun opensOnTheMeasurementPromise() {
        showTutorial()
        compose.onNodeWithText("Watt measures, it does not guess").assertIsDisplayed()
        compose.onNodeWithText("1 of 5").assertIsDisplayed()
        compose.onNodeWithText("Skip").assertIsDisplayed()
        compose.onNodeWithText("Next").assertIsDisplayed()
        compose.saveScreenshot("tutorial-1-open")
    }

    @Test
    fun walksToTheLastStepAndOffersToStart() {
        showTutorial()
        repeat(Tutorial.steps.size - 1) { compose.onNodeWithText("Next").performClick() }
        compose.onNodeWithText("Nothing leaves the phone").assertIsDisplayed()
        compose.onNodeWithText("5 of 5").assertIsDisplayed()
        compose.onNodeWithText("Start measuring").assertIsDisplayed()
        compose.onNodeWithText("Back").assertIsDisplayed()
        compose.saveScreenshot("tutorial-2-last-step")
    }

    @Test
    fun theOverlayStepShowsThePermissionAlreadyGranted() {
        showTutorial(canDrawOverlays = true)
        repeat(3) { compose.onNodeWithText("Next").performClick() }
        compose.onNodeWithText("Overlays sit on top of other apps").assertIsDisplayed()
        compose.onNodeWithText("Allowed. The overlays can be drawn when you switch one on.").assertIsDisplayed()
        compose.saveScreenshot("tutorial-3-overlays-allowed")
    }

    @Test
    fun theOverlayStepAsksInPlaceWhenThePermissionIsMissing() {
        showTutorial(canDrawOverlays = false)
        repeat(3) { compose.onNodeWithText("Next").performClick() }
        compose.onNodeWithText("Not allowed. Every overlay stays off until you allow this, and Watt will say so instead of drawing nothing.").assertIsDisplayed()
        compose.onNodeWithText("Allow").assertIsDisplayed()
        compose.saveScreenshot("tutorial-4-overlays-refused")
    }

    @Test
    fun theSameStepsDrawInASecondPalette() {
        showTutorial(dynamic = true)
        repeat(3) { compose.onNodeWithText("Next").performClick() }
        compose.onNodeWithText("Overlays sit on top of other apps").assertIsDisplayed()
        compose.saveScreenshot("tutorial-5-dynamic-palette")
    }
}
