package com.cricketcards.game

import com.cricketcards.data.model.Difficulty
import com.cricketcards.data.model.GameFormat

/**
 * Tournament bracket system: Quarter-Final → Semi-Final → Final
 * 8 teams compete in a knockout format.
 */

data class TournamentTeam(
    val name: String,
    val flagEmoji: String,
    val isPlayer: Boolean = false
)

enum class TournamentStage(val display: String, val roundsPerMatch: Int) {
    QUARTER_FINAL("Quarter-Final", 5),
    SEMI_FINAL("Semi-Final", 7),
    FINAL("Final", 10)
}

data class TournamentMatch(
    val team1: TournamentTeam,
    val team2: TournamentTeam,
    val winner: TournamentTeam? = null,
    val team1Score: Int = 0,
    val team2Score: Int = 0,
    val isPlayerMatch: Boolean = false
)

data class TournamentState(
    val stage: TournamentStage = TournamentStage.QUARTER_FINAL,
    val matches: List<TournamentMatch> = emptyList(),
    val currentMatchIndex: Int = 0,
    val allTeams: List<TournamentTeam> = emptyList(),
    val quarterFinalResults: List<TournamentMatch> = emptyList(),
    val semiFinalResults: List<TournamentMatch> = emptyList(),
    val finalResult: TournamentMatch? = null,
    val isActive: Boolean = false,
    val isShowingBracket: Boolean = true, // true = show bracket, false = playing match
    val champion: TournamentTeam? = null,
    val playerEliminated: Boolean = false,
    val difficulty: Difficulty = Difficulty.MEDIUM,
    val format: GameFormat = GameFormat.ODI
)

class TournamentEngine {

    private val odiTeams = listOf(
        TournamentTeam("India", "🇮🇳"),
        TournamentTeam("Australia", "🇦🇺"),
        TournamentTeam("England", "🏴"),
        TournamentTeam("South Africa", "🇿🇦"),
        TournamentTeam("New Zealand", "🇳🇿"),
        TournamentTeam("Pakistan", "🇵🇰"),
        TournamentTeam("Sri Lanka", "🇱🇰"),
        TournamentTeam("West Indies", "🇼🇮")
    )

    private val iplTeams = listOf(
        TournamentTeam("CSK", "💛"),
        TournamentTeam("MI", "💙"),
        TournamentTeam("RCB", "❤️"),
        TournamentTeam("KKR", "💜"),
        TournamentTeam("SRH", "🧡"),
        TournamentTeam("DC", "🔵"),
        TournamentTeam("RR", "💗"),
        TournamentTeam("PBKS", "🔴")
    )

    fun initTournament(format: GameFormat, difficulty: Difficulty): TournamentState {
        val baseTeams = when (format) {
            GameFormat.ODI -> odiTeams
            GameFormat.IPL -> iplTeams
        }.shuffled()

        // Make the first team the player's team
        val teams = baseTeams.mapIndexed { index, team ->
            if (index == 0) team.copy(isPlayer = true) else team
        }

        // Create quarter-final matches (4 matches)
        val qfMatches = listOf(
            TournamentMatch(teams[0], teams[1], isPlayerMatch = teams[0].isPlayer || teams[1].isPlayer),
            TournamentMatch(teams[2], teams[3], isPlayerMatch = teams[2].isPlayer || teams[3].isPlayer),
            TournamentMatch(teams[4], teams[5], isPlayerMatch = teams[4].isPlayer || teams[5].isPlayer),
            TournamentMatch(teams[6], teams[7], isPlayerMatch = teams[6].isPlayer || teams[7].isPlayer)
        )

        return TournamentState(
            stage = TournamentStage.QUARTER_FINAL,
            matches = qfMatches,
            currentMatchIndex = 0,
            allTeams = teams,
            isActive = true,
            isShowingBracket = true,
            difficulty = difficulty,
            format = format
        )
    }

    /** Simulate a CPU vs CPU match */
    fun simulateMatch(match: TournamentMatch, rounds: Int): TournamentMatch {
        // Random simulation with slight bias toward higher-seeded team
        var score1 = 0
        var score2 = 0
        for (i in 0 until rounds) {
            val rand = Math.random()
            if (rand < 0.45) score1++
            else if (rand < 0.90) score2++
            // else draw, no points
        }
        // Ensure no draw in knockout
        if (score1 == score2) {
            if (Math.random() < 0.5) score1++ else score2++
        }
        val winner = if (score1 > score2) match.team1 else match.team2
        return match.copy(winner = winner, team1Score = score1, team2Score = score2)
    }

