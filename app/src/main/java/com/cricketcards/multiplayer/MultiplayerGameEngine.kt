package com.cricketcards.multiplayer

import com.cricketcards.data.model.CricketCard
import com.cricketcards.data.model.StatCategory
import com.cricketcards.data.model.getStatValue
import com.cricketcards.data.model.lowerIsBetter

class MultiplayerGameEngine {

    /**
     * Deal cards equally among players. Remainder cards are discarded.
     * Returns playerId -> deck (list of cards).
     */
    fun dealCards(
        allCards: List<CricketCard>,
        playerIds: List<String>
    ): Map<String, MutableList<CricketCard>> {
        val shuffled = allCards.shuffled()
        val perPlayer = shuffled.size / playerIds.size
        val decks = mutableMapOf<String, MutableList<CricketCard>>()
        playerIds.forEachIndexed { index, id ->
            decks[id] = shuffled.drop(index * perPlayer).take(perPlayer).toMutableList()
        }
        return decks
    }

    /**
     * Compare the top card of each player for the given stat.
     * Returns the winner's playerId, or null if draw.
     */
    fun compareCards(
        playedCards: Map<String, CricketCard>,
        stat: StatCategory
    ): String? {
        if (playedCards.size < 2) return playedCards.keys.firstOrNull()

        val values = playedCards.mapValues { (_, card) -> card.getStatValue(stat) }
        val lowerBetter = stat.lowerIsBetter()

        // Filter out zero values for lower-is-better stats (0 = no data)
        val effective = if (lowerBetter) {
            val nonZero = values.filter { it.value != 0.0 }
            if (nonZero.isEmpty()) return null // all zeros = draw
            nonZero
        } else {
            values
        }

        val bestValue = if (lowerBetter) effective.values.min() else effective.values.max()
        val winners = effective.filter { it.value == bestValue }

        return if (winners.size == 1) winners.keys.first() else null // null = draw
    }

    /**
     * After a round:
     * - Winner: gets +1 card from each loser (loser's played card goes to winner's bottom)
     * - Draw: each player's card goes back to the bottom of their own deck
     */
    fun computeUpdatedDecks(
        decks: Map<String, MutableList<CricketCard>>,
        playedCards: Map<String, CricketCard>,
        winnerId: String?
    ): Map<String, MutableList<CricketCard>> {
        val updated = decks.mapValues { (_, deck) -> deck.toMutableList() }

        if (winnerId != null) {
            // Winner's played card goes to bottom of winner's deck
            val winnerDeck = updated[winnerId]!!
            winnerDeck.add(playedCards[winnerId]!!)
            // Each loser's card transfers to winner's deck bottom
            for ((pid, card) in playedCards) {
                if (pid != winnerId) {
                    winnerDeck.add(card)
                }
            }
        } else {
            // Draw: each card goes back to bottom of own deck
            for ((pid, card) in playedCards) {
                updated[pid]?.add(card)
            }
        }

        return updated
    }

    /**
     * Get the next turn player (round-robin among active players).
     */
    fun getNextTurnPlayer(
        currentTurnId: String,
        turnOrder: List<String>,
        activePlayers: List<String>
    ): String {
        if (activePlayers.size <= 1) return activePlayers.firstOrNull() ?: currentTurnId
        val currentIdx = turnOrder.indexOf(currentTurnId)
        var nextIdx = (currentIdx + 1) % turnOrder.size
        while (turnOrder[nextIdx] !in activePlayers) {
            nextIdx = (nextIdx + 1) % turnOrder.size
        }
        return turnOrder[nextIdx]
    }

    /**
     * Check which players are eliminated (0 cards).
     */
    fun getActivePlayers(decks: Map<String, MutableList<CricketCard>>): List<String> {
        return decks.filter { it.value.isNotEmpty() }.keys.toList()
    }
}
