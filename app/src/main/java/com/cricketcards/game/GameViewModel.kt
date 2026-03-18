package com.cricketcards.game

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cricketcards.data.model.CricketCard
import com.cricketcards.data.model.GameFormat
import com.cricketcards.data.model.StatCategory
import com.cricketcards.data.repository.CardRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class GameViewModel : ViewModel() {

    private val repository = CardRepository()
    private val engine = GameEngine()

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

    fun startGame(rounds: Int = 5, format: GameFormat = GameFormat.ODI) {
        val cards = repository.getSampleCards(format)
        _allCards.value = cards
        if (cards.isEmpty()) return
        _gameState.value = engine.initGame(cards, rounds)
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

        // If it's opponent's turn, auto-pick after a delay
        if (next.phase == GamePhase.PICK_STAT && !next.isPlayerTurn) {
            viewModelScope.launch {
                delay(1500) // Thinking delay
                val stat = engine.aiPickStat(next)
                _gameState.value = engine.selectStat(_gameState.value, stat)
            }
        }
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
}
