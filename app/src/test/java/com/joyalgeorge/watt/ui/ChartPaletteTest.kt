package com.joyalgeorge.watt.ui

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import com.joyalgeorge.watt.ui.components.ChartPalette
import com.joyalgeorge.watt.ui.theme.WattDark
import com.joyalgeorge.watt.ui.theme.WattLight
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The charts draw with the active scheme's own roles, so the page follows Dynamic and Amber alike.
 * These tests pin the two things that has to mean: the accent stays the scheme's accent, and the
 * grey a rejected dot uses stays visible on the card it is drawn on.
 */
class ChartPaletteTest {

    private val dynamicLight = lightColorScheme(
        primary = Color(0xFF00639B),
        surfaceContainer = Color(0xFFEDF1F7),
        onSurfaceVariant = Color(0xFF41484D),
        outline = Color(0xFF71787E),
        outlineVariant = Color(0xFFC1C7CE),
    )

    private val dynamicDark = darkColorScheme(
        primary = Color(0xFF95CCFF),
        surfaceContainer = Color(0xFF1E2428),
        onSurfaceVariant = Color(0xFFC1C7CE),
        outline = Color(0xFF8B9197),
        outlineVariant = Color(0xFF41484D),
    )

    private val schemes: List<ColorScheme> = listOf(WattLight, WattDark, dynamicLight, dynamicDark)

    @Test
    fun `a measured dot is the scheme accent in every scheme`() {
        schemes.forEach { scheme ->
            assertEquals(scheme.primary, ChartPalette.dot(scheme, accepted = true))
        }
    }

    @Test
    fun `a rejected dot is the scheme's muted grey in every scheme`() {
        schemes.forEach { scheme ->
            assertEquals(scheme.onSurfaceVariant, ChartPalette.dot(scheme, accepted = false))
        }
    }

    @Test
    fun `a rejected dot stays visible on the card in every scheme`() {
        schemes.forEach { scheme ->
            val ratio = ChartPalette.contrast(
                ChartPalette.dot(scheme, accepted = false),
                scheme.surfaceContainer,
            )
            assertTrue("grey dot contrast $ratio", ratio >= 3.0)
        }
    }

    @Test
    fun `measured and rejected dots are never the same colour`() {
        schemes.forEach { scheme ->
            assertNotEquals(
                ChartPalette.dot(scheme, accepted = true),
                ChartPalette.dot(scheme, accepted = false),
            )
        }
    }

    @Test
    fun `a quiet day tick stays visible on the card in every scheme`() {
        schemes.forEach { scheme ->
            val ratio = ChartPalette.contrast(ChartPalette.emptyTick(scheme), scheme.surfaceContainer)
            assertTrue("tick contrast $ratio", ratio >= 1.2)
        }
    }

    @Test
    fun `contrast is symmetric and one for a colour against itself`() {
        assertEquals(1.0, ChartPalette.contrast(Color.White, Color.White), 1e-9)
        assertEquals(
            ChartPalette.contrast(Color.White, Color.Black),
            ChartPalette.contrast(Color.Black, Color.White),
            1e-9,
        )
        assertEquals(21.0, ChartPalette.contrast(Color.White, Color.Black), 0.1)
    }
}
