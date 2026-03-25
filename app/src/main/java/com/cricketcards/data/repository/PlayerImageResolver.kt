package com.cricketcards.data.repository

import android.content.Context
import android.content.SharedPreferences
import com.cricketcards.BuildConfig
import com.cricketcards.data.api.RetrofitClient

/**
 * Resolves and caches player image URLs from CricAPI.
 * Falls back to the original URL if CricAPI is unavailable or quota is exhausted.
 */
class PlayerImageResolver(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("player_images", Context.MODE_PRIVATE)
    private val api = RetrofitClient.cricApiService
    private val apiKey = BuildConfig.CRIC_API_KEY

    /**
     * Returns the cached CricAPI image URL for [playerName], or null if not yet resolved.
     */
    fun getCachedImageUrl(playerName: String): String? {
        val cached = prefs.getString(cacheKey(playerName), null)
        // An empty string means we tried and got nothing — don't retry endlessly
        return if (cached == "") null else cached
    }

    /**
     * Fetches the player image URL from CricAPI, caches it, and returns it.
     * Returns null if the API key is missing, quota is exhausted, or the player isn't found.
     */
    suspend fun resolveImageUrl(playerName: String): String? {
        // Return from cache if available
        val cached = prefs.getString(cacheKey(playerName), null)
        if (cached != null) return cached.ifEmpty { null }

        if (apiKey == "YOUR_API_KEY_HERE") return null

        return try {
            val searchResp = api.searchPlayers(apiKey, search = playerName)
            val playerId = searchResp.data?.firstOrNull()?.id ?: run {
                cacheResult(playerName, "")
                return null
            }
            val infoResp = api.getPlayerInfo(apiKey, playerId)
            val imgUrl = infoResp.data?.playerImg
            if (!imgUrl.isNullOrEmpty()) {
                cacheResult(playerName, imgUrl)
                imgUrl
            } else {
                cacheResult(playerName, "")
                null
            }
        } catch (e: Exception) {
            // Don't cache on network errors — allow retry later
            null
        }
    }

    private fun cacheResult(playerName: String, url: String) {
        prefs.edit().putString(cacheKey(playerName), url).apply()
    }

    private fun cacheKey(name: String): String = "img_${name.lowercase().replace(" ", "_")}"
}
