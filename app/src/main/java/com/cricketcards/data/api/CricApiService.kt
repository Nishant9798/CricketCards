package com.cricketcards.data.api

import com.cricketcards.data.model.PlayerInfoResponse
import com.cricketcards.data.model.PlayerSearchResponse
import retrofit2.http.GET
import retrofit2.http.Query

/**
 * CricAPI v2 endpoints.
 * Free tier: 100 requests/day.
 * Get your API key at https://cricapi.com
 */
interface CricApiService {

    @GET("players")
    suspend fun searchPlayers(
        @Query("apikey") apiKey: String,
        @Query("offset") offset: Int = 0,
        @Query("search") search: String
    ): PlayerSearchResponse

    @GET("players/info")
    suspend fun getPlayerInfo(
        @Query("apikey") apiKey: String,
        @Query("id") playerId: String
    ): PlayerInfoResponse

    companion object {
        const val BASE_URL = "https://api.cricapi.com/v1/"
    }
}
