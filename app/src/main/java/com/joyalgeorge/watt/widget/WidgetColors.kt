package com.joyalgeorge.watt.widget

import android.content.Context
import android.os.Build
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.glance.color.ColorProvider
import androidx.glance.color.ColorProviders
import androidx.glance.unit.ColorProvider as GlanceColorProvider

/**
 * A widget takes the wallpaper's colour on Android 12 and up, the same way the system widgets do,
 * and falls back to Watt's own amber scheme on anything older. Nothing here is hard-coded on 12+.
 *
 * The widget draws with four roles and nothing else: the block (a container), the type on it, one
 * vibrant accent for the level, and the unfilled pills. The unfilled pill is the type colour at 40%
 * rather than a separate role: at 24% its edge dissolves into the block and the shape reads smaller
 * than the pills above it, which is a defect he caught in the mockups.
 */
object WidgetColors {

    /** The four roles the widget is allowed to draw with. */
    data class Palette(
        val block: GlanceColorProvider,
        val on: GlanceColorProvider,
        val accent: GlanceColorProvider,
        val emptyPill: GlanceColorProvider,
        /** The state mark: the type colour at 70%, which keeps it at 5:1 on the block. */
        val stateMark: GlanceColorProvider,
        /** The rate mark: the same 70%, because 60% drops below 4.5:1 on the light block. */
        val rateMark: GlanceColorProvider,
    )

    private val wattDark = darkColorScheme(
        primary = Color(0xFFF2B457),
        onPrimary = Color(0xFF2A1E08),
        primaryContainer = Color(0xFF3A2E12),
        onPrimaryContainer = Color(0xFFFFDFA0),
        surface = Color(0xFF1E1E22),
        onSurface = Color(0xFFEEEAE2),
        onSurfaceVariant = Color(0xFFA8A49C),
        surfaceVariant = Color(0xFF34343A),
    )

    private val wattLight = lightColorScheme(
        primary = Color(0xFF8A5A00),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFFFE0A6),
        onPrimaryContainer = Color(0xFF2A1E08),
        surface = Color(0xFFFDF7EE),
        onSurface = Color(0xFF1E1B16),
        onSurfaceVariant = Color(0xFF504A40),
        surfaceVariant = Color(0xFFE4DCCE),
    )

    private fun schemes(context: Context): Pair<ColorScheme, ColorScheme> =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            // The wallpaper's own palette, the same one the system widgets use.
            dynamicLightColorScheme(context) to dynamicDarkColorScheme(context)
        } else {
            wattLight to wattDark
        }

    fun forContext(context: Context): ColorProviders {
        val (light, dark) = schemes(context)
        return androidx.glance.material3.ColorProviders(light, dark)
    }

    fun palette(context: Context): Palette {
        val (light, dark) = schemes(context)
        return Palette(
            block = ColorProvider(light.primaryContainer, dark.primaryContainer),
            on = ColorProvider(light.onPrimaryContainer, dark.onPrimaryContainer),
            accent = ColorProvider(light.primary, dark.primary),
            emptyPill = ColorProvider(
                light.onPrimaryContainer.copy(alpha = 0.40f),
                dark.onPrimaryContainer.copy(alpha = 0.40f),
            ),
            stateMark = ColorProvider(
                light.onPrimaryContainer.copy(alpha = 0.70f),
                dark.onPrimaryContainer.copy(alpha = 0.70f),
            ),
            rateMark = ColorProvider(
                light.onPrimaryContainer.copy(alpha = 0.70f),
                dark.onPrimaryContainer.copy(alpha = 0.70f),
            ),
        )
    }
}
