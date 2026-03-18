package com.cricketcards.data.model

import com.google.gson.annotations.SerializedName

/** Response models for CricAPI (https://cricapi.com) */

data class PlayerSearchResponse(
    @SerializedName("apikey") val apiKey: String?,
    @SerializedName("data") val data: List<PlayerSearchResult>?,
    @SerializedName("status") val status: String?,
    @SerializedName("info") val info: ApiInfo?
)

data class PlayerSearchResult(
    @SerializedName("id") val id: String,
    @SerializedName("name") val name: String,
    @SerializedName("country") val country: String?
)

data class PlayerInfoResponse(
    @SerializedName("apikey") val apiKey: String?,
    @SerializedName("data") val data: PlayerInfoData?,
    @SerializedName("status") val status: String?,
    @SerializedName("info") val info: ApiInfo?
)

data class PlayerInfoData(
    @SerializedName("id") val id: String?,
    @SerializedName("name") val name: String?,
    @SerializedName("dateOfBirth") val dateOfBirth: String?,
    @SerializedName("role") val role: String?,
    @SerializedName("battingStyle") val battingStyle: String?,
    @SerializedName("bowlingStyle") val bowlingStyle: String?,
    @SerializedName("placeOfBirth") val placeOfBirth: String?,
    @SerializedName("country") val country: String?,
    @SerializedName("playerImg") val playerImg: String?,
    @SerializedName("stats") val stats: List<PlayerStatBlock>?
)

data class PlayerStatBlock(
    @SerializedName("fn") val format: String?,        // e.g., "ODIs", "T20Is", "Tests"
    @SerializedName("matchtype") val matchType: String?,
    @SerializedName("stat") val stat: Map<String, String>?,
    @SerializedName("bowling") val bowling: Map<String, String>?,
    @SerializedName("batting") val batting: Map<String, String>?,
    @SerializedName("fielding") val fielding: Map<String, String>?
)

data class ApiInfo(
    @SerializedName("hitsToday") val hitsToday: Int?,
    @SerializedName("hitsLimit") val hitsLimit: Int?
)
