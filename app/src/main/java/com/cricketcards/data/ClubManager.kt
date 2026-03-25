package com.cricketcards.data

import android.content.Context
import com.google.firebase.database.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Club system for competitive play.
 * Players can create/join clubs, compete in club leaderboards.
 */

data class Club(
    val id: String = "",
    val name: String = "",
    val description: String = "",
    val creatorId: String = "",
    val members: Map<String, ClubMember> = emptyMap(),
    val createdAt: Long = System.currentTimeMillis()
)

data class ClubMember(
    val name: String = "",
    val wins: Int = 0,
    val losses: Int = 0,
    val draws: Int = 0,
    val joinedAt: Long = System.currentTimeMillis()
) {
    val totalGames: Int get() = wins + losses + draws
    val winRate: Float get() = if (totalGames > 0) wins.toFloat() / totalGames else 0f
}

data class ClubUiState(
    val myClubId: String? = null,
    val myClub: Club? = null,
    val leaderboard: List<Pair<String, ClubMember>> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null
)

class ClubManager(private val context: Context) {

    private val prefs = context.getSharedPreferences("club_prefs", Context.MODE_PRIVATE)
    private val database: DatabaseReference by lazy {
        FirebaseDatabase.getInstance("https://cricketcards-4b43a-default-rtdb.firebaseio.com")
            .reference.child("clubs")
    }

    private val _uiState = MutableStateFlow(ClubUiState(
        myClubId = prefs.getString("club_id", null)
    ))
    val uiState: StateFlow<ClubUiState> = _uiState.asStateFlow()

    private var clubListener: ValueEventListener? = null

    fun createClub(name: String, description: String, playerName: String) {
        _uiState.value = _uiState.value.copy(isLoading = true, error = null)

        try {
            val clubRef = database.push()
            val clubId = clubRef.key ?: run {
                _uiState.value = _uiState.value.copy(isLoading = false, error = "Failed to create club ID")
                return
            }
            val playerId = getOrCreatePlayerId()

            val club = mapOf(
                "name" to name,
                "description" to description,
                "creatorId" to playerId,
                "createdAt" to ServerValue.TIMESTAMP,
                "members" to mapOf(
                    playerId to mapOf(
                        "name" to playerName,
                        "wins" to 0,
                        "losses" to 0,
                        "draws" to 0,
                        "joinedAt" to ServerValue.TIMESTAMP
                    )
                )
            )

            clubRef.setValue(club).addOnSuccessListener {
                prefs.edit().putString("club_id", clubId).apply()
                _uiState.value = _uiState.value.copy(myClubId = clubId, isLoading = false)
                listenToClub(clubId)
            }.addOnFailureListener { e ->
                _uiState.value = _uiState.value.copy(isLoading = false, error = "Firebase error: ${e.message}")
            }
        } catch (e: Exception) {
            _uiState.value = _uiState.value.copy(isLoading = false, error = "Connection error: ${e.message}")
        }
    }

    fun joinClub(clubId: String, playerName: String) {
        _uiState.value = _uiState.value.copy(isLoading = true, error = null)

        try {
            val playerId = getOrCreatePlayerId()

            val memberData = mapOf(
                "name" to playerName,
                "wins" to 0,
                "losses" to 0,
                "draws" to 0,
                "joinedAt" to ServerValue.TIMESTAMP
            )

            database.child(clubId).child("members").child(playerId)
                .setValue(memberData)
                .addOnSuccessListener {
                    prefs.edit().putString("club_id", clubId).apply()
                    _uiState.value = _uiState.value.copy(myClubId = clubId, isLoading = false)
                    listenToClub(clubId)
                }
                .addOnFailureListener { e ->
                    _uiState.value = _uiState.value.copy(isLoading = false, error = "Firebase error: ${e.message}")
                }
        } catch (e: Exception) {
            _uiState.value = _uiState.value.copy(isLoading = false, error = "Connection error: ${e.message}")
        }
    }

    fun leaveClub() {
        val clubId = _uiState.value.myClubId ?: return
        val playerId = getOrCreatePlayerId()

        try {
            database.child(clubId).child("members").child(playerId).removeValue()
        } catch (_: Exception) {}
        prefs.edit().remove("club_id").apply()
        stopListening()
        _uiState.value = ClubUiState()
    }

    fun recordResult(result: String) {
        val clubId = _uiState.value.myClubId ?: return
        try {
            val playerId = getOrCreatePlayerId()
            val memberRef = database.child(clubId).child("members").child(playerId)

            when (result) {
                "WIN" -> memberRef.child("wins").setValue(ServerValue.increment(1))
                "LOSS" -> memberRef.child("losses").setValue(ServerValue.increment(1))
                "DRAW" -> memberRef.child("draws").setValue(ServerValue.increment(1))
            }
        } catch (_: Exception) {}
    }

    fun listenToClub(clubId: String) {
        stopListening()
        try {
        val ref = database.child(clubId)

        clubListener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val name = snapshot.child("name").getValue(String::class.java) ?: ""
                val description = snapshot.child("description").getValue(String::class.java) ?: ""
                val creatorId = snapshot.child("creatorId").getValue(String::class.java) ?: ""

                val members = mutableMapOf<String, ClubMember>()
                snapshot.child("members").children.forEach { memberSnap ->
                    val mName = memberSnap.child("name").getValue(String::class.java) ?: ""
                    val wins = memberSnap.child("wins").getValue(Int::class.java) ?: 0
                    val losses = memberSnap.child("losses").getValue(Int::class.java) ?: 0
                    val draws = memberSnap.child("draws").getValue(Int::class.java) ?: 0
                    members[memberSnap.key ?: ""] = ClubMember(mName, wins, losses, draws)
                }

                val club = Club(clubId, name, description, creatorId, members)
                val leaderboard = members.toList()
                    .sortedByDescending { it.second.wins }

                _uiState.value = _uiState.value.copy(
                    myClub = club,
                    leaderboard = leaderboard,
                    isLoading = false
                )
            }

            override fun onCancelled(error: DatabaseError) {
                _uiState.value = _uiState.value.copy(error = error.message)
            }
        }

        ref.addValueEventListener(clubListener!!)
        } catch (e: Exception) {
            _uiState.value = _uiState.value.copy(isLoading = false, error = "Firebase error: ${e.message}")
        }
    }

    private fun stopListening() {
        val clubId = _uiState.value.myClubId ?: return
        try {
            clubListener?.let { database.child(clubId).removeEventListener(it) }
        } catch (_: Exception) {}
        clubListener = null
    }

    fun loadMyClub() {
        val clubId = prefs.getString("club_id", null) ?: return
        _uiState.value = _uiState.value.copy(myClubId = clubId, isLoading = true)
        listenToClub(clubId)
    }

    private fun getOrCreatePlayerId(): String {
        val existing = prefs.getString("player_id", null)
        if (existing != null) return existing
        val id = "player_${System.currentTimeMillis()}_${(1000..9999).random()}"
        prefs.edit().putString("player_id", id).apply()
        return id
    }
}