    /** Record player match result */
    fun recordPlayerMatchResult(
        state: TournamentState,
        playerScore: Int,
        opponentScore: Int
    ): TournamentState {
        // Find the player's match (not yet played)
        val matchIndex = state.matches.indexOfFirst { it.isPlayerMatch && it.winner == null }
        if (matchIndex < 0) return state // No player match to record

        val currentMatch = state.matches[matchIndex]
        val playerTeam = if (currentMatch.team1.isPlayer) currentMatch.team1 else currentMatch.team2
        val opponentTeam = if (currentMatch.team1.isPlayer) currentMatch.team2 else currentMatch.team1

        val winner = when {
            playerScore > opponentScore -> playerTeam
            opponentScore > playerScore -> opponentTeam
            // Tiebreaker: slight random chance
            else -> if (Math.random() < 0.5) playerTeam else opponentTeam
        }

        val (t1Score, t2Score) = if (currentMatch.team1.isPlayer) {
            playerScore to opponentScore
        } else {
            opponentScore to playerScore
        }

        val updatedMatch = currentMatch.copy(
            winner = winner,
            team1Score = t1Score,
            team2Score = t2Score
        )

        val updatedMatches = state.matches.toMutableList()
        updatedMatches[matchIndex] = updatedMatch

        return state.copy(
            matches = updatedMatches,
            playerEliminated = !winner.isPlayer
        )
    }

    /** Simulate all CPU matches and advance to next stage */
    fun advanceToNextMatch(state: TournamentState): TournamentState {
        val updatedMatches = state.matches.toMutableList()

        // Simulate all non-player matches that haven't been played yet
        for (i in updatedMatches.indices) {
            if (updatedMatches[i].winner == null && !updatedMatches[i].isPlayerMatch) {
                updatedMatches[i] = simulateMatch(
                    updatedMatches[i],
                    state.stage.roundsPerMatch
                )
            }
        }

        // Check if all matches in this stage are done
        val allDone = updatedMatches.all { it.winner != null }

        if (!allDone) {
            // Find next unplayed match (should be the player match)
            val nextIdx = updatedMatches.indexOfFirst { it.winner == null }
            return state.copy(
                matches = updatedMatches,
                currentMatchIndex = if (nextIdx >= 0) nextIdx else state.currentMatchIndex
            )
        }

        // All matches done - advance to next stage
        val winners = updatedMatches.map { it.winner!! }

        return when (state.stage) {
            TournamentStage.QUARTER_FINAL -> {
                val sfMatches = listOf(
                    TournamentMatch(
                        winners[0], winners[1],
                        isPlayerMatch = winners[0].isPlayer || winners[1].isPlayer
                    ),
                    TournamentMatch(
                        winners[2], winners[3],
                        isPlayerMatch = winners[2].isPlayer || winners[3].isPlayer
                    )
                )
                state.copy(
                    stage = TournamentStage.SEMI_FINAL,
                    matches = sfMatches,
                    quarterFinalResults = updatedMatches,
                    currentMatchIndex = 0,
                    isShowingBracket = true
                )
            }
            TournamentStage.SEMI_FINAL -> {
                val finalMatch = TournamentMatch(
                    winners[0], winners[1],
                    isPlayerMatch = winners[0].isPlayer || winners[1].isPlayer
                )
                state.copy(
                    stage = TournamentStage.FINAL,
                    matches = listOf(finalMatch),
                    semiFinalResults = updatedMatches,
                    currentMatchIndex = 0,
                    isShowingBracket = true
                )
            }
            TournamentStage.FINAL -> {
                state.copy(
                    finalResult = updatedMatches.first(),
                    champion = updatedMatches.first().winner,
                    isShowingBracket = true
                )
            }
        }
    }

    /** Get the opponent team name for the player's current match */
    fun getPlayerOpponent(state: TournamentState): TournamentTeam? {
        val playerMatch = state.matches.find { it.isPlayerMatch && it.winner == null }
            ?: return null
        return if (playerMatch.team1.isPlayer) playerMatch.team2 else playerMatch.team1
    }

    /** Get the player's team */
    fun getPlayerTeam(state: TournamentState): TournamentTeam? {
        return state.allTeams.find { it.isPlayer }
            ?: state.matches.flatMap { listOf(it.team1, it.team2) }.find { it.isPlayer }
    }
}
