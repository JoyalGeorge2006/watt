package com.joyalgeorge.watt.widget

import android.content.Context
import android.os.Build
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

/**
 * A widget takes the wallpaper's colour on Android 12 and up, the same way the system widgets do,
 * and falls back to Watt's own amber scheme on anything older. Nothing here is hard-coded on 12+.
 */
object WidgetColors {

    private val wattDark = darkColorScheme(
        primary = Color(0xFFF2B457),
        onPrimary = Color(0xFF2A1E08),
        surface = Color(0xFF1E1E22),
        onSurface = Color(0xFFEEEAE2),
        onSurfaceVariant = Color(0xFFA8A49C),
        surfaceVariant = Color(0xFF34343A),
    )

    private val wattLight = lightColorScheme(
        primary = Color(0xFF8A5A00),
        onPrimary = Color(0xFFFFFFFF),
        surface = Color(0xFFFDF7EE),
        onSurface = Color(0xFF1E1B16),
        onSurfaceVariant = Color(0xFF504A40),
        surfaceVariant = Color(0xFFE4DCCE),
    )

    fun forContext(context: Context): androidx.glance.color.ColorProviders {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            // The wallpaper's own palette, the same one the system widgets use.
            return androidx.glance.material3.ColorProviders(
                dynamicLightColorScheme(context),
                dynamicDarkColorScheme(context),
            )
        }
        return androidx.glance.material3.ColorProviders(wattLight, wattDark)
    }
}
