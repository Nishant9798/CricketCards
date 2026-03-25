package com.cricketcards.data.model

/**
 * Core cricket player card data used throughout the game.
 */
data class CricketCard(
    val id: String,
    val name: String,
    val country: String,
    val imageUrl: String,
    val role: PlayerRole,
    val battingStyle: String,
    val bowlingStyle: String,
    val stats: PlayerStats,
    val rating: Int // Overall card rating 1-100
)

enum class PlayerRole(val display: String) {
    BATSMAN("Batsman"),
    BOWLER("Bowler"),
    ALL_ROUNDER("All-Rounder"),
    WICKET_KEEPER("Wicket Keeper")
}

data class PlayerStats(
    val matches: Int,
    val runs: Int,
    val battingAverage: Double,
    val strikeRate: Double,
    val hundreds: Int,
    val fifties: Int,
    val wickets: Int,
    val bowlingAverage: Double,
    val economy: Double,
    val catches: Int,
    val highestScore: Int,
    val bestBowling: String
)

enum class StatCategory(val display: String) {
    MATCHES("Matches"),
    RUNS("Runs"),
    BATTING_AVG("Batting Avg"),
    STRIKE_RATE("Strike Rate"),
    HUNDREDS("100s"),
    FIFTIES("50s"),
    WICKETS("Wickets"),
    BOWLING_AVG("Bowling Avg"),
    ECONOMY("Economy"),
    CATCHES("Catches"),
    HIGHEST_SCORE("Highest Score")
}

fun CricketCard.getStatValue(category: StatCategory): Double {
    return when (category) {
        StatCategory.MATCHES -> stats.matches.toDouble()
        StatCategory.RUNS -> stats.runs.toDouble()
        StatCategory.BATTING_AVG -> stats.battingAverage
        StatCategory.STRIKE_RATE -> stats.strikeRate
        StatCategory.HUNDREDS -> stats.hundreds.toDouble()
        StatCategory.FIFTIES -> stats.fifties.toDouble()
        StatCategory.WICKETS -> stats.wickets.toDouble()
        StatCategory.BOWLING_AVG -> stats.bowlingAverage
        StatCategory.ECONOMY -> stats.economy
        StatCategory.CATCHES -> stats.catches.toDouble()
        StatCategory.HIGHEST_SCORE -> stats.highestScore.toDouble()
    }
}

// For bowling avg and economy, lower is better
fun StatCategory.lowerIsBetter(): Boolean {
    return this == StatCategory.BOWLING_AVG || this == StatCategory.ECONOMY
}

/** Card rarity based on rating */
enum class CardRarity(val display: String, val color: Long) {
    BRONZE("Bronze", 0xFFCD7F32),
    SILVER("Silver", 0xFFC0C0C0),
    GOLD("Gold", 0xFFFFD700),
    DIAMOND("Diamond", 0xFFB9F2FF),
    LEGENDARY("Legendary", 0xFFFF4500)
}

enum class GameFormat(val display: String) {
    ODI("ODI"),
    IPL("IPL")
}

enum class Difficulty(val display: String) {
    EASY("Easy"),
    MEDIUM("Medium"),
    HARD("Hard")
}

fun CricketCard.rarity(): CardRarity {
    return when {
        rating >= 95 -> CardRarity.LEGENDARY
        rating >= 88 -> CardRarity.DIAMOND
        rating >= 78 -> CardRarity.GOLD
        rating >= 65 -> CardRarity.SILVER
        else -> CardRarity.BRONZE
    }
}
