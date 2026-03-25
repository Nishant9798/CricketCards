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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cricketcards.data.model.StatCategory
import com.cricketcards.game.GamePhase
import com.cricketcards.game.GameState
import com.cricketcards.game.TournamentMatch
import com.cricketcards.game.TournamentStage
import com.cricketcards.game.TournamentState
import com.cricketcards.game.TournamentTeam
import com.cricketcards.ui.theme.*

@Composable
fun TournamentScreen(
    tournamentState: TournamentState,
    gameState: GameState,
    playerTeamName: String,
    opponentTeamName: String,
    onStartMatch: () -> Unit,
    onStatSelected: (StatCategory) -> Unit,
    onNextRound: () -> Unit,
    onMatchOver: () -> Unit,
    onBackToHome: () -> Unit,
    onTossComplete: () -> Unit = {}
) {
    if (tournamentState.isShowingBracket) {
        TournamentBracketView(
            tournamentState = tournamentState,
            playerTeamName = playerTeamName,
            opponentTeamName = opponentTeamName,
            onStartMatch = onStartMatch,
            onBackToHome = onBackToHome
        )
    } else {
        // Auto-return to bracket when game is over
        LaunchedEffect(gameState.phase) {
            if (gameState.phase == GamePhase.GAME_OVER) {
                kotlinx.coroutines.delay(2500) // Show result briefly
                onMatchOver()
            }
        }

        // Playing a match - use the regular GameScreen
        GameScreen(
            gameState = gameState,
            onStatSelected = onStatSelected,
            onNextRound = onNextRound,
            onBackToHome = onBackToHome,
            onTossComplete = onTossComplete
        )
    }
}

