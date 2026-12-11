package com.joyalgeorge.watt.ui.theme

import com.joyalgeorge.watt.data.ThemeChoice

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

/**
 * The palette an overlay draws with. The scheme the app has published wins, so an overlay follows the
 * same colours as the screens, a wallpaper-derived scheme included. Only before the app has drawn
 * anything in this process - the service restarted from boot, say - does it fall back to Amber for
 * the system's light or dark setting.
 */
fun resolvedOverlayPalette(current: ColorScheme?, dark: Boolean): OverlayPalette =
    if (current != null) overlayPalette(current) else amberPalette(dark)

/**
 * The same resolution, but the fallback follows the user's theme choice rather than the system's
 * light or dark setting, so a service restarted from boot comes back in AMOLED or Amber as chosen.
 */
fun resolvedOverlayPalette(
    current: ColorScheme?,
    theme: ThemeChoice,
    systemDark: Boolean,
): OverlayPalette =
    if (current != null) overlayPalette(current) else overlayPalette(schemeForChoice(theme, systemDark))
