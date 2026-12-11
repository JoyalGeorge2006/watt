package com.joyalgeorge.watt.ui.render

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.joyalgeorge.watt.data.ThemeChoice
import com.joyalgeorge.watt.domain.OverlayId
import com.joyalgeorge.watt.ui.components.WattHeader
import com.joyalgeorge.watt.ui.overlays.LocalWattMenu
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

/**
 * The menu lives in the header of a real page, so it is rendered there rather than on a bare root.
 * On a bare root the popup window is the only thing that paints, and the capture shows the harness's
 * own window background around the button - an artefact of the test, not of the menu.
 */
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
                val menu: @Composable () -> Unit = {
                    WattMenu(
                        state = state,
                        onToggleOverlay = { id, on -> toggles += id to on },
                        onConfigure = { configured = true },
                        onReplayTutorial = { replayed = true },
                        onUnhideTips = { unhidden = true },
                        tipsShowing = tipsShowing,
                    )
                }
                val page: @Composable () -> Unit = { NowPage() }
                CompositionLocalProvider(LocalWattMenu provides menu) {
                    if (dynamic) MaterialTheme(colorScheme = DynamicStandIn) { page() } else page()
                }
            }
        }
    }

    @Test
    fun theHeaderCarriesTheMenuBesideTheGear() {
        show(OverlayUiState(canDrawOverlays = true))
        compose.onNodeWithContentDescription("Menu").assertIsDisplayed()
        compose.onNodeWithContentDescription("Settings").assertIsDisplayed()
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

/** A page the menu is used on, so the popup is drawn over the app's own background. */
@Composable
private fun NowPage() {
    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(modifier = Modifier.fillMaxSize()) {
            WattHeader(title = "Now", supporting = "88% \u00b7 24 \u00b0C", onSettings = {})
            Spacer(Modifier.height(18.dp))
            Box(
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .fillMaxWidth()
                    .height(140.dp)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(24.dp)),
            )
        }
    }
}
