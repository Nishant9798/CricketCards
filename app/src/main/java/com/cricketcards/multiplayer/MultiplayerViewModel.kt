package com.cricketcards.multiplayer

import android.app.Application
import android.net.wifi.WifiManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.cricketcards.data.model.GameFormat
import com.cricketcards.data.model.StatCategory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.net.Inet4Address
import java.net.NetworkInterface

enum class MultiplayerMode {
    NONE, ONLINE, LOCAL_WIFI
}

class MultiplayerViewModel(application: Application) : AndroidViewModel(application) {

    // --- Mode selection ---
    private val _mode = MutableStateFlow(MultiplayerMode.NONE)
    val mode: StateFlow<MultiplayerMode> = _mode.asStateFlow()

    // --- Game format ---
    private val _gameFormat = MutableStateFlow(GameFormat.ODI)

    fun setGameFormat(format: GameFormat) {
        _gameFormat.value = format
    }

    // --- Firebase (Online) ---
    private var firebaseManager: FirebaseGameManager? = null
    private var onlineCollectJob: kotlinx.coroutines.Job? = null

    // --- Local WiFi ---
    private var server: GameServer? = null
    private var client: GameClient? = null

    private val _uiState = MutableStateFlow(MultiplayerUiState())
    val uiState: StateFlow<MultiplayerUiState> = _uiState.asStateFlow()

    fun setMode(newMode: MultiplayerMode) {
        _mode.value = newMode
    }

    // ===================== ONLINE (FIREBASE) =====================

    fun createRoomOnline(playerCount: Int, name: String) {
        _mode.value = MultiplayerMode.ONLINE

        // Clean up any previous online session
        onlineCollectJob?.cancel()
        firebaseManager?.leaveGame()

        try {
            val manager = FirebaseGameManager(gameFormat = _gameFormat.value)
            firebaseManager = manager
            manager.createRoom(playerCount, name)

            // Start listening for client stat picks once (guard inside prevents duplicates)
            manager.startListeningForStatPicks()

            // Forward Firebase state to our uiState
            onlineCollectJob = viewModelScope.launch {
                manager.uiState.collect { state ->
                    _uiState.value = state
                }
            }
        } catch (e: Exception) {
            _uiState.value = _uiState.value.copy(
                isConnecting = false,
                error = "Failed to initialize online mode: ${e.message}"
            )
        }
    }

    fun joinRoomOnline(code: String, name: String) {
        _mode.value = MultiplayerMode.ONLINE

        // Clean up any previous online session
        onlineCollectJob?.cancel()
        firebaseManager?.leaveGame()

        try {
            val manager = FirebaseGameManager(gameFormat = _gameFormat.value)
            firebaseManager = manager
            manager.joinRoom(code, name)

            onlineCollectJob = viewModelScope.launch {
                manager.uiState.collect { state ->
                    _uiState.value = state
                }
            }
        } catch (e: Exception) {
            _uiState.value = _uiState.value.copy(
                isConnecting = false,
                error = "Failed to initialize online mode: ${e.message}"
            )
        }
    }

    fun startGameOnline() {
        firebaseManager?.startGame()
    }

    fun selectStatOnline(stat: StatCategory) {
        firebaseManager?.selectStat(stat)
    }

    // ===================== LOCAL WIFI =====================

