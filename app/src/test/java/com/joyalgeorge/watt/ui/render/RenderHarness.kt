package com.joyalgeorge.watt.ui.render

import android.graphics.Bitmap
import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.onRoot
import java.io.File
import java.io.FileOutputStream

/**
 * A wallpaper-derived palette, used to render the same screens in something other than Amber.
 * The app's own dynamic scheme comes from the theme; this stands in for it so the drawing is checked
 * against a second palette as well as the one Watt ships with.
 */
val DynamicStandIn = darkColorScheme(
    primary = Color(0xFF8ECDF8),
    onPrimary = Color(0xFF00344E),
    primaryContainer = Color(0xFF004C6D),
    onPrimaryContainer = Color(0xFFC9E7FF),
    secondary = Color(0xFFB5C9DA),
    onSecondary = Color(0xFF20333F),
    secondaryContainer = Color(0xFF364954),
    onSecondaryContainer = Color(0xFFD1E5F7),
    tertiary = Color(0xFFD3C2E8),
    onTertiary = Color(0xFF392B4B),
    background = Color(0xFF0F1418),
    onBackground = Color(0xFFDFE3E8),
    surface = Color(0xFF0F1418),
    onSurface = Color(0xFFDFE3E8),
    surfaceVariant = Color(0xFF41484D),
    onSurfaceVariant = Color(0xFFC1C7CC),
    surfaceContainerLowest = Color(0xFF0A0F13),
    surfaceContainerLow = Color(0xFF171D22),
    surfaceContainer = Color(0xFF1B2126),
    surfaceContainerHigh = Color(0xFF262C31),
    surfaceContainerHighest = Color(0xFF31373C),
    outline = Color(0xFF8B9197),
    outlineVariant = Color(0xFF41484D),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
)

/** Saves what the test just rendered, so the drawing is looked at rather than assumed. */
fun ComposeContentTestRule.saveScreenshot(name: String) {
    val bitmap = onRoot().captureToImage().asAndroidBitmap()
    saveBitmap(name, bitmap)
}

fun saveBitmap(name: String, bitmap: Bitmap) {
    val dir = File("build/reports/renders").apply { mkdirs() }
    FileOutputStream(File(dir, "$name.png")).use { out ->
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
    }
}
