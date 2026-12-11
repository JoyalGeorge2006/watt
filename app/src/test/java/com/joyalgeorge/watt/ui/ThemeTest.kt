package com.joyalgeorge.watt.ui

import androidx.compose.ui.graphics.Color
import com.joyalgeorge.watt.data.Appearance
import com.joyalgeorge.watt.ui.theme.WattDark
import com.joyalgeorge.watt.ui.theme.WattLight
import com.joyalgeorge.watt.ui.theme.WattThemes
import com.joyalgeorge.watt.ui.theme.semanticColorsFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** Dynamic colour must resolve on Android 12 and fall back to amber where it does not exist. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ThemeTest {

    private val context get() = RuntimeEnvironment.getApplication()

    @Test
    fun dynamicIsRequestedOnAndroidTwelve() {
        val resolved = WattThemes.schemeFor(context, dark = true, appearance = Appearance.DYNAMIC)
        assertTrue(resolved.dynamic)
    }

    @Test
    fun amberIgnoresTheWallpaper() {
        val resolved = WattThemes.schemeFor(context, dark = true, appearance = Appearance.AMBER)
        assertFalse(resolved.dynamic)
        assertEquals(WattDark.primary, resolved.scheme.primary)
        assertEquals(WattDark.background, resolved.scheme.background)
    }

    @Test
    fun theWallpaperSchemeIsNotTheAmberPalette() {
        val resolved = WattThemes.schemeFor(context, dark = true, appearance = Appearance.DYNAMIC)
        assertTrue(
            "dynamic primary ${resolved.scheme.primary} still equals the amber accent",
            resolved.scheme.primary != WattDark.primary,
        )
    }

    @Test
    fun semanticColoursStayReadableInBothModes() {
        val dark = semanticColorsFor(dark = true)
        val light = semanticColorsFor(dark = false)
        assertEquals(Color(0xFF9BD48B), dark.good)
        assertEquals(Color(0xFF2E6B32), light.good)
        assertTrue(dark.good != light.good)
        assertTrue(dark.hot != dark.good)
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30])
class ThemeBelowTwelveTest {

    @Test
    fun dynamicFallsBackToAmberBelowAndroidTwelve() {
        val resolved = WattThemes.schemeFor(
            RuntimeEnvironment.getApplication(),
            dark = false,
            appearance = Appearance.DYNAMIC,
        )
        assertFalse(resolved.dynamic)
        assertEquals(WattLight.background, resolved.scheme.background)
    }
}
