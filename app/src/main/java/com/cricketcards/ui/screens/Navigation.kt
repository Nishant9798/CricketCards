package com.cricketcards.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.runtime.*
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.cricketcards.game.GamePhase
import com.cricketcards.game.GameViewModel
import com.cricketcards.multiplayer.MultiplayerMode
import com.cricketcards.multiplayer.MultiplayerViewModel
import com.cricketcards.ui.sound.rememberBackgroundMusic

sealed class Screen(val route: String) {
    data object Home : Screen("home")
    data object Game : Screen("game")
    data object Multiplayer : Screen("multiplayer")
    data object Tournament : Screen("tournament")
    data object Settings : Screen("settings")
    data object MatchHistory : Screen("match_history")
    data object Club : Screen("club")
}

@Composable
fun CricketCardsApp() {
    val navController = rememberNavController()
    val viewModel: GameViewModel = viewModel()
    val multiplayerViewModel: MultiplayerViewModel = viewModel()

    val gameState by viewModel.gameState.collectAsState()
    val mpUiState by multiplayerViewModel.uiState.collectAsState()
    val mpMode by multiplayerViewModel.mode.collectAsState()
    val tournamentState by viewModel.tournamentState.collectAsState()

    // Background music
    rememberBackgroundMusic()

    NavHost(
        navController = navController,
        startDestination = Screen.Home.route,
        enterTransition = {
            fadeIn(tween(300)) + slideInHorizontally(
                initialOffsetX = { it / 4 },
                animationSpec = tween(300)
            )
        },
        exitTransition = {
            fadeOut(tween(200)) + slideOutHorizontally(
                targetOffsetX = { -it / 4 },
                animationSpec = tween(200)
            )
        },
        popEnterTransition = {
            fadeIn(tween(300)) + slideInHorizontally(
                initialOffsetX = { -it / 4 },
                animationSpec = tween(300)
            )
        },
        popExitTransition = {
            fadeOut(tween(200)) + slideOutHorizontally(
                targetOffsetX = { it / 4 },
                animationSpec = tween(200)
            )
        }
    ) {
        composable(Screen.Home.route) {
            HomeScreen(
                onPlayGame = { format, difficulty ->
                    viewModel.startGame(rounds = 10, format = format, difficulty = difficulty)
                    navController.navigate(Screen.Game.route)
                },
                onMultiplayer = { format ->
                    multiplayerViewModel.setGameFormat(format)
                    navController.navigate(Screen.Multiplayer.route)
                },
                onTournament = { format, difficulty ->
                    viewModel.startTournament(format, difficulty)
                    navController.navigate(Screen.Tournament.route)
                },
                onSettings = {
                    navController.navigate(Screen.Settings.route)
                },
                onMatchHistory = {
                    navController.navigate(Screen.MatchHistory.route)
                },
                onClub = {
                    navController.navigate(Screen.Club.route)
                }
            )
        }

        composable(Screen.Settings.route) {
            SettingsScreen(
                onBack = { navController.popBackStack() }
            )
        }

        composable(Screen.MatchHistory.route) {
            MatchHistoryScreen(
                onBack = { navController.popBackStack() }
            )
        }

        composable(Screen.Club.route) {
            ClubScreen(
                onBack = { navController.popBackStack() }
            )
        }

        composable(Screen.Game.route) {
            GameScreen(
                gameState = gameState,
                onStatSelected = { stat -> viewModel.selectStat(stat) },
                onNextRound = { viewModel.nextRound() },
                onBackToHome = {
                    navController.popBackStack(Screen.Home.route, inclusive = false)
                },
                onRematch = { viewModel.rematch() },
                onTossComplete = { viewModel.completeToss() }
            )
        }

        composable(Screen.Tournament.route) {
            TournamentScreen(
                tournamentState = tournamentState,
                gameState = gameState,
                playerTeamName = viewModel.getPlayerTeamName(),
                opponentTeamName = viewModel.getTournamentOpponentName(),
                onStartMatch = {
                    // Check if there's a player match to play
                    val tState = tournamentState
                    val hasPlayerMatch = tState.matches.any { it.isPlayerMatch && it.winner == null }
                    if (hasPlayerMatch) {
                        viewModel.startTournamentMatch()
                    }
                },
                onStatSelected = { stat -> viewModel.selectStat(stat) },
                onNextRound = { viewModel.nextRound() },
                onMatchOver = { viewModel.onTournamentMatchOver() },
                onBackToHome = {
                    viewModel.exitTournament()
                    navController.popBackStack(Screen.Home.route, inclusive = false)
                },
                onTossComplete = { viewModel.completeToss() }
            )
        }

        composable(Screen.Multiplayer.route) {
            MultiplayerScreen(
                uiState = mpUiState,
                mpMode = mpMode,
                onSelectMode = { mode ->
                    multiplayerViewModel.setMode(mode)
                },
                onCreateRoom = { playerCount, name ->
                    if (mpMode == MultiplayerMode.ONLINE) {
                        multiplayerViewModel.createRoomOnline(playerCount, name)
                    } else {
                        multiplayerViewModel.createRoom(playerCount, name)
                    }
                },
                onJoinRoom = { code, name ->
                    if (mpMode == MultiplayerMode.ONLINE) {
                        multiplayerViewModel.joinRoomOnline(code, name)
                    } else {
                        multiplayerViewModel.joinRoom(code, name)
                    }
                },
                onStartGame = {
                    multiplayerViewModel.startGame()
                },
                onStatSelected = { stat ->
                    multiplayerViewModel.selectStat(stat)
                },
                onReroll = {
                    multiplayerViewModel.reroll()
                },
                onLeave = {
                    multiplayerViewModel.leaveGame()
                    navController.popBackStack(Screen.Home.route, inclusive = false)
                }
            )
        }
    }
}
