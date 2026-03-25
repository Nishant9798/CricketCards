package com.cricketcards.ui.sound

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import com.cricketcards.data.SettingsManager
import kotlinx.coroutines.*
import kotlin.math.PI
import kotlin.math.sin

/**
 * Synthesized ambient stadium background music.
 * Generates a warm, low-frequency pad with subtle crowd-like texture.
 */
class BackgroundMusicPlayer {
    private val sampleRate = 22050
    private var track: AudioTrack? = null
    private var playJob: Job? = null
    private var isPlaying = false

    fun start(volume: Float, scope: CoroutineScope) {
        if (isPlaying) return
        isPlaying = true

        playJob = scope.launch(Dispatchers.Default) {
            try {
                // Generate a 4-second loop of ambient pad
                val durationSec = 4.0
                val totalSamples = (durationSec * sampleRate).toInt()
                val buffer = ShortArray(totalSamples)

                // Base drone chord: A2 + E3 + A3 (warm ambient)
                val frequencies = listOf(110.0, 164.81, 220.0, 329.63)
                val amplitudes = listOf(0.25, 0.15, 0.2, 0.1)

                for (i in 0 until totalSamples) {
                    val t = i.toDouble() / sampleRate
                    var sample = 0.0

                    // Pad tones
                    for ((fi, freq) in frequencies.withIndex()) {
                        val amp = amplitudes[fi]
                        sample += sin(2.0 * PI * freq * t) * amp
                        // Add slight detuning for warmth
                        sample += sin(2.0 * PI * (freq * 1.003) * t) * amp * 0.3
                    }

                    // Slow amplitude modulation for "breathing" feel
                    val modulation = 0.7 + 0.3 * sin(2.0 * PI * 0.15 * t)
                    sample *= modulation

                    // Crossfade loop edges (first/last 0.5s)
                    val fadeSamples = (0.5 * sampleRate).toInt()
                    val envelope = when {
                        i < fadeSamples -> i.toDouble() / fadeSamples
                        i > totalSamples - fadeSamples -> (totalSamples - i).toDouble() / fadeSamples
                        else -> 1.0
                    }

                    sample *= envelope * volume * 0.4 // Keep it subtle
                    buffer[i] = (sample * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                }

                val bufferSize = buffer.size * 2
                val audioTrack = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(bufferSize)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                audioTrack.write(buffer, 0, buffer.size)
                audioTrack.setLoopPoints(0, totalSamples, -1) // infinite loop
                track = audioTrack
                audioTrack.play()
            } catch (_: Exception) {}
        }
    }

    fun stop() {
        isPlaying = false
        playJob?.cancel()
        playJob = null
        try {
            track?.stop()
            track?.release()
        } catch (_: Exception) {}
        track = null
    }

    fun setVolume(volume: Float) {
        try {
            track?.setVolume(volume.coerceIn(0f, 1f))
        } catch (_: Exception) {}
    }
}

@Composable
fun rememberBackgroundMusic(): BackgroundMusicPlayer {
    val context = LocalContext.current
    val settings = remember { SettingsManager.getInstance(context) }
    val musicEnabled by settings.musicEnabled.collectAsState()
    val musicVolume by settings.musicVolume.collectAsState()
    val player = remember { BackgroundMusicPlayer() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(musicEnabled, musicVolume) {
        if (musicEnabled) {
            player.stop()
            player.start(musicVolume, scope)
        } else {
            player.stop()
        }
    }

    DisposableEffect(Unit) {
        onDispose { player.stop() }
    }

    return player
}
