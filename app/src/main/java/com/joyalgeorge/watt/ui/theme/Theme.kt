package com.joyalgeorge.watt.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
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

@Composable
fun WattTheme(theme: ThemeChoice, content: @Composable () -> Unit) {
    val dark = when (theme) {
        ThemeChoice.SYSTEM -> androidx.compose.foundation.isSystemInDarkTheme()
        ThemeChoice.DARK -> true
        ThemeChoice.LIGHT -> false
    }
    val colors = if (dark) WattDark else WattLight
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
    CompositionLocalProvider {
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
