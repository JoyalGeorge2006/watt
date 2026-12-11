package com.joyalgeorge.watt.ui.render

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.joyalgeorge.watt.data.ThemeChoice
import com.joyalgeorge.watt.domain.OverlayId
import com.joyalgeorge.watt.ui.overlays.OverlayUiState
import com.joyalgeorge.watt.ui.overlays.WattMenu
import com.joyalgeorge.watt.ui.theme.WattTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp-xhdpi")
class WattMenuRenderTest {

    @get:Rule
    val compose = createComposeRule()

    private var configured = false
    private var replayed = false
    private var unhidden = false
    private val toggles = mutableListOf<Pair<OverlayId, Boolean>>()

    private fun show(state: OverlayUiState, tipsShowing: Int = 2, dynamic: Boolean = false) {
        compose.setContent {
            WattTheme(ThemeChoice.DARK) {
                val menu: @androidx.compose.runtime.Composable () -> Unit = {
                    WattMenu(
                        state = state,
                        onToggleOverlay = { id, on -> toggles += id to on },
                        onConfigure = { configured = true },
                        onReplayTutorial = { replayed = true },
                        onUnhideTips = { unhidden = true },
                        tipsShowing = tipsShowing,
                    )
                }
                if (dynamic) MaterialTheme(colorScheme = DynamicStandIn) { menu() } else menu()
            }
        }
    }

    @Test
    fun theMenuIsThereBeforeItIsOpened() {
        show(OverlayUiState(canDrawOverlays = true))
        compose.onNodeWithContentDescription("Menu").assertIsDisplayed()
    }

    @Test
    fun theOpenMenuCarriesTheThreeOverlaysAndTheThreeEntries() {
        show(OverlayUiState(canDrawOverlays = true))
        compose.onNodeWithContentDescription("Menu").performClick()

        compose.onNodeWithText("Battery current").assertIsDisplayed()
        compose.onNodeWithText("CPU cores").assertIsDisplayed()
        compose.onNodeWithText("Process CPU").assertIsDisplayed()
        compose.onNodeWithText("Configure the overlay").assertIsDisplayed()
        compose.onNodeWithText("Replay the tutorial").assertIsDisplayed()
        compose.onNodeWithText("Unhide tip cards").assertIsDisplayed()
        compose.onNodeWithText("2 put away").assertIsDisplayed()
        compose.saveScreenshot("menu-1-open")
    }

    @Test
    fun everyOverlayIsOffByDefault() {
        show(OverlayUiState(canDrawOverlays = true))
        compose.onNodeWithContentDescription("Menu").performClick()
        compose.onAllNodesWithText("bottom left").assertCountEquals(1)
        compose.onAllNodesWithText("bottom right").assertCountEquals(1)
        compose.onAllNodesWithText("top right").assertCountEquals(1)
    }

    @Test
    fun eachOverlaySaysItNeedsThePermissionWhenAndroidHasNotAllowedIt() {
        show(OverlayUiState(canDrawOverlays = false))
        compose.onNodeWithContentDescription("Menu").performClick()
        compose.onAllNodesWithText("needs display over other apps", substring = true).assertCountEquals(3)
        compose.saveScreenshot("menu-2-permission-missing")
    }

    @Test
    fun tappingAnOverlayAsksForItToBeSwitchedOn() {
        show(OverlayUiState(canDrawOverlays = true))
        compose.onNodeWithContentDescription("Menu").performClick()
        compose.onNodeWithText("CPU cores").performClick()
        assertEquals(listOf(OverlayId.CORES to true), toggles)
    }

    @Test
    fun theThreeEntriesCallBack() {
        show(OverlayUiState(canDrawOverlays = true))
        compose.onNodeWithContentDescription("Menu").performClick()
        compose.onNodeWithText("Configure the overlay").performClick()
        assertTrue(configured)

        compose.onNodeWithContentDescription("Menu").performClick()
        compose.onNodeWithText("Replay the tutorial").performClick()
        assertTrue(replayed)

        compose.onNodeWithContentDescription("Menu").performClick()
        compose.onNodeWithText("Unhide tip cards").performClick()
        assertTrue(unhidden)
    }

    @Test
    fun aRefusalFromAndroidIsReportedInTheMenu() {
        show(
            OverlayUiState(
                canDrawOverlays = true,
                failure = "Android refused to draw the CPU cores overlay.",
            )
        )
        compose.onNodeWithContentDescription("Menu").performClick()
        compose.onNodeWithText("Android refused to draw the CPU cores overlay.").assertIsDisplayed()
    }

    @Test
    fun theMenuDrawsInASecondPalette() {
        show(OverlayUiState(canDrawOverlays = true), tipsShowing = 0, dynamic = true)
        compose.onNodeWithContentDescription("Menu").performClick()
        compose.onNodeWithText("All tip cards are showing").assertIsDisplayed()
        compose.saveScreenshot("menu-3-dynamic-palette")
    }
}
