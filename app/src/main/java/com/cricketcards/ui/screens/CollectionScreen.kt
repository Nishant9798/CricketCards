package com.cricketcards.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import coil.compose.SubcomposeAsyncImage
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

            // Card grid or empty state
            if (filteredCards.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null,
                            modifier = Modifier.size(64.dp),
                            tint = Color(0xFF78909C)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            "No cards found",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color(0xFF78909C)
                        )
                    }
                }
            } else {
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
        }

        // Card detail dialog
        selectedCard?.let { card ->
            Dialog(onDismissRequest = { selectedCard = null }) {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    CricketCardView(card = card)
                    IconButton(
                        onClick = { selectedCard = null },
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(4.dp)
                            .size(36.dp)
                            .background(
                                Color(0xFF0A1628).copy(alpha = 0.7f),
                                CircleShape
                            )
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CardGridItem(card: CricketCard, onClick: () -> Unit) {
    val rarity = card.rarity()
    val rarityColor = Color(rarity.color)

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.95f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "cardScale"
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF0A1628)),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
        border = BorderStroke(
            1.dp,
            Brush.verticalGradient(
                listOf(
                    Color(0xFF2A3A4A).copy(alpha = 0.5f),
                    Color.Transparent
                )
            )
        )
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

            // Player image with shimmer loading and fallback
            var imageLoadFailed by remember { mutableStateOf(false) }
            Box(
                modifier = Modifier.size(80.dp),
                contentAlignment = Alignment.Center
            ) {
                if (!imageLoadFailed && card.imageUrl.isNotEmpty()) {
                    SubcomposeAsyncImage(
                        model = card.imageUrl,
                        contentDescription = card.name,
                        modifier = Modifier
                            .size(80.dp)
                            .clip(CircleShape),
                        contentScale = ContentScale.Crop,
                        loading = {
                            ShimmerPlaceholder(
                                modifier = Modifier
                                    .size(80.dp)
                                    .clip(CircleShape)
                            )
                        },
                        error = {
                            imageLoadFailed = true
                        }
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
private fun ShimmerPlaceholder(modifier: Modifier = Modifier) {
    val shimmerColors = listOf(
        Color(0xFF1B2838),
        Color(0xFF2A3A4A),
        Color(0xFF1B2838)
    )
    val transition = rememberInfiniteTransition(label = "shimmer")
    val translateAnim by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1000f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmerOffset"
    )
    val brush = Brush.linearGradient(
        colors = shimmerColors,
        start = Offset(translateAnim - 500f, translateAnim - 500f),
        end = Offset(translateAnim, translateAnim)
    )
    Box(modifier = modifier.background(brush))
}

@Composable
private fun MiniStat(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, fontSize = 9.sp, color = Color(0xFF78909C))
        Text(value, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = GoldAccent)
    }
}
