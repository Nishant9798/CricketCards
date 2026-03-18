package com.cricketcards.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.scale
import com.cricketcards.data.model.StatCategory
import com.cricketcards.data.model.getStatValue
import com.cricketcards.multiplayer.*
import com.cricketcards.ui.components.ConfettiEffect
import com.cricketcards.ui.components.CricketCardView
import com.cricketcards.ui.components.DefeatEffect
import com.cricketcards.ui.sound.rememberGameSoundPlayer
import com.cricketcards.ui.theme.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MultiplayerScreen(
    uiState: MultiplayerUiState,
    mpMode: MultiplayerMode,
    onSelectMode: (MultiplayerMode) -> Unit,
    onCreateRoom: (playerCount: Int, name: String) -> Unit,
    onJoinRoom: (code: String, name: String) -> Unit,
    onStartGame: () -> Unit,
    onStatSelected: (StatCategory) -> Unit,
    onReroll: () -> Unit,
    onLeave: () -> Unit
) {
    // Floating orb animations
    val infiniteTransition = rememberInfiniteTransition(label = "mpOrbs")
    val orb1Y by infiniteTransition.animateFloat(
        initialValue = 0f, targetValue = 20f,
        animationSpec = infiniteRepeatable(tween(4000, easing = EaseInOutSine), RepeatMode.Reverse),
        label = "mpOrb1"
    )
    val orb2Y by infiniteTransition.animateFloat(
        initialValue = 10f, targetValue = -15f,
        animationSpec = infiniteRepeatable(tween(3200, easing = EaseInOutSine), RepeatMode.Reverse),
        label = "mpOrb2"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF0D2818), Color(0xFF0A1628), Color(0xFF0D1B2A))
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

        when (uiState.screen) {
            MPScreen.LOBBY -> LobbySection(uiState, mpMode, onSelectMode, onCreateRoom, onJoinRoom, onStartGame, onLeave)
            MPScreen.GAME -> GameSection(uiState, onStatSelected, onReroll, onLeave)
            MPScreen.GAME_OVER -> GameOverSection(uiState, onLeave)
        }
    }
}