    fun createRoom(playerCount: Int, name: String) {
        _mode.value = MultiplayerMode.LOCAL_WIFI
        val roomSecret = generateRoomSecret()
        val srv = GameServer(targetPlayerCount = playerCount, hostName = name, roomSecret = roomSecret, gameFormat = _gameFormat.value)
        server = srv
        val port = srv.startServer()
        val ip = getLocalIpAddress()
        val roomCode = encodeRoomCode(ip, port, roomSecret)

        _uiState.value = MultiplayerUiState(
            screen = MPScreen.LOBBY,
            roomCode = roomCode,
            myPlayerId = srv.hostPlayerId,
            myName = name,
            isHost = true,
            players = listOf(PlayerInfo(srv.hostPlayerId, name)),
            targetPlayerCount = playerCount
        )

        viewModelScope.launch {
            srv.events.collect { event ->
                when (event) {
                    is NetMessage.PlayerJoined -> {
                        val current = _uiState.value
                        val updatedPlayers = current.players + event.player
                        _uiState.value = current.copy(players = updatedPlayers)
                    }
                    is NetMessage.GameOver -> {
                        val winnerName = _uiState.value.players.find { it.id == event.winnerId }?.name ?: "?"
                        _uiState.value = _uiState.value.copy(
                            screen = MPScreen.GAME_OVER,
                            phase = MPGamePhase.GAME_OVER,
                            winnerId = event.winnerId,
                            winnerName = winnerName
                        )
                    }
                    is NetMessage.Error -> {
                        _uiState.value = _uiState.value.copy(error = event.message)
                    }
                    else -> {}
                }
            }
        }

        viewModelScope.launch {
            srv.gameState.collect { state ->
                if (state != null) {
                    updateHostUiFromState(state)
                }
            }
        }
    }

    fun startGame() {
        if (_mode.value == MultiplayerMode.ONLINE) {
            startGameOnline()
        } else {
            server?.startGame()
        }
    }

    fun joinRoom(code: String, name: String) {
        _mode.value = MultiplayerMode.LOCAL_WIFI
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isConnecting = true, error = null)

