package com.cricketcards.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cricketcards.data.SettingsManager
import com.cricketcards.ui.theme.*

/**
 * Match history format: "result|playerScore|opponentScore|format|difficulty|date"
 * e.g. "WIN|7|3|ODI|MEDIUM|2026-03-25"
 */
@Composable
fun MatchHistoryScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val settings = remember { SettingsManager.getInstance(context) }
    val history = remember { settings.getMatchHistory() }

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
        Column(modifier = Modifier.fillMaxSize()) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.Default.ArrowBack, "Back", tint = Color(0xFF607D8B))
                }
                Text(
                    "MATCH HISTORY",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = GoldAccent,
                    letterSpacing = 3.sp
                )
                Spacer(modifier = Modifier.width(48.dp))
            }

            if (history.isEmpty()) {
                // Empty state
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Default.History,
                            null,
                            modifier = Modifier.size(64.dp),
                            tint = Color(0xFF37474F)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            "No matches played yet",
                            fontSize = 16.sp,
                            color = Color(0xFF546E7A),
                            textAlign = TextAlign.Center
                        )
                        Text(
                            "Play a game to see your history here!",
                            fontSize = 13.sp,
                            color = Color(0xFF37474F),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                // Stats summary
                val wins = history.count { it.startsWith("WIN") }
                val losses = history.count { it.startsWith("LOSS") }
                val draws = history.count { it.startsWith("DRAW") }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFF0E1A2B).copy(alpha = 0.7f),
                    border = BorderStroke(1.dp, Color(0xFF2A3A4A)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatSummaryChip("Played", "${history.size}", Color(0xFF90A4AE))
                        StatSummaryChip("Wins", "$wins", Color(0xFF43A047))
                        StatSummaryChip("Losses", "$losses", Color(0xFFE53935))
                        StatSummaryChip("Draws", "$draws", Color(0xFFFFA726))
                    }
                }

                // Match list
                LazyColumn(
                    modifier = Modifier.padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(vertical = 12.dp)
                ) {
                    itemsIndexed(history) { index, raw ->
                        MatchHistoryItem(raw, index + 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun StatSummaryChip(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = color)
        Text(label, fontSize = 10.sp, color = Color(0xFF78909C))
    }
}

@Composable
private fun MatchHistoryItem(raw: String, matchNumber: Int) {
    val parts = raw.split("|")
    val result = parts.getOrElse(0) { "?" }
    val playerScore = parts.getOrElse(1) { "0" }
    val opponentScore = parts.getOrElse(2) { "0" }
    val format = parts.getOrElse(3) { "?" }
    val difficulty = parts.getOrElse(4) { "?" }
    val date = parts.getOrElse(5) { "" }

    val (resultColor, resultIcon) = when (result) {
        "WIN" -> Color(0xFF43A047) to Icons.Default.EmojiEvents
        "LOSS" -> Color(0xFFE53935) to Icons.Default.SentimentDissatisfied
        "DRAW" -> Color(0xFFFFA726) to Icons.Default.Balance
        else -> Color(0xFF78909C) to Icons.Default.Info
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFF0E1A2B).copy(alpha = 0.6f),
        border = BorderStroke(1.dp, resultColor.copy(alpha = 0.3f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Match number
            Text(
                "#$matchNumber",
                fontSize = 11.sp,
                color = Color(0xFF546E7A),
                modifier = Modifier.width(32.dp)
            )

            // Result icon
            Icon(
                resultIcon,
                null,
                modifier = Modifier.size(28.dp),
                tint = resultColor
            )

            Spacer(modifier = Modifier.width(12.dp))

            // Score and details
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    result,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = resultColor
                )
                Text(
                    "$format • $difficulty",
                    fontSize = 11.sp,
                    color = Color(0xFF78909C)
                )
            }

            // Score
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    "$playerScore - $opponentScore",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White
                )
                if (date.isNotEmpty()) {
                    Text(
                        date,
                        fontSize = 9.sp,
                        color = Color(0xFF546E7A)
                    )
                }
            }
        }
    }
}
