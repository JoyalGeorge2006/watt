package com.joyalgeorge.watt.ui.screens

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.joyalgeorge.watt.data.ThemeChoice
import com.joyalgeorge.watt.ui.WattUi
import com.joyalgeorge.watt.ui.theme.WattTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The pages render in the AMOLED variant and in the dark variant beside it. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xhdpi")
class ThemeRenderTest {

    @get:Rule
    val compose = createComposeRule()

    private fun now(theme: ThemeChoice) {
        compose.setContent {
            WattTheme(theme = theme) {
                NowScreen(
                    ui = WattUi(theme = theme, level = 62, pluggedLabel = "discharging"),
                    onSelect = {},
                    onSettings = {},
                    onThresholdChange = {},
                )
            }
        }
    }

    private fun settings(theme: ThemeChoice) {
        compose.setContent {
            WattTheme(theme = theme) {
                SettingsScreen(
                    ui = WattUi(theme = theme),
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
                    onHideNotificationChange = {},
                    onAskBatteryExemption = {},
                    onBatteryPromptDismiss = {},
                    onOpenDndAccess = {},
                )
            }
        }
    }

    @Test
    fun `the now page renders in amoled`() {
        now(ThemeChoice.AMOLED)
        compose.onNodeWithText("62% · discharging").assertIsDisplayed()
        compose.onNodeWithText("Time left").assertIsDisplayed()
    }

    @Test
    fun `the now page renders in dark`() {
        now(ThemeChoice.DARK)
        compose.onNodeWithText("62% · discharging").assertIsDisplayed()
        compose.onNodeWithText("Time left").assertIsDisplayed()
    }

    @Test
    fun `the settings page renders in amoled`() {
        settings(ThemeChoice.AMOLED)
        compose.onNodeWithText("Settings").assertIsDisplayed()
        compose.onNodeWithText("Measurement").assertIsDisplayed()
    }

    @Test
    fun `the settings page renders in dark`() {
        settings(ThemeChoice.DARK)
        compose.onNodeWithText("Settings").assertIsDisplayed()
        compose.onNodeWithText("Measurement").assertIsDisplayed()
    }
}
