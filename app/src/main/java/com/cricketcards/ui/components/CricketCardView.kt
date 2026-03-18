package com.cricketcards.ui.components

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.cricketcards.data.model.*
import com.cricketcards.ui.theme.*

@Composable
fun CricketCardView(
    card: CricketCard,
    modifier: Modifier = Modifier,
    isRevealed: Boolean = true,
    selectedStat: StatCategory? = null,
    isWinningStat: Boolean = false,
    onStatClick: ((StatCategory) -> Unit)? = null
) {
    val rarity = card.rarity()
    val rarityColor = Color(rarity.color)

    BoxWithConstraints(modifier = modifier) {
        val compact = maxWidth < 200.dp

        Card(
            modifier = Modifier
                .then(if (!compact) Modifier.width(320.dp) else Modifier.fillMaxWidth())
                .border(
                    width = if (compact) 2.dp else 3.dp,
                    brush = Brush.linearGradient(listOf(rarityColor, rarityColor.copy(alpha = 0.5f), rarityColor)),
                    shape = RoundedCornerShape(if (compact) 14.dp else 20.dp)
                ),
            shape = RoundedCornerShape(if (compact) 14.dp else 20.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF0A1628)),
            elevation = CardDefaults.cardElevation(defaultElevation = if (compact) 6.dp else 12.dp)
        ) {
            if (!isRevealed) {
                CardBack(rarityColor, compact)
            } else {
                Column(modifier = Modifier.fillMaxWidth()) {
                    CardHeader(card, rarityColor, rarity, compact)
                    PlayerImage(card, compact)
                    PlayerInfo(card, compact)
                    StatsGrid(card, selectedStat, isWinningStat, onStatClick, compact)
                }
            }
        }
    }
}

@Composable
private fun CardBack(rarityColor: Color, compact: Boolean = false) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(if (compact) 200.dp else 480.dp)
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF0A1628), Color(0xFF162544), Color(0xFF0A1628))
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = Icons.Default.SportsCricket,
                contentDescription = null,
                modifier = Modifier.size(if (compact) 40.dp else 80.dp),
                tint = rarityColor.copy(alpha = 0.6f)
            )
            Spacer(modifier = Modifier.height(if (compact) 4.dp else 8.dp))
            Text(
                "CRICKET CARDS",
                fontSize = if (compact) 12.sp else 20.sp,
                fontWeight = FontWeight.Bold,
                color = rarityColor.copy(alpha = 0.7f),
                letterSpacing = if (compact) 2.sp else 4.sp
            )
        }
    }
}

@Composable
private fun CardHeader(card: CricketCard, rarityColor: Color, rarity: CardRarity, compact: Boolean = false) {
    if (compact) {
        // Compact layout: name on top spanning full width, rating + country below
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        listOf(rarityColor.copy(alpha = 0.3f), Color.Transparent, rarityColor.copy(alpha = 0.3f))
                    )
                )
                .padding(8.dp)
        ) {
            Text(
                text = card.name,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 2,
                lineHeight = 15.sp,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = card.country,
                        fontSize = 10.sp,
                        color = Color(0xFFB0BEC5)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = rarity.display,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        color = rarityColor,
                        modifier = Modifier
                            .background(rarityColor.copy(alpha = 0.15f), RoundedCornerShape(4.dp))
                            .padding(horizontal = 4.dp, vertical = 1.dp)
                    )
                }
                // Rating badge small
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .background(
                            Brush.radialGradient(listOf(rarityColor, rarityColor.copy(alpha = 0.6f))),
                            CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "${card.rating}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (rarityColor == GoldColor || rarityColor == DiamondColor) Color.Black else Color.White
                    )
                }
            }
        }
    } else {
        // Full-size layout
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        listOf(rarityColor.copy(alpha = 0.3f), Color.Transparent, rarityColor.copy(alpha = 0.3f))
                    )
                )
                .padding(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = card.name,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = card.country,
                            fontSize = 12.sp,
                            color = Color(0xFFB0BEC5)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = rarity.display,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = rarityColor,
                            modifier = Modifier
                                .background(rarityColor.copy(alpha = 0.15f), RoundedCornerShape(4.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                // Rating badge
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .background(
                            Brush.radialGradient(listOf(rarityColor, rarityColor.copy(alpha = 0.6f))),
                            CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "${card.rating}",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (rarityColor == GoldColor || rarityColor == DiamondColor) Color.Black else Color.White
                    )
                }
            }
        }
    }
}

