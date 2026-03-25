package com.cricketcards.ui.components

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cricketcards.multiplayer.EmoteMessage
import com.cricketcards.multiplayer.GameEmote
import com.cricketcards.ui.theme.GoldAccent

/**
 * Emote bar for multiplayer - shows quick emote buttons and recent emotes.
 */
@Composable
fun EmoteBar(
    recentEmotes: List<EmoteMessage>,
    onSendEmote: (GameEmote) -> Unit,
    modifier: Modifier = Modifier
) {
    var showEmotePicker by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxWidth()) {
        // Recent emotes display (floating bubbles)
        AnimatedVisibility(visible = recentEmotes.isNotEmpty()) {
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                reverseLayout = true
            ) {
                items(recentEmotes.take(5)) { msg ->
                    EmoteBubble(msg)
                }
            }
        }

        // Toggle button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.End
        ) {
            IconButton(
                onClick = { showEmotePicker = !showEmotePicker },
                modifier = Modifier
                    .size(40.dp)
                    .background(
                        Color(0xFF0E1A2B).copy(alpha = 0.8f),
                        CircleShape
                    )
            ) {
                Icon(
                    Icons.Default.EmojiEmotions,
                    "Emotes",
                    tint = if (showEmotePicker) GoldAccent else Color(0xFF78909C),
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        // Emote picker
        AnimatedVisibility(
            visible = showEmotePicker,
            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color(0xFF0E1A2B).copy(alpha = 0.9f),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Row(
                    modifier = Modifier.padding(8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    GameEmote.entries.forEach { emote ->
                        Surface(
                            onClick = {
                                onSendEmote(emote)
                                showEmotePicker = false
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFF1A2A3A)
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(emote.emoji, fontSize = 22.sp)
                                Text(
                                    emote.label,
                                    fontSize = 8.sp,
                                    color = Color(0xFF78909C)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmoteBubble(msg: EmoteMessage) {
    val bounceAnim = remember { Animatable(0.5f) }
    LaunchedEffect(msg.timestamp) {
        bounceAnim.animateTo(
            1f,
            animationSpec = spring(dampingRatio = 0.4f, stiffness = 400f)
        )
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color(0xFF0E1A2B).copy(alpha = 0.8f),
        modifier = Modifier.scale(bounceAnim.value)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(msg.emote.emoji, fontSize = 18.sp)
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                msg.playerName,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF90A4AE)
            )
        }
    }
}

/**
 * Player ready indicator with pulse animation.
 */
@Composable
fun PlayerReadyIndicator(
    isReady: Boolean,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "ready")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = if (isReady) 1.2f else 1f,
        animationSpec = infiniteRepeatable(
            tween(800, easing = EaseInOutSine),
            RepeatMode.Reverse
        ),
        label = "readyPulse"
    )
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.6f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            tween(800, easing = EaseInOutSine),
            RepeatMode.Reverse
        ),
        label = "readyAlpha"
    )

    Box(
        modifier = modifier
            .size(12.dp)
            .scale(if (isReady) pulseScale else 1f)
            .background(
                color = if (isReady) Color(0xFF43A047).copy(alpha = pulseAlpha)
                else Color(0xFF546E7A).copy(alpha = 0.5f),
                shape = CircleShape
            )
    )
}
