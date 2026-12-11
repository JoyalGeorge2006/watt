package com.joyalgeorge.watt.ui.render

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.joyalgeorge.watt.data.ThemeChoice
import com.joyalgeorge.watt.domain.OverlayId
import com.joyalgeorge.watt.domain.OverlayInterval
import com.joyalgeorge.watt.domain.OverlaySize
import com.joyalgeorge.watt.overlay.OverlayReadings
import com.joyalgeorge.watt.ui.overlays.OverlayLook
import com.joyalgeorge.watt.ui.overlays.OverlayUiState
import com.joyalgeorge.watt.ui.screens.OverlayConfigScreen
import com.joyalgeorge.watt.ui.theme.WattTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h1500dp-xhdpi")
class OverlayConfigRenderTest {

    @get:Rule
    val compose = createComposeRule()

    private val look = OverlayLook(OverlaySize.REGULAR, OverlayInterval.NORMAL, showLabels = true)

    private fun readings(ageMs: Long = 0L) = OverlayReadings(
        currentMilliamps = -412.0,
        coresAveragePct = 31.0,
        coreCount = 8,
        processPct = 2.4,
        ts = System.currentTimeMillis() - ageMs,
    )

    private fun show(
        state: OverlayUiState,
        readings: OverlayReadings? = null,
        onToggle: (OverlayId, Boolean) -> Unit = { _, _ -> },
        dynamic: Boolean = false,
    ) {
        compose.setContent {
            WattTheme(ThemeChoice.DARK) {
                val content: @androidx.compose.runtime.Composable () -> Unit = {
                    OverlayConfigScreen(
                        state = state,
                        look = look,
                        readings = readings,
                        onBack = {},
                        onToggleOverlay = onToggle,
                        onRequestPermission = {},
                        onLookChange = {},
                    )
                }
                if (dynamic) MaterialTheme(colorScheme = DynamicStandIn) { content() } else content()
            }
        }
    }

    @Test
    fun saysPlainlyWhenAndroidHasNotAllowedTheOverlay() {
        show(OverlayUiState(canDrawOverlays = false))
        compose.onNodeWithText("Not allowed").assertIsDisplayed()
        compose.onNodeWithText(
            "Android blocks every overlay until you allow this. The switches below stay " +
                "off, and Watt will not draw a blank or a guess in their place.",
        ).assertIsDisplayed()
        compose.onNodeWithText("Battery current").assertIsDisplayed()
        compose.saveScreenshot("overlay-config-1-permission-refused")
    }

    @Test
    fun showsTheThreeSwitchesOffByDefault() {
        show(OverlayUiState(canDrawOverlays = true))
        compose.onNodeWithText("off by default").assertIsDisplayed()
        compose.onNodeWithText("Battery current").assertIsDisplayed()
        compose.onNodeWithText("CPU cores").assertIsDisplayed()
        compose.onNodeWithText("Process CPU").assertIsDisplayed()
        compose.onNodeWithText("No overlay is switched on. The preview fills in when one is.").assertIsDisplayed()
    }

    @Test
    fun togglingASwitchAsksForTheNewValue() {
        var toggled: Pair<OverlayId, Boolean>? = null
        show(
            OverlayUiState(canDrawOverlays = true),
            onToggle = { id, on -> toggled = id to on },
        )
        compose.onAllNodesWithText("Battery current")[0].performClick()
        assertEquals(OverlayId.CURRENT to true, toggled)
    }

    @Test
    fun previewsTheOverlaysWithTheLastReading() {
        show(
            OverlayUiState(
                enabled = mapOf(
                    OverlayId.CURRENT to true,
                    OverlayId.CORES to true,
                    OverlayId.PROCESS to false,
                ),
                canDrawOverlays = true,
            ),
            readings = readings(),
        )
        compose.onNodeWithText("live").assertIsDisplayed()
        compose.onNodeWithText(
            "This is what the overlay draws, with the reading from the last refresh.",
        ).assertIsDisplayed()
        compose.saveScreenshot("overlay-config-2-preview-live")
    }

    @Test
    fun anOldReadingIsShownAsNotMeasuredRatherThanAsANumber() {
        show(
            OverlayUiState(enabled = mapOf(OverlayId.CURRENT to true), canDrawOverlays = true),
            readings = readings(ageMs = 60_000L),
        )
        compose.onNodeWithText("no reading").assertIsDisplayed()
        compose.onNodeWithText(
            "Nothing has been measured in the last few seconds, so the preview shows " +
                "not measured rather than an old number.",
        ).assertIsDisplayed()
        compose.saveScreenshot("overlay-config-3-preview-stale")
    }

    @Test
    fun reportsWhenAndroidRefusedToDrawAnOverlay() {
        show(
            OverlayUiState(
                enabled = mapOf(OverlayId.CORES to true),
                canDrawOverlays = true,
                failure = "Android refused to draw the CPU cores overlay.",
            ),
            readings = readings(),
        )
        compose.onNodeWithText("Android refused to draw the CPU cores overlay.").assertIsDisplayed()
    }

    @Test
    fun theSameScreenDrawsInASecondPalette() {
        show(
            OverlayUiState(
                enabled = mapOf(OverlayId.CURRENT to true, OverlayId.PROCESS to true),
                canDrawOverlays = true,
            ),
            readings = readings(),
            dynamic = true,
        )
        compose.onNodeWithText("live").assertIsDisplayed()
        compose.saveScreenshot("overlay-config-4-dynamic-palette")
    }
}
