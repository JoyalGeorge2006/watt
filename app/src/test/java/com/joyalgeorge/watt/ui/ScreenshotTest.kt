package com.joyalgeorge.watt.ui

import android.graphics.Bitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.joyalgeorge.watt.data.Appearance
import com.joyalgeorge.watt.data.ThemeChoice
import com.joyalgeorge.watt.domain.AppUse
import com.joyalgeorge.watt.domain.Confidence
import com.joyalgeorge.watt.domain.DeepSleep
import com.joyalgeorge.watt.domain.TrendPoint
import com.joyalgeorge.watt.domain.Units
import com.joyalgeorge.watt.ui.components.WattDestination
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

/**
 * Renders each page off-device so the layout can be looked at, and so an empty history still draws
 * "not measured" rather than a number.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi", application = android.app.Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ScreenshotTest {

    @get:Rule
    val rule = createComposeRule()

    private val now = 1_766_000_000_000L

    private val filled = Fixtures.filled

    private fun shoot(name: String, content: @androidx.compose.runtime.Composable () -> Unit) {
        rule.setContent { WattTheme(ThemeChoice.DARK, Appearance.AMBER) { content() } }
        rule.waitForIdle()
        val bitmap = rule.onRoot().captureToImage().asAndroidBitmap()
        val dir = File("/home/sandbox/watt/shots").apply { mkdirs() }
        FileOutputStream(File(dir, "$name.png")).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
    }

    /** Capture the same page scrolled to its end, so anything under the navigation bar shows up. */
    private fun shootBottom(
        name: String,
        lastIndex: Int,
        content: @androidx.compose.runtime.Composable () -> Unit,
    ) {
        rule.setContent { WattTheme(ThemeChoice.DARK, Appearance.AMBER) { content() } }
        rule.waitForIdle()
        val nodes = rule.onAllNodes(hasScrollAction())
        if (nodes.fetchSemanticsNodes().isEmpty()) {
            throw AssertionError("$name has no scrollable container")
        }
        nodes.onFirst().performScrollToIndex(lastIndex)
        rule.waitForIdle()
        val bitmap = rule.onRoot().captureToImage().asAndroidBitmap()
        val dir = File("/home/sandbox/watt/shots").apply { mkdirs() }
        FileOutputStream(File(dir, "$name-bottom.png")).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
    }

    @Test
    fun nowBottom() = shootBottom("1-now", 3) {
        NowScreen(ui = filled, onSelect = {}, onSettings = {}, onThresholdChange = {})
    }

    @Test
    fun healthBottom() = shootBottom("2-health", 3) {
        HealthScreen(ui = filled, onSelect = {}, onSettings = {})
    }

    @Test
    fun useBottom() = shootBottom("3-use", 4) {
        UseScreen(ui = filled, onSelect = {}, onSettings = {}, onGrantUsageAccess = {})
    }

    @Test
    fun chargeBottom() = shootBottom("4-charge", 4) {
        ChargeScreen(ui = filled, onSelect = {}, onSettings = {}, onThresholdChange = {}, onOpenSession = {},
                onOpenHistory = {}, onExportCsv = {}, onExportJson = {})
    }

    @Test
    fun sessionBottom() = shootBottom("5-session", 4) {
        SessionScreen(session = filled.sessions.first(), ui = filled, onBack = {}, onExportCsv = {}, onExportJson = {})
    }

    @Test
    fun settingsBottom() = shootBottom("6-settings", 5) {
        SettingsScreen(
            ui = filled,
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

    @Test
    fun now() = shoot("1-now") {
        NowScreen(ui = filled, onSelect = {}, onSettings = {}, onThresholdChange = {})
    }

    @Test
    fun health() = shoot("2-health") {
        HealthScreen(ui = filled, onSelect = {}, onSettings = {})
    }

    @Test
    fun use() = shoot("3-use") {
        UseScreen(ui = filled, onSelect = {}, onSettings = {}, onGrantUsageAccess = {})
    }

    @Test
    fun charge() = shoot("4-charge") {
        ChargeScreen(
            ui = filled,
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
    fun session() = shoot("5-session") {
        SessionScreen(session = filled.sessions.first(), ui = filled, onBack = {}, onExportCsv = {}, onExportJson = {})
    }

    @Test
    fun settings() = shoot("6-settings") {
        SettingsScreen(
            ui = filled,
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

    /** The Units setting must reach every figure, so the same pages are rendered in percent mode. */
    @Test
    fun unitsSwitchChangesTheFigures() {
        val percent = filled.copy(units = Units.PERCENT)
        shoot("8-percent-charge") {
            ChargeScreen(
                ui = percent,
                onSelect = {},
                onSettings = {},
                onThresholdChange = {},
                onOpenSession = {},
                onOpenHistory = {},
                onExportCsv = {},
                onExportJson = {},
            )
        }
    }

    @Test
    fun unitsSwitchChangesHealth() {
        val percent = filled.copy(units = Units.PERCENT)
        shoot("9-percent-health") { HealthScreen(ui = percent, onSelect = {}, onSettings = {}) }
    }

    @Test
    fun unitsSwitchChangesSession() {
        val percent = filled.copy(units = Units.PERCENT)
        shoot("10-percent-session") {
            SessionScreen(session = percent.sessions.first(), ui = percent, onBack = {}, onExportCsv = {}, onExportJson = {})
        }
    }

    @Test
    fun theFixtureEstimatesMatchTheirRates() {
        val expectedMixed = com.joyalgeorge.watt.domain.Estimates
            .timeLeftAt(filled.level!!, filled.estimateRateOverall, 0.08)!!.minutes
        val expectedOn = com.joyalgeorge.watt.domain.Estimates
            .timeLeftAt(filled.level!!, filled.estimateRateOn, 0.08)!!.minutes
        val expectedOff = com.joyalgeorge.watt.domain.Estimates
            .timeLeftAt(filled.level!!, filled.estimateRateOff, 0.08)!!.minutes
        org.junit.Assert.assertEquals(expectedMixed, filled.timeLeftMin!!, 0.01)
        org.junit.Assert.assertEquals(expectedOn, filled.timeLeftScreenOnMin!!, 0.01)
        org.junit.Assert.assertEquals(expectedOff, filled.timeLeftScreenOffMin!!, 0.01)
    }

    @Test
    fun fixtureFullChargesMatchTheRule() {
        val derived = filled.sessions.count { it.endLevel >= 95 }
        org.junit.Assert.assertEquals(derived, filled.fullCharges)
    }

    private fun shootAppearance(
        name: String,
        appearance: Appearance,
        content: @androidx.compose.runtime.Composable () -> Unit,
    ) {
        rule.setContent { WattTheme(ThemeChoice.DARK, appearance) { content() } }
        rule.waitForIdle()
        val bitmap = rule.onRoot().captureToImage().asAndroidBitmap()
        val dir = File("/home/sandbox/watt/shots").apply { mkdirs() }
        FileOutputStream(File(dir, "$name.png")).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
    }

    @Test
    fun dynamicAppearance() = shootAppearance("11-dynamic-charge", Appearance.DYNAMIC) {
        ChargeScreen(
            ui = filled,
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
    fun amberAppearance() = shootAppearance("12-amber-charge", Appearance.AMBER) {
        ChargeScreen(
            ui = filled,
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
    fun healthTopOff() = shoot("14-health-topoff") {
        HealthScreen(ui = filled.copy(charging = true, level = 100, topOffInProgress = true), onSelect = {}, onSettings = {})
    }

    @Test
    fun emptyHistory() = shoot("7-now-empty") {
        NowScreen(ui = WattUi(level = 68, pluggedLabel = "discharging"), onSelect = {}, onSettings = {}, onThresholdChange = {})
    }
}
