package com.cricketcards.data.repository

import com.cricketcards.BuildConfig
import com.cricketcards.data.api.RetrofitClient
import com.cricketcards.data.model.*

class CardRepository {

    private val api = RetrofitClient.cricApiService
    private val apiKey = BuildConfig.CRIC_API_KEY

    suspend fun fetchPlayerCard(playerName: String): CricketCard? {
        return try {
            if (apiKey == "YOUR_API_KEY_HERE") return null
            val searchResp = api.searchPlayers(apiKey, search = playerName)
            val playerId = searchResp.data?.firstOrNull()?.id ?: return null
            val infoResp = api.getPlayerInfo(apiKey, playerId)
            val data = infoResp.data ?: return null
            mapApiToCard(data)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    private fun mapApiToCard(data: PlayerInfoData): CricketCard {
        val statBlock = data.stats?.firstOrNull { it.matchType == "odi" }
            ?: data.stats?.firstOrNull { it.matchType == "t20i" }
            ?: data.stats?.firstOrNull { it.matchType == "test" }

        val batting = statBlock?.batting ?: emptyMap()
        val bowling = statBlock?.bowling ?: emptyMap()
        val fielding = statBlock?.fielding ?: emptyMap()

        val matches = batting["M"]?.toIntOrNull() ?: bowling["M"]?.toIntOrNull() ?: 0
        val runs = batting["R"]?.toIntOrNull() ?: 0
        val battingAvg = batting["Ave"]?.toDoubleOrNull() ?: 0.0
        val sr = batting["SR"]?.toDoubleOrNull() ?: 0.0
        val hundreds = batting["100"]?.toIntOrNull() ?: 0
        val fifties = batting["50"]?.toIntOrNull() ?: 0
        val hs = batting["HS"]?.replace("*", "")?.toIntOrNull() ?: 0
        val wickets = bowling["W"]?.toIntOrNull() ?: 0
        val bowlAvg = bowling["Ave"]?.toDoubleOrNull() ?: 0.0
        val econ = bowling["Econ"]?.toDoubleOrNull() ?: 0.0
        val bestBowling = bowling["BBI"] ?: "-"
        val catches = fielding["Ct"]?.toIntOrNull() ?: 0

        val role = when {
            data.role?.contains("bat", true) == true -> PlayerRole.BATSMAN
            data.role?.contains("bowl", true) == true -> PlayerRole.BOWLER
            data.role?.contains("all", true) == true -> PlayerRole.ALL_ROUNDER
            data.role?.contains("keep", true) == true -> PlayerRole.WICKET_KEEPER
            else -> PlayerRole.BATSMAN
        }

        val rating = calculateRating(runs, battingAvg, wickets, matches)

        return CricketCard(
            id = data.id ?: data.name.orEmpty(), name = data.name ?: "Unknown",
            country = data.country ?: "Unknown", imageUrl = data.playerImg ?: "",
            role = role, battingStyle = data.battingStyle ?: "Unknown",
            bowlingStyle = data.bowlingStyle ?: "Unknown",
            stats = PlayerStats(matches, runs, battingAvg, sr, hundreds, fifties, wickets, bowlAvg, econ, catches, hs, bestBowling),
            rating = rating
        )
    }

    private fun calculateRating(runs: Int, avg: Double, wickets: Int, matches: Int): Int {
        if (matches == 0) return 50
        val batScore = (runs / 200.0).coerceAtMost(40.0) + (avg / 2.0).coerceAtMost(25.0)
        val bowlScore = (wickets / 10.0).coerceAtMost(25.0)
        val expScore = (matches / 50.0).coerceAtMost(10.0)
        return (batScore + bowlScore + expScore).toInt().coerceIn(30, 99)
    }

    /** Get all 200 built-in cards for offline play */
    fun getSampleCards(format: GameFormat = GameFormat.ODI): List<CricketCard> = when (format) {
        GameFormat.ODI -> CardData.getAllCards()
        GameFormat.IPL -> IplCardData.getAllCards()
    }
}
