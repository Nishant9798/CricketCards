package com.cricketcards.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import com.cricketcards.data.model.StatCategory
import com.cricketcards.data.model.getStatValue
import com.cricketcards.game.GamePhase
import com.cricketcards.game.GameState
import com.cricketcards.game.RoundResult
import com.cricketcards.data.model.lowerIsBetter
import com.cricketcards.ui.components.ConfettiEffect
import com.cricketcards.ui.components.CricketCardView
import com.cricketcards.ui.components.DefeatEffect
import com.cricketcards.ui.components.EmberEffect
import com.cricketcards.ui.components.SparkEffect
import com.cricketcards.ui.components.StatComparisonBar
import com.cricketcards.ui.components.TossAnimation
import com.cricketcards.ui.components.FireworksEffect
import com.cricketcards.ui.sound.rememberGameSoundPlayer
import com.cricketcards.data.SettingsManager
import com.cricketcards.ui.isLandscape
import com.cricketcards.ui.theme.*
import com.cricketcards.ui.theme.appBackgroundBrush
import com.cricketcards.ui.theme.winColor
import com.cricketcards.ui.theme.lossColor
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GameScreen(
    gameState: GameState,
    onStatSelected: (StatCategory) -> Unit,
    onNextRound: () -> Unit,
    onBackToHome: () -> Unit,
    onRematch: (() -> Unit)? = null,
    onTossComplete: (() -> Unit)? = null
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(appBackgroundBrush())
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
        ) {
            ScoreBar(gameState, onBackToHome)

            AnimatedContent(
                targetState = gameState.phase,
                transitionSpec = {
                    (fadeIn(animationSpec = tween(300)) + slideInVertically(
                        initialOffsetY = { 30 },
                        animationSpec = tween(300)
                    )).togetherWith(
                        fadeOut(animationSpec = tween(200)) + slideOutVertically(
                            targetOffsetY = { -30 },
                            animationSpec = tween(200)
                        )
                    )
                },
                label = "phaseTransition"
            ) { phase ->
                when (phase) {
                    GamePhase.TOSS -> {
                        TossAnimation(
                            playerWonToss = gameState.tossWonByPlayer,
                            onTossComplete = { onTossComplete?.invoke() }
                        )
                    }
                    GamePhase.PICK_STAT -> PickStatPhase(gameState, onStatSelected)
                    GamePhase.ROUND_RESULT -> RoundResultPhase(gameState, onNextRound)
                    GamePhase.GAME_OVER -> GameOverPhase(gameState, onBackToHome, onRematch)
                    else -> {}
                }
            }
        }
    }
}