@Composable
private fun PlayerImage(card: CricketCard, compact: Boolean = false) {
    val imageSize = if (compact) 64.dp else 140.dp
    val borderWidth = if (compact) 2.dp else 3.dp
    val rarityColor = Color(card.rarity().color)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(if (compact) 80.dp else 160.dp)
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF0D1B2A), Color(0xFF1B2838))
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        var imageLoadFailed by remember { mutableStateOf(false) }

        if (!imageLoadFailed && card.imageUrl.isNotEmpty()) {
            AsyncImage(
                model = card.imageUrl,
                contentDescription = card.name,
                modifier = Modifier
                    .size(imageSize)
                    .clip(CircleShape)
                    .border(borderWidth, rarityColor.copy(alpha = 0.5f), CircleShape),
                contentScale = ContentScale.Crop,
                onError = { imageLoadFailed = true }
            )
        }

        if (imageLoadFailed || card.imageUrl.isEmpty()) {
            // Fallback: player initials + role icon
            Box(
                modifier = Modifier
                    .size(imageSize)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            listOf(Color(0xFF1B2838), Color(0xFF0D1B2A))
                        )
                    )
                    .border(borderWidth, rarityColor.copy(alpha = 0.5f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    val initials = card.name.split(" ")
                        .filter { it.isNotEmpty() }
                        .take(2)
                        .joinToString("") { it.first().uppercase() }
                    Text(
                        text = initials,
                        fontSize = if (compact) 18.sp else 36.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = rarityColor.copy(alpha = 0.8f)
                    )
                    val roleIcon = when (card.role) {
                        PlayerRole.BATSMAN -> Icons.Default.SportsCricket
                        PlayerRole.BOWLER -> Icons.Default.SportsCricket
                        PlayerRole.ALL_ROUNDER -> Icons.Default.Star
                        PlayerRole.WICKET_KEEPER -> Icons.Default.Shield
                    }
                    Icon(
                        roleIcon, null,
                        modifier = Modifier.size(if (compact) 14.dp else 24.dp),
                        tint = Color(0xFF546E7A)
                    )
                }
            }
        }

        // Country flag overlay (bottom-right of image)
        val flag = countryFlag(card.country)
        if (flag.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .size(imageSize)
                    .padding(if (compact) 2.dp else 4.dp),
                contentAlignment = Alignment.BottomEnd
            ) {
                Text(
                    text = flag,
                    fontSize = if (compact) 14.sp else 22.sp,
                    modifier = Modifier
                        .background(Color(0xFF0A1628).copy(alpha = 0.7f), CircleShape)
                        .padding(if (compact) 2.dp else 3.dp)
                )
            }
        }
    }
}

private fun countryFlag(country: String): String {
    return when (country.lowercase()) {
        "india" -> "\uD83C\uDDEE\uD83C\uDDF3"
        "australia" -> "\uD83C\uDDE6\uD83C\uDDFA"
        "england" -> "\uD83C\uDFF4\uDB40\uDC67\uDB40\uDC62\uDB40\uDC65\uDB40\uDC6E\uDB40\uDC67\uDB40\uDC7F"
        "south africa" -> "\uD83C\uDDFF\uD83C\uDDE6"
        "pakistan" -> "\uD83C\uDDF5\uD83C\uDDF0"
        "new zealand" -> "\uD83C\uDDF3\uD83C\uDDFF"
        "sri lanka" -> "\uD83C\uDDF1\uD83C\uDDF0"
        "west indies" -> "\uD83C\uDDF9\uD83C\uDDF9"
        "bangladesh" -> "\uD83C\uDDE7\uD83C\uDDE9"
        "afghanistan" -> "\uD83C\uDDE6\uD83C\uDDEB"
        "zimbabwe" -> "\uD83C\uDDFF\uD83C\uDDFC"
        "ireland" -> "\uD83C\uDDEE\uD83C\uDDEA"
        else -> ""
    }
}

