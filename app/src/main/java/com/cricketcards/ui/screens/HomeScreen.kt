package com.cricketcards.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cricketcards.data.model.Difficulty
import com.cricketcards.data.model.GameFormat
import com.cricketcards.ui.theme.*

@Composable
fun HomeScreen(
    onPlayGame: (GameFormat, Difficulty) -> Unit,
    onMultiplayer: (GameFormat) -> Unit = {},
    onTournament: (GameFormat, Difficulty) -> Unit = { _, _ -> },
    onSettings: () -> Unit = {},
    onMatchHistory: () -> Unit = {},
    onClub: () -> Unit = {}
) {
    var selectedFormat by remember { mutableStateOf(GameFormat.ODI) }
    var selectedDifficulty by remember { mutableStateOf(Difficulty.MEDIUM) }

    // Animations
    val infiniteTransition = rememberInfiniteTransition(label = "home")
    val glowPulse by infiniteTransition.animateFloat(
        initialValue = 0.4f, targetValue = 0.9f,
        animationSpec = infiniteRepeatable(tween(2400, easing = EaseInOutSine), RepeatMode.Reverse),
        label = "glow"
    )
    val iconRotate by infiniteTransition.animateFloat(
        initialValue = -6f, targetValue = 6f,
        animationSpec = infiniteRepeatable(tween(3000, easing = EaseInOutSine), RepeatMode.Reverse),
        label = "rotate"
    )
    val orb1Y by infiniteTransition.animateFloat(
        initialValue = 0f, targetValue = 20f,
        animationSpec = infiniteRepeatable(tween(4000, easing = EaseInOutSine), RepeatMode.Reverse),
        label = "orb1"
    )
    val orb2Y by infiniteTransition.animateFloat(
        initialValue = 10f, targetValue = -15f,
        animationSpec = infiniteRepeatable(tween(3200, easing = EaseInOutSine), RepeatMode.Reverse),
        label = "orb2"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFF030B0F),
                        Color(0xFF071A12),
                        Color(0xFF0A1628),
                        Color(0xFF06101C)
                    )
                )
            )
    ) {
        // Floating ambient orbs (background decoration)
        Box(
            modifier = Modifier
                .size(220.dp)
                .offset(x = (-40).dp, y = (120 + orb1Y).dp)
                .blur(80.dp)
                .alpha(0.15f)
                .background(Color(0xFF1B5E20), CircleShape)
        )
        Box(
            modifier = Modifier
                .size(180.dp)
                .align(Alignment.TopEnd)
                .offset(x = 50.dp, y = (80 + orb2Y).dp)
                .blur(70.dp)
                .alpha(0.12f)
                .background(GoldAccent, CircleShape)
        )
        Box(
            modifier = Modifier
                .size(140.dp)
                .align(Alignment.BottomStart)
                .offset(x = 60.dp, y = (-60 + orb1Y).dp)
                .blur(60.dp)
                .alpha(0.08f)
                .background(Color(0xFF1565C0), CircleShape)
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Top action bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row {
                    IconButton(onClick = onMatchHistory) {
                        Icon(Icons.Default.History, "Match History", tint = Color(0xFF607D8B))
                    }
                    IconButton(onClick = onClub) {
                        Icon(Icons.Default.Groups, "Clubs", tint = Color(0xFF607D8B))
                    }
                }
                IconButton(onClick = onSettings) {
                    Icon(Icons.Default.Settings, "Settings", tint = Color(0xFF607D8B))
                }
            }

            Spacer(modifier = Modifier.weight(0.4f))

            // Glowing icon container
            Box(contentAlignment = Alignment.Center) {
                // Glow ring behind icon
                Box(
                    modifier = Modifier
                        .size(120.dp)
                        .blur(30.dp)
                        .alpha(glowPulse * 0.5f)
                        .background(
                            Brush.radialGradient(
                                listOf(GoldAccent.copy(alpha = 0.6f), Color.Transparent)
                            ),
                            CircleShape
                        )
                )
                // Outer ring
                Box(
                    modifier = Modifier
                        .size(100.dp)
                        .border(
                            width = 1.5.dp,
                            brush = Brush.sweepGradient(
                                listOf(
                                    GoldAccent.copy(alpha = glowPulse),
                                    Color.Transparent,
                                    GoldAccent.copy(alpha = glowPulse * 0.5f),
                                    Color.Transparent,
                                    GoldAccent.copy(alpha = glowPulse)
                                )
                            ),
                            shape = CircleShape
                        )
                )
                Icon(
                    imageVector = Icons.Default.SportsCricket,
                    contentDescription = null,
                    modifier = Modifier
                        .size(56.dp)
                        .rotate(iconRotate),
                    tint = GoldAccent
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Title
            Text(
                "CRICKET",
                fontSize = 46.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White,
                letterSpacing = 10.sp
            )
            Text(
                "CARDS",
                fontSize = 46.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 14.sp,
                color = GoldAccent
            )

            Spacer(modifier = Modifier.height(6.dp))

            // Decorative divider
            Box(
                modifier = Modifier
                    .width(160.dp)
                    .height(2.dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color.Transparent, GoldAccent.copy(alpha = 0.6f), Color.Transparent)
                        )
                    )
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                "TOP TRUMPS STYLE CRICKET GAME",
                fontSize = 11.sp,
                color = Color(0xFF5C7A8A),
                textAlign = TextAlign.Center,
                letterSpacing = 3.sp
            )

            Spacer(modifier = Modifier.weight(0.3f))

            // --- Format Selector ---
            Text(
                "SELECT FORMAT",
                fontSize = 10.sp,
                color = Color(0xFF5C7A8A),
                letterSpacing = 3.sp
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(0.82f),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                GameFormat.entries.forEach { format ->
                    val isSelected = selectedFormat == format
                    val bgColor = if (isSelected) {
                        when (format) {
                            GameFormat.ODI -> Color(0xFF1565C0)
                            GameFormat.IPL -> Color(0xFFD84315)
                        }
                    } else Color(0xFF0E1A2B).copy(alpha = 0.6f)
                    val borderColor = if (isSelected) {
                        when (format) {
                            GameFormat.ODI -> Color(0xFF42A5F5).copy(alpha = 0.6f)
                            GameFormat.IPL -> Color(0xFFFF8A65).copy(alpha = 0.6f)
                        }
                    } else Color(0xFF37474F).copy(alpha = 0.4f)

                    Surface(
                        onClick = { selectedFormat = format },
                        modifier = Modifier.weight(1f).height(52.dp),
                        shape = RoundedCornerShape(14.dp),
                        color = bgColor,
                        border = BorderStroke(1.dp, borderColor)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    format.display,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (isSelected) Color.White else Color(0xFF78909C),
                                    letterSpacing = 2.sp
                                )
                                Text(
                                    when (format) {
                                        GameFormat.ODI -> "International"
                                        GameFormat.IPL -> "Indian Premier League"
                                    },
                                    fontSize = 9.sp,
                                    color = if (isSelected) Color.White.copy(alpha = 0.7f) else Color(0xFF546E7A)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // --- Difficulty Selector ---
            Text(
                "DIFFICULTY",
                fontSize = 10.sp,
                color = Color(0xFF5C7A8A),
                letterSpacing = 3.sp
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(0.82f),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Difficulty.entries.forEach { difficulty ->
                    val isSelected = selectedDifficulty == difficulty
                    val (bgColor, borderColor, icon) = when (difficulty) {
                        Difficulty.EASY -> Triple(
                            if (isSelected) Color(0xFF2E7D32) else Color(0xFF0E1A2B).copy(alpha = 0.6f),
                            if (isSelected) Color(0xFF66BB6A).copy(alpha = 0.6f) else Color(0xFF37474F).copy(alpha = 0.4f),
                            Icons.Default.SentimentSatisfied
                        )
                        Difficulty.MEDIUM -> Triple(
                            if (isSelected) Color(0xFFE65100) else Color(0xFF0E1A2B).copy(alpha = 0.6f),
                            if (isSelected) Color(0xFFFF9800).copy(alpha = 0.6f) else Color(0xFF37474F).copy(alpha = 0.4f),
                            Icons.Default.SentimentNeutral
                        )
                        Difficulty.HARD -> Triple(
                            if (isSelected) Color(0xFFC62828) else Color(0xFF0E1A2B).copy(alpha = 0.6f),
                            if (isSelected) Color(0xFFEF5350).copy(alpha = 0.6f) else Color(0xFF37474F).copy(alpha = 0.4f),
                            Icons.Default.SentimentVeryDissatisfied
                        )
                    }

                    Surface(
                        onClick = { selectedDifficulty = difficulty },
                        modifier = Modifier.weight(1f).height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        color = bgColor,
                        border = BorderStroke(1.dp, borderColor)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    icon,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = if (isSelected) Color.White else Color(0xFF78909C)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    difficulty.display.uppercase(),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (isSelected) Color.White else Color(0xFF78909C),
                                    letterSpacing = 1.sp
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // --- Buttons Section ---

            // Play Game - gradient filled button
            Button(
                onClick = { onPlayGame(selectedFormat, selectedDifficulty) },
                modifier = Modifier
                    .fillMaxWidth(0.82f)
                    .height(62.dp),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                contentPadding = PaddingValues(0.dp),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xFF1B5E20), Color(0xFF2E7D32), Color(0xFF1B5E20))
                            ),
                            RoundedCornerShape(18.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(26.dp),
                            tint = Color.White
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            "PLAY GAME",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            letterSpacing = 2.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Tournament Mode - amber/gold themed button
            Button(
                onClick = { onTournament(selectedFormat, selectedDifficulty) },
                modifier = Modifier
                    .fillMaxWidth(0.82f)
                    .height(62.dp),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                contentPadding = PaddingValues(0.dp),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xFFB8860B), Color(0xFFDAA520), Color(0xFFB8860B))
                            ),
                            RoundedCornerShape(18.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.EmojiEvents,
                            contentDescription = null,
                            modifier = Modifier.size(26.dp),
                            tint = Color.White
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            "TOURNAMENT",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            letterSpacing = 2.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Multiplayer - glass outline button
            OutlinedButton(
                onClick = { onMultiplayer(selectedFormat) },
                modifier = Modifier
                    .fillMaxWidth(0.82f)
                    .height(62.dp),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = Color(0xFF0D1B2A).copy(alpha = 0.4f),
                    contentColor = GoldAccent
                ),
                border = BorderStroke(
                    1.5.dp,
                    Brush.horizontalGradient(
                        listOf(
                            GoldAccent.copy(alpha = 0.3f),
                            GoldAccent.copy(alpha = 0.8f),
                            GoldAccent.copy(alpha = 0.3f)
                        )
                    )
                )
            ) {
                Icon(Icons.Default.Wifi, contentDescription = null, modifier = Modifier.size(22.dp))
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    "MULTIPLAYER",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.sp
                )
            }

            Spacer(modifier = Modifier.weight(0.3f))

            // How to play - glass card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color(0xFF0E1A2B).copy(alpha = 0.5f),
                border = BorderStroke(
                    1.dp,
                    Brush.verticalGradient(
                        listOf(Color(0xFF2A3A4A).copy(alpha = 0.5f), Color.Transparent)
                    )
                )
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        "HOW TO PLAY",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = GoldAccent.copy(alpha = 0.7f),
                        letterSpacing = 3.sp
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        "Pick a stat from your card to compare\nagainst your opponent. Higher value wins!\nWin the most rounds to claim victory.",
                        fontSize = 12.sp,
                        color = Color(0xFF607D8B),
                        textAlign = TextAlign.Center,
                        lineHeight = 18.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}
