package com.joyalgeorge.watt.ui

import android.graphics.Bitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.joyalgeorge.watt.data.ThemeChoice
import com.joyalgeorge.watt.domain.rollup.DailyRollup
import com.joyalgeorge.watt.ui.screens.HistoryScreen
import com.joyalgeorge.watt.ui.theme.WattTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

/** Renders the history screen with stored rows and days so it can be looked at, not just asserted. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi", application = android.app.Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class HistoryShootTest {

    @get:Rule
    val rule = createComposeRule()

    private val now = 1_766_000_000_000L

    private fun shoot(name: String, content: @androidx.compose.runtime.Composable () -> Unit) {
        rule.setContent { WattTheme(ThemeChoice.DARK, com.joyalgeorge.watt.data.Appearance.AMBER) { content() } }
        rule.waitForIdle()
        val bitmap = rule.onRoot().captureToImage().asAndroidBitmap()
        val dir = File("/home/sandbox/watt/shots").apply { mkdirs() }
        FileOutputStream(File(dir, "$name.png")).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
    }

    @Test
    fun historyWithStoredSessions() = shoot("15-history") {
        val rows = (0 until 6).map { i ->
            SessionRow(
                id = (now / 1000) - i,
                startTs = now - (i + 30) * 86_400_000L,
                endTs = now - (i + 30) * 86_400_000L + 52 * 60_000L,
                startLevel = 20 + i,
                endLevel = 78 + i % 5,
                addedMah = 2_400.0 + i * 30,
                durationMin = 52,
                cycles = 0.6,
                peakW = 18.0,
                curve = emptyList(),
                taperStartPct = 60,
            )
        }
        val days = (0 until 4).map { i ->
            DailyRollup(
                day = "2026-12-0${i + 1}",
                firstSampleTs = now - (i + 1) * 86_400_000L,
                lastSampleTs = now - i * 86_400_000L,
                sampleCount = 480,
                minLevel = 34,
                maxLevel = 96,
                chargedMs = 2 * 3_600_000L,
                dischargeMs = 9 * 3_600_000L,
                energyAddedUah = 9_000_000,
                peakW = 18.4,
                screenOnMs = 3 * 3_600_000L,
                screenOffMs = 12 * 3_600_000L,
                deepSleepMs = 8 * 3_600_000L,
                builtAt = now,
            )
        }
        HistoryScreen(
            rows = rows,
            rollups = days,
            total = 412,
            loading = false,
            units = com.joyalgeorge.watt.domain.Units.MILLIAMP,
            onBack = {},
            onOpenSession = {},
        )
    }
}
