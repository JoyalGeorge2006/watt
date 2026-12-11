package com.joyalgeorge.watt.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import com.joyalgeorge.watt.data.ThemeChoice
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.pow

/**
 * The AMOLED palette as a measured claim: pure black behind the pages, near-black containers, and
 * every text pair above the WCAG AA ratio. Nothing here needs a screen.
 */
class ThemeSchemeTest {

    private fun luminance(color: Color): Double {
        fun channel(value: Float): Double {
            val v = value.toDouble()
            return if (v <= 0.03928) v / 12.92 else ((v + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * channel(color.red) + 0.7152 * channel(color.green) + 0.0722 * channel(color.blue)
    }

    private fun contrast(a: Color, b: Color): Double {
        val first = luminance(a)
        val second = luminance(b)
        return (maxOf(first, second) + 0.05) / (minOf(first, second) + 0.05)
    }

    @Test
    fun `amoled puts true black behind the pages`() {
        assertEquals(Color.Black, WattAmoled.background)
        assertEquals(Color.Black, WattAmoled.surface)
        assertEquals(Color.Black, WattAmoled.surfaceContainerLowest)
    }

    @Test
    fun `amoled containers stay near black so cards still separate`() {
        val containers = listOf(
            WattAmoled.surfaceContainerLow,
            WattAmoled.surfaceContainer,
            WattAmoled.surfaceContainerHigh,
            WattAmoled.surfaceContainerHighest,
        )
        for (container in containers) {
            assertTrue("$container is not near black", container.red <= 0.125f)
            assertTrue("$container is not near black", container.green <= 0.125f)
            assertTrue("$container is not near black", container.blue <= 0.125f)
            assertTrue("$container is invisible against the background", contrast(container, Color.Black) > 1.0)
        }
    }

    @Test
    fun `every amoled text pair clears wcag aa`() {
        val textPairs = listOf(
            "onPrimary on primary" to (WattAmoled.onPrimary to WattAmoled.primary),
            "onPrimaryContainer on primaryContainer" to
                (WattAmoled.onPrimaryContainer to WattAmoled.primaryContainer),
            "onSecondary on secondary" to (WattAmoled.onSecondary to WattAmoled.secondary),
            "onSecondaryContainer on secondaryContainer" to
                (WattAmoled.onSecondaryContainer to WattAmoled.secondaryContainer),
            "onTertiary on tertiary" to (WattAmoled.onTertiary to WattAmoled.tertiary),
            "onBackground on background" to (WattAmoled.onBackground to WattAmoled.background),
            "onSurface on surface" to (WattAmoled.onSurface to WattAmoled.surface),
            "onSurfaceVariant on surfaceVariant" to (WattAmoled.onSurfaceVariant to WattAmoled.surfaceVariant),
            "onSurfaceVariant on surfaceContainer" to (WattAmoled.onSurfaceVariant to WattAmoled.surfaceContainer),
            "onSurface on surfaceContainer" to (WattAmoled.onSurface to WattAmoled.surfaceContainer),
            "primary on surfaceContainer" to (WattAmoled.primary to WattAmoled.surfaceContainer),
            "error on surfaceContainer" to (WattAmoled.error to WattAmoled.surfaceContainer),
            "onError on error" to (WattAmoled.onError to WattAmoled.error),
        )
        for ((label, pair) in textPairs) {
            val ratio = contrast(pair.first, pair.second)
            assertTrue("$label is $ratio to 1, below 4.5 to 1", ratio >= 4.5)
        }
        val outline = contrast(WattAmoled.outline, WattAmoled.surfaceContainer)
        assertTrue("outline is $outline to 1, below 3 to 1", outline >= 3.0)
    }

    @Test
    fun `amoled is dark whatever the phone does`() {
        assertSame(WattAmoled, schemeFor(ThemeChoice.AMOLED, systemDark = false))
        assertSame(WattAmoled, schemeFor(ThemeChoice.AMOLED, systemDark = true))
    }

    @Test
    fun `the other choices keep their schemes`() {
        assertSame(WattDark, schemeFor(ThemeChoice.SYSTEM, systemDark = true))
        assertSame(WattLight, schemeFor(ThemeChoice.SYSTEM, systemDark = false))
        assertSame(WattDark, schemeFor(ThemeChoice.DARK, systemDark = false))
        assertSame(WattLight, schemeFor(ThemeChoice.LIGHT, systemDark = true))
    }

    @Test
    fun `every theme choice resolves to a scheme`() {
        for (choice in ThemeChoice.entries) {
            val scheme: ColorScheme = schemeFor(choice, systemDark = true)
            assertTrue(scheme.primary != Color.Unspecified)
        }
    }
}
