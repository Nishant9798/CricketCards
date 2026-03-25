package com.cricketcards.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SportsCricket
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cricketcards.ui.theme.CricketGreen
import com.cricketcards.ui.theme.GoldAccent
import kotlinx.coroutines.delay

/**
 * 3D coin toss animation to decide who picks first.
 */
@Composable
fun TossAnimation(
    playerWonToss: Boolean,
    onTossComplete: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Animation phases: spinning → landing → showing result
    var phase by remember { mutableStateOf(0) } // 0=spinning, 1=landed, 2=result shown

    // Coin rotation (fast spin then slow down)
    val spinProgress = remember { Animatable(0f) }

    // Result scale bounce
    val resultScale = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        // Phase 0: Coin spins (3 seconds)
        spinProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(2500, easing = FastOutSlowInEasing)
        )

        // Phase 1: Coin lands
        phase = 1
        delay(400)

        // Phase 2: Show result
        phase = 2
        resultScale.animateTo(
            targetValue = 1f,
            animationSpec = spring(dampingRatio = 0.5f, stiffness = 300f)
        )

        // Wait then proceed
        delay(2000)
        onTossComplete()
    }

    // Calculate coin rotations (multiple full flips, slowing down)
    val totalFlips = 8f
    val currentRotation = spinProgress.value * totalFlips * 360f
    // The final side: if player won, show heads (0°), else tails (180°)
    val finalOffset = if (playerWonToss) 0f else 180f

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Spacer(modifier = Modifier.height(60.dp))

        // "TOSS" title
        Text(
            "COIN TOSS",
            fontSize = 28.sp,
            fontWeight = FontWeight.ExtraBold,
            color = GoldAccent,
            letterSpacing = 6.sp
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            "Who picks first?",
            fontSize = 14.sp,
            color = Color(0xFF78909C)
        )

        Spacer(modifier = Modifier.height(50.dp))

        // Coin
        Box(contentAlignment = Alignment.Center) {
            // Glow behind coin
            Box(
                modifier = Modifier
                    .size(180.dp)
                    .blur(40.dp)
                    .alpha(0.3f)
                    .background(GoldAccent, CircleShape)
            )

            // Shadow below
            Box(
                modifier = Modifier
                    .size(width = 140.dp, height = 20.dp)
                    .offset(y = 90.dp)
                    .blur(20.dp)
                    .alpha(0.3f)
                    .background(Color.Black, RoundedCornerShape(50))
            )

            // Coin body with 3D flip
            Box(
                modifier = Modifier
                    .size(140.dp)
                    .graphicsLayer {
                        rotationX = if (phase < 1) currentRotation else finalOffset
                        cameraDistance = 16f * density
                        // Slight Y tilt while spinning
                        if (phase < 1) {
                            rotationY = spinProgress.value * 15f
                            translationY = -kotlin.math.sin(spinProgress.value * Math.PI.toFloat()) * 200f
                        }
                    }
                    .background(
                        Brush.radialGradient(
                            listOf(
                                Color(0xFFFFE082),
                                GoldAccent,
                                Color(0xFFB8860B)
                            )
                        ),
                        CircleShape
                    )
                    .border(
                        width = 4.dp,
                        brush = Brush.sweepGradient(
                            listOf(
                                Color(0xFFFFE082),
                                Color(0xFFB8860B),
                                GoldAccent,
                                Color(0xFFB8860B),
                                Color(0xFFFFE082)
                            )
                        ),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                // Coin face
                val showingFront = if (phase < 1) {
                    ((currentRotation / 180f).toInt() % 2) == 0
                } else {
                    playerWonToss
                }

                if (showingFront) {
                    // Heads - Cricket bat
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Default.SportsCricket,
                            contentDescription = null,
                            modifier = Modifier.size(48.dp),
                            tint = Color(0xFF5D4037)
                        )
                        Text(
                            "BAT",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF5D4037),
                            letterSpacing = 2.sp
                        )
                    }
                } else {
                    // Tails - Ball
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            "⚾",
                            fontSize = 40.sp
                        )
                        Text(
                            "BALL",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF5D4037),
                            letterSpacing = 2.sp
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(50.dp))

        // Result text
        if (phase >= 2) {
            Box(
                modifier = Modifier.scale(resultScale.value),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        if (playerWonToss) "YOU WON THE TOSS!" else "CPU WON THE TOSS!",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (playerWonToss) GoldAccent else Color(0xFFEF9A9A),
                        letterSpacing = 2.sp,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        if (playerWonToss) "You pick the first stat!"
                        else "CPU will pick the first stat...",
                        fontSize = 14.sp,
                        color = Color(0xFF78909C),
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            // "Flipping..." text while spinning
            val dotCount = ((spinProgress.value * 10).toInt() % 4)
            Text(
                "Flipping" + ".".repeat(dotCount),
                fontSize = 16.sp,
                color = Color(0xFF78909C)
            )
        }

        Spacer(modifier = Modifier.height(40.dp))
    }
}