// ======================== LOBBY ========================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LobbySection(
    uiState: MultiplayerUiState,
    mpMode: MultiplayerMode,
    onSelectMode: (MultiplayerMode) -> Unit,
    onCreateRoom: (Int, String) -> Unit,
    onJoinRoom: (String, String) -> Unit,
    onStartGame: () -> Unit,
    onLeave: () -> Unit
) {
    var playerName by remember { mutableStateOf("") }
    var roomCode by remember { mutableStateOf("") }
    var selectedPlayerCount by remember { mutableIntStateOf(2) }
    var mode by remember { mutableStateOf<String?>(null) } // null, "create", "join"

    val inRoom = uiState.roomCode.isNotEmpty()
    val isOnline = mpMode == MultiplayerMode.ONLINE

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Header
        Spacer(modifier = Modifier.height(32.dp))
        Icon(
            if (isOnline) Icons.Default.Cloud else Icons.Default.Wifi, null,
            modifier = Modifier.size(48.dp),
            tint = GoldAccent
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text("MULTIPLAYER", fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, color = Color.White, letterSpacing = 4.sp)
        Text(
            if (isOnline) "Online - Play Anywhere" else "Local WiFi / Hotspot",
            fontSize = 14.sp,
            color = Color(0xFF78909C)
        )

        Spacer(modifier = Modifier.height(24.dp))

        // Mode selection (Online vs WiFi) - only show if not in a room yet
        if (!inRoom && mpMode == MultiplayerMode.NONE) {
            Text("CHOOSE MODE", fontSize = 12.sp, color = Color(0xFF78909C), letterSpacing = 2.sp)
            Spacer(modifier = Modifier.height(12.dp))

            // Online button
            ScalePressButton(
                onClick = { onSelectMode(MultiplayerMode.ONLINE) },
                modifier = Modifier.fillMaxWidth(0.85f).height(64.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1565C0))
            ) {
                Icon(Icons.Default.Cloud, null, modifier = Modifier.size(24.dp))
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text("PLAY ONLINE", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Text("Anyone, anywhere", fontSize = 11.sp, color = Color.White.copy(alpha = 0.7f))
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Local WiFi button
            ScalePressOutlinedButton(
                onClick = { onSelectMode(MultiplayerMode.LOCAL_WIFI) },
                modifier = Modifier.fillMaxWidth(0.85f).height(64.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = CricketGreenLight)
            ) {
                Icon(Icons.Default.Wifi, null, modifier = Modifier.size(24.dp))
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text("LOCAL WIFI", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Text("Same network / Hotspot", fontSize = 11.sp, color = CricketGreenLight.copy(alpha = 0.7f))
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            TextButton(onClick = onLeave) {
                Text("BACK", color = Color(0xFF78909C))
            }
            return
        }

        if (!inRoom && mpMode != MultiplayerMode.NONE) {
            // Name input
            OutlinedTextField(
                value = playerName,
                onValueChange = { playerName = it.take(15) },
                label = { Text("Your Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(0.85f),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = GoldAccent,
                    unfocusedBorderColor = Color(0xFF37474F),
                    focusedLabelColor = GoldAccent,
                    cursorColor = GoldAccent,
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White
                )
            )

            Spacer(modifier = Modifier.height(24.dp))

            if (mode == null) {
                // Choose create or join
                ScalePressButton(
                    onClick = { mode = "create" },
                    modifier = Modifier.fillMaxWidth(0.85f).height(56.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isOnline) Color(0xFF1565C0) else CricketGreen
                    ),
                    enabled = playerName.isNotBlank()
                ) {
                    Icon(Icons.Default.Add, null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("CREATE ROOM", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }

                Spacer(modifier = Modifier.height(12.dp))

                ScalePressOutlinedButton(
                    onClick = { mode = "join" },
                    modifier = Modifier.fillMaxWidth(0.85f).height(56.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = GoldAccent),
                    enabled = playerName.isNotBlank()
                ) {
                    Icon(Icons.Default.Login, null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("JOIN ROOM", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }

                Spacer(modifier = Modifier.height(16.dp))

                TextButton(onClick = {
                    onSelectMode(MultiplayerMode.NONE)
                }) {
                    Text("CHANGE MODE", color = Color(0xFF78909C))
                }
            }

            if (mode == "create") {
                // Player count selector
                Text("Number of Players", fontSize = 14.sp, color = Color(0xFF90A4AE))
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    listOf(2, 3).forEach { count ->
                        FilterChip(
                            selected = selectedPlayerCount == count,
                            onClick = { selectedPlayerCount = count },
                            label = { Text("$count Players", fontWeight = FontWeight.Bold) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = if (isOnline) Color(0xFF1565C0) else CricketGreen,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                ScalePressButton(
                    onClick = { onCreateRoom(selectedPlayerCount, playerName) },
                    modifier = Modifier.fillMaxWidth(0.85f).height(52.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isOnline) Color(0xFF1565C0) else CricketGreen
                    ),
                    enabled = !uiState.isConnecting
                ) {
                    if (uiState.isConnecting) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp), color = Color.White, strokeWidth = 2.dp)
                    } else {
                        Text("CREATE", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                TextButton(onClick = { mode = null }) {
                    Text("BACK", color = Color(0xFF78909C))
                }
            }

            if (mode == "join") {
                // Room code input
                val maxCodeLength = if (isOnline) 5 else 12
                OutlinedTextField(
                    value = roomCode,
                    onValueChange = { roomCode = it.uppercase().take(maxCodeLength) },
                    label = { Text("Room Code") },
                    placeholder = {
                        Text(
                            if (isOnline) "e.g. AB3K7" else "12 char code",
                            color = Color(0xFF546E7A)
                        )
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(0.85f),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = GoldAccent,
                        unfocusedBorderColor = Color(0xFF37474F),
                        focusedLabelColor = GoldAccent,
                        cursorColor = GoldAccent,
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    )
                )

                Spacer(modifier = Modifier.height(20.dp))

                val minCodeLength = if (isOnline) 4 else 12
                ScalePressButton(
                    onClick = { onJoinRoom(roomCode, playerName) },
                    modifier = Modifier.fillMaxWidth(0.85f).height(52.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isOnline) Color(0xFF1565C0) else CricketGreen
                    ),
                    enabled = roomCode.length >= minCodeLength && !uiState.isConnecting
                ) {
                    if (uiState.isConnecting) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp), color = Color.White, strokeWidth = 2.dp)
                    } else {
                        Text("JOIN", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                TextButton(onClick = { mode = null }) {
                    Text("BACK", color = Color(0xFF78909C))
                }
            }

            // Error
            uiState.error?.let { error ->
                Spacer(modifier = Modifier.height(12.dp))
                Text(error, color = Color(0xFFEF5350), fontSize = 14.sp)
            }

        } else if (inRoom) {
            // In a room - waiting for players
            // Mode badge
            GlassSurface(shape = RoundedCornerShape(20.dp)) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        if (isOnline) Icons.Default.Cloud else Icons.Default.Wifi,
                        null,
                        modifier = Modifier.size(16.dp),
                        tint = if (isOnline) Color(0xFF64B5F6) else CricketGreenLight
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        if (isOnline) "ONLINE" else "LOCAL",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isOnline) Color(0xFF64B5F6) else CricketGreenLight
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Room code glow animation
            val codeGlowTransition = rememberInfiniteTransition(label = "codeGlow")
            val codeGlowAlpha by codeGlowTransition.animateFloat(
                initialValue = 0.15f, targetValue = 0.45f,
                animationSpec = infiniteRepeatable(tween(2000, easing = EaseInOutSine), RepeatMode.Reverse),
                label = "codeGlowAlpha"
            )

            GlassSurface(shape = RoundedCornerShape(16.dp)) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("ROOM CODE", fontSize = 12.sp, color = Color(0xFF78909C), letterSpacing = 2.sp)
                    Spacer(modifier = Modifier.height(4.dp))
                    // Pulsing glow behind room code
                    Box(contentAlignment = Alignment.Center) {
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .padding(horizontal = 8.dp)
                                .blur(24.dp)
                                .alpha(codeGlowAlpha)
                                .background(
                                    Brush.radialGradient(
                                        listOf(GoldAccent.copy(alpha = 0.6f), Color.Transparent)
                                    ),
                                    RoundedCornerShape(12.dp)
                                )
                        )
                        Text(
                            uiState.roomCode,
                            fontSize = if (isOnline) 40.sp else 28.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = GoldAccent,
                            letterSpacing = if (isOnline) 8.sp else 4.sp
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "Share this code with your opponent",
                        fontSize = 12.sp,
                        color = Color(0xFF78909C)
                    )
                    if (!isOnline) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            "Both devices must be on same WiFi\nor one creates a Mobile Hotspot",
                            fontSize = 11.sp,
                            color = Color(0xFF546E7A),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Players list
            Text("PLAYERS", fontSize = 12.sp, color = Color(0xFF78909C), letterSpacing = 2.sp)
            Spacer(modifier = Modifier.height(8.dp))

            uiState.players.forEachIndexed { index, player ->
                AnimatedVisibility(
                    visible = true,
                    enter = slideInHorizontally(
                        initialOffsetX = { fullWidth -> fullWidth },
                        animationSpec = tween(400, delayMillis = index * 120)
                    ) + fadeIn(animationSpec = tween(400, delayMillis = index * 120))
                ) {
                    GlassSurface(
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(0.85f).padding(vertical = 4.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = if (index == 0) (if (isOnline) Color(0xFF1565C0) else CricketGreen) else Color(0xFF37474F),
                                modifier = Modifier.size(36.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text("${index + 1}", fontWeight = FontWeight.Bold, color = Color.White)
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(player.name, color = Color.White, fontWeight = FontWeight.Medium, fontSize = 16.sp)
                            if (player.id == uiState.myPlayerId) {
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("(You)", color = GoldAccent, fontSize = 12.sp)
                            }
                            if (index == 0) {
                                Spacer(modifier = Modifier.weight(1f))
                                Icon(Icons.Default.Star, null, tint = GoldAccent, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                "${uiState.players.size}/${uiState.targetPlayerCount} players",
                fontSize = 14.sp,
                color = Color(0xFF78909C)
            )

            Spacer(modifier = Modifier.height(24.dp))

            if (uiState.isHost && uiState.players.size >= uiState.targetPlayerCount) {
                ScalePressButton(
                    onClick = onStartGame,
                    modifier = Modifier.fillMaxWidth(0.85f).height(56.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isOnline) Color(0xFF1565C0) else CricketGreen
                    )
                ) {
                    Icon(Icons.Default.PlayArrow, null, modifier = Modifier.size(28.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("START GAME", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                }
            } else if (!uiState.isHost) {
                Text("Waiting for host to start...", color = Color(0xFF78909C), fontSize = 14.sp)
                Spacer(modifier = Modifier.height(8.dp))
                CircularProgressIndicator(modifier = Modifier.size(24.dp), color = GoldAccent, strokeWidth = 2.dp)
            } else {
                Text("Waiting for more players...", color = Color(0xFF78909C), fontSize = 14.sp)
                Spacer(modifier = Modifier.height(8.dp))
                CircularProgressIndicator(modifier = Modifier.size(24.dp), color = GoldAccent, strokeWidth = 2.dp)
            }

            Spacer(modifier = Modifier.height(16.dp))
            TextButton(onClick = onLeave) {
                Text("LEAVE ROOM", color = Color(0xFFEF5350))
            }
        }
    }
}

// ======================== GAME ========================

@Composable
private fun GameSection(
    uiState: MultiplayerUiState,
    onStatSelected: (StatCategory) -> Unit,
    onReroll: () -> Unit,
    onLeave: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        // Top bar with card counts
        MultiplayerScoreBar(uiState, onLeave)

        when (uiState.phase) {
            MPGamePhase.PICK_STAT -> MPPickStatPhase(uiState, onStatSelected, onReroll)
            MPGamePhase.ROUND_RESULT -> MPRoundResultPhase(uiState)
            else -> {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = GoldAccent)
                }
            }
        }
    }
}

@Composable
private fun MultiplayerScoreBar(uiState: MultiplayerUiState, onLeave: () -> Unit) {
    Surface(
        color = Color(0xFF0A1628).copy(alpha = 0.9f),
        shadowElevation = 8.dp
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onLeave) {
                    Icon(Icons.Default.ArrowBack, "Leave", tint = Color.White)
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("ROUND", fontSize = 10.sp, color = Color(0xFF78909C))
                    Text("${uiState.roundNumber}", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = GoldAccent)
                }

                Spacer(modifier = Modifier.width(48.dp))
            }

            // Player card counts row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                // Determine the leading player (most cards) for crown icon
                val maxCards = uiState.cardCounts.values.maxOrNull() ?: 0
                val leaderId = if (maxCards > 0) uiState.cardCounts.entries.filter { it.value == maxCards }.map { it.key }.firstOrNull() else null

                uiState.players.forEach { player ->
                    val count = uiState.cardCounts[player.id] ?: 0
                    val isMe = player.id == uiState.myPlayerId
                    val isTurn = player.id == uiState.players.find { it.name == uiState.turnPlayerName }?.id
                    val isActive = player.id in uiState.activePlayers
                    val isLeader = player.id == leaderId && uiState.players.size > 1

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        // Crown icon for the player with the most cards
                        if (isLeader) {
                            Icon(
                                Icons.Default.Star,
                                contentDescription = "Leader",
                                tint = GoldAccent,
                                modifier = Modifier.size(14.dp)
                            )
                        } else {
                            Spacer(modifier = Modifier.height(14.dp))
                        }
                        Text(
                            if (isMe) "You" else player.name.take(8),
                            fontSize = 11.sp,
                            fontWeight = if (isTurn) FontWeight.ExtraBold else FontWeight.Normal,
                            color = when {
                                !isActive -> Color(0xFF616161)
                                isMe -> CricketGreenLight
                                else -> Color(0xFF90A4AE)
                            }
                        )
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = when {
                                !isActive -> Color(0xFF424242)
                                isTurn -> GoldAccent
                                isMe -> CricketGreen
                                else -> Color(0xFF37474F)
                            },
                            modifier = Modifier.padding(top = 2.dp)
                        ) {
                            Text(
                                "$count",
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isTurn) Color.Black else Color.White
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MPPickStatPhase(uiState: MultiplayerUiState, onStatSelected: (StatCategory) -> Unit, onReroll: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Turn indicator
        val turnText = if (uiState.isMyTurn) "YOUR TURN - Pick a stat!" else "${uiState.turnPlayerName} is picking..."
        val turnColor = if (uiState.isMyTurn) GoldAccent else Color(0xFF90A4AE)

        GlassSurface(shape = RoundedCornerShape(20.dp)) {
            Text(
                turnText,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = turnColor
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Your card
        Text("YOUR CARD", fontSize = 12.sp, color = CricketGreenLight, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
        Spacer(modifier = Modifier.height(8.dp))

        uiState.myCard?.let { card ->
            CricketCardView(
                card = card,
                isRevealed = true,
                onStatClick = if (uiState.isMyTurn) onStatSelected else null
            )
        } ?: Box(
            modifier = Modifier.fillMaxWidth().height(200.dp),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = GoldAccent)
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Reroll button
        val hasRerolls = uiState.rerollsLeft > 0
        val cardCount = uiState.cardCounts[uiState.myPlayerId] ?: 0
        if (cardCount >= 2) {
            ScalePressOutlinedButton(
                onClick = onReroll,
                enabled = hasRerolls,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = if (hasRerolls) Color(0xFFFFA726) else Color(0xFF616161)
                ),
                border = BorderStroke(
                    1.dp,
                    if (hasRerolls) Color(0xFFFFA726).copy(alpha = 0.5f) else Color(0xFF424242)
                )
            ) {
                Icon(
                    Icons.Default.Refresh, null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    "REROLL (${uiState.rerollsLeft} left)",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Opponent cards (hidden)
        uiState.players.filter { it.id != uiState.myPlayerId && it.id in uiState.activePlayers }.forEach { player ->
            Text(
                "${player.name.uppercase()}'S CARD",
                fontSize = 12.sp,
                color = Color(0xFFEF9A9A),
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            // Show card back placeholder
            GlassSurface(
                modifier = Modifier.width(320.dp).height(80.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.SportsCricket, null, tint = Color(0xFF37474F), modifier = Modifier.size(24.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Hidden", color = Color(0xFF546E7A), fontSize = 14.sp)
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun MPRoundResultPhase(uiState: MultiplayerUiState) {
    val result = uiState.lastResult ?: return

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Result banner
        val winnerName = if (result.winnerId != null) {
            if (result.winnerId == uiState.myPlayerId) "YOU" else {
                uiState.players.find { it.id == result.winnerId }?.name ?: "?"
            }
        } else null

        val (resultText, resultColor, resultIcon) = when {
            result.winnerId == null -> Triple("IT'S A DRAW!", Color(0xFFFFA000), Icons.Default.Balance)
            result.winnerId == uiState.myPlayerId -> Triple("YOU WIN THIS ROUND!", Color(0xFF2E7D32), Icons.Default.EmojiEvents)
            else -> Triple("$winnerName WINS!", Color(0xFFC62828), Icons.Default.SentimentDissatisfied)
        }

        AnimatedVisibility(visible = true, enter = fadeIn() + scaleIn()) {
            GlassSurface(
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(resultIcon, null, tint = resultColor, modifier = Modifier.size(40.dp))
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(resultText, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = resultColor)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Compared: ${result.stat.display}", fontSize = 14.sp, color = Color(0xFF90A4AE))

                    Spacer(modifier = Modifier.height(12.dp))

                    // Show each player's value
                    result.values.forEach { (playerId, value) ->
                        val name = if (playerId == uiState.myPlayerId) "You"
                        else uiState.players.find { it.id == playerId }?.name ?: "?"
                        val isWinner = playerId == result.winnerId

                        Row(
                            modifier = Modifier.fillMaxWidth(0.8f).padding(vertical = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(name, color = if (isWinner) GoldAccent else Color.White, fontWeight = FontWeight.Medium)
                            Text(
                                if (value == value.toLong().toDouble()) "${value.toLong()}" else "%.2f".format(value),
                                color = if (isWinner) GoldAccent else Color.White,
                                fontWeight = if (isWinner) FontWeight.ExtraBold else FontWeight.Normal
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Show revealed cards
        val allRevealedCards = uiState.opponentCards + (uiState.myPlayerId to (uiState.myCard ?: return))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            allRevealedCards.forEach { (pid, card) ->
                val name = if (pid == uiState.myPlayerId) "You"
                else uiState.players.find { it.id == pid }?.name?.take(8) ?: "?"
                val isWinner = pid == result.winnerId

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        name.uppercase(),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isWinner) GoldAccent else Color(0xFF90A4AE)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    CricketCardView(
                        card = card,
                        isRevealed = true,
                        selectedStat = result.stat,
                        isWinningStat = isWinner,
                        modifier = Modifier.width(160.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        Text("Next round starting...", color = Color(0xFF78909C), fontSize = 13.sp)
        Spacer(modifier = Modifier.height(8.dp))
        CircularProgressIndicator(modifier = Modifier.size(20.dp), color = GoldAccent, strokeWidth = 2.dp)
        Spacer(modifier = Modifier.height(24.dp))
    }
}

// ======================== GAME OVER ========================

@Composable
private fun GameOverSection(uiState: MultiplayerUiState, onLeave: () -> Unit) {
    val isWinner = uiState.winnerId == uiState.myPlayerId

    // Sound
    val soundPlayer = rememberGameSoundPlayer()
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) {
        scope.launch {
            if (isWinner) soundPlayer.playVictorySound()
            else soundPlayer.playDefeatSound()
        }
    }

    // Entry animation
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }

    val infiniteTransition = rememberInfiniteTransition(label = "mpGameover")
    val iconScale by infiniteTransition.animateFloat(
        initialValue = 1f, targetValue = 1.1f,
        animationSpec = infiniteRepeatable(tween(1800, easing = EaseInOutSine), RepeatMode.Reverse),
        label = "mpIcon"
    )
    val glowPulse by infiniteTransition.animateFloat(
        initialValue = 0.3f, targetValue = 0.8f,
        animationSpec = infiniteRepeatable(tween(2000, easing = EaseInOutSine), RepeatMode.Reverse),
        label = "mpGlow"
    )

    val resultColor: Color
    val resultTitle: String
    val resultSubtitle: String
    val resultIcon = if (isWinner) {
        resultColor = Color(0xFF43A047)
        resultTitle = "CHAMPION!"
        resultSubtitle = "You collected all the cards!"
        Icons.Default.EmojiEvents
    } else {
        resultColor = Color(0xFFE53935)
        resultTitle = "BOWLED OUT!"
        resultSubtitle = "${uiState.winnerName} takes the trophy!"
        Icons.Default.SentimentDissatisfied
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Visual effects layer
        if (isWinner) ConfettiEffect()
        else DefeatEffect()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Spacer(modifier = Modifier.height(60.dp))

            // Icon with glow - animated entry
            AnimatedVisibility(
                visible = visible,
                enter = scaleIn(
                    initialScale = 0.3f,
                    animationSpec = spring(dampingRatio = 0.5f, stiffness = 300f)
                ) + fadeIn(animationSpec = tween(600))
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Box(
                        modifier = Modifier
                            .size(160.dp)
                            .blur(50.dp)
                            .alpha(glowPulse * 0.5f)
                            .background(resultColor, CircleShape)
                    )
                    Icon(
                        resultIcon, null,
                        modifier = Modifier
                            .size(100.dp)
                            .scale(iconScale),
                        tint = resultColor
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Title - animated entry
            AnimatedVisibility(
                visible = visible,
                enter = fadeIn(tween(800, delayMillis = 300)) + slideInVertically(
                    initialOffsetY = { 60 },
                    animationSpec = tween(600, delayMillis = 300)
                )
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        resultTitle,
                        fontSize = 42.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = resultColor,
                        letterSpacing = 6.sp
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        resultSubtitle,
                        fontSize = 15.sp,
                        color = Color(0xFF90A4AE),
                        textAlign = TextAlign.Center
                    )
                }
            }

            Spacer(modifier = Modifier.height(32.dp))

            // Standings - animated entry
            AnimatedVisibility(
                visible = visible,
                enter = fadeIn(tween(600, delayMillis = 600)) + slideInVertically(
                    initialOffsetY = { 100 },
                    animationSpec = tween(500, delayMillis = 600)
                )
            ) {
                GlassSurface(shape = RoundedCornerShape(20.dp)) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            "FINAL STANDINGS", fontSize = 12.sp,
                            color = Color(0xFF78909C), letterSpacing = 2.sp
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        uiState.players.sortedByDescending { uiState.cardCounts[it.id] ?: 0 }
                            .forEach { player ->
                                val count = uiState.cardCounts[player.id] ?: 0
                                val isMe = player.id == uiState.myPlayerId
                                val isChamp = player.id == uiState.winnerId

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (isChamp) {
                                            Icon(
                                                Icons.Default.EmojiEvents, null,
                                                tint = GoldAccent,
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                        }
                                        Text(
                                            if (isMe) "You" else player.name,
                                            color = if (isChamp) GoldAccent else Color.White,
                                            fontWeight = if (isChamp) FontWeight.ExtraBold else FontWeight.Normal,
                                            fontSize = 16.sp
                                        )
                                    }
                                    Text(
                                        "$count cards",
                                        color = if (isChamp) GoldAccent else Color(0xFF90A4AE),
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                    }
                }
            }

            Spacer(modifier = Modifier.height(40.dp))

            // Button - animated entry
            AnimatedVisibility(
                visible = visible,
                enter = fadeIn(tween(500, delayMillis = 900))
            ) {
                ScalePressButton(
                    onClick = onLeave,
                    modifier = Modifier
                        .fillMaxWidth(0.7f)
                        .height(56.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = CricketGreen)
                ) {
                    Icon(Icons.Default.Home, null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("BACK TO HOME", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

// ======================== HELPERS ========================

/** A button wrapper that scales down on press for tactile feedback. */
@Composable
private fun ScalePressButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: androidx.compose.ui.graphics.Shape = RoundedCornerShape(16.dp),
    colors: ButtonColors = ButtonDefaults.buttonColors(),
    content: @Composable RowScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.94f else 1f,
        animationSpec = spring(dampingRatio = 0.75f, stiffness = 800f),
        label = "btnScale"
    )
    Button(
        onClick = onClick,
        modifier = modifier.scale(scale),
        enabled = enabled,
        shape = shape,
        colors = colors,
        interactionSource = interactionSource,
        content = content
    )
}

@Composable
private fun ScalePressOutlinedButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: androidx.compose.ui.graphics.Shape = RoundedCornerShape(16.dp),
    colors: ButtonColors = ButtonDefaults.outlinedButtonColors(),
    border: BorderStroke? = null,
    content: @Composable RowScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.94f else 1f,
        animationSpec = spring(dampingRatio = 0.75f, stiffness = 800f),
        label = "obtnScale"
    )
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.scale(scale),
        enabled = enabled,
        shape = shape,
        colors = colors,
        border = border ?: BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        interactionSource = interactionSource,
        content = content
    )
}

/** Glassmorphism-style Surface matching HomeScreen. */
@Composable
private fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: androidx.compose.ui.graphics.Shape = RoundedCornerShape(16.dp),
    content: @Composable () -> Unit
) {
    Surface(
        modifier = modifier,
        shape = shape,
        color = Color(0xFF0E1A2B).copy(alpha = 0.5f),
        border = BorderStroke(
            1.dp,
            Brush.verticalGradient(
                listOf(Color(0xFF2A3A4A).copy(alpha = 0.5f), Color.Transparent)
            )
        )
    ) {
        content()
    }
}
