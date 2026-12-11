package com.joyalgeorge.watt.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.toArgb

/**
 * The colours an overlay chip draws with. They come from the app's current scheme, so an overlay
 * follows the same dynamic or Amber palette as every screen instead of carrying its own colours.
 */
data class OverlayPalette(
    val container: Int,
    val content: Int,
    val muted: Int,
    val accent: Int,
    val outline: Int,
)

fun overlayPalette(scheme: ColorScheme): OverlayPalette = OverlayPalette(
    // Opaque on purpose: an overlay sits over another app's content, so legibility cannot depend on it.
    container = scheme.surfaceContainerHigh.toArgb(),
    content = scheme.onSurface.toArgb(),
    muted = scheme.onSurfaceVariant.toArgb(),
    accent = scheme.primary.toArgb(),
    outline = scheme.outlineVariant.toArgb(),
)

/** The Amber schemes Watt ships with, for the service that draws without a Compose context. */
fun amberPalette(dark: Boolean): OverlayPalette = overlayPalette(if (dark) WattDark else WattLight)
