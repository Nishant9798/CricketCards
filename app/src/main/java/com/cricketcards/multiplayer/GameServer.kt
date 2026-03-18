package com.cricketcards.multiplayer

import com.cricketcards.data.model.CricketCard
import com.cricketcards.data.model.GameFormat
import com.cricketcards.data.model.StatCategory
import com.cricketcards.data.model.getStatValue
import com.cricketcards.data.repository.CardRepository
import com.google.gson.Gson
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.PrintWriter
import java.net.ServerSocket
import java.net.Socket

class GameServer(
    private val targetPlayerCount: Int,
    private val hostName: String,
    private val roomSecret: String = "",
    private val gameFormat: GameFormat = GameFormat.ODI
) {
    private val gson = Gson()
    private val engine = MultiplayerGameEngine()
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val mutex = Mutex()

    private var serverSocket: ServerSocket? = null
    private val clients = mutableMapOf<String, ClientConnection>()
    private val players = mutableListOf<PlayerInfo>()
    private val turnOrder = mutableListOf<String>()

    // Game state
    private var decks = mutableMapOf<String, MutableList<CricketCard>>()
    private var currentTurnPlayerId = ""
    private var roundNumber = 1
    private var playedCards = mutableMapOf<String, CricketCard>()
    private var gamePhase = MPGamePhase.WAITING_FOR_PLAYERS
    private val rerollsLeft = mutableMapOf<String, Int>() // playerId -> remaining rerolls
    companion object { const val MAX_REROLLS = 3 }

    val hostPlayerId = "host_${System.currentTimeMillis()}"

    private val _events = MutableSharedFlow<NetMessage>(replay = 1)
    val events: SharedFlow<NetMessage> = _events.asSharedFlow()

    private val _gameState = MutableStateFlow<MPGameState?>(null)
    val gameState: StateFlow<MPGameState?> = _gameState.asStateFlow()

    data class ClientConnection(
        val socket: Socket,
        val writer: PrintWriter,
        val reader: BufferedReader,
        val playerId: String
    )

    fun startServer(): Int {
        serverSocket = ServerSocket(0) // random available port
        serverSocket!!.soTimeout = 1000
        val port = serverSocket!!.localPort

        // Add host as first player
        players.add(PlayerInfo(hostPlayerId, hostName))
        turnOrder.add(hostPlayerId)

        // Accept client connections
        scope.launch {
            try {
                while (isActive) {
                    val isFull = mutex.withLock { players.size >= targetPlayerCount }
                    if (isFull) break

                    try {
                        val socket = serverSocket?.accept() ?: break
                        handleNewConnection(socket)
                    } catch (_: java.net.SocketTimeoutException) {
                        // Timeout is expected, loop again to re-check conditions
                    }
                }
            } catch (e: Exception) {
                if (isActive) {
                    _events.emit(NetMessage.Error("Server error: ${e.message}"))
                }
            }
        }

        return port
    }

    private suspend fun handleNewConnection(socket: Socket) {
        try {
            val reader = BufferedReader(InputStreamReader(socket.getInputStream()))
            val writer = PrintWriter(socket.getOutputStream(), true)

            // First message from client should be join request with name and secret
            val joinLine = reader.readLine() ?: return
            val joinJson = JsonParser().parse(joinLine).asJsonObject
            val name = joinJson.get("name")?.asString ?: "Player"
            val clientSecret = joinJson.get("secret")?.asString ?: ""

            // Validate room secret
            if (roomSecret.isNotEmpty() && !clientSecret.equals(roomSecret, ignoreCase = true)) {
                val rejectJson = JsonObject().apply {
                    addProperty("type", "REJECTED")
                    addProperty("reason", "Invalid room code")
                }
                writer.println(gson.toJson(rejectJson))
                socket.close()
                return
            }

            // Reject if room is already full
            val currentSize = mutex.withLock { players.size }
            if (currentSize >= targetPlayerCount) {
                val rejectJson = JsonObject().apply {
                    addProperty("type", "REJECTED")
                    addProperty("reason", "Room is full")
                }
                writer.println(gson.toJson(rejectJson))
                socket.close()
                return
            }

            val playerId = "player_${System.currentTimeMillis()}_${(1000..9999).random()}"

            val conn = ClientConnection(socket, writer, reader, playerId)

            mutex.withLock {
                clients[playerId] = conn
                players.add(PlayerInfo(playerId, name))
                turnOrder.add(playerId)
            }

            // Send player their ID
            val welcomeJson = JsonObject().apply {
                addProperty("type", "WELCOME")
                addProperty("playerId", playerId)
            }
            writer.println(gson.toJson(welcomeJson))

            // Broadcast player joined to all clients
            val joinMsg = NetMessage.PlayerJoined(PlayerInfo(playerId, name))
            _events.emit(joinMsg)
            broadcastToClients(JsonObject().apply {
                addProperty("type", "PLAYER_JOINED")
                addProperty("id", playerId)
                addProperty("name", name)
                addProperty("playerCount", mutex.withLock { players.size })
                addProperty("targetCount", targetPlayerCount)
            })

            // Update and broadcast full game state so clients see the player list
            emitCurrentState()
            broadcastFullState()

            // Start listening for messages from this client
            scope.launch {
                listenToClient(conn)
            }
        } catch (e: Exception) {
            _events.emit(NetMessage.Error("Connection error: ${e.message}"))
        }
    }

    private suspend fun listenToClient(conn: ClientConnection) {
        try {
            while (scope.isActive) {
                val line = conn.reader.readLine() ?: break
                handleClientMessage(conn.playerId, line)
            }
        } catch (_: Exception) {
            // Client disconnected
        }
    }

    private suspend fun handleClientMessage(playerId: String, message: String) {
        try {
            val json = JsonParser().parse(message).asJsonObject
            val type = json.get("type")?.asString ?: return

            when (type) {
                "STAT_PICKED" -> {
                    val statName = json.get("stat")?.asString ?: return
                    val stat = StatCategory.valueOf(statName)
                    onStatSelected(playerId, stat)
                }
                "REROLL" -> {
                    onReroll(playerId)
                }
            }
        } catch (e: Exception) {
            _events.emit(NetMessage.Error("Bad message from $playerId: ${e.message}"))
        }
    }

    fun startGame() {
        scope.launch {
            mutex.withLock {
                gamePhase = MPGamePhase.DEALING
            }
            val allCards = CardRepository().getSampleCards(gameFormat)
            val playerIds = mutex.withLock { players.map { it.id } }
            val dealt = engine.dealCards(allCards, playerIds)

            mutex.withLock {
                decks = dealt.mapValues { it.value.toMutableList() }.toMutableMap()
                currentTurnPlayerId = turnOrder.first()
                roundNumber = 1
                playedCards.clear()
                gamePhase = MPGamePhase.PICK_STAT
                rerollsLeft.clear()
                playerIds.forEach { rerollsLeft[it] = MAX_REROLLS }
            }

            emitCurrentState()
            broadcastFullState()
        }
    }

    suspend fun onStatSelected(playerId: String, stat: StatCategory) {
        mutex.withLock {
            if (gamePhase != MPGamePhase.PICK_STAT) return
            if (playerId != currentTurnPlayerId) return

            // Collect top cards from all active players
            val activePlayers = engine.getActivePlayers(decks)
            playedCards.clear()
            for (pid in activePlayers) {
                val deck = decks[pid] ?: continue
                if (deck.isNotEmpty()) {
                    playedCards[pid] = deck.removeFirst()
                }
            }

            // Compare
            val winnerId = engine.compareCards(playedCards, stat)

            // Update decks
            val updatedDecks = engine.computeUpdatedDecks(decks, playedCards, winnerId)
            decks = updatedDecks.mapValues { it.value.toMutableList() }.toMutableMap()

            // Build round result
            val lastResult = MPRoundResult(
                winnerId = winnerId,
                stat = stat,
                cardNames = playedCards.mapValues { it.value.name },
                values = playedCards.mapValues { it.value.getStatValue(stat) }
            )

            gamePhase = MPGamePhase.ROUND_RESULT

            // Check for eliminations and game over
            val newActivePlayers = engine.getActivePlayers(decks)
            val eliminated = activePlayers.filter { it !in newActivePlayers }
            for (pid in eliminated) {
                _events.emit(NetMessage.PlayerEliminated(pid))
            }

            if (newActivePlayers.size <= 1) {
                gamePhase = MPGamePhase.GAME_OVER
                val winner = newActivePlayers.firstOrNull() ?: winnerId ?: currentTurnPlayerId
                _events.emit(NetMessage.GameOver(winner, buildMPGameState(lastResult)))
            }

            _gameState.value = buildMPGameState(lastResult)
        }

        broadcastFullState()

        // If not game over, advance to next round after a delay
        val shouldAdvance = mutex.withLock { gamePhase == MPGamePhase.ROUND_RESULT }
        if (shouldAdvance) {
            delay(3000) // Show result for 3 seconds
            val activePlayers = mutex.withLock { engine.getActivePlayers(decks) }
            advanceRound(activePlayers)
        }
    }

    private suspend fun advanceRound(activePlayers: List<String>) {
        mutex.withLock {
            roundNumber++
            currentTurnPlayerId = engine.getNextTurnPlayer(currentTurnPlayerId, turnOrder, activePlayers)
            playedCards.clear()
            gamePhase = MPGamePhase.PICK_STAT
        }

        emitCurrentState()
        broadcastFullState()
    }

    suspend fun onReroll(playerId: String) {
        mutex.withLock {
            if (gamePhase != MPGamePhase.PICK_STAT) return
            val remaining = rerollsLeft[playerId] ?: 0
            if (remaining <= 0) return
            val deck = decks[playerId] ?: return
            if (deck.size < 2) return // need at least 2 cards to reroll

            // Move top card to bottom of deck
            val discarded = deck.removeFirst()
            deck.add(discarded)
            rerollsLeft[playerId] = remaining - 1
        }
        emitCurrentState()
        broadcastFullState()
    }

    private fun buildMPGameState(lastResult: MPRoundResult? = null): MPGameState {
        return MPGameState(
            phase = gamePhase,
            players = players.toList(),
            cardCounts = decks.mapValues { it.value.size },
            currentCards = if (gamePhase == MPGamePhase.ROUND_RESULT || gamePhase == MPGamePhase.GAME_OVER) {
                playedCards.mapValues { it.value.id }
            } else {
                emptyMap()
            },
            turnPlayerId = currentTurnPlayerId,
            roundNumber = roundNumber,
            activePlayers = engine.getActivePlayers(decks),
            lastResult = lastResult ?: _gameState.value?.lastResult,
            rerollsLeft = rerollsLeft.toMap()
        )
    }

    private suspend fun emitCurrentState() {
        _gameState.value = mutex.withLock { buildMPGameState() }
    }

    fun getTopCard(playerId: String): CricketCard? {
        return decks[playerId]?.firstOrNull()
    }

    fun getPlayedCard(playerId: String): CricketCard? {
        return playedCards[playerId]
    }

    private fun broadcastToClients(json: JsonObject) {
        val msg = gson.toJson(json)
        for ((_, conn) in clients) {
            try {
                conn.writer.println(msg)
            } catch (_: Exception) { }
        }
    }

    private fun broadcastFullState() {
        val state = _gameState.value ?: return
        val clientsCopy = synchronized(clients) { clients.toMap() }
        for ((playerId, conn) in clientsCopy) {
            try {
                val stateJson = JsonObject().apply {
                    addProperty("type", "STATE")
                    addProperty("phase", state.phase.name)
                    add("players", gson.toJsonTree(state.players))
                    add("cardCounts", gson.toJsonTree(state.cardCounts))
                    add("currentCards", gson.toJsonTree(state.currentCards))
                    addProperty("turnPlayerId", state.turnPlayerId)
                    addProperty("roundNumber", state.roundNumber)
                    add("activePlayers", gson.toJsonTree(state.activePlayers))
                    if (state.lastResult != null) {
                        add("lastResult", gson.toJsonTree(state.lastResult))
                    }
                    // Send rerolls left
                    add("rerollsLeft", gson.toJsonTree(state.rerollsLeft))
                    // Send the client's own top card
                    val topCard = getTopCard(playerId)
                    if (topCard != null && state.phase == MPGamePhase.PICK_STAT) {
                        add("myCard", gson.toJsonTree(topCard))
                    }
                    // Send played cards during reveal/result
                    if (state.phase == MPGamePhase.ROUND_RESULT || state.phase == MPGamePhase.GAME_OVER) {
                        add("playedCardsData", gson.toJsonTree(playedCards))
                    }
                }
                conn.writer.println(gson.toJson(stateJson))
            } catch (_: Exception) { }
        }
    }

    fun stop() {
        scope.cancel()
        clients.values.forEach { conn ->
            try { conn.socket.close() } catch (_: Exception) { }
        }
        try { serverSocket?.close() } catch (_: Exception) { }
        clients.clear()
    }
}
