package com.joyalgeorge.watt.ui

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.joyalgeorge.watt.data.ThemeChoice
import com.joyalgeorge.watt.ui.screens.NowScreen
import com.joyalgeorge.watt.ui.screens.SettingsScreen
import com.joyalgeorge.watt.ui.theme.WattTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * A denied or revoked notification permission is visible on the two pages that can fix it, and the
 * action it offers is wired to the ask. Nothing about it is silent.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h2200dp-xhdpi")
class NotificationPermissionTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `the Now page says the alarm cannot reach him and offers the fix`() {
        var allowed = 0
        compose.setContent {
            WattTheme(ThemeChoice.DARK) {
                NowScreen(
                    ui = WattUi(sampleCount = 3, level = 64),
                    onSelect = {},
                    onSettings = {},
                    onThresholdChange = {},
                    notificationsEnabled = false,
                    onEnableNotifications = { allowed += 1 },
                )
            }
        }
        compose.onNodeWithText("Notifications are off, so the charge alarm cannot reach you.")
            .assertExists()
        compose.onNodeWithText("Allow").performClick()
        assertEquals(1, allowed)
    }

    @Test
    fun `the Now page says nothing about notifications when they are on`() {
        compose.setContent {
            WattTheme(ThemeChoice.DARK) {
                NowScreen(
                        ui = WattUi(sampleCount = 3, level = 64),
                        onSelect = {},
                        onSettings = {},
                        onThresholdChange = {},
                    )
            }
        }
        compose.onNodeWithText("Allow").assertDoesNotExist()
    }

    @Test
    fun `Settings carries the same row while notifications are off`() {
        var allowed = 0
        compose.setContent {
            WattTheme(ThemeChoice.DARK) {
                SettingsScreen(
                    ui = WattUi(),
                    onBack = {},
                    onThemeChange = {},
                    onAppearanceChange = {},
                    onUnitsChange = {},
                    onThresholdChange = {},
                    onQuietHoursChange = { _, _ -> },
                    onDesignCapacityChange = {},
                    onCalibrate = {},
                    onExportCsv = {},
                    onExportJson = {},
                    onReset = {},
                    onHideNotificationChange = {},
                    notificationsEnabled = false,
                    onEnableNotifications = { allowed += 1 },
                    onAskBatteryExemption = {},
                    onBatteryPromptDismiss = {},
                    onOpenDndAccess = {},
                )
            }
        }
        compose.onNodeWithText("Off, tap to allow").assertExists()
        compose.onNodeWithText("Off, tap to allow").performClick()
        assertEquals(1, allowed)
    }
}
