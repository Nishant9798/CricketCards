package com.cricketcards.ui.theme

import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.cricketcards.data.SettingsManager

// Cricket green theme (base colors)
val CricketGreen = Color(0xFF1B5E20)
val CricketGreenLight = Color(0xFF4C8C4A)
val CricketGreenDark = Color(0xFF003300)
val GoldAccent = Color(0xFFFFD700)
val CreamWhite = Color(0xFFFFFDE7)
val DarkGreen = Color(0xFF0D2818)
val CardBackground = Color(0xFF1A237E)
val StatHighlight = Color(0xFFFF6F00)

// Card rarity colors
val BronzeColor = Color(0xFFCD7F32)
val SilverColor = Color(0xFFC0C0C0)
val GoldColor = Color(0xFFFFD700)
val DiamondColor = Color(0xFFB9F2FF)
val LegendaryColor = Color(0xFFFF4500)

// Theme background colors (used by screens)
data class AppThemeColors(
    val backgroundTop: Color,
    val backgroundMid: Color,
    val backgroundBottom: Color,
    val backgroundExtra: Color,
    val cardSurface: Color,
    val accentPrimary: Color
)

val DarkThemeColors = AppThemeColors(
    backgroundTop = Color(0xFF030B0F),
    backgroundMid = Color(0xFF071A12),
    backgroundBottom = Color(0xFF0A1628),
    backgroundExtra = Color(0xFF06101C),
    cardSurface = Color(0xFF0A1628),
    accentPrimary = CricketGreen
)

val GreenThemeColors = AppThemeColors(
    backgroundTop = Color(0xFF041A0E),
    backgroundMid = Color(0xFF0D2818),
    backgroundBottom = Color(0xFF0A2015),
    backgroundExtra = Color(0xFF071A0E),
    cardSurface = Color(0xFF0D2818),
    accentPrimary = Color(0xFF2E7D32)
)

val BlueThemeColors = AppThemeColors(
    backgroundTop = Color(0xFF030B1F),
    backgroundMid = Color(0xFF0D1B3C),
    backgroundBottom = Color(0xFF0A1628),
    backgroundExtra = Color(0xFF061228),
    cardSurface = Color(0xFF0D1B3C),
    accentPrimary = Color(0xFF1565C0)
)

val PurpleThemeColors = AppThemeColors(
    backgroundTop = Color(0xFF0D0520),
    backgroundMid = Color(0xFF1A0A2E),
    backgroundBottom = Color(0xFF150830),
    backgroundExtra = Color(0xFF0A0518),
    cardSurface = Color(0xFF1A0A2E),
    accentPrimary = Color(0xFF7B1FA2)
)

fun getAppThemeColors(themeId: String): AppThemeColors = when (themeId) {
    "green" -> GreenThemeColors
    "blue" -> BlueThemeColors
    "purple" -> PurpleThemeColors
    else -> DarkThemeColors
}

private val DarkColorScheme = darkColorScheme(
    primary = CricketGreen,
    onPrimary = Color.White,
    primaryContainer = CricketGreenLight,
    secondary = GoldAccent,
    onSecondary = Color.Black,
    background = DarkGreen,
    onBackground = Color.White,
    surface = Color(0xFF1C1C2E),
    onSurface = Color.White,
    surfaceVariant = Color(0xFF2A2A3E),
    onSurfaceVariant = Color(0xFFB0B0C0),
    error = Color(0xFFCF6679),
    onError = Color.Black,
)

@Composable
fun CricketCardsTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkColorScheme,
        typography = Typography(),
        content = content
    )
}
