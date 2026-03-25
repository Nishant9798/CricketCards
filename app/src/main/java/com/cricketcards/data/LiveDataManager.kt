package com.cricketcards.data

import android.content.Context
import com.cricketcards.data.model.CricketCard
import com.cricketcards.data.repository.CardRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

/**
 * Manages live data integration with CricAPI.
 * Fetches real-time player stats and updates card data.
 */
class LiveDataManager(context: Context) {

    private val repository = CardRepository()
    private val prefs = context.getSharedPreferences("live_data", Context.MODE_PRIVATE)

    private val _isUpdating = MutableStateFlow(false)
    val isUpdating: StateFlow<Boolean> = _isUpdating.asStateFlow()

    private val _lastUpdateTime = MutableStateFlow(prefs.getLong("last_update", 0L))
    val lastUpdateTime: StateFlow<Long> = _lastUpdateTime.asStateFlow()

    private val _updatedCards = MutableStateFlow<List<CricketCard>>(emptyList())
    val updatedCards: StateFlow<List<CricketCard>> = _updatedCards.asStateFlow()

    private val _updateError = MutableStateFlow<String?>(null)
    val updateError: StateFlow<String?> = _updateError.asStateFlow()

    /**
     * Fetch live stats for a list of player names.
     * Due to API rate limits (100/day), this fetches in batches.
     */
    suspend fun fetchLiveStats(playerNames: List<String>, maxFetches: Int = 10): List<CricketCard> {
        _isUpdating.value = true
        _updateError.value = null
        val cards = mutableListOf<CricketCard>()

        try {
            withContext(Dispatchers.IO) {
                val namesToFetch = playerNames.take(maxFetches)
                for (name in namesToFetch) {
                    try {
                        val card = repository.fetchPlayerCard(name)
                        if (card != null) {
                            cards.add(card)
                        }
                    } catch (e: Exception) {
                        // Continue with other players
                    }
                }
            }

            _updatedCards.value = cards
            val now = System.currentTimeMillis()
            _lastUpdateTime.value = now
            prefs.edit().putLong("last_update", now).apply()

        } catch (e: Exception) {
            _updateError.value = "Failed to fetch live data: ${e.message}"
        } finally {
            _isUpdating.value = false
        }

        return cards
    }

    /**
     * Check if enough time has passed since last update (minimum 1 hour gap).
     */
    fun canUpdate(): Boolean {
        val lastUpdate = prefs.getLong("last_update", 0L)
        val hourInMs = 60 * 60 * 1000L
        return System.currentTimeMillis() - lastUpdate > hourInMs
    }

    fun getTimeSinceLastUpdate(): String {
        val lastUpdate = prefs.getLong("last_update", 0L)
        if (lastUpdate == 0L) return "Never"
        val diff = System.currentTimeMillis() - lastUpdate
        val hours = diff / (60 * 60 * 1000)
        val minutes = (diff / (60 * 1000)) % 60
        return when {
            hours > 24 -> "${hours / 24}d ago"
            hours > 0 -> "${hours}h ${minutes}m ago"
            minutes > 0 -> "${minutes}m ago"
            else -> "Just now"
        }
    }
}
