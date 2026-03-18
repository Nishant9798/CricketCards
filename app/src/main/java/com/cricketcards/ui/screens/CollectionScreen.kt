package com.cricketcards.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.cricketcards.data.model.*
import com.cricketcards.ui.components.CricketCardView
import com.cricketcards.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CollectionScreen(
    cards: List<CricketCard>,
    onBack: () -> Unit
) {
    var selectedCard by remember { mutableStateOf<CricketCard?>(null) }
    var filterRole by remember { mutableStateOf<PlayerRole?>(null) }

    val filteredCards = if (filterRole != null) {
        cards.filter { it.role == filterRole }
    } else {
        cards
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF0D2818), Color(0xFF0A1628), Color(0xFF0D1B2A))
                )
            )
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top bar
            TopAppBar(
                title = {
                    Text("MY COLLECTION", fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFF0A1628),
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White
                ),
                actions = {
                    Text(
                        "${filteredCards.size} cards",
                        fontSize = 12.sp,
                        color = GoldAccent,
                        modifier = Modifier.padding(end = 16.dp)
                    )
                }
            )

            // Filter chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = filterRole == null,
                    onClick = { filterRole = null },
                    label = { Text("All", fontSize = 12.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = CricketGreen,
                        selectedLabelColor = Color.White
                    )
                )
                PlayerRole.entries.forEach { role ->
                    FilterChip(
                        selected = filterRole == role,
                        onClick = { filterRole = if (filterRole == role) null else role },
                        label = { Text(role.display, fontSize = 12.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CricketGreen,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }

            // Card grid
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                contentPadding = PaddingValues(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(filteredCards.sortedByDescending { it.rating }) { card ->
                    CardGridItem(card) { selectedCard = card }
                }
            }
        }

        // Card detail dialog
        selectedCard?.let { card ->
            Dialog(onDismissRequest = { selectedCard = null }) {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    CricketCardView(card = card)
                }
            }
        }
    }
}

@Composable
private fun CardGridItem(card: CricketCard, onClick: () -> Unit) {
    val rarity = card.rarity()
    val rarityColor = Color(rarity.color)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF0A1628)),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Rarity bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(rarityColor.copy(alpha = 0.3f), rarityColor, rarityColor.copy(alpha = 0.3f))
                        )
                    )
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Player image with fallback
            var imageLoadFailed by remember { mutableStateOf(false) }
            Box(
                modifier = Modifier.size(80.dp),
                contentAlignment = Alignment.Center
            ) {
                if (!imageLoadFailed && card.imageUrl.isNotEmpty()) {
                    AsyncImage(
                        model = card.imageUrl,
                        contentDescription = card.name,
                        modifier = Modifier
                            .size(80.dp)
                            .clip(CircleShape),
                        contentScale = ContentScale.Crop,
                        onError = { imageLoadFailed = true }
                    )
                }
                if (imageLoadFailed || card.imageUrl.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .size(80.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    listOf(Color(0xFF1B2838), Color(0xFF0D1B2A))
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        val initials = card.name.split(" ")
                            .filter { it.isNotEmpty() }
                            .take(2)
                            .joinToString("") { it.first().uppercase() }
                        Text(
                            text = initials,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = rarityColor.copy(alpha = 0.8f)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                card.name,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 8.dp)
            )

            Text(
                card.country,
                fontSize = 11.sp,
                color = Color(0xFF78909C)
            )

            Spacer(modifier = Modifier.height(4.dp))

            // Rating and role row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    card.role.display,
                    fontSize = 10.sp,
                    color = Color(0xFF90A4AE)
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = rarityColor.copy(alpha = 0.2f)
                ) {
                    Text(
                        "${card.rating}",
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = rarityColor
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Quick stats
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF1A2332).copy(alpha = 0.5f))
                    .padding(8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                MiniStat("Runs", "${card.stats.runs}")
                MiniStat("Wkts", "${card.stats.wickets}")
                MiniStat("Avg", "%.1f".format(card.stats.battingAverage))
            }
        }
    }
}

@Composable
private fun MiniStat(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, fontSize = 9.sp, color = Color(0xFF78909C))
        Text(value, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = GoldAccent)
    }
}
