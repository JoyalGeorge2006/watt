package com.joyalgeorge.watt.ui

import android.graphics.Bitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.joyalgeorge.watt.data.Appearance
import com.joyalgeorge.watt.data.ThemeChoice
import com.joyalgeorge.watt.ui.screens.WattDetail
import com.joyalgeorge.watt.ui.screens.WattDetailScreen
import com.joyalgeorge.watt.ui.theme.WattTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

/** Renders the page a tapped card opens, so the back arrow and the full account can be looked at. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi", application = android.app.Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class DetailShootTest {

    @get:Rule
    val rule = createComposeRule()

    private fun shoot(name: String, detail: WattDetail) {
        rule.setContent {
            WattTheme(ThemeChoice.DARK, Appearance.AMBER) {
                WattDetailScreen(detail = detail, ui = Fixtures.filled, onBack = {}, onThresholdChange = {})
            }
        }
        rule.waitForIdle()
        val bitmap = rule.onRoot().captureToImage().asAndroidBitmap()
        val dir = File("/home/sandbox/watt/shots").apply { mkdirs() }
        FileOutputStream(File(dir, "$name.png")).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
    }

    @Test
    fun timeLeftDetail() = shoot("16-detail-time-left", WattDetail.TIME_LEFT)

    @Test
    fun capacityDetail() = shoot("17-detail-capacity", WattDetail.CAPACITY)

    @Test
    fun timeToFullDetail() = shoot("18-detail-time-to-full", WattDetail.TIME_TO_FULL)
}
