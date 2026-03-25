package com.cricketcards.game

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.cricketcards.data.SettingsManager
import com.cricketcards.data.model.CricketCard
import com.cricketcards.data.model.Difficulty
import com.cricketcards.data.model.GameFormat
import com.cricketcards.data.model.StatCategory
import com.cricketcards.data.repository.CardRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate

class GameViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = CardRepository()
    private val engine = GameEngine()
    private val tournamentEngine = TournamentEngine()
    private val settingsManager = SettingsManager.getInstance(application)

    private val _allCards = MutableStateFlow<List<CricketCard>>(emptyList())
    val allCards: StateFlow<List<CricketCard>> = _allCards.asStateFlow()

    private val _gameState = MutableStateFlow(GameState(
        playerDeck = emptyList(),
        opponentDeck = emptyList(),
        currentPlayerCard = null,
        currentOpponentCard = null
    ))
    val gameState: StateFlow<GameState> = _gameState.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    // Track current game settings for match history
    private var currentFormat: GameFormat = GameFormat.ODI
    private var currentDifficulty: Difficulty = Difficulty.MEDIUM

    // Tournament state
    private val _tournamentState = MutableStateFlow(TournamentState())
    val tournamentState: StateFlow<TournamentState> = _tournamentState.asStateFlow()

    private val _isTournamentMode = MutableStateFlow(false)
    val isTournamentMode: StateFlow<Boolean> = _isTournamentMode.asStateFlow()

    fun startGame(rounds: Int = 5, format: GameFormat = GameFormat.ODI, difficulty: Difficulty = Difficulty.MEDIUM) {
        currentFormat = format
        currentDifficulty = difficulty
        val cards = repository.getSampleCards(format)
        _allCards.value = cards
        if (cards.isEmpty()) return
        _gameState.value = engine.initGame(cards, rounds, difficulty)
    }

    /** Complete the toss and move to PICK_STAT phase */
    fun completeToss() {
        val current = _gameState.value
        if (current.phase != GamePhase.TOSS) return
        val next = current.copy(phase = GamePhase.PICK_STAT)
        _gameState.value = next

        // If opponent won toss, auto-pick after delay
        if (!next.isPlayerTurn) {
            viewModelScope.launch {
                delay(1500)
                val stat = engine.aiPickStat(next)
                _gameState.value = engine.selectStat(_gameState.value, stat)
            }
        }
    }

    fun selectStat(stat: StatCategory) {
        val current = _gameState.value
        if (current.phase != GamePhase.PICK_STAT) return
        _gameState.value = engine.selectStat(current, stat)
    }

    fun nextRound() {
        val current = _gameState.value
        val next = engine.nextRound(current)
        _gameState.value = next

        // Save match result when game is over
        if (next.phase == GamePhase.GAME_OVER) {
            saveMatchResult(next)
        }

        // If it's opponent's turn, auto-pick after a delay
        if (next.phase == GamePhase.PICK_STAT && !next.isPlayerTurn) {
            viewModelScope.launch {
                delay(1500) // Thinking delay
                val stat = engine.aiPickStat(next)
                _gameState.value = engine.selectStat(_gameState.value, stat)
            }
        }
    }

    private fun saveMatchResult(state: GameState) {
        val result = when {
            state.playerScore > state.opponentScore -> "WIN"
            state.playerScore < state.opponentScore -> "LOSS"
            else -> "DRAW"
        }
        val entry = "$result|${state.playerScore}|${state.opponentScore}|${currentFormat.display}|${currentDifficulty.display}|${LocalDate.now()}"
        settingsManager.addMatchResult(entry)
    }

    /** Rematch with same settings */
    fun rematch() {
        startGame(rounds = 10, format = currentFormat, difficulty = currentDifficulty)
    }

    /** Try to fetch a live card from the API */
    fun fetchLiveCard(playerName: String) {
        viewModelScope.launch {
            _isLoading.value = true
            val card = repository.fetchPlayerCard(playerName)
            if (card != null) {
                _allCards.value = _allCards.value + card
            }
            _isLoading.value = false
        }
    }

    // --- Tournament Methods ---

    fun startTournament(format: GameFormat, difficulty: Difficulty) {
        _isTournamentMode.value = true
        _tournamentState.value = tournamentEngine.initTournament(format, difficulty)
    }

    /** Start the player's current tournament match */
    fun startTournamentMatch() {
        val tState = _tournamentState.value
        val cards = repository.getSampleCards(tState.format)
        _allCards.value = cards
        if (cards.isEmpty()) return

        val rounds = tState.stage.roundsPerMatch
        _gameState.value = engine.initGame(cards, rounds, tState.difficulty)
        _tournamentState.value = tState.copy(isShowingBracket = false)
    }

    /** Called when a tournament match ends (game over phase) */
    fun onTournamentMatchOver() {
        val gState = _gameState.value
        val tState = _tournamentState.value
        if (!tState.isActive) return // Prevent double-call

        // Record the result
        val updated = tournamentEngine.recordPlayerMatchResult(
            tState, gState.playerScore, gState.opponentScore
        )

        // Advance (simulates CPU matches and moves to next stage)
        val advanced = tournamentEngine.advanceToNextMatch(updated)
        // Ensure we go back to bracket view
        _tournamentState.value = advanced.copy(isShowingBracket = true)
    }

    fun getTournamentOpponentName(): String {
        val tState = _tournamentState.value
        val opponent = tournamentEngine.getPlayerOpponent(tState)
        return opponent?.let { "${it.flagEmoji} ${it.name}" } ?: "Opponent"
    }

    fun getPlayerTeamName(): String {
        val tState = _tournamentState.value
        val team = tournamentEngine.getPlayerTeam(tState)
        return team?.let { "${it.flagEmoji} ${it.name}" } ?: "Your Team"
    }

    fun exitTournament() {
        _isTournamentMode.value = false
        _tournamentState.value = TournamentState()
    }
}
