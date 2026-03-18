package com.cricketcards.ui.screens

import androidx.compose.runtime.*
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.cricketcards.game.GameViewModel
import com.cricketcards.multiplayer.MultiplayerMode
import com.cricketcards.multiplayer.MultiplayerViewModel

sealed class Screen(val route: String) {
    data object Home : Screen("home")
    data object Game : Screen("game")
    data object Multiplayer : Screen("multiplayer")
}

@Composable
fun CricketCardsApp() {
    val navController = rememberNavController()
    val viewModel: GameViewModel = viewModel()
    val multiplayerViewModel: MultiplayerViewModel = viewModel()

    val gameState by viewModel.gameState.collectAsState()
    val mpUiState by multiplayerViewModel.uiState.collectAsState()
    val mpMode by multiplayerViewModel.mode.collectAsState()

    NavHost(
        navController = navController,
        startDestination = Screen.Home.route
    ) {
        composable(Screen.Home.route) {
            HomeScreen(
                onPlayGame = { format ->
                    viewModel.startGame(rounds = 10, format = format)
                    navController.navigate(Screen.Game.route)
                },
                onMultiplayer = { format ->
                    multiplayerViewModel.setGameFormat(format)
                    navController.navigate(Screen.Multiplayer.route)
                }
            )
        }

        composable(Screen.Game.route) {
            GameScreen(
                gameState = gameState,
                onStatSelected = { stat -> viewModel.selectStat(stat) },
                onNextRound = { viewModel.nextRound() },
                onBackToHome = {
                    navController.popBackStack(Screen.Home.route, inclusive = false)
                }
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
