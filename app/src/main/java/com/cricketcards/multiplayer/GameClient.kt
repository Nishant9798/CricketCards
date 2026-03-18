package com.cricketcards.multiplayer

import com.cricketcards.data.model.CricketCard
import com.cricketcards.data.model.StatCategory
import com.google.gson.Gson
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.PrintWriter
import java.net.Socket

class GameClient {
    private val gson = Gson()
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    private var socket: Socket? = null
    private var writer: PrintWriter? = null
    private var reader: BufferedReader? = null

    var myPlayerId: String = ""
        private set

    private val _gameState = MutableStateFlow<MPGameState?>(null)
    val gameState: StateFlow<MPGameState?> = _gameState.asStateFlow()

    private val _myCard = MutableStateFlow<CricketCard?>(null)
    val myCard: StateFlow<CricketCard?> = _myCard.asStateFlow()

    private val _playedCards = MutableStateFlow<Map<String, CricketCard>>(emptyMap())
    val playedCards: StateFlow<Map<String, CricketCard>> = _playedCards.asStateFlow()

    private val _events = MutableSharedFlow<String>(replay = 1)
    val events: SharedFlow<String> = _events.asSharedFlow()

    private val _connected = MutableStateFlow(false)
    val connected: StateFlow<Boolean> = _connected.asStateFlow()

    suspend fun connect(ip: String, port: Int, playerName: String, secret: String = ""): Boolean {
        return withContext(Dispatchers.IO) {
            try {
                val s = Socket()
                s.connect(java.net.InetSocketAddress(ip, port), 5000) // 5 second timeout
                socket = s
                writer = PrintWriter(socket!!.getOutputStream(), true)
                reader = BufferedReader(InputStreamReader(socket!!.getInputStream()))

                // Send join message with secret for room validation
                val joinJson = JsonObject().apply {
                    addProperty("type", "JOIN")
                    addProperty("name", playerName)
                    addProperty("secret", secret)
                }
                writer!!.println(gson.toJson(joinJson))

                // Read response - could be WELCOME or REJECTED
                val responseLine = reader!!.readLine() ?: return@withContext false
                val responseJson = JsonParser().parse(responseLine).asJsonObject
                val responseType = responseJson.get("type")?.asString ?: ""

                if (responseType == "REJECTED") {
                    val reason = responseJson.get("reason")?.asString ?: "Connection rejected"
                    _events.emit(reason)
                    socket?.close()
                    return@withContext false
                }

                myPlayerId = responseJson.get("playerId")?.asString ?: ""

                _connected.value = true

                // Start listening
                scope.launch { listenForMessages() }

                true
            } catch (e: Exception) {
                _events.emit("Connection failed: ${e.message}")
                false
            }
        }
    }

    private suspend fun listenForMessages() {
        try {
            while (scope.isActive) {
                val line = reader?.readLine() ?: break
                handleMessage(line)
            }
        } catch (e: Exception) {
            _events.emit("Disconnected: ${e.message}")
            _connected.value = false
        }
    }

    private suspend fun handleMessage(message: String) {
        try {
            val json = JsonParser().parse(message).asJsonObject
            val type = json.get("type")?.asString ?: return

            when (type) {
                "PLAYER_JOINED" -> {
                    val name = json.get("name")?.asString ?: "?"
                    val count = json.get("playerCount")?.asInt ?: 0
                    _events.emit("$name joined ($count players)")
                }
                "STATE" -> {
                    val phase = MPGamePhase.valueOf(json.get("phase").asString)
                    val playersType = object : TypeToken<List<PlayerInfo>>() {}.type
                    val players: List<PlayerInfo> = gson.fromJson(json.get("players"), playersType)

                    val countsType = object : TypeToken<Map<String, Int>>() {}.type
                    val cardCounts: Map<String, Int> = gson.fromJson(json.get("cardCounts"), countsType)

                    val cardsType = object : TypeToken<Map<String, String>>() {}.type
                    val currentCards: Map<String, String> = gson.fromJson(json.get("currentCards"), cardsType)

                    val activeType = object : TypeToken<List<String>>() {}.type
                    val activePlayers: List<String> = gson.fromJson(json.get("activePlayers"), activeType)

                    val lastResult: MPRoundResult? = if (json.has("lastResult") && !json.get("lastResult").isJsonNull) {
                        gson.fromJson(json.get("lastResult"), MPRoundResult::class.java)
                    } else null

                    val rerollsLeftMap = mutableMapOf<String, Int>()
                    if (json.has("rerollsLeft") && !json.get("rerollsLeft").isJsonNull) {
                        val rerollType = object : TypeToken<Map<String, Int>>() {}.type
                        val parsed: Map<String, Int> = gson.fromJson(json.get("rerollsLeft"), rerollType)
                        rerollsLeftMap.putAll(parsed)
                    }
                    // Update my rerolls count
                    _rerollsLeft.value = rerollsLeftMap[myPlayerId] ?: 0

                    val state = MPGameState(
                        phase = phase,
                        players = players,
                        cardCounts = cardCounts,
                        currentCards = currentCards,
                        turnPlayerId = json.get("turnPlayerId").asString,
                        roundNumber = json.get("roundNumber").asInt,
                        activePlayers = activePlayers,
                        lastResult = lastResult
                    )
                    _gameState.value = state

                    // Parse own card if present
                    if (json.has("myCard") && !json.get("myCard").isJsonNull) {
                        val card = gson.fromJson(json.get("myCard"), CricketCard::class.java)
                        _myCard.value = card
                    }

                    // Parse played cards if present (reveal phase)
                    if (json.has("playedCardsData") && !json.get("playedCardsData").isJsonNull) {
                        val playedType = object : TypeToken<Map<String, CricketCard>>() {}.type
                        val played: Map<String, CricketCard> = gson.fromJson(json.get("playedCardsData"), playedType)
                        _playedCards.value = played
                    } else {
                        _playedCards.value = emptyMap()
                    }
                }
            }
        } catch (e: Exception) {
            _events.emit("Parse error: ${e.message}")
        }
    }

    private val _rerollsLeft = MutableStateFlow(3)
    val rerollsLeft: StateFlow<Int> = _rerollsLeft.asStateFlow()

    fun sendReroll() {
        scope.launch {
            try {
                val json = JsonObject().apply {
                    addProperty("type", "REROLL")
                }
                writer?.println(gson.toJson(json))
            } catch (e: Exception) {
                _events.emit("Send error: ${e.message}")
            }
        }
    }

    fun sendStatPicked(stat: StatCategory) {
        scope.launch {
            try {
                val json = JsonObject().apply {
                    addProperty("type", "STAT_PICKED")
                    addProperty("stat", stat.name)
                }
                writer?.println(gson.toJson(json))
            } catch (e: Exception) {
                _events.emit("Send error: ${e.message}")
            }
        }
    }

    fun disconnect() {
        scope.cancel()
        try { socket?.close() } catch (_: Exception) { }
        _connected.value = false
    }
}
