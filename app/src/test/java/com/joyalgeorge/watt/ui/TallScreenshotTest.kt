package com.joyalgeorge.watt.ui

import android.graphics.Bitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.joyalgeorge.watt.data.Appearance
import com.joyalgeorge.watt.data.ThemeChoice
import com.joyalgeorge.watt.ui.screens.ChargeScreen
import com.joyalgeorge.watt.ui.screens.HealthScreen
import com.joyalgeorge.watt.ui.screens.NowScreen
import com.joyalgeorge.watt.ui.screens.SessionScreen
import com.joyalgeorge.watt.ui.screens.SettingsScreen
import com.joyalgeorge.watt.ui.screens.UseScreen
import com.joyalgeorge.watt.ui.theme.WattTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

/** Whole pages on a window tall enough to hold them, so nothing is cut off by the viewport. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h1400dp-xxhdpi", application = android.app.Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class TallScreenshotTest {

    @get:Rule
    val rule = createComposeRule()

    private val fixture = Fixtures.filled

    private fun shoot(name: String, content: @androidx.compose.runtime.Composable () -> Unit) {
        rule.setContent { WattTheme(ThemeChoice.DARK, Appearance.AMBER) { content() } }
        rule.waitForIdle()
        val bitmap = rule.onRoot().captureToImage().asAndroidBitmap()
        val dir = File("/home/sandbox/watt/shots").apply { mkdirs() }
        FileOutputStream(File(dir, "$name-tall.png")).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
    }

    @Test
    fun nowTall() = shoot("1-now") {
        NowScreen(ui = fixture, onSelect = {}, onSettings = {}, onThresholdChange = {})
    }

    @Test
    fun healthTall() = shoot("2-health") {
        HealthScreen(ui = fixture, onSelect = {}, onSettings = {})
    }

    @Test
    fun useTall() = shoot("3-use") {
        UseScreen(ui = fixture, onSelect = {}, onSettings = {}, onGrantUsageAccess = {})
    }

    @Test
    fun chargeTall() = shoot("4-charge") {
        ChargeScreen(
            ui = fixture,
            onSelect = {},
            onSettings = {},
            onThresholdChange = {},
            onOpenSession = {},
                onOpenHistory = {},
            onExportCsv = {},
            onExportJson = {},
        )
    }

    @Test
    fun sessionTall() = shoot("5-session") {
        SessionScreen(session = fixture.sessions.first(), ui = fixture, onBack = {}, onExportCsv = {}, onExportJson = {})
    }

    @Test
    fun settingsTall() = shoot("6-settings") {
        SettingsScreen(
            ui = fixture,
            onBack = {},
            onHideNotificationChange = {},
            onAskBatteryExemption = {},
            onBatteryPromptDismiss = {},
            onOpenDndAccess = {},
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
        )
    }
}
