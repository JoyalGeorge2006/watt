package com.joyalgeorge.watt.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.graphics.Color

/**
 * The AMOLED variant of the dark scheme: true black behind the pages so the panel switches those
 * pixels off, near-black containers so cards still separate from the background, and the same amber
 * accent as [WattDark]. Every text pair clears 8:1 contrast; ThemeSchemeTest holds that line.
 */
val WattAmoled = darkColorScheme(
    primary = Color(0xFFFFCF70),
    onPrimary = Color(0xFF2A2000),
    primaryContainer = Color(0xFF4B3A00),
    onPrimaryContainer = Color(0xFFFFE7B0),
    secondary = Color(0xFFD8C58C),
    onSecondary = Color(0xFF2A2000),
    secondaryContainer = Color(0xFF2A2519),
    onSecondaryContainer = Color(0xFFF4E4B8),
    tertiary = Color(0xFFB9CDB4),
    onTertiary = Color(0xFF1A2A18),
    background = Color(0xFF000000),
    onBackground = Color(0xFFF2EEE1),
    surface = Color(0xFF000000),
    onSurface = Color(0xFFF2EEE1),
    surfaceVariant = Color(0xFF141310),
    onSurfaceVariant = Color(0xFFC4BDAC),
    surfaceContainerLowest = Color(0xFF000000),
    surfaceContainerLow = Color(0xFF0A0A0A),
    surfaceContainer = Color(0xFF101010),
    surfaceContainerHigh = Color(0xFF171717),
    surfaceContainerHighest = Color(0xFF1F1F1F),
    outline = Color(0xFF6A6455),
    outlineVariant = Color(0xFF2E2B24),
    error = Color(0xFFF0B4AE),
    onError = Color(0xFF3B0906),
)