@Composable
private fun ScoreBar(gameState: GameState, onBack: () -> Unit) {
    val roundProgress = gameState.roundNumber.toFloat() / gameState.totalRounds.toFloat()

    Surface(
        color = Color.Transparent,
        shadowElevation = 0.dp
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFF0A1628).copy(alpha = 0.95f), Color(0xFF0A1628).copy(alpha = 0.7f), Color.Transparent)
                        )
                    )
                    .padding(top = 8.dp, bottom = 16.dp)
            ) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.Default.ArrowBack, "Back", tint = Color(0xFF607D8B))
                        }

                        // Player score - left side
                        ScoreChip(
                            label = "YOU",
                            score = gameState.playerScore,
                            labelColor = CricketGreenLight,
                            bgBrush = Brush.horizontalGradient(
                                listOf(CricketGreen.copy(alpha = 0.4f), CricketGreen.copy(alpha = 0.15f))
                            ),
                            borderColor = CricketGreenLight.copy(alpha = 0.3f),
                            isLeading = gameState.playerScore > gameState.opponentScore
                        )

                        // Round indicator - center
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                "ROUND",
                                fontSize = 9.sp,
                                color = Color(0xFF546E7A),
                                letterSpacing = 2.sp
                            )
                            Text(
                                "${gameState.roundNumber}/${gameState.totalRounds}",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = GoldAccent
                            )
                        }

                        // Opponent score - right side
                        ScoreChip(
                            label = "CPU",
                            score = gameState.opponentScore,
                            labelColor = Color(0xFFEF9A9A),
                            bgBrush = Brush.horizontalGradient(
                                listOf(Color(0xFFC62828).copy(alpha = 0.15f), Color(0xFFC62828).copy(alpha = 0.4f))
                            ),
                            borderColor = Color(0xFFC62828).copy(alpha = 0.3f),
                            isLeading = gameState.opponentScore > gameState.playerScore
                        )

                        Spacer(modifier = Modifier.width(48.dp))
                    }

                    // Round progress bar
                    Spacer(modifier = Modifier.height(8.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                    ) {
                        // Track
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(3.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(Color(0xFF1A2A3A))
                        )
                        // Fill
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(roundProgress)
                                .height(3.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(CricketGreen, GoldAccent)
                                    )
                                )
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ScoreChip(
    label: String,
    score: Int,
    labelColor: Color,
    bgBrush: Brush,
    borderColor: Color,
    isLeading: Boolean = false
) {
    val animatedScore by animateIntAsState(
        targetValue = score,
        animationSpec = tween(durationMillis = 400, easing = FastOutSlowInEasing),
        label = "scoreAnim"
    )

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier
                .background(bgBrush, RoundedCornerShape(14.dp))
                .padding(horizontal = 14.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                label,
                fontSize = 11.sp,
                color = labelColor,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                "$animatedScore",
                fontSize = 22.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White
            )
            if (isLeading) {
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    Icons.Default.Star,
                    contentDescription = "Leading",
                    tint = GoldAccent,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

@Composable
private fun PickStatPhase(gameState: GameState, onStatSelected: (StatCategory) -> Unit) {
    val context = LocalContext.current
    val settings = remember { SettingsManager.getInstance(context) }
    val confirmEnabled by settings.confirmStatPick.collectAsState()
    var pendingStat by remember { mutableStateOf<StatCategory?>(null) }

    // Confirm dialog
    if (pendingStat != null && confirmEnabled) {
        AlertDialog(
            onDismissRequest = { pendingStat = null },
            title = { Text("Confirm Stat Pick", color = Color.White) },
            text = {
                Text(
                    "Pick ${pendingStat!!.display}?",
                    color = Color(0xFF90A4AE),
                    fontSize = 16.sp
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onStatSelected(pendingStat!!)
                    pendingStat = null
                }) {
                    Text("CONFIRM", color = GoldAccent, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingStat = null }) {
                    Text("CANCEL", color = Color(0xFF78909C))
                }
            },
            containerColor = Color(0xFF0E1A2B),
            shape = RoundedCornerShape(16.dp)
        )
    }

    val wrappedOnStatSelected: (StatCategory) -> Unit = { stat ->
        if (confirmEnabled) {
            pendingStat = stat
        } else {
            onStatSelected(stat)
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "pick")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f, targetValue = 1.04f,
        animationSpec = infiniteRepeatable(tween(1200, easing = EaseInOutSine), RepeatMode.Reverse),
        label = "pulse"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Turn indicator with glow
        val isMyTurn = gameState.isPlayerTurn
        val turnText = if (isMyTurn) "YOUR TURN" else "CPU IS THINKING..."
        val turnSubText = if (isMyTurn) "Tap a stat to compare" else "Please wait"
        val accentColor = if (isMyTurn) GoldAccent else Color(0xFFEF9A9A)

        Box(contentAlignment = Alignment.Center) {
            if (isMyTurn) {
                Box(
                    modifier = Modifier
                        .width(220.dp)
                        .height(50.dp)
                        .blur(20.dp)
                        .alpha(0.3f)
                        .background(GoldAccent, RoundedCornerShape(25.dp))
                )
            }
            Surface(
                shape = RoundedCornerShape(25.dp),
                color = Color.Transparent,
                border = BorderStroke(
                    1.dp,
                    Brush.verticalGradient(
                        listOf(
                            accentColor.copy(alpha = if (isMyTurn) 0.6f else 0.3f),
                            Color.White.copy(alpha = 0.08f),
                            accentColor.copy(alpha = if (isMyTurn) 0.3f else 0.1f)
                        )
                    )
                ),
                modifier = if (isMyTurn) Modifier.scale(pulseScale) else Modifier
            ) {
                Column(
                    modifier = Modifier
                        .background(
                            if (isMyTurn) Brush.verticalGradient(
                                listOf(
                                    CricketGreen.copy(alpha = 0.25f),
                                    Color(0xFF0D1B2A).copy(alpha = 0.5f),
                                    Color.White.copy(alpha = 0.04f),
                                    CricketGreen.copy(alpha = 0.15f)
                                )
                            ) else Brush.verticalGradient(
                                listOf(
                                    Color(0xFFC62828).copy(alpha = 0.12f),
                                    Color(0xFF0D1B2A).copy(alpha = 0.4f),
                                    Color.White.copy(alpha = 0.03f),
                                    Color(0xFFC62828).copy(alpha = 0.08f)
                                )
                            ),
                            RoundedCornerShape(25.dp)
                        )
                        .padding(horizontal = 28.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        turnText,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = accentColor,
                        letterSpacing = 2.sp
                    )
                    Text(
                        turnSubText,
                        fontSize = 10.sp,
                        color = accentColor.copy(alpha = 0.5f)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Card entry animation
        var cardEntryVisible by remember(gameState.roundNumber) { mutableStateOf(false) }
        LaunchedEffect(gameState.roundNumber) {
            cardEntryVisible = false
            kotlinx.coroutines.delay(100)
            cardEntryVisible = true
        }

        val landscape = isLandscape()

        if (landscape) {
            // === LANDSCAPE: Cards side-by-side ===
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.Top
            ) {
                // Player card
                AnimatedVisibility(
                    visible = cardEntryVisible,
                    enter = slideInHorizontally(
                        initialOffsetX = { -it },
                        animationSpec = tween(500, easing = FastOutSlowInEasing)
                    ) + fadeIn(tween(400)),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("YOUR CARD", fontSize = 10.sp, color = CricketGreenLight,
                            fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                        Spacer(modifier = Modifier.height(6.dp))
                        gameState.currentPlayerCard?.let { card ->
                            CricketCardView(
                                card = card,
                                isRevealed = true,
                                onStatClick = if (gameState.isPlayerTurn) wrappedOnStatSelected else null,
                                modifier = Modifier.width(220.dp)
                            )
                        }
                    }
                }

                // VS badge
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(top = 80.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color(0xFF162544),
                        border = BorderStroke(1.dp, Color(0xFF2A3A4A))
                    ) {
                        Text("VS", modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                            fontSize = 11.sp, fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF78909C), letterSpacing = 2.sp)
                    }
                }

                // Opponent card
                AnimatedVisibility(
                    visible = cardEntryVisible,
                    enter = slideInHorizontally(
                        initialOffsetX = { it },
                        animationSpec = tween(500, delayMillis = 150, easing = FastOutSlowInEasing)
                    ) + fadeIn(tween(400, delayMillis = 150)),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("OPPONENT", fontSize = 10.sp, color = Color(0xFFEF9A9A),
                            fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                        Spacer(modifier = Modifier.height(6.dp))
                        gameState.currentOpponentCard?.let { card ->
                            CricketCardView(
                                card = card,
                                isRevealed = false,
                                modifier = Modifier.width(220.dp)
                            )
                        }
                    }
                }
            }
        } else {
            // === PORTRAIT: Cards top-bottom (original layout) ===

            // Your card label
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.width(24.dp).height(1.dp).background(
                    Brush.horizontalGradient(listOf(Color.Transparent, CricketGreenLight.copy(alpha = 0.5f)))))
                Spacer(modifier = Modifier.width(8.dp))
                Text("YOUR CARD", fontSize = 11.sp, color = CricketGreenLight,
                    fontWeight = FontWeight.Bold, letterSpacing = 3.sp)
                Spacer(modifier = Modifier.width(8.dp))
                Box(modifier = Modifier.width(24.dp).height(1.dp).background(
                    Brush.horizontalGradient(listOf(CricketGreenLight.copy(alpha = 0.5f), Color.Transparent))))
            }

            Spacer(modifier = Modifier.height(10.dp))

            AnimatedVisibility(
                visible = cardEntryVisible,
                enter = slideInHorizontally(
                    initialOffsetX = { -it },
                    animationSpec = tween(500, easing = FastOutSlowInEasing)
                ) + fadeIn(tween(400))
            ) {
                gameState.currentPlayerCard?.let { card ->
                    CricketCardView(
                        card = card,
                        isRevealed = true,
                        onStatClick = if (gameState.isPlayerTurn) wrappedOnStatSelected else null
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // VS badge
            Box(contentAlignment = Alignment.Center) {
                Box(modifier = Modifier.width(120.dp).height(1.dp).background(
                    Brush.horizontalGradient(listOf(Color.Transparent, Color(0xFF37474F), Color.Transparent))))
                Surface(shape = CircleShape, color = Color(0xFF162544),
                    border = BorderStroke(1.dp, Color(0xFF2A3A4A))) {
                    Text("VS", modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        fontSize = 12.sp, fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF78909C), letterSpacing = 2.sp)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Opponent card label
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.width(24.dp).height(1.dp).background(
                    Brush.horizontalGradient(listOf(Color.Transparent, Color(0xFFEF9A9A).copy(alpha = 0.4f)))))
                Spacer(modifier = Modifier.width(8.dp))
                Text("OPPONENT", fontSize = 11.sp, color = Color(0xFFEF9A9A),
                    fontWeight = FontWeight.Bold, letterSpacing = 3.sp)
                Spacer(modifier = Modifier.width(8.dp))
                Box(modifier = Modifier.width(24.dp).height(1.dp).background(
                    Brush.horizontalGradient(listOf(Color(0xFFEF9A9A).copy(alpha = 0.4f), Color.Transparent))))
            }

            Spacer(modifier = Modifier.height(10.dp))

            AnimatedVisibility(
                visible = cardEntryVisible,
                enter = slideInHorizontally(
                    initialOffsetX = { it },
                    animationSpec = tween(500, delayMillis = 150, easing = FastOutSlowInEasing)
                ) + fadeIn(tween(400, delayMillis = 150))
            ) {
                gameState.currentOpponentCard?.let { card ->
                    CricketCardView(
                        card = card,
                        isRevealed = false
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
private fun RoundResultPhase(gameState: GameState, onNextRound: () -> Unit) {
    val selectedStat = gameState.selectedStat ?: return
    val playerCard = gameState.currentPlayerCard ?: return
    val opponentCard = gameState.currentOpponentCard ?: return

    val playerValue = playerCard.getStatValue(selectedStat)
    val opponentValue = opponentCard.getStatValue(selectedStat)

    val infiniteTransition = rememberInfiniteTransition(label = "result")
    val glowAlpha by infiniteTransition.animateFloat(
        initialValue = 0.3f, targetValue = 0.7f,
        animationSpec = infiniteRepeatable(tween(1500, easing = EaseInOutSine), RepeatMode.Reverse),
        label = "resultGlow"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        val wColor = winColor()
        val lColor = lossColor()
        val (resultText, resultColor, resultIcon) = when (gameState.roundResult) {
            RoundResult.PLAYER_WIN -> Triple("YOU WIN THIS ROUND!", wColor, Icons.Default.EmojiEvents)
            RoundResult.OPPONENT_WIN -> Triple("OPPONENT WINS!", lColor, Icons.Default.SentimentDissatisfied)
            RoundResult.DRAW -> Triple("IT'S A DRAW!", Color(0xFFFFA726), Icons.Default.Balance)
            null -> Triple("", Color.White, Icons.Default.Info)
        }

        // Result banner with glow
        AnimatedVisibility(
            visible = true,
            enter = fadeIn() + scaleIn()
        ) {
            Box(contentAlignment = Alignment.Center) {
                // Glow behind banner
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.8f)
                        .height(80.dp)
                        .blur(40.dp)
                        .alpha(glowAlpha * 0.4f)
                        .background(resultColor, RoundedCornerShape(20.dp))
                )
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color.Transparent,
                    border = BorderStroke(
                        1.dp,
                        Brush.verticalGradient(
                            listOf(
                                resultColor.copy(alpha = 0.5f),
                                Color.White.copy(alpha = 0.1f),
                                resultColor.copy(alpha = 0.2f)
                            )
                        )
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        resultColor.copy(alpha = 0.18f),
                                        Color(0xFF0D1B2A).copy(alpha = 0.6f),
                                        Color.White.copy(alpha = 0.04f),
                                        Color(0xFF0D1B2A).copy(alpha = 0.8f)
                                    )
                                ),
                                RoundedCornerShape(20.dp)
                            )
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(resultIcon, null, tint = resultColor, modifier = Modifier.size(36.dp))
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            resultText,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = resultColor,
                            letterSpacing = 1.sp
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        // Stat comparison
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFF0A1220).copy(alpha = 0.6f),
                            border = BorderStroke(1.dp, Color(0xFF1A2A3A))
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    selectedStat.display.uppercase(),
                                    fontSize = 10.sp,
                                    color = Color(0xFF607D8B),
                                    letterSpacing = 2.sp
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceEvenly,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    StatCompareChip(
                                        "You", playerValue,
                                        gameState.roundResult == RoundResult.PLAYER_WIN
                                    )
                                    Text(
                                        "VS",
                                        color = Color(0xFF455A64),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 1.sp
                                    )
                                    StatCompareChip(
                                        "CPU", opponentValue,
                                        gameState.roundResult == RoundResult.OPPONENT_WIN
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Particle effects
        Box(modifier = Modifier.fillMaxWidth().height(60.dp)) {
            when (gameState.roundResult) {
                RoundResult.PLAYER_WIN -> SparkEffect(color = GoldAccent)
                RoundResult.OPPONENT_WIN -> EmberEffect()
                else -> {}
            }
        }

        // Stat comparison bar
        StatComparisonBar(
            statName = selectedStat.display,
            playerValue = playerValue,
            opponentValue = opponentValue,
            lowerIsBetter = selectedStat.lowerIsBetter(),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Both cards revealed with staggered animation
        var playerCardVisible by remember { mutableStateOf(false) }
        var opponentCardVisible by remember { mutableStateOf(false) }
        LaunchedEffect(Unit) {
            playerCardVisible = true
            kotlinx.coroutines.delay(300L)
            opponentCardVisible = true
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            AnimatedVisibility(
                visible = playerCardVisible,
                enter = fadeIn(animationSpec = tween(400)) + expandVertically(
                    animationSpec = tween(400),
                    expandFrom = Alignment.Top
                ),
                modifier = Modifier.weight(1f)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("YOU", fontSize = 10.sp, color = CricketGreenLight, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                    Spacer(modifier = Modifier.height(4.dp))
                    CricketCardView(
                        card = playerCard,
                        isRevealed = true,
                        selectedStat = selectedStat,
                        isWinningStat = gameState.roundResult == RoundResult.PLAYER_WIN,
                        modifier = Modifier.width(160.dp)
                    )
                }
            }

            AnimatedVisibility(
                visible = opponentCardVisible,
                enter = fadeIn(animationSpec = tween(400)) + expandVertically(
                    animationSpec = tween(400),
                    expandFrom = Alignment.Top
                ),
                modifier = Modifier.weight(1f)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("CPU", fontSize = 10.sp, color = Color(0xFFEF9A9A), fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                    Spacer(modifier = Modifier.height(4.dp))
                    CricketCardView(
                        card = opponentCard,
                        isRevealed = true,
                        selectedStat = selectedStat,
                        isWinningStat = gameState.roundResult == RoundResult.OPPONENT_WIN,
                        modifier = Modifier.width(160.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(28.dp))

        // Next round button with glow
        val nextRoundInteractionSource = remember { MutableInteractionSource() }
        val isNextRoundPressed by nextRoundInteractionSource.collectIsPressedAsState()
        val nextRoundScale by animateFloatAsState(
            targetValue = if (isNextRoundPressed) 0.96f else 1.0f,
            animationSpec = spring(dampingRatio = 0.6f, stiffness = 500f),
            label = "nextRoundScale"
        )

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.graphicsLayer { scaleX = nextRoundScale; scaleY = nextRoundScale }
        ) {
            Box(
                modifier = Modifier
                    .width(200.dp)
                    .height(50.dp)
                    .blur(20.dp)
                    .alpha(0.2f)
                    .background(CricketGreen, RoundedCornerShape(16.dp))
            )
            Button(
                onClick = onNextRound,
                interactionSource = nextRoundInteractionSource,
                modifier = Modifier
                    .fillMaxWidth(0.7f)
                    .height(54.dp),
                shape = RoundedCornerShape(16.dp),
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
                            RoundedCornerShape(16.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            if (gameState.roundNumber >= gameState.totalRounds) "SEE RESULTS" else "NEXT ROUND",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            letterSpacing = 1.sp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(Icons.Default.ArrowForward, null, tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
private fun StatCompareChip(label: String, value: Double, isWinner: Boolean) {
    val bgColor = if (isWinner) Color(0xFF2E7D32).copy(alpha = 0.25f) else Color(0xFF0E1A2B)
    val borderColor = if (isWinner) GoldAccent.copy(alpha = 0.3f) else Color(0xFF1A2A3A)

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = bgColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(label, fontSize = 10.sp, color = Color(0xFF78909C))
            Text(
                if (value == value.toLong().toDouble()) "${value.toLong()}" else "%.2f".format(value),
                fontSize = 22.sp,
                fontWeight = FontWeight.ExtraBold,
                color = if (isWinner) GoldAccent else Color.White
            )
        }
    }
}

@Composable
private fun GameOverPhase(gameState: GameState, onBackToHome: () -> Unit, onRematch: (() -> Unit)? = null) {
    val isWinner = gameState.playerScore > gameState.opponentScore
    val isDraw = gameState.playerScore == gameState.opponentScore
    val isLoser = !isWinner && !isDraw

    // Settings
    val context = LocalContext.current
    val settings = remember { SettingsManager.getInstance(context) }
    val sfxEnabled by settings.sfxEnabled.collectAsState()
    val sfxVolume by settings.sfxVolume.collectAsState()

    // Haptics
    val hapticHelper = com.cricketcards.ui.rememberHapticHelper()

    // Sound + Haptics
    val soundPlayer = rememberGameSoundPlayer()
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) {
        scope.launch {
            if (sfxEnabled) {
                if (isWinner) soundPlayer.playVictorySound(sfxVolume)
                else if (isLoser) soundPlayer.playDefeatSound(sfxVolume)
            }
            if (isWinner) hapticHelper.victoryPattern()
            else if (isLoser) hapticHelper.defeatPattern()
        }
    }

    // Entry animation
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }

    val infiniteTransition = rememberInfiniteTransition(label = "gameover")
    val trophyScale by infiniteTransition.animateFloat(
        initialValue = 1f, targetValue = 1.08f,
        animationSpec = infiniteRepeatable(tween(1800, easing = EaseInOutSine), RepeatMode.Reverse),
        label = "trophy"
    )
    val glowPulse by infiniteTransition.animateFloat(
        initialValue = 0.3f, targetValue = 0.8f,
        animationSpec = infiniteRepeatable(tween(2000, easing = EaseInOutSine), RepeatMode.Reverse),
        label = "overGlow"
    )

    val wColor = winColor()
    val lColor = lossColor()

    val resultColor: Color
    val resultTitle: String
    val resultSubtitle: String
    val resultIcon = when {
        isWinner -> {
            resultColor = wColor
            resultTitle = "CHAMPION!"
            resultSubtitle = "You dominated the pitch!"
            Icons.Default.EmojiEvents
        }
        isDraw -> {
            resultColor = Color(0xFFFFA726)
            resultTitle = "DRAW!"
            resultSubtitle = "Evenly matched!"
            Icons.Default.Balance
        }
        else -> {
            resultColor = lColor
            resultTitle = "BOWLED OUT!"
            resultSubtitle = "Better luck next time, champ!"
            Icons.Default.SentimentDissatisfied
        }
    }

    Box(modifier = Modifier.fillMaxWidth()) {
        // Visual effects layer
        if (isWinner) {
            ConfettiEffect()
            FireworksEffect()
        }
        if (isLoser) DefeatEffect()

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Spacer(modifier = Modifier.height(40.dp))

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
                            .scale(trophyScale),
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
                        color = Color(0xFF78909C),
                        textAlign = TextAlign.Center
                    )
                }
            }

            Spacer(modifier = Modifier.height(36.dp))

            // Score card - animated entry
            AnimatedVisibility(
                visible = visible,
                enter = fadeIn(tween(600, delayMillis = 600)) + slideInVertically(
                    initialOffsetY = { 100 },
                    animationSpec = tween(500, delayMillis = 600)
                )
            ) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = Color.Transparent,
                    border = BorderStroke(
                        1.dp,
                        Brush.verticalGradient(
                            listOf(Color(0xFF2A3A4A).copy(alpha = 0.5f), Color.Transparent)
                        )
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color(0xFF0E1A2B).copy(alpha = 0.8f),
                                        Color(0xFF0A1220).copy(alpha = 0.6f)
                                    )
                                ),
                                RoundedCornerShape(24.dp)
                            )
                            .padding(28.dp),
                        horizontalArrangement = Arrangement.spacedBy(28.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                "YOU", fontSize = 12.sp, color = CricketGreenLight,
                                fontWeight = FontWeight.Bold, letterSpacing = 2.sp
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                "${gameState.playerScore}",
                                fontSize = 52.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (isWinner) GoldAccent else Color.White
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .height(50.dp)
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(
                                                Color.Transparent,
                                                Color(0xFF37474F),
                                                Color.Transparent
                                            )
                                        )
                                    )
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                "CPU", fontSize = 12.sp, color = Color(0xFFEF9A9A),
                                fontWeight = FontWeight.Bold, letterSpacing = 2.sp
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                "${gameState.opponentScore}",
                                fontSize = 52.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (isLoser) GoldAccent else Color.White
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Match stats highlight
            AnimatedVisibility(
                visible = visible,
                enter = fadeIn(tween(500, delayMillis = 750)) + slideInVertically(
                    initialOffsetY = { 60 },
                    animationSpec = tween(400, delayMillis = 750)
                )
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFF0E1A2B).copy(alpha = 0.5f),
                    border = BorderStroke(1.dp, Color(0xFF2A3A4A).copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(20.dp)
                    ) {
                        MatchStatItem(
                            label = "ROUNDS",
                            value = "${gameState.totalRounds}",
                            color = Color(0xFF90A4AE)
                        )
                        MatchStatItem(
                            label = "WIN RATE",
                            value = "${if (gameState.totalRounds > 0) (gameState.playerScore * 100 / gameState.totalRounds) else 0}%",
                            color = CricketGreenLight
                        )
                        MatchStatItem(
                            label = "MARGIN",
                            value = "${kotlin.math.abs(gameState.playerScore - gameState.opponentScore)}",
                            color = GoldAccent
                        )
                        MatchStatItem(
                            label = "DIFFICULTY",
                            value = gameState.difficulty.display.uppercase(),
                            color = when (gameState.difficulty) {
                                com.cricketcards.data.model.Difficulty.EASY -> Color(0xFF66BB6A)
                                com.cricketcards.data.model.Difficulty.MEDIUM -> Color(0xFFFF9800)
                                com.cricketcards.data.model.Difficulty.HARD -> Color(0xFFEF5350)
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            // Rematch button
            if (onRematch != null) {
                AnimatedVisibility(
                    visible = visible,
                    enter = fadeIn(tween(500, delayMillis = 800))
                ) {
                    OutlinedButton(
                        onClick = onRematch,
                        modifier = Modifier
                            .fillMaxWidth(0.7f)
                            .height(54.dp),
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
                        Icon(Icons.Default.Refresh, null, modifier = Modifier.size(22.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            "REMATCH",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 2.sp
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }

            // Button - animated entry
            AnimatedVisibility(
                visible = visible,
                enter = fadeIn(tween(500, delayMillis = 900))
            ) {
                val backHomeInteractionSource = remember { MutableInteractionSource() }
                val isBackHomePressed by backHomeInteractionSource.collectIsPressedAsState()
                val backHomeScale by animateFloatAsState(
                    targetValue = if (isBackHomePressed) 0.96f else 1.0f,
                    animationSpec = spring(dampingRatio = 0.6f, stiffness = 500f),
                    label = "backHomeScale"
                )

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.graphicsLayer { scaleX = backHomeScale; scaleY = backHomeScale }
                ) {
                    Box(
                        modifier = Modifier
                            .width(200.dp)
                            .height(50.dp)
                            .blur(20.dp)
                            .alpha(0.2f)
                            .background(CricketGreen, RoundedCornerShape(16.dp))
                    )
                    Button(
                        onClick = onBackToHome,
                        interactionSource = backHomeInteractionSource,
                        modifier = Modifier
                            .fillMaxWidth(0.7f)
                            .height(58.dp),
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
                                        listOf(
                                            Color(0xFF1B5E20),
                                            Color(0xFF2E7D32),
                                            Color(0xFF1B5E20)
                                        )
                                    ),
                                    RoundedCornerShape(18.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Home, null, tint = Color.White)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    "BACK TO HOME",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    letterSpacing = 1.sp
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
private fun MatchStatItem(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            value,
            fontSize = 16.sp,
            fontWeight = FontWeight.ExtraBold,
            color = color
        )
        Text(
            label,
            fontSize = 8.sp,
            color = Color(0xFF546E7A),
            letterSpacing = 1.sp
        )
    }
}
