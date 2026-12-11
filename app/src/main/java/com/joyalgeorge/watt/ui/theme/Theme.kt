package com.joyalgeorge.watt.ui.theme

import android.content.Context
import android.os.Build
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.joyalgeorge.watt.data.Appearance
import com.joyalgeorge.watt.data.ThemeChoice

private val Accent = Color(0xFFFFCF70)
private val AccentContainer = Color(0xFF4B3A00)
private val OnAccentContainer = Color(0xFFFFE7B0)

val WattDark = darkColorScheme(
    primary = Accent,
    onPrimary = Color(0xFF2A2000),
    primaryContainer = AccentContainer,
    onPrimaryContainer = OnAccentContainer,
    secondary = Color(0xFFD8C58C),
    onSecondary = Color(0xFF2A2000),
    secondaryContainer = Color(0xFF3A3423),
    onSecondaryContainer = Color(0xFFF4E4B8),
    tertiary = Color(0xFFB9CDB4),
    onTertiary = Color(0xFF22331F),
    background = Color(0xFF191813),
    onBackground = Color(0xFFF2EEE1),
    surface = Color(0xFF191813),
    onSurface = Color(0xFFF2EEE1),
    surfaceVariant = Color(0xFF2A2820),
    onSurfaceVariant = Color(0xFFCBC4B2),
    surfaceContainerLowest = Color(0xFF141310),
    surfaceContainerLow = Color(0xFF1F1E18),
    surfaceContainer = Color(0xFF25231C),
    surfaceContainerHigh = Color(0xFF2B2922),
    surfaceContainerHighest = Color(0xFF333027),
    outline = Color(0xFF6A6455),
    outlineVariant = Color(0xFF3B382E),
    error = Color(0xFFF0B4AE),
    onError = Color(0xFF3B0906),
)

val WattLight = lightColorScheme(
    primary = Color(0xFFB07B0A),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFFE3A0),
    onPrimaryContainer = Color(0xFF3A2C00),
    secondary = Color(0xFF6D5E2F),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFF6E7B6),
    onSecondaryContainer = Color(0xFF251B00),
    tertiary = Color(0xFF4C6449),
    onTertiary = Color(0xFFFFFFFF),
    background = Color(0xFFFCF8EE),
    onBackground = Color(0xFF1E1B13),
    surface = Color(0xFFFCF8EE),
    onSurface = Color(0xFF1E1B13),
    surfaceVariant = Color(0xFFEDE5D2),
    onSurfaceVariant = Color(0xFF4C4738),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF7F2E5),
    surfaceContainer = Color(0xFFF1EBDC),
    surfaceContainerHigh = Color(0xFFEBE5D6),
    surfaceContainerHighest = Color(0xFFE5DFD0),
    outline = Color(0xFF7D7666),
    outlineVariant = Color(0xFFD4CDBB),
    error = Color(0xFFB3261E),
    onError = Color(0xFFFFFFFF),
)

private val WattTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Medium,
        fontSize = 52.sp,
        lineHeight = 56.sp,
        letterSpacing = (-1).sp,
    ),
    displayMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Medium,
        fontSize = 40.sp,
        lineHeight = 44.sp,
        letterSpacing = (-0.5).sp,
    ),
    headlineLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Medium,
        fontSize = 36.sp,
        lineHeight = 40.sp,
        letterSpacing = (-0.5).sp,
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Medium,
        fontSize = 24.sp,
        lineHeight = 30.sp,
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Medium,
        fontSize = 22.sp,
        lineHeight = 28.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Medium,
        fontSize = 17.sp,
        lineHeight = 24.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Medium,
        fontSize = 15.sp,
        lineHeight = 20.sp,
    ),
)

/**
 * The colours that carry meaning rather than style: a good reading, a warm one, a hot one. They are
 * not taken from the wallpaper, because a green that means "fine" must stay green; they are picked
 * per brightness so they hold up on any wallpaper-derived surface.
 */