@Composable
private fun PlayerInfo(card: CricketCard, compact: Boolean = false) {
    if (compact) {
        // Single row, more condensed
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF0D1B2A).copy(alpha = 0.8f))
                .padding(horizontal = 6.dp, vertical = 3.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            InfoChip(label = "Role", value = card.role.display, small = true)
            InfoChip(label = "Bat", value = card.battingStyle.take(6), small = true)
        }
    } else {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF0D1B2A).copy(alpha = 0.8f))
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            InfoChip(label = "Role", value = card.role.display)
            InfoChip(label = "Bat", value = card.battingStyle.take(10))
            InfoChip(label = "Bowl", value = card.bowlingStyle.take(12))
        }
    }
}

@Composable
private fun InfoChip(label: String, value: String, small: Boolean = false) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, fontSize = if (small) 7.sp else 9.sp, color = Color(0xFF78909C))
        Text(
            value,
            fontSize = if (small) 8.sp else 10.sp,
            fontWeight = FontWeight.Medium,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun StatsGrid(
    card: CricketCard,
    selectedStat: StatCategory?,
    isWinningStat: Boolean,
    onStatClick: ((StatCategory) -> Unit)?,
    compact: Boolean = false
) {
    val statPairs = listOf(
        StatCategory.MATCHES to formatStat(card.stats.matches),
        StatCategory.RUNS to formatStat(card.stats.runs),
        StatCategory.BATTING_AVG to formatDouble(card.stats.battingAverage),
        StatCategory.STRIKE_RATE to formatDouble(card.stats.strikeRate),
        StatCategory.HUNDREDS to formatStat(card.stats.hundreds),
        StatCategory.FIFTIES to formatStat(card.stats.fifties),
        StatCategory.WICKETS to formatStat(card.stats.wickets),
        StatCategory.BOWLING_AVG to formatDouble(card.stats.bowlingAverage),
        StatCategory.ECONOMY to formatDouble(card.stats.economy),
        StatCategory.CATCHES to formatStat(card.stats.catches),
        StatCategory.HIGHEST_SCORE to formatStat(card.stats.highestScore)
    )

    val chunkSize = if (compact) 2 else 3

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(if (compact) 4.dp else 8.dp)
    ) {
        statPairs.chunked(chunkSize).forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(if (compact) 2.dp else 4.dp)
            ) {
                row.forEach { (stat, value) ->
                    val isSelected = selectedStat == stat
                    val bgColor = when {
                        isSelected && isWinningStat -> Color(0xFF2E7D32)
                        isSelected && !isWinningStat -> Color(0xFFC62828)
                        else -> Color(0xFF1A2332)
                    }

                    Surface(
                        onClick = { onStatClick?.invoke(stat) },
                        modifier = Modifier
                            .weight(1f)
                            .padding(vertical = if (compact) 1.dp else 2.dp),
                        shape = RoundedCornerShape(if (compact) 6.dp else 8.dp),
                        color = bgColor,
                        enabled = onStatClick != null
                    ) {
                        Column(
                            modifier = Modifier.padding(
                                vertical = if (compact) 2.dp else 4.dp,
                                horizontal = if (compact) 2.dp else 4.dp
                            ),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                stat.display,
                                fontSize = if (compact) 6.sp else 8.sp,
                                color = Color(0xFF90A4AE),
                                textAlign = TextAlign.Center,
                                maxLines = 1
                            )
                            Text(
                                value,
                                fontSize = if (compact) 10.sp else 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) Color.White else GoldAccent,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
                // Fill remaining slots
                repeat(chunkSize - row.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

private fun formatStat(value: Int): String = value.toString()
private fun formatDouble(value: Double): String = if (value == 0.0) "-" else "%.2f".format(value)
