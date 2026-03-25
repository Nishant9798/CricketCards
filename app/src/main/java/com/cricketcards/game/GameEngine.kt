package com.cricketcards.game

import com.cricketcards.data.model.*

data class GameState(
    val playerDeck: List<CricketCard>,
    val opponentDeck: List<CricketCard>,
    val currentPlayerCard: CricketCard?,
    val currentOpponentCard: CricketCard?,
    val selectedStat: StatCategory? = null,
    val roundResult: RoundResult? = null,
    val playerScore: Int = 0,
    val opponentScore: Int = 0,
    val roundNumber: Int = 1,
    val totalRounds: Int = 5,
    val isPlayerTurn: Boolean = true,
    val phase: GamePhase = GamePhase.NOT_STARTED,
    val showOpponentCard: Boolean = false,
    val difficulty: Difficulty = Difficulty.MEDIUM,
    val tossWonByPlayer: Boolean = true
)

enum class GamePhase {
    NOT_STARTED,
    TOSS,            // Coin toss to decide who picks first
    PICK_STAT,       // Player picks a stat to compare
    REVEAL,          // Both cards revealed, compare
    ROUND_RESULT,    // Show who won the round
    GAME_OVER        // Game finished
}

enum class RoundResult {
    PLAYER_WIN, OPPONENT_WIN, DRAW
}

class GameEngine {

    fun initGame(allCards: List<CricketCard>, rounds: Int = 5, difficulty: Difficulty = Difficulty.MEDIUM): GameState {
        val shuffled = allCards.shuffled()
        val half = shuffled.size / 2
        val playerCards = shuffled.take(half).toMutableList()
        val opponentCards = shuffled.drop(half).take(half).toMutableList()

        // On EASY, give player better cards by sorting decks
        val finalPlayerCards = when (difficulty) {
            Difficulty.EASY -> playerCards.sortedByDescending { it.rating }
            Difficulty.HARD -> playerCards.sortedBy { it.rating }
            else -> playerCards
        }
        val finalOpponentCards = when (difficulty) {
            Difficulty.EASY -> opponentCards.sortedBy { it.rating }
            Difficulty.HARD -> opponentCards.sortedByDescending { it.rating }
            else -> opponentCards
        }

        val tossResult = Math.random() < 0.5 // 50/50 coin flip

        return GameState(
            playerDeck = finalPlayerCards,
            opponentDeck = finalOpponentCards,
            currentPlayerCard = finalPlayerCards.firstOrNull(),
            currentOpponentCard = finalOpponentCards.firstOrNull(),
            totalRounds = rounds.coerceAtMost(half),
            phase = GamePhase.TOSS,
            difficulty = difficulty,
            isPlayerTurn = tossResult,
            tossWonByPlayer = tossResult
        )
    }

    fun selectStat(state: GameState, stat: StatCategory): GameState {
        if (state.phase != GamePhase.PICK_STAT) return state

        val playerCard = state.currentPlayerCard ?: return state
        val opponentCard = state.currentOpponentCard ?: return state

        val playerValue = playerCard.getStatValue(stat)
        val opponentValue = opponentCard.getStatValue(stat)

        val result = if (stat.lowerIsBetter()) {
            // For bowling avg/economy: lower is better, but 0 means no data
            when {
                playerValue == 0.0 && opponentValue == 0.0 -> RoundResult.DRAW
                playerValue == 0.0 -> RoundResult.OPPONENT_WIN
                opponentValue == 0.0 -> RoundResult.PLAYER_WIN
                playerValue < opponentValue -> RoundResult.PLAYER_WIN
                opponentValue < playerValue -> RoundResult.OPPONENT_WIN
                else -> RoundResult.DRAW
            }
        } else {
            when {
                playerValue > opponentValue -> RoundResult.PLAYER_WIN
                opponentValue > playerValue -> RoundResult.OPPONENT_WIN
                else -> RoundResult.DRAW
            }
        }

        val newPlayerScore = state.playerScore + if (result == RoundResult.PLAYER_WIN) 1 else 0
        val newOpponentScore = state.opponentScore + if (result == RoundResult.OPPONENT_WIN) 1 else 0

        return state.copy(
            selectedStat = stat,
            roundResult = result,
            playerScore = newPlayerScore,
            opponentScore = newOpponentScore,
            phase = GamePhase.ROUND_RESULT,
            showOpponentCard = true
        )
    }

    fun nextRound(state: GameState): GameState {
        if (state.roundNumber >= state.totalRounds) {
            return state.copy(phase = GamePhase.GAME_OVER)
        }

        val nextIndex = state.roundNumber // 0-indexed, so roundNumber is the next index
        val nextPlayerCard = state.playerDeck.getOrNull(nextIndex)
        val nextOpponentCard = state.opponentDeck.getOrNull(nextIndex)

        if (nextPlayerCard == null || nextOpponentCard == null) {
            return state.copy(phase = GamePhase.GAME_OVER)
        }

        // Winner picks next stat; on draw, same player keeps the turn
        val nextTurn = when (state.roundResult) {
            RoundResult.PLAYER_WIN -> true
            RoundResult.OPPONENT_WIN -> false
            RoundResult.DRAW, null -> state.isPlayerTurn
        }

        return state.copy(
            currentPlayerCard = nextPlayerCard,
            currentOpponentCard = nextOpponentCard,
            selectedStat = null,
            roundResult = null,
            roundNumber = state.roundNumber + 1,
            isPlayerTurn = nextTurn,
            phase = GamePhase.PICK_STAT,
            showOpponentCard = false
        )
    }

    /** Let the AI opponent pick a stat based on difficulty level */
    fun aiPickStat(state: GameState): StatCategory {
        val opponentCard = state.currentOpponentCard ?: return StatCategory.RUNS
        val playerCard = state.currentPlayerCard
        val stats = StatCategory.entries

        return when (state.difficulty) {
            // EASY: picks a random stat (sometimes picks bad ones)
            Difficulty.EASY -> stats.random()

            // MEDIUM: picks the stat where opponent card is strongest (doesn't look at player card)
            Difficulty.MEDIUM -> stats.maxByOrNull { stat ->
                val value = opponentCard.getStatValue(stat)
                if (stat.lowerIsBetter()) {
                    if (value == 0.0) -1000.0 else -value
                } else {
                    value
                }
            } ?: StatCategory.RUNS

            // HARD: picks the stat where AI has maximum advantage over player card
            Difficulty.HARD -> {
                if (playerCard == null) return stats.random()
                stats.maxByOrNull { stat ->
                    val opponentValue = opponentCard.getStatValue(stat)
                    val playerValue = playerCard.getStatValue(stat)
                    if (stat.lowerIsBetter()) {
                        if (opponentValue == 0.0) -1000.0
                        else if (playerValue == 0.0) 1000.0
                        else playerValue - opponentValue // bigger diff = better for AI
                    } else {
                        opponentValue - playerValue
                    }
                } ?: StatCategory.RUNS
            }
        }
    }
}