data class WattSemanticColors(
    val good: Color,
    val warn: Color,
    val hot: Color,
)

private val DarkSemantic = WattSemanticColors(
    good = Color(0xFF9BD48B),
    warn = Color(0xFFF2C463),
    hot = Color(0xFFEF8A7B),
)

private val LightSemantic = WattSemanticColors(
    good = Color(0xFF2E6B32),
    warn = Color(0xFF8A5300),
    hot = Color(0xFFB3261E),
)

val LocalWattColors = staticCompositionLocalOf { DarkSemantic }

fun semanticColorsFor(dark: Boolean): WattSemanticColors = if (dark) DarkSemantic else LightSemantic

/** A resolved palette and whether it came from the wallpaper. */
data class WattPalette(val scheme: ColorScheme, val dynamic: Boolean)

/** The fixed scheme a choice renders with, pure so the AMOLED slot can be tested without Compose. */
fun schemeForChoice(theme: ThemeChoice, systemDark: Boolean): ColorScheme = when (theme) {
    ThemeChoice.SYSTEM -> if (systemDark) WattDark else WattLight
    ThemeChoice.DARK -> WattDark
    ThemeChoice.LIGHT -> WattLight
    ThemeChoice.AMOLED -> WattAmoled
}

object WattThemes {

    /**
     * Material You on Android 12 and up when the user asked for dynamic colour, amber otherwise.
     * The dynamic call is wrapped because a device or a preview can refuse it, and a refusal must
     * fall back to the amber palette rather than crash the app.
     */
    fun schemeFor(context: Context, dark: Boolean, appearance: Appearance): WattPalette {
        if (appearance == Appearance.DYNAMIC && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val dynamic = runCatching {
                if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            }.getOrNull()
            if (dynamic != null) return WattPalette(dynamic, true)
        }
        return WattPalette(if (dark) WattDark else WattLight, false)
    }
}

@Composable
fun WattTheme(
    theme: ThemeChoice,
    appearance: Appearance = Appearance.DYNAMIC,
    content: @Composable () -> Unit,
) {
    val systemDark = androidx.compose.foundation.isSystemInDarkTheme()
    val dark = when (theme) {
        ThemeChoice.SYSTEM -> systemDark
        ThemeChoice.DARK -> true
        ThemeChoice.LIGHT -> false
        ThemeChoice.AMOLED -> true
    }
    val context = LocalContext.current
    val resolved = remember(dark, appearance, theme, context) {
        // AMOLED is a fixed choice, so it never takes the wallpaper colours.
        if (theme == ThemeChoice.AMOLED) {
            WattPalette(WattAmoled, false)
        } else {
            WattThemes.schemeFor(context, dark, appearance)
        }
    }
    val colors = resolved.scheme
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? android.app.Activity)?.window
            if (window != null) {
                window.statusBarColor = android.graphics.Color.TRANSPARENT
                window.navigationBarColor = android.graphics.Color.TRANSPARENT
            }
        }
    }
    CompositionLocalProvider(LocalWattColors provides semanticColorsFor(dark)) {
        MaterialTheme(colorScheme = colors, typography = WattTypography) {
            // Publish the scheme that is actually in effect, so anything drawing outside a
            // composition - the overlay service owns a window of its own - follows the same colours
            // as every screen, a wallpaper-derived scheme included.
            val active = MaterialTheme.colorScheme
            SideEffect { WattScheme.publish(active) }
            content()
        }
    }
}

/**
 * The colour scheme the app is drawing with right now. The overlay service draws in a window of its
 * own, outside any composition, so it reads the scheme here instead of keeping a second copy of the
 * app's colours that could drift from the screens.
 */
object WattScheme {
    @Volatile
    var current: ColorScheme? = null
        private set

    fun publish(scheme: ColorScheme) {
        current = scheme
    }
}
