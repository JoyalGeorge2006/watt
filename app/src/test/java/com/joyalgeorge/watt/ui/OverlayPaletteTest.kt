package com.joyalgeorge.watt.ui

import android.content.Context
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.test.core.app.ApplicationProvider
import com.joyalgeorge.watt.ui.render.DynamicStandIn
import com.joyalgeorge.watt.ui.theme.WattDark
import com.joyalgeorge.watt.ui.theme.WattLight
import com.joyalgeorge.watt.ui.theme.amberPalette
import com.joyalgeorge.watt.ui.theme.overlayPalette
import com.joyalgeorge.watt.ui.theme.resolvedOverlayPalette
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/**
 * Whatever scheme the theme produces, an overlay has to stay readable on top of someone else's app.
 * Amber is checked directly; the dynamic schemes are checked through the platform's own palettes.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class OverlayPaletteTest {

    private val context: Context get() = ApplicationProvider.getApplicationContext()

    private fun schemes(): List<Pair<String, ColorScheme>> {
        val dynamic = runCatching {
            listOf(
                "dynamic dark" to dynamicDarkColorScheme(context),
                "dynamic light" to dynamicLightColorScheme(context),
            )
        }.getOrDefault(emptyList())
        return listOf(
            "amber dark" to WattDark,
            "amber light" to WattLight,
            "dynamic stand-in dark" to DynamicStandIn,
        ) + dynamic
    }

    @Test
    fun textOnAnOverlayStaysReadableInEveryScheme() {
        schemes().forEach { (name, scheme) ->
            val palette = overlayPalette(scheme)
            val content = contrast(palette.content, palette.container)
            val muted = contrast(palette.muted, palette.container)
            assertTrue("$name content contrast was $content", content >= 4.5)
            assertTrue("$name muted contrast was $muted", muted >= 4.5)
        }
    }

    @Test
    fun theOverlayContainerIsOpaqueSoTheAppUnderneathCannotWashItOut() {
        schemes().forEach { (name, scheme) ->
            val palette = overlayPalette(scheme)
            assertEquals("$name container alpha", 0xFF, (palette.container ushr 24) and 0xFF)
            assertEquals("$name content alpha", 0xFF, (palette.content ushr 24) and 0xFF)
        }
    }

    @Test
    fun thePaletteFollowsTheSchemeRatherThanCarryingItsOwnColours() {
        val amber = overlayPalette(WattDark)
        val dynamic = overlayPalette(DynamicStandIn)
        assertTrue(amber.container != dynamic.container)
        assertTrue(amber.accent != dynamic.accent)
    }

    @Test
    fun anOverlayTakesTheSchemeTheAppPublished() {
        val published = resolvedOverlayPalette(DynamicStandIn, dark = false)
        assertEquals(overlayPalette(DynamicStandIn), published)
        assertTrue("the overlay kept amber after the app published another scheme", published != amberPalette(false))
    }

    @Test
    fun beforeTheAppHasDrawnTheOverlayFallsBackToAmberForTheSystemSetting() {
        assertEquals(amberPalette(true), resolvedOverlayPalette(null, dark = true))
        assertEquals(amberPalette(false), resolvedOverlayPalette(null, dark = false))
    }

    private fun contrast(foreground: Int, background: Int): Double {
        val first = luminance(foreground)
        val second = luminance(background)
        return (max(first, second) + 0.05) / (min(first, second) + 0.05)
    }

    private fun luminance(color: Int): Double {
        fun channel(value: Int): Double {
            val scaled = value / 255.0
            return if (scaled <= 0.03928) scaled / 12.92 else ((scaled + 0.055) / 1.055).pow(2.4)
        }
        val red = channel((color shr 16) and 0xFF)
        val green = channel((color shr 8) and 0xFF)
        val blue = channel(color and 0xFF)
        return 0.2126 * red + 0.7152 * green + 0.0722 * blue
    }
}
