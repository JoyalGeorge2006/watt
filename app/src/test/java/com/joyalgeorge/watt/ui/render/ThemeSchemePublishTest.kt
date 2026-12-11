package com.joyalgeorge.watt.ui.render

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.test.junit4.createComposeRule
import com.joyalgeorge.watt.data.Appearance
import com.joyalgeorge.watt.data.ThemeChoice
import com.joyalgeorge.watt.ui.theme.WattDark
import com.joyalgeorge.watt.ui.theme.WattLight
import com.joyalgeorge.watt.ui.theme.WattScheme
import com.joyalgeorge.watt.ui.theme.WattTheme
import com.joyalgeorge.watt.ui.theme.overlayPalette
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * The overlay service draws outside the composition, so the theme has to hand it the scheme it is
 * actually drawing with. Without this the overlay would keep Amber on a phone with wallpaper colours.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp-xhdpi")
class ThemeSchemePublishTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun theThemePublishesTheDarkSchemeItDraws() {
        compose.setContent {
            WattTheme(ThemeChoice.DARK, Appearance.AMBER) { Text("Now") }
        }
        val published = WattScheme.current
        assertNotNull("the theme published no scheme", published)
        assertEquals(overlayPalette(WattDark).container, overlayPalette(published!!).container)
        assertEquals(overlayPalette(WattDark).accent, overlayPalette(published).accent)
    }

    @Test
    fun theThemePublishesTheLightSchemeItDraws() {
        compose.setContent {
            WattTheme(ThemeChoice.LIGHT, Appearance.AMBER) { Text("Now") }
        }
        val published = WattScheme.current
        assertNotNull("the theme published no scheme", published)
        assertEquals(overlayPalette(WattLight).container, overlayPalette(published!!).container)
    }

    @Test
    fun theThemePublishesTheWallpaperSchemeWhenDynamicIsChosen() {
        compose.setContent {
            WattTheme(ThemeChoice.DARK, Appearance.DYNAMIC) { Text("Now") }
        }
        val published = WattScheme.current
        assertNotNull("the theme published no scheme", published)
        // On Android 12 and up the published scheme is the wallpaper one, not the amber palette.
        org.junit.Assert.assertNotEquals(
            overlayPalette(WattDark).container,
            overlayPalette(published!!).container,
        )
    }

    @Test
    fun aSchemeProvidedInsideTheThemeDoesNotReplaceTheAppScheme() {
        // The theme is the one place that publishes the app's scheme. A MaterialTheme nested inside
        // the content decorates one screen and must not decide what an overlay draws with.
        compose.setContent {
            WattTheme(ThemeChoice.DARK, Appearance.AMBER) {
                MaterialTheme(colorScheme = DynamicStandIn) { Text("Now") }
            }
        }
        val published = WattScheme.current
        assertNotNull("the theme published no scheme", published)
        assertEquals(
            "a nested scheme replaced the app's scheme for the overlay",
            overlayPalette(WattDark).container,
            overlayPalette(published!!).container,
        )
    }
}
