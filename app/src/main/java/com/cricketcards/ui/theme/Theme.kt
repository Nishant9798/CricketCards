package com.cricketcards.ui.theme

import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Cricket green theme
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
