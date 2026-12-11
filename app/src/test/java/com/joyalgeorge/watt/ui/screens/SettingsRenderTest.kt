package com.joyalgeorge.watt.ui.screens

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import com.joyalgeorge.watt.data.ThemeChoice
import com.joyalgeorge.watt.ui.WattUi
import com.joyalgeorge.watt.ui.theme.WattTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Renders every new settings state: the AMOLED choice, the in-place battery ask before and after it
 * is made, the Do Not Disturb row, and the measurement-notice dialog in both directions.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xhdpi")
class SettingsRenderTest {

    @get:Rule
    val compose = createComposeRule()

    private var hidden: Boolean? = null

    private fun render(ui: WattUi) {
        compose.setContent {
            WattTheme(theme = ui.theme) {
                SettingsScreen(
                    ui = ui,
                    onBack = {},
                    onAppearanceChange = {},
                    onThemeChange = {},
                    onUnitsChange = {},
                    onThresholdChange = {},
                    onQuietHoursChange = { _, _ -> },
                    onDesignCapacityChange = {},
                    onCalibrate = {},
                    onExportCsv = {},
                    onExportJson = {},
                    onReset = {},
                    onHideNotificationChange = { hidden = it },
                    onAskBatteryExemption = {},
                    onBatteryPromptDismiss = {},
                    onOpenDndAccess = {},
                )
            }
        }
    }

    private fun scrollTo(text: String) {
        compose.onNode(hasScrollAction()).performScrollToNode(hasText(text))
    }

    @Test
    fun `the amoled theme is a choice beside the others`() {
        render(WattUi(theme = ThemeChoice.AMOLED))
        scrollTo("Theme")
        compose.onNodeWithText("AMOLED").assertIsDisplayed()
        compose.onNodeWithText("System").assertIsDisplayed()
        compose.onNodeWithText("Dark").assertIsDisplayed()
        compose.onNodeWithText("Light").assertIsDisplayed()
    }

    @Test
    fun `the battery exemption is asked for in place while it is missing`() {
        render(WattUi(theme = ThemeChoice.AMOLED, batteryExempt = false, batteryExemptionAsked = false))
        scrollTo("Battery optimisation")
        compose.onNodeWithText("Not exempt").assertIsDisplayed()
        compose.onAllNodesWithText("Not exempt yet", substring = true).assertCountEquals(1)
    }

    @Test
    fun `the ask is gone once it has been made`() {
        render(WattUi(theme = ThemeChoice.AMOLED, batteryExempt = false, batteryExemptionAsked = true))
        scrollTo("Battery optimisation")
        compose.onNodeWithText("Not exempt").assertIsDisplayed()
        compose.onAllNodesWithText("Not exempt yet", substring = true).assertCountEquals(0)
    }

    @Test
    fun `an exempt phone shows the state and no ask`() {
        render(WattUi(theme = ThemeChoice.AMOLED, batteryExempt = true, batteryExemptionAsked = false))
        scrollTo("Battery optimisation")
        compose.onNodeWithText("Exempt").assertIsDisplayed()
        compose.onAllNodesWithText("Not exempt yet", substring = true).assertCountEquals(0)
    }

    @Test
    fun `the do not disturb row reports what android allows`() {
        render(WattUi(theme = ThemeChoice.AMOLED, dndAccessGranted = false))
        scrollTo("Do Not Disturb access")
        compose.onNodeWithText("Not allowed").assertIsDisplayed()
    }

    @Test
    fun `hiding the notice explains itself and promises the alarm still fires`() {
        render(WattUi(theme = ThemeChoice.AMOLED, hideMonitorNotification = false))
        scrollTo("Measurement notification")
        compose.onNodeWithText("Measurement notification").performClick()
        compose.onAllNodesWithText("charge alarm is on its own channels", substring = true).assertCountEquals(1)
        compose.onNodeWithText("Hide it").performClick()
        assertEquals(true, hidden)
    }

    @Test
    fun `a hidden notice says so and can be shown again`() {
        render(WattUi(theme = ThemeChoice.AMOLED, hideMonitorNotification = true))
        scrollTo("Measurement notification")
        compose.onNodeWithText("Hidden").assertIsDisplayed()
        compose.onNodeWithText("Measurement notification").performClick()
        compose.onNodeWithText("Show it").performClick()
        assertEquals(false, hidden)
    }
}
