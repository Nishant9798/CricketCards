package com.cricketcards.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cricketcards.ui.theme.*

/**
 * Animated stat comparison bar showing player vs opponent values visually.
 */
@Composable
fun StatComparisonBar(
    statName: String,
    playerValue: Double,
    opponentValue: Double,
    lowerIsBetter: Boolean = false,
    modifier: Modifier = Modifier
) {
    val maxVal = maxOf(playerValue, opponentValue, 1.0)
    val playerFraction = (playerValue / maxVal).toFloat().coerceIn(0.05f, 1f)
    val opponentFraction = (opponentValue / maxVal).toFloat().coerceIn(0.05f, 1f)

    val playerWins = if (lowerIsBetter) {
        when {
            playerValue == 0.0 && opponentValue == 0.0 -> false
            playerValue == 0.0 -> false
            opponentValue == 0.0 -> true
            else -> playerValue < opponentValue
        }
    } else {
        playerValue > opponentValue
    }

    // Animate bar widths
    val animPlayerFraction by animateFloatAsState(
        targetValue = playerFraction,
        animationSpec = tween(800, easing = FastOutSlowInEasing),
        label = "playerBar"
    )
    val animOpponentFraction by animateFloatAsState(
        targetValue = opponentFraction,
        animationSpec = tween(800, delayMillis = 200, easing = FastOutSlowInEasing),
        label = "opponentBar"
    )

    Column(modifier = modifier.padding(vertical = 4.dp)) {
        // Stat name
        Text(
            statName,
            fontSize = 10.sp,
            color = Color(0xFF78909C),
            letterSpacing = 1.sp
        )
        Spacer(modifier = Modifier.height(3.dp))

        // Player bar
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                formatValue(playerValue),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = if (playerWins) GoldAccent else Color(0xFF90A4AE),
                modifier = Modifier.width(42.dp)
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0xFF1A2A3A))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(animPlayerFraction)
                        .clip(RoundedCornerShape(4.dp))
                        .background(
                            Brush.horizontalGradient(
                                if (playerWins) listOf(CricketGreen, CricketGreenLight)
                                else listOf(Color(0xFF37474F), Color(0xFF546E7A))
                            )
                        )
                )
            }
        }

        Spacer(modifier = Modifier.height(2.dp))

        // Opponent bar
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                formatValue(opponentValue),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = if (!playerWins) GoldAccent else Color(0xFF90A4AE),
                modifier = Modifier.width(42.dp)
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0xFF1A2A3A))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(animOpponentFraction)
                        .clip(RoundedCornerShape(4.dp))
                        .background(
                            Brush.horizontalGradient(
                                if (!playerWins) listOf(Color(0xFFC62828), Color(0xFFEF5350))
                                else listOf(Color(0xFF37474F), Color(0xFF546E7A))
                            )
                        )
                )
            }
        }
    }
}

private fun formatValue(value: Double): String {
    return if (value == value.toLong().toDouble()) "${value.toLong()}"
    else "%.1f".format(value)
}
