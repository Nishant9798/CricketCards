package com.cricketcards.multiplayer

import com.cricketcards.data.model.CricketCard
import com.cricketcards.data.model.GameFormat
import com.cricketcards.data.model.StatCategory
import com.cricketcards.data.model.getStatValue
import com.cricketcards.data.repository.CardRepository
import com.google.firebase.database.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await

class FirebaseGameManager(
    private val gameFormat: GameFormat = GameFormat.ODI
) {

    private val db = FirebaseDatabase.getInstance("https://cricketcards-4b43a-default-rtdb.firebaseio.com").reference
    private val engine = MultiplayerGameEngine()
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    private var roomRef: DatabaseReference? = null
    private data class RefListener(val ref: DatabaseReference, val listener: ValueEventListener)
    private var refListeners = mutableListOf<RefListener>()

    private val _uiState = MutableStateFlow(MultiplayerUiState())
    val uiState: StateFlow<MultiplayerUiState> = _uiState.asStateFlow()

    private var myPlayerId = ""
    private var isHost = false
    private var roomCode = ""
    private var hasStatPickListener = false
    private var isProcessingStat = false

    // Local game state (host only)
    private var decks = mutableMapOf<String, MutableList<CricketCard>>()
    private var playedCards = mutableMapOf<String, CricketCard>()
    private var turnOrder = mutableListOf<String>()
    private val rerollsLeft = mutableMapOf<String, Int>()
    companion object { const val MAX_REROLLS = 3 }

    // ========== CREATE ROOM ==========

    fun createRoom(playerCount: Int, name: String) {
        roomCode = generateRoomCode()
        myPlayerId = "p_${System.currentTimeMillis()}"
        isHost = true

        _uiState.value = _uiState.value.copy(isConnecting = true, error = null)

        roomRef = db.child("rooms").child(roomCode)

        val roomData = mapOf(
            "hostId" to myPlayerId,
            "targetPlayerCount" to playerCount,
            "phase" to MPGamePhase.WAITING_FOR_PLAYERS.name,
            "createdAt" to ServerValue.TIMESTAMP,
            "players" to mapOf(
                myPlayerId to mapOf("name" to name, "online" to true)
            )
        )

        roomRef!!.setValue(roomData).addOnSuccessListener {
            _uiState.value = MultiplayerUiState(
                screen = MPScreen.LOBBY,
                roomCode = roomCode,
                myPlayerId = myPlayerId,
                myName = name,
                isHost = true,
                players = listOf(PlayerInfo(myPlayerId, name)),
                targetPlayerCount = playerCount
            )
            listenToRoom()
        }.addOnFailureListener { e ->
            _uiState.value = _uiState.value.copy(
                isConnecting = false,
                error = "Failed to create room: ${e.message}"
            )
        }

        // Set presence - remove player data on disconnect
        roomRef!!.child("players").child(myPlayerId).child("online")
            .onDisconnect().setValue(false)
    }

    // ========== JOIN ROOM ==========

    fun joinRoom(code: String, name: String) {
        roomCode = code.uppercase().trim()
        myPlayerId = "p_${System.currentTimeMillis()}_${(100..999).random()}"
        isHost = false

        roomRef = db.child("rooms").child(roomCode)

        _uiState.value = _uiState.value.copy(isConnecting = true, error = null)

        // Check if room exists
        roomRef!!.get().addOnSuccessListener { snapshot ->
            if (!snapshot.exists()) {
                _uiState.value = _uiState.value.copy(
                    isConnecting = false,
                    error = "Room '$roomCode' not found"
                )
                return@addOnSuccessListener
            }

            val phase = snapshot.child("phase").getValue(String::class.java) ?: ""
            if (phase != MPGamePhase.WAITING_FOR_PLAYERS.name) {
                _uiState.value = _uiState.value.copy(
                    isConnecting = false,
                    error = "Game already started"
                )
                return@addOnSuccessListener
            }

            val targetCount = snapshot.child("targetPlayerCount").getValue(Int::class.java) ?: 2
            val currentPlayers = snapshot.child("players").childrenCount.toInt()

            if (currentPlayers >= targetCount) {
                _uiState.value = _uiState.value.copy(
                    isConnecting = false,
                    error = "Room is full"
                )
                return@addOnSuccessListener
            }

            // Join the room
            val playerData = mapOf("name" to name, "online" to true)
            roomRef!!.child("players").child(myPlayerId).setValue(playerData)
                .addOnSuccessListener {
                    _uiState.value = MultiplayerUiState(
                        screen = MPScreen.LOBBY,
                        roomCode = roomCode,
                        myPlayerId = myPlayerId,
                        myName = name,
                        isHost = false,
                        isConnecting = false
                    )
                    listenToRoom()

                    // Set presence
                    roomRef!!.child("players").child(myPlayerId).child("online")
                        .onDisconnect().setValue(false)
                }
                .addOnFailureListener { e ->
                    _uiState.value = _uiState.value.copy(
                        isConnecting = false,
                        error = "Failed to join: ${e.message}"
                    )
                }
        }.addOnFailureListener { e ->
            _uiState.value = _uiState.value.copy(
                isConnecting = false,
                error = "Connection error: ${e.message}"
            )
        }
    }

    // ========== LISTEN TO ROOM ==========

    private fun listenToRoom() {
        val ref = roomRef ?: return

        // Listen to entire room for state changes
        val roomListener = ref.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                if (!snapshot.exists()) {
                    _uiState.value = _uiState.value.copy(error = "Room was closed")
                    return
                }
                processRoomSnapshot(snapshot)
            }

            override fun onCancelled(error: DatabaseError) {
                _uiState.value = _uiState.value.copy(error = "Connection lost: ${error.message}")
            }
        })
        refListeners.add(RefListener(ref, roomListener))
    }

    private fun processRoomSnapshot(snapshot: DataSnapshot) {
        val phase = try {
            MPGamePhase.valueOf(snapshot.child("phase").getValue(String::class.java) ?: "WAITING_FOR_PLAYERS")
        } catch (_: Exception) {
            MPGamePhase.WAITING_FOR_PLAYERS
        }

        val targetCount = snapshot.child("targetPlayerCount").getValue(Int::class.java) ?: 2
        val hostId = snapshot.child("hostId").getValue(String::class.java) ?: ""

        // Parse players
        val players = mutableListOf<PlayerInfo>()
        snapshot.child("players").children.forEach { child ->
            val id = child.key ?: return@forEach
            val name = child.child("name").getValue(String::class.java) ?: "?"
            players.add(PlayerInfo(id, name))
        }

        // Parse game state
        val turnPlayerId = snapshot.child("turnPlayerId").getValue(String::class.java) ?: ""
        val roundNumber = snapshot.child("roundNumber").getValue(Int::class.java) ?: 0

        // Parse card counts
        val cardCounts = mutableMapOf<String, Int>()
        snapshot.child("cardCounts").children.forEach { child ->
            cardCounts[child.key ?: return@forEach] = child.getValue(Int::class.java) ?: 0
        }

        // Parse active players
        val activePlayers = mutableListOf<String>()
        snapshot.child("activePlayers").children.forEach { child ->
            child.getValue(String::class.java)?.let { activePlayers.add(it) }
        }

        // Parse my card
        var myCard: CricketCard? = null
        if (phase == MPGamePhase.PICK_STAT) {
            val myCardSnap = snapshot.child("playerCards").child(myPlayerId)
            if (myCardSnap.exists()) {
                myCard = parseCardFromSnapshot(myCardSnap)
            }
        }

        // Parse played cards (reveal phase)
        val opponentCards = mutableMapOf<String, CricketCard>()
        if (phase == MPGamePhase.ROUND_RESULT || phase == MPGamePhase.GAME_OVER) {
            snapshot.child("revealedCards").children.forEach { child ->
                val pid = child.key ?: return@forEach
                if (pid == myPlayerId) {
                    myCard = parseCardFromSnapshot(child)
                } else {
                    parseCardFromSnapshot(child)?.let { opponentCards[pid] = it }
                }
            }
        }

        // Parse last result
        var lastResult: MPRoundResult? = null
        val resultSnap = snapshot.child("lastResult")
        if (resultSnap.exists()) {
            val winnerId = resultSnap.child("winnerId").getValue(String::class.java)
            val statName = resultSnap.child("stat").getValue(String::class.java) ?: ""
            val stat = try { StatCategory.valueOf(statName) } catch (_: Exception) { null }
            val cardNames = mutableMapOf<String, String>()
            resultSnap.child("cardNames").children.forEach { child ->
                cardNames[child.key ?: return@forEach] = child.getValue(String::class.java) ?: ""
            }
            val values = mutableMapOf<String, Double>()
            resultSnap.child("values").children.forEach { child ->
                values[child.key ?: return@forEach] = child.getValue(Double::class.java) ?: 0.0
            }
            if (stat != null) {
                lastResult = MPRoundResult(winnerId, stat, cardNames, values)
            }
        }

        // Parse rerolls left
        val rerollsMap = mutableMapOf<String, Int>()
        snapshot.child("rerollsLeft").children.forEach { child ->
            rerollsMap[child.key ?: return@forEach] = child.getValue(Int::class.java) ?: 0
        }
        val myRerolls = rerollsMap[myPlayerId] ?: 0

        val winnerId = if (phase == MPGamePhase.GAME_OVER) {
            snapshot.child("winnerId").getValue(String::class.java)
                ?: activePlayers.firstOrNull()
        } else null

        val turnPlayerName = players.find { it.id == turnPlayerId }?.name ?: ""

        val screen = when (phase) {
            MPGamePhase.GAME_OVER -> MPScreen.GAME_OVER
            MPGamePhase.WAITING_FOR_PLAYERS, MPGamePhase.DEALING -> MPScreen.LOBBY
            else -> MPScreen.GAME
        }

        // Reset pick guard when a new PICK_STAT round starts
        if (phase == MPGamePhase.PICK_STAT && _uiState.value.phase != MPGamePhase.PICK_STAT) {
            hasPickedStat = false
        }

        val current = _uiState.value
        _uiState.value = current.copy(
            screen = screen,
            phase = phase,
            players = players,
            targetPlayerCount = targetCount,
            isHost = myPlayerId == hostId,
            isMyTurn = turnPlayerId == myPlayerId,
            turnPlayerName = turnPlayerName,
            myCard = myCard ?: (if (phase == MPGamePhase.PICK_STAT) current.myCard else null),
            opponentCards = opponentCards,
            cardCounts = cardCounts,
            roundNumber = roundNumber,
            activePlayers = activePlayers,
            lastResult = lastResult,
            winnerId = winnerId,
            winnerName = players.find { it.id == winnerId }?.name ?: "",
            rerollsLeft = myRerolls
        )
    }

    private fun parseCardFromSnapshot(snap: DataSnapshot): CricketCard? {
        return try {
            val id = snap.child("id").getValue(String::class.java) ?: return null
            val name = snap.child("name").getValue(String::class.java) ?: ""
            val country = snap.child("country").getValue(String::class.java) ?: ""
            val imageUrl = snap.child("imageUrl").getValue(String::class.java) ?: ""
            val roleName = snap.child("role").getValue(String::class.java) ?: "BATSMAN"
            val role = try { com.cricketcards.data.model.PlayerRole.valueOf(roleName) }
            catch (_: Exception) { com.cricketcards.data.model.PlayerRole.BATSMAN }
            val battingStyle = snap.child("battingStyle").getValue(String::class.java) ?: ""
            val bowlingStyle = snap.child("bowlingStyle").getValue(String::class.java) ?: ""
            val rating = snap.child("rating").getValue(Int::class.java) ?: 50

            val s = snap.child("stats")
            val stats = com.cricketcards.data.model.PlayerStats(
                matches = s.child("matches").getValue(Int::class.java) ?: 0,
                runs = s.child("runs").getValue(Int::class.java) ?: 0,
                battingAverage = s.child("battingAverage").getValue(Double::class.java) ?: 0.0,
                strikeRate = s.child("strikeRate").getValue(Double::class.java) ?: 0.0,
                hundreds = s.child("hundreds").getValue(Int::class.java) ?: 0,
                fifties = s.child("fifties").getValue(Int::class.java) ?: 0,
                wickets = s.child("wickets").getValue(Int::class.java) ?: 0,
                bowlingAverage = s.child("bowlingAverage").getValue(Double::class.java) ?: 0.0,
                economy = s.child("economy").getValue(Double::class.java) ?: 0.0,
                catches = s.child("catches").getValue(Int::class.java) ?: 0,
                highestScore = s.child("highestScore").getValue(Int::class.java) ?: 0,
                bestBowling = s.child("bestBowling").getValue(String::class.java) ?: "-"
            )

            CricketCard(id, name, country, imageUrl, role, battingStyle, bowlingStyle, stats, rating)
        } catch (_: Exception) {
            null
        }
    }

    // ========== HOST: START GAME ==========

    fun startGame() {
        if (!isHost) return
        val ref = roomRef ?: return

        scope.launch {
            try {
                val allCards = CardRepository().getSampleCards(gameFormat)
                val snapshot = ref.child("players").get().await()
                val playerIds = snapshot.children.mapNotNull { it.key }
                turnOrder.clear()
                turnOrder.addAll(playerIds)

                val dealt = engine.dealCards(allCards, playerIds)
                decks = dealt.mapValues { it.value.toMutableList() }.toMutableMap()
                playedCards.clear()
                rerollsLeft.clear()
                playerIds.forEach { rerollsLeft[it] = MAX_REROLLS }

                val firstTurn = turnOrder.first()

                // Write each player's top card privately + game state
                val updates = mutableMapOf<String, Any?>()
                updates["phase"] = MPGamePhase.PICK_STAT.name
                updates["turnPlayerId"] = firstTurn
                updates["roundNumber"] = 1
                updates["activePlayers"] = playerIds
                updates["cardCounts"] = decks.mapValues { it.value.size }
                updates["lastResult"] = null
                updates["revealedCards"] = null
                updates["winnerId"] = null
                updates["rerollsLeft"] = rerollsLeft.toMap()

                // Store each player's top card
                for (pid in playerIds) {
                    val topCard = decks[pid]?.firstOrNull()
                    if (topCard != null) {
                        updates["playerCards/$pid"] = cardToMap(topCard)
                    }
                }

                // Store full decks (host-readable, for game logic)
                for ((pid, deck) in decks) {
                    updates["decks/$pid"] = deck.map { cardToMap(it) }
                }

                ref.updateChildren(updates).await()
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(error = "Failed to start: ${e.message}")
            }
        }
    }

    // ========== STAT SELECTION ==========

    private var hasPickedStat = false

    fun selectStat(stat: StatCategory) {
        val state = _uiState.value
        if (!state.isMyTurn) return
        if (hasPickedStat) return  // Prevent double-tap
        hasPickedStat = true

        if (isHost) {
            processStatSelection(stat)
        } else {
            // Client writes their pick to Firebase, host processes it
            roomRef?.child("statPick")?.setValue(
                mapOf("playerId" to myPlayerId, "stat" to stat.name, "timestamp" to ServerValue.TIMESTAMP)
            )
        }
    }

    fun reroll() {
        val state = _uiState.value
        if (state.phase != MPGamePhase.PICK_STAT) return
        if (state.rerollsLeft <= 0) return

        if (isHost) {
            processReroll(myPlayerId)
        } else {
            // Client writes reroll request to Firebase
            roomRef?.child("rerollRequest")?.setValue(
                mapOf("playerId" to myPlayerId, "timestamp" to ServerValue.TIMESTAMP)
            )
        }
    }

    private fun processReroll(playerId: String) {
        val ref = roomRef ?: return

        scope.launch {
            try {
                val snapshot = ref.get().await()
                reloadDecksFromSnapshot(snapshot)

                val remaining = rerollsLeft[playerId] ?: 0
                if (remaining <= 0) return@launch
                val deck = decks[playerId] ?: return@launch
                if (deck.size < 2) return@launch

                // Move top card to bottom
                val discarded = deck.removeFirst()
                deck.add(discarded)
                rerollsLeft[playerId] = remaining - 1

                val updates = mutableMapOf<String, Any?>()
                updates["rerollsLeft"] = rerollsLeft.toMap()
                updates["cardCounts"] = decks.mapValues { it.value.size }

                // Update the player's top card
                val newTopCard = deck.firstOrNull()
                if (newTopCard != null) {
                    updates["playerCards/$playerId"] = cardToMap(newTopCard)
                }

                // Update decks in Firebase
                for ((pid, d) in decks) {
                    updates["decks/$pid"] = d.map { cardToMap(it) }
                }

                ref.updateChildren(updates).await()
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(error = "Reroll error: ${e.message}")
            }
        }
    }

    private fun processStatSelection(stat: StatCategory) {
        val ref = roomRef ?: return
        if (isProcessingStat) return  // Prevent concurrent processing
        isProcessingStat = true

        scope.launch {
            try {
                // Reload decks from Firebase in case of sync issues
                val snapshot = ref.get().await()
                reloadDecksFromSnapshot(snapshot)

                val activePlayers = engine.getActivePlayers(decks)
                playedCards.clear()
                for (pid in activePlayers) {
                    val deck = decks[pid] ?: continue
                    if (deck.isNotEmpty()) {
                        playedCards[pid] = deck.removeFirst()
                    }
                }

                val winnerId = engine.compareCards(playedCards, stat)
                val updatedDecks = engine.computeUpdatedDecks(decks, playedCards, winnerId)
                decks = updatedDecks.mapValues { it.value.toMutableList() }.toMutableMap()

                val newActivePlayers = engine.getActivePlayers(decks)
                val roundNumber = snapshot.child("roundNumber").getValue(Int::class.java) ?: 1
                val isGameOver = newActivePlayers.size <= 1

                val updates = mutableMapOf<String, Any?>()
                updates["phase"] = if (isGameOver) MPGamePhase.GAME_OVER.name else MPGamePhase.ROUND_RESULT.name
                updates["cardCounts"] = decks.mapValues { it.value.size }
                updates["activePlayers"] = newActivePlayers
                updates["statPick"] = null

                // Reveal all played cards
                val revealedCards = mutableMapOf<String, Any>()
                for ((pid, card) in playedCards) {
                    revealedCards[pid] = cardToMap(card)
                }
                updates["revealedCards"] = revealedCards

                // Last result
                updates["lastResult"] = mapOf(
                    "winnerId" to winnerId,
                    "stat" to stat.name,
                    "cardNames" to playedCards.mapValues { it.value.name },
                    "values" to playedCards.mapValues { it.value.getStatValue(stat) }
                )

                if (isGameOver) {
                    val winner = newActivePlayers.firstOrNull() ?: winnerId
                    updates["winnerId"] = winner
                }

                // Update decks in Firebase
                for ((pid, deck) in decks) {
                    updates["decks/$pid"] = deck.map { cardToMap(it) }
                }

                ref.updateChildren(updates).await()

                // If not game over, advance round after delay
                if (!isGameOver) {
                    delay(3500)
                    advanceRound(newActivePlayers, roundNumber)
                }

                isProcessingStat = false
            } catch (e: Exception) {
                isProcessingStat = false
                _uiState.value = _uiState.value.copy(error = "Game error: ${e.message}")
            }
        }
    }

    private suspend fun advanceRound(activePlayers: List<String>, currentRound: Int) {
        val ref = roomRef ?: return
        val currentTurn = ref.child("turnPlayerId").get().await()
            .getValue(String::class.java) ?: turnOrder.firstOrNull() ?: return

        val nextTurn = engine.getNextTurnPlayer(currentTurn, turnOrder, activePlayers)
        playedCards.clear()

        val updates = mutableMapOf<String, Any?>()
        updates["phase"] = MPGamePhase.PICK_STAT.name
        updates["turnPlayerId"] = nextTurn
        updates["roundNumber"] = currentRound + 1
        updates["revealedCards"] = null
        updates["lastResult"] = null

        // Send each player their new top card
        for (pid in activePlayers) {
            val topCard = decks[pid]?.firstOrNull()
            if (topCard != null) {
                updates["playerCards/$pid"] = cardToMap(topCard)
            } else {
                updates["playerCards/$pid"] = null
            }
        }

        ref.updateChildren(updates).await()
    }

    private fun reloadDecksFromSnapshot(snapshot: DataSnapshot) {
        decks.clear()
        snapshot.child("decks").children.forEach { playerSnap ->
            val pid = playerSnap.key ?: return@forEach
            val deck = mutableListOf<CricketCard>()
            playerSnap.children.forEach { cardSnap ->
                parseCardFromSnapshot(cardSnap)?.let { deck.add(it) }
            }
            decks[pid] = deck
        }

        // Reload turn order
        if (turnOrder.isEmpty()) {
            snapshot.child("players").children.forEach { child ->
                child.key?.let { turnOrder.add(it) }
            }
        }
    }

    // ========== HOST: LISTEN FOR CLIENT STAT PICKS ==========

    fun startListeningForStatPicks() {
        if (!isHost) return
        if (hasStatPickListener) return  // Prevent duplicate listeners
        val ref = roomRef ?: return
        hasStatPickListener = true

        val statPickRef = ref.child("statPick")
        val listener = statPickRef.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                if (!snapshot.exists()) return
                val playerId = snapshot.child("playerId").getValue(String::class.java) ?: return
                val statName = snapshot.child("stat").getValue(String::class.java) ?: return
                val stat = try { StatCategory.valueOf(statName) } catch (_: Exception) { return }

                // Verify we're in the right phase
                val state = _uiState.value
                if (state.phase != MPGamePhase.PICK_STAT) return

                // Read turnPlayerId directly from Firebase to verify
                ref.child("turnPlayerId").get().addOnSuccessListener { turnSnap ->
                    val currentTurnId = turnSnap.getValue(String::class.java) ?: return@addOnSuccessListener
                    if (playerId == currentTurnId) {
                        processStatSelection(stat)
                    }
                }
            }

            override fun onCancelled(error: DatabaseError) {}
        })
        refListeners.add(RefListener(statPickRef, listener))

        // Listen for reroll requests from clients
        val rerollRef = ref.child("rerollRequest")
        val rerollListener = rerollRef.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                if (!snapshot.exists()) return
                val playerId = snapshot.child("playerId").getValue(String::class.java) ?: return
                val state = _uiState.value
                if (state.phase != MPGamePhase.PICK_STAT) return
                processReroll(playerId)
                // Clear the request
                rerollRef.removeValue()
            }
            override fun onCancelled(error: DatabaseError) {}
        })
        refListeners.add(RefListener(rerollRef, rerollListener))
    }

    // ========== UTILS ==========

    private fun cardToMap(card: CricketCard): Map<String, Any?> {
        return mapOf(
            "id" to card.id,
            "name" to card.name,
            "country" to card.country,
            "imageUrl" to card.imageUrl,
            "role" to card.role.name,
            "battingStyle" to card.battingStyle,
            "bowlingStyle" to card.bowlingStyle,
            "rating" to card.rating,
            "stats" to mapOf(
                "matches" to card.stats.matches,
                "runs" to card.stats.runs,
                "battingAverage" to card.stats.battingAverage,
                "strikeRate" to card.stats.strikeRate,
                "hundreds" to card.stats.hundreds,
                "fifties" to card.stats.fifties,
                "wickets" to card.stats.wickets,
                "bowlingAverage" to card.stats.bowlingAverage,
                "economy" to card.stats.economy,
                "catches" to card.stats.catches,
                "highestScore" to card.stats.highestScore,
                "bestBowling" to card.stats.bestBowling
            )
        )
    }

    private fun generateRoomCode(): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        return (1..5).map { chars.random() }.joinToString("")
    }

    fun leaveGame() {
        // Remove listeners from their correct references
        refListeners.forEach { (ref, listener) ->
            ref.removeEventListener(listener)
        }
        // Clean up room
        val ref = roomRef
        if (ref != null) {
            if (isHost) {
                ref.removeValue()
            } else {
                ref.child("players").child(myPlayerId).removeValue()
            }
        }
        refListeners.clear()
        roomRef = null
        hasStatPickListener = false
        isProcessingStat = false
        hasPickedStat = false
        scope.cancel()
        _uiState.value = MultiplayerUiState()
    }

    fun sendEmote(emote: GameEmote) {
        val roomRef = roomRef ?: return
        val emoteData = mapOf(
            "playerId" to myPlayerId,
            "emote" to emote.name,
            "timestamp" to System.currentTimeMillis()
        )
        roomRef.child("emotes").push().setValue(emoteData)
    }

    fun cleanup() {
        leaveGame()
    }
}
