package com.cricketcards.ui.theme

import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.cricketcards.data.SettingsManager

/**
 * Composable locals for app-wide settings access.
 * Use these in any composable to get current theme, font scale, etc.
 */

val LocalAppTheme = staticCompositionLocalOf { DarkThemeColors }
val LocalFontScale = staticCompositionLocalOf { 1.0f }
val LocalHighContrast = staticCompositionLocalOf { false }
val LocalColorBlindMode = staticCompositionLocalOf { false }

/**
 * Wraps content with all app settings providers.
 * Place this at the top of the composable tree.
 */
@Composable
fun AppSettingsProvider(content: @Composable () -> Unit) {
    val context = LocalContext.current
    val settings = remember { SettingsManager.getInstance(context) }

    val themeId by settings.themeId.collectAsState()
    val fontScale by settings.fontScale.collectAsState()
    val highContrast by settings.highContrast.collectAsState()
    val colorBlindMode by settings.colorBlindMode.collectAsState()

    val themeColors = getAppThemeColors(themeId)

    CompositionLocalProvider(
        LocalAppTheme provides themeColors,
        LocalFontScale provides fontScale,
        LocalHighContrast provides highContrast,
        LocalColorBlindMode provides colorBlindMode,
        content = content
    )
}

/** Get the background gradient brush for the current theme */
@Composable
fun appBackgroundBrush(): Brush {
    val theme = LocalAppTheme.current
    return Brush.verticalGradient(
        listOf(
            theme.backgroundTop,
            theme.backgroundMid,
            theme.backgroundBottom,
            theme.backgroundExtra
        )
    )
}

/** Scale a font size by the user's font scale setting */
@Composable
fun scaledSp(baseSp: Float): TextUnit {
    val scale = LocalFontScale.current
    return (baseSp * scale).sp
}

/** Get text color adjusted for high contrast */
@Composable
fun adjustedTextColor(normalColor: Color, highContrastColor: Color = Color.White): Color {
    val hc = LocalHighContrast.current
    return if (hc) highContrastColor else normalColor
}

/** Get border color adjusted for high contrast */
@Composable
fun adjustedBorderColor(normalColor: Color, highContrastColor: Color = GoldAccent.copy(alpha = 0.6f)): Color {
    val hc = LocalHighContrast.current
    return if (hc) highContrastColor else normalColor
}

/**
 * Color-blind friendly win/loss colors.
 * Uses Blue for win and Orange for loss instead of Green/Red.
 */
@Composable
fun winColor(): Color {
    val cb = LocalColorBlindMode.current
    return if (cb) Color(0xFF2196F3) else Color(0xFF43A047) // Blue vs Green
}

@Composable
fun lossColor(): Color {
    val cb = LocalColorBlindMode.current
    return if (cb) Color(0xFFFF9800) else Color(0xFFE53935) // Orange vs Red
}