@Composable
private fun TournamentBracketView(
    tournamentState: TournamentState,
    playerTeamName: String,
    opponentTeamName: String,
    onStartMatch: () -> Unit,
    onBackToHome: () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "tournament")
    val glowPulse by infiniteTransition.animateFloat(
        initialValue = 0.3f, targetValue = 0.8f,
        animationSpec = infiniteRepeatable(tween(2000, easing = EaseInOutSine), RepeatMode.Reverse),
        label = "bracketGlow"
    )
    val trophyBounce by infiniteTransition.animateFloat(
        initialValue = 1f, targetValue = 1.1f,
        animationSpec = infiniteRepeatable(tween(1500, easing = EaseInOutSine), RepeatMode.Reverse),
        label = "trophyBounce"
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBackToHome) {
                    Icon(Icons.Default.ArrowBack, "Back", tint = Color(0xFF607D8B))
                }
                Text(
                    "TOURNAMENT",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = GoldAccent,
                    letterSpacing = 3.sp
                )
                Spacer(modifier = Modifier.width(48.dp))
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Tournament trophy icon
            Box(contentAlignment = Alignment.Center) {
                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .blur(30.dp)
                        .alpha(glowPulse * 0.4f)
                        .background(GoldAccent, CircleShape)
                )
                Icon(
                    Icons.Default.EmojiEvents,
                    contentDescription = null,
                    modifier = Modifier
                        .size(50.dp)
                        .scale(trophyBounce),
                    tint = GoldAccent
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Stage indicator
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color(0xFF0E1A2B).copy(alpha = 0.7f),
                border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.4f))
            ) {
                Text(
                    tournamentState.stage.display.uppercase(),
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = GoldAccent,
                    letterSpacing = 3.sp
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Player team info
            Text(
                "You are playing as $playerTeamName",
                fontSize = 12.sp,
                color = Color(0xFF78909C)
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Check for champion
            if (tournamentState.champion != null) {
                ChampionView(
                    champion = tournamentState.champion,
                    isPlayerChampion = tournamentState.champion.isPlayer,
                    onBackToHome = onBackToHome
                )
            } else if (tournamentState.playerEliminated) {
                EliminatedView(onBackToHome = onBackToHome)
            } else {
                // Show bracket
                // Quarter-Finals
                if (tournamentState.quarterFinalResults.isNotEmpty() || tournamentState.stage == TournamentStage.QUARTER_FINAL) {
                    BracketStageSection(
                        title = "QUARTER-FINALS",
                        matches = if (tournamentState.stage == TournamentStage.QUARTER_FINAL)
                            tournamentState.matches
                        else
                            tournamentState.quarterFinalResults,
                        isCurrentStage = tournamentState.stage == TournamentStage.QUARTER_FINAL
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                }

                // Semi-Finals
                if (tournamentState.semiFinalResults.isNotEmpty() || tournamentState.stage == TournamentStage.SEMI_FINAL) {
                    BracketStageSection(
                        title = "SEMI-FINALS",
                        matches = if (tournamentState.stage == TournamentStage.SEMI_FINAL)
                            tournamentState.matches
                        else
                            tournamentState.semiFinalResults,
                        isCurrentStage = tournamentState.stage == TournamentStage.SEMI_FINAL
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                }

                // Final
                if (tournamentState.stage == TournamentStage.FINAL) {
                    BracketStageSection(
                        title = "FINAL",
                        matches = tournamentState.matches,
                        isCurrentStage = true
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                }

                // Play match button (if player has a pending match)
                val hasPlayerMatch = tournamentState.matches.any { it.isPlayerMatch && it.winner == null }
                if (hasPlayerMatch) {
                    Spacer(modifier = Modifier.height(8.dp))

                    // Next opponent info
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xFF0E1A2B).copy(alpha = 0.6f),
                        border = BorderStroke(1.dp, Color(0xFF2A3A4A))
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                "YOUR NEXT MATCH",
                                fontSize = 10.sp,
                                color = Color(0xFF607D8B),
                                letterSpacing = 2.sp
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    playerTeamName,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = CricketGreenLight
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Surface(
                                    shape = CircleShape,
                                    color = Color(0xFF162544),
                                    border = BorderStroke(1.dp, Color(0xFF2A3A4A))
                                ) {
                                    Text(
                                        "VS",
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color(0xFF78909C)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    opponentTeamName,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFFEF9A9A)
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                "${tournamentState.stage.roundsPerMatch} rounds",
                                fontSize = 11.sp,
                                color = Color(0xFF546E7A)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    // Play button
                    Button(
                        onClick = onStartMatch,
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
                                    modifier = Modifier.size(24.dp),
                                    tint = Color.White
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    "PLAY MATCH",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    letterSpacing = 2.sp
                                )
                            }
                        }
                    }
                } else {
                    // All matches in stage complete, show "Continue" to advance
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = onStartMatch, // This triggers advanceToNextMatch via ViewModel
                        modifier = Modifier
                            .fillMaxWidth(0.7f)
                            .height(54.dp),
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
                                Text(
                                    "NEXT STAGE",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    letterSpacing = 2.sp
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Icon(Icons.Default.ArrowForward, null, tint = Color.White, modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun BracketStageSection(
    title: String,
    matches: List<TournamentMatch>,
    isCurrentStage: Boolean
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Stage title
        Text(
            title,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = if (isCurrentStage) GoldAccent else Color(0xFF546E7A),
            letterSpacing = 2.sp
        )
        Spacer(modifier = Modifier.height(8.dp))

        // Match cards
        matches.forEach { match ->
            MatchCard(match = match, isCurrentStage = isCurrentStage)
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun MatchCard(match: TournamentMatch, isCurrentStage: Boolean) {
    val isPlayed = match.winner != null
    val borderColor = when {
        match.isPlayerMatch && !isPlayed && isCurrentStage -> GoldAccent.copy(alpha = 0.6f)
        match.isPlayerMatch && isPlayed -> CricketGreenLight.copy(alpha = 0.4f)
        isPlayed -> Color(0xFF2A3A4A)
        else -> Color(0xFF1A2A3A)
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFF0E1A2B).copy(alpha = if (isCurrentStage) 0.8f else 0.5f),
        border = BorderStroke(1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Team 1
            TeamLabel(
                team = match.team1,
                score = if (isPlayed) match.team1Score else null,
                isWinner = match.winner == match.team1,
                modifier = Modifier.weight(1f)
            )

            // VS / Score
            if (isPlayed) {
                Surface(
                    shape = CircleShape,
                    color = Color(0xFF162544),
                    border = BorderStroke(1.dp, Color(0xFF2A3A4A))
                ) {
                    Text(
                        "${match.team1Score}-${match.team2Score}",
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = GoldAccent
                    )
                }
            } else {
                Text(
                    "VS",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF546E7A),
                    modifier = Modifier.padding(horizontal = 8.dp)
                )
            }

            // Team 2
            TeamLabel(
                team = match.team2,
                score = if (isPlayed) match.team2Score else null,
                isWinner = match.winner == match.team2,
                modifier = Modifier.weight(1f),
                alignEnd = true
            )
        }
    }
}

@Composable
private fun TeamLabel(
    team: TournamentTeam,
    score: Int?,
    isWinner: Boolean,
    modifier: Modifier = Modifier,
    alignEnd: Boolean = false
) {
    val textColor = when {
        team.isPlayer -> CricketGreenLight
        isWinner -> GoldAccent
        score != null && !isWinner -> Color(0xFF546E7A) // lost team dimmed
        else -> Color(0xFF90A4AE)
    }

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = if (alignEnd) Arrangement.End else Arrangement.Start
    ) {
        if (alignEnd && isWinner) {
            Icon(
                Icons.Default.Star,
                contentDescription = null,
                modifier = Modifier.size(14.dp),
                tint = GoldAccent
            )
            Spacer(modifier = Modifier.width(4.dp))
        }

        Text(
            "${team.flagEmoji} ${team.name}",
            fontSize = 14.sp,
            fontWeight = if (team.isPlayer || isWinner) FontWeight.ExtraBold else FontWeight.Medium,
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        if (!alignEnd && isWinner) {
            Spacer(modifier = Modifier.width(4.dp))
            Icon(
                Icons.Default.Star,
                contentDescription = null,
                modifier = Modifier.size(14.dp),
                tint = GoldAccent
            )
        }
    }
}

@Composable
private fun ChampionView(
    champion: TournamentTeam,
    isPlayerChampion: Boolean,
    onBackToHome: () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "champion")
    val trophyScale by infiniteTransition.animateFloat(
        initialValue = 1f, targetValue = 1.12f,
        animationSpec = infiniteRepeatable(tween(1800, easing = EaseInOutSine), RepeatMode.Reverse),
        label = "champTrophy"
    )
    val glowAlpha by infiniteTransition.animateFloat(
        initialValue = 0.3f, targetValue = 0.8f,
        animationSpec = infiniteRepeatable(tween(2000, easing = EaseInOutSine), RepeatMode.Reverse),
        label = "champGlow"
    )

    val resultColor = if (isPlayerChampion) Color(0xFF43A047) else Color(0xFFE53935)

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(20.dp))

        // Trophy with glow
        Box(contentAlignment = Alignment.Center) {
            Box(
                modifier = Modifier
                    .size(160.dp)
                    .blur(50.dp)
                    .alpha(glowAlpha * 0.5f)
                    .background(if (isPlayerChampion) GoldAccent else resultColor, CircleShape)
            )
            Icon(
                Icons.Default.EmojiEvents,
                contentDescription = null,
                modifier = Modifier
                    .size(100.dp)
                    .scale(trophyScale),
                tint = if (isPlayerChampion) GoldAccent else Color(0xFF78909C)
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            if (isPlayerChampion) "CHAMPION!" else "TOURNAMENT OVER",
            fontSize = 36.sp,
            fontWeight = FontWeight.ExtraBold,
            color = if (isPlayerChampion) GoldAccent else resultColor,
            letterSpacing = 4.sp
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            if (isPlayerChampion) "You won the tournament as ${champion.flagEmoji} ${champion.name}!"
            else "${champion.flagEmoji} ${champion.name} wins the tournament!",
            fontSize = 15.sp,
            color = Color(0xFF78909C),
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(40.dp))

        Button(
            onClick = onBackToHome,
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
                            listOf(Color(0xFF1B5E20), Color(0xFF2E7D32), Color(0xFF1B5E20))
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

@Composable
private fun EliminatedView(onBackToHome: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(40.dp))

        Icon(
            Icons.Default.SentimentDissatisfied,
            contentDescription = null,
            modifier = Modifier.size(80.dp),
            tint = Color(0xFFE53935)
        )

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            "ELIMINATED!",
            fontSize = 36.sp,
            fontWeight = FontWeight.ExtraBold,
            color = Color(0xFFE53935),
            letterSpacing = 4.sp
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            "You've been knocked out of the tournament.\nBetter luck next time!",
            fontSize = 15.sp,
            color = Color(0xFF78909C),
            textAlign = TextAlign.Center,
            lineHeight = 22.sp
        )

        Spacer(modifier = Modifier.height(40.dp))

        Button(
            onClick = onBackToHome,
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
                            listOf(Color(0xFF1B5E20), Color(0xFF2E7D32), Color(0xFF1B5E20))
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