            val (ip, port, secret) = try {
                decodeRoomCode(code)
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isConnecting = false,
                    error = "Invalid room code"
                )
                return@launch
            }

            val cl = GameClient()
            client = cl
            val success = cl.connect(ip, port, name, secret)

            if (!success) {
                _uiState.value = _uiState.value.copy(
                    isConnecting = false,
                    error = "Could not connect. Check code and WiFi."
                )
                return@launch
            }

            _uiState.value = MultiplayerUiState(
                screen = MPScreen.LOBBY,
                myPlayerId = cl.myPlayerId,
                myName = name,
                isHost = false,
                isConnecting = false,
                roomCode = code
            )

            viewModelScope.launch {
                cl.events.collect { event ->
                    _uiState.value = _uiState.value.copy(error = event)
                }
            }

            viewModelScope.launch {
                cl.gameState.collect { state ->
                    if (state != null) {
                        updateClientUiFromState(state, cl)
                    }
                }
            }
        }
    }

    fun selectStat(stat: StatCategory) {
        if (_mode.value == MultiplayerMode.ONLINE) {
            selectStatOnline(stat)
            return
        }

        val state = _uiState.value
        if (!state.isMyTurn) return

        if (state.isHost) {
            viewModelScope.launch {
                server?.onStatSelected(state.myPlayerId, stat)
            }
        } else {
            client?.sendStatPicked(stat)
        }
    }

    fun reroll() {
        if (_mode.value == MultiplayerMode.ONLINE) {
            rerollOnline()
            return
        }

        val state = _uiState.value
        if (state.rerollsLeft <= 0) return

        if (state.isHost) {
            viewModelScope.launch {
                server?.onReroll(state.myPlayerId)
            }
        } else {
            client?.sendReroll()
        }
    }

    private fun rerollOnline() {
        firebaseManager?.reroll()
    }

    // --- Local WiFi State Updates ---

    private fun updateHostUiFromState(state: MPGameState) {
        val current = _uiState.value
        val myCard = server?.getTopCard(current.myPlayerId)
        val isMyTurn = state.turnPlayerId == current.myPlayerId
        val turnPlayerName = state.players.find { it.id == state.turnPlayerId }?.name ?: "?"

        val opponentCards = if (state.phase == MPGamePhase.ROUND_RESULT || state.phase == MPGamePhase.GAME_OVER) {
            state.activePlayers
                .filter { it != current.myPlayerId }
                .mapNotNull { pid -> server?.getPlayedCard(pid)?.let { pid to it } }
                .toMap()
        } else {
            emptyMap()
        }

        val screen = when (state.phase) {
            MPGamePhase.GAME_OVER -> MPScreen.GAME_OVER
            MPGamePhase.WAITING_FOR_PLAYERS, MPGamePhase.DEALING -> MPScreen.LOBBY
            else -> MPScreen.GAME
        }

        val winnerId = if (state.phase == MPGamePhase.GAME_OVER) {
            state.activePlayers.firstOrNull()
        } else null

        _uiState.value = current.copy(
            screen = screen,
            phase = state.phase,
            isMyTurn = isMyTurn,
            turnPlayerName = turnPlayerName,
            myCard = if (state.phase == MPGamePhase.PICK_STAT) myCard else current.myCard,
            opponentCards = opponentCards,
            cardCounts = state.cardCounts,
            roundNumber = state.roundNumber,
            activePlayers = state.activePlayers,
            lastResult = state.lastResult,
            players = state.players,
            winnerId = winnerId,
            winnerName = state.players.find { it.id == winnerId }?.name ?: "",
            rerollsLeft = state.rerollsLeft[current.myPlayerId] ?: 0
        )
    }

    private fun updateClientUiFromState(state: MPGameState, cl: GameClient) {
        val current = _uiState.value
        val isMyTurn = state.turnPlayerId == cl.myPlayerId
        val turnPlayerName = state.players.find { it.id == state.turnPlayerId }?.name ?: "?"

        val opponentCards = cl.playedCards.value.filter { it.key != cl.myPlayerId }

        val screen = when (state.phase) {
            MPGamePhase.GAME_OVER -> MPScreen.GAME_OVER
            MPGamePhase.WAITING_FOR_PLAYERS, MPGamePhase.DEALING -> MPScreen.LOBBY
            else -> MPScreen.GAME
        }

        val winnerId = if (state.phase == MPGamePhase.GAME_OVER) {
            state.activePlayers.firstOrNull()
        } else null

        _uiState.value = current.copy(
            screen = screen,
            phase = state.phase,
            isMyTurn = isMyTurn,
            turnPlayerName = turnPlayerName,
            myCard = cl.myCard.value,
            opponentCards = opponentCards,
            cardCounts = state.cardCounts,
            roundNumber = state.roundNumber,
            activePlayers = state.activePlayers,
            lastResult = state.lastResult,
            players = state.players,
            winnerId = winnerId,
            winnerName = state.players.find { it.id == winnerId }?.name ?: "",
            rerollsLeft = cl.rerollsLeft.value
        )
    }

    // --- IP Address ---

    @Suppress("DEPRECATION")
    private fun getLocalIpAddress(): String {
        try {
            val wifiManager = getApplication<Application>()
                .applicationContext.getSystemService(android.content.Context.WIFI_SERVICE) as? WifiManager
            val wifiInfo = wifiManager?.connectionInfo
            val ipInt = wifiInfo?.ipAddress ?: 0
            if (ipInt != 0) {
                val ip = "${ipInt and 0xFF}.${ipInt shr 8 and 0xFF}.${ipInt shr 16 and 0xFF}.${ipInt shr 24 and 0xFF}"
                if (ip != "0.0.0.0") return ip
            }
        } catch (_: Exception) {}

        try {
            val interfaces = NetworkInterface.getNetworkInterfaces() ?: return "127.0.0.1"
            for (intf in interfaces) {
                if (intf.isLoopback || !intf.isUp) continue
                val name = intf.name.lowercase()
                if (name.startsWith("wlan") || name.startsWith("ap") || name.startsWith("swlan")) {
                    for (addr in intf.inetAddresses) {
                        if (addr is Inet4Address && !addr.isLoopbackAddress) {
                            return addr.hostAddress ?: continue
                        }
                    }
                }
            }
            val interfaces2 = NetworkInterface.getNetworkInterfaces() ?: return "127.0.0.1"
            for (intf in interfaces2) {
                if (intf.isLoopback || !intf.isUp) continue
                for (addr in intf.inetAddresses) {
                    if (addr is Inet4Address && !addr.isLoopbackAddress) {
                        return addr.hostAddress ?: continue
                    }
                }
            }
        } catch (_: Exception) {}
        return "127.0.0.1"
    }

    // --- Emotes ---

    fun sendEmote(emote: GameEmote) {
        val state = _uiState.value
        val message = EmoteMessage(
            playerId = state.myPlayerId,
            playerName = state.myName,
            emote = emote
        )
        val current = state.recentEmotes.toMutableList()
        current.add(0, message)
        if (current.size > 10) current.removeLast()
        _uiState.value = state.copy(recentEmotes = current)

        // In online mode, broadcast via Firebase
        if (_mode.value == MultiplayerMode.ONLINE) {
            firebaseManager?.sendEmote(emote)
        }
    }

    // --- Ready State ---

    fun toggleReady() {
        val state = _uiState.value
        val readySet = state.readyPlayers.toMutableSet()
        if (state.myPlayerId in readySet) {
            readySet.remove(state.myPlayerId)
        } else {
            readySet.add(state.myPlayerId)
        }
        _uiState.value = state.copy(readyPlayers = readySet)
    }

    // --- Spectator Mode ---

    fun joinAsSpectator(code: String) {
        _uiState.value = _uiState.value.copy(isSpectator = true)
        joinRoom(code, "Spectator")
    }

    fun joinAsSpectatorOnline(code: String) {
        _uiState.value = _uiState.value.copy(isSpectator = true)
        joinRoomOnline(code, "Spectator")
    }

    // --- Cleanup ---

    fun leaveGame() {
        if (_mode.value == MultiplayerMode.ONLINE) {
            onlineCollectJob?.cancel()
            onlineCollectJob = null
            firebaseManager?.leaveGame()
            firebaseManager = null
        } else {
            server?.stop()
            server = null
            client?.disconnect()
            client = null
        }
        _mode.value = MultiplayerMode.NONE
        _uiState.value = MultiplayerUiState()
    }

    override fun onCleared() {
        super.onCleared()
        leaveGame()
    }

    private fun generateRoomSecret(): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        return (1..4).map { chars.random() }.joinToString("")
    }

    companion object {
        fun encodeRoomCode(ip: String, port: Int, secret: String): String {
            val parts = ip.split(".")
            if (parts.size != 4) return "????????????"
            val ipInt = (parts[0].toInt() shl 24) or
                    (parts[1].toInt() shl 16) or
                    (parts[2].toInt() shl 8) or
                    parts[3].toInt()
            val combined = (ipInt.toLong() and 0xFFFFFFFFL) * 65536 + port
            val chars = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZ"
            val sb = StringBuilder()
            var v = combined
            repeat(8) {
                sb.append(chars[(v % 36).toInt()])
                v /= 36
            }
            return sb.reverse().toString() + secret.uppercase()
        }

        data class RoomCodeData(val ip: String, val port: Int, val secret: String)

        fun decodeRoomCode(code: String): RoomCodeData {
            val upper = code.uppercase().trim()
            if (upper.length < 12) throw IllegalArgumentException("Room code too short")
            val ipPortPart = upper.substring(0, 8)
            val secret = upper.substring(8, 12)

            val chars = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZ"
            var combined = 0L
            for (c in ipPortPart) {
                val idx = chars.indexOf(c)
                if (idx < 0) throw IllegalArgumentException("Invalid character in room code")
                combined = combined * 36 + idx
            }
            val port = (combined % 65536).toInt()
            val ipInt = (combined / 65536).toInt()
            val ip = "${ipInt ushr 24 and 0xFF}.${ipInt ushr 16 and 0xFF}.${ipInt ushr 8 and 0xFF}.${ipInt and 0xFF}"
            return RoomCodeData(ip, port, secret)
        }
    }
}
