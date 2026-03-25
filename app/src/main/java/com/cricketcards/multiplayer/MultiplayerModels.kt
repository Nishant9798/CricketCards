package com.cricketcards.multiplayer

import com.cricketcards.data.model.CricketCard
import com.cricketcards.data.model.StatCategory

// --- Network Messages ---

sealed class NetMessage(val type: String) {
    data class PlayerJoined(val player: PlayerInfo) : NetMessage("PLAYER_JOINED")
    data class GameStarted(val state: MPGameState) : NetMessage("GAME_STARTED")
    data class StateUpdate(val state: MPGameState) : NetMessage("STATE")
    data class StatPicked(val playerId: String, val stat: StatCategory) : NetMessage("STAT_PICKED")
    data class RoundResult(
        val winnerId: String?,
        val stat: StatCategory,
        val playedCards: Map<String, String>, // playerId -> cardName
        val values: Map<String, Double>
    ) : NetMessage("ROUND_RESULT")
    data class NextRound(val state: MPGameState) : NetMessage("NEXT_ROUND")
    data class PlayerEliminated(val playerId: String) : NetMessage("PLAYER_ELIMINATED")
    data class GameOver(val winnerId: String, val state: MPGameState) : NetMessage("GAME_OVER")
    data class Error(val message: String) : NetMessage("ERROR")
}

// --- Player Info ---

data class PlayerInfo(
    val id: String,
    val name: String
)

// --- Multiplayer Game State (sent over network) ---

data class MPGameState(
    val phase: MPGamePhase,
    val players: List<PlayerInfo>,
    val cardCounts: Map<String, Int>,       // playerId -> deck size
    val currentCards: Map<String, String>,   // playerId -> card id (only shown when revealed)
    val turnPlayerId: String,
    val roundNumber: Int,
    val activePlayers: List<String>,         // playerIds still in game
    val lastResult: MPRoundResult? = null,
    val rerollsLeft: Map<String, Int> = emptyMap() // playerId -> rerolls remaining
)

data class MPRoundResult(
    val winnerId: String?,                   // null = draw
    val stat: StatCategory,
    val cardNames: Map<String, String>,      // playerId -> card name
    val values: Map<String, Double>          // playerId -> stat value
)

enum class MPGamePhase {
    WAITING_FOR_PLAYERS,
    DEALING,
    PICK_STAT,
    REVEALING,
    ROUND_RESULT,
    GAME_OVER
}

// --- UI State ---

data class MultiplayerUiState(
    val screen: MPScreen = MPScreen.LOBBY,
    val roomCode: String = "",
    val myPlayerId: String = "",
    val myName: String = "",
    val isHost: Boolean = false,
    val players: List<PlayerInfo> = emptyList(),
    val targetPlayerCount: Int = 2,
    // Game state
    val phase: MPGamePhase = MPGamePhase.WAITING_FOR_PLAYERS,
    val isMyTurn: Boolean = false,
    val turnPlayerName: String = "",
    val myCard: CricketCard? = null,
    val opponentCards: Map<String, CricketCard> = emptyMap(), // only filled on reveal
    val cardCounts: Map<String, Int> = emptyMap(),
    val roundNumber: Int = 0,
    val activePlayers: List<String> = emptyList(),
    val lastResult: MPRoundResult? = null,
    // Game over
    val winnerId: String? = null,
    val winnerName: String = "",
    // Reroll
    val rerollsLeft: Int = 3,
    // Status
    val error: String? = null,
    val isConnecting: Boolean = false,
    // Emotes
    val recentEmotes: List<EmoteMessage> = emptyList(),
    // Ready state
    val readyPlayers: Set<String> = emptySet(),
    // Spectator mode
    val isSpectator: Boolean = false
)

enum class MPScreen {
    LOBBY,
    GAME,
    GAME_OVER
}

// --- Emotes ---

enum class GameEmote(val emoji: String, val label: String) {
    NICE("👏", "Nice!"),
    GG("🤝", "GG"),
    SIX("🏏", "Six!"),
    WICKET("🎯", "Wicket!"),
    FIRE("🔥", "Fire!"),
    LAUGH("😂", "Haha"),
    CRY("😢", "Sad"),
    TROPHY("🏆", "Champ!")
}

data class EmoteMessage(
    val playerId: String,
    val playerName: String,
    val emote: GameEmote,
    val timestamp: Long = System.currentTimeMillis()
)
