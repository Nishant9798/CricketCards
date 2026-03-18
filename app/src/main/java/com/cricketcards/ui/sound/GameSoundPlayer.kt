package com.cricketcards.ui.sound

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.sin

class GameSoundPlayer {
    private val sampleRate = 44100

    private var victoryTrack: AudioTrack? = null
    private var defeatTrack: AudioTrack? = null

    suspend fun playVictorySound() = withContext(Dispatchers.Default) {
        try {
            victoryTrack?.release()
            // Ascending major chord arpeggio: C5 → E5 → G5 → C6
            val frequencies = listOf(523.25, 659.25, 783.99, 1046.50)
            val noteDuration = 0.22 // seconds per note
            val totalSamples = (frequencies.size * noteDuration * sampleRate).toInt()
            val buffer = ShortArray(totalSamples)

            for ((i, freq) in frequencies.withIndex()) {
                val startSample = (i * noteDuration * sampleRate).toInt()
                val numSamples = (noteDuration * sampleRate).toInt()
                generateNote(buffer, startSample, numSamples, freq, 0.6)
            }

            val track = createTrack(buffer)
            victoryTrack = track
            track.play()
        } catch (_: Exception) {}
    }

    suspend fun playDefeatSound() = withContext(Dispatchers.Default) {
        try {
            defeatTrack?.release()
            // Descending minor: E4 → Eb4 → D4 (sad "wah wah wah")
            val frequencies = listOf(329.63, 311.13, 293.66)
            val noteDuration = 0.35
            val totalSamples = (frequencies.size * noteDuration * sampleRate).toInt()
            val buffer = ShortArray(totalSamples)

            for ((i, freq) in frequencies.withIndex()) {
                val startSample = (i * noteDuration * sampleRate).toInt()
                val numSamples = (noteDuration * sampleRate).toInt()
                generateNote(buffer, startSample, numSamples, freq, 0.5)
            }

            val track = createTrack(buffer)
            defeatTrack = track
            track.play()
        } catch (_: Exception) {}
    }

    private fun generateNote(buffer: ShortArray, startSample: Int, numSamples: Int, freq: Double, volume: Double) {
        val attackSamples = (0.01 * sampleRate).toInt() // 10ms attack
        val decaySamples = (0.08 * sampleRate).toInt() // 80ms decay at end

        for (i in 0 until numSamples) {
            val idx = startSample + i
            if (idx >= buffer.size) break

            val t = i.toDouble() / sampleRate
            val wave = sin(2.0 * PI * freq * t)

            // Envelope
            val envelope = when {
                i < attackSamples -> i.toDouble() / attackSamples
                i > numSamples - decaySamples -> (numSamples - i).toDouble() / decaySamples
                else -> 1.0
            }

            val sample = (wave * envelope * volume * Short.MAX_VALUE).toInt()
            buffer[idx] = (buffer[idx] + sample).toShort()
        }
    }

    private fun createTrack(buffer: ShortArray): AudioTrack {
        val bufferSize = buffer.size * 2 // 2 bytes per short
        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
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

        track.write(buffer, 0, buffer.size)
        return track
    }

    fun release() {
        victoryTrack?.release()
        victoryTrack = null
        defeatTrack?.release()
        defeatTrack = null
    }
}

@Composable
fun rememberGameSoundPlayer(): GameSoundPlayer {
    val player = remember { GameSoundPlayer() }
    DisposableEffect(Unit) {
        onDispose { player.release() }
    }
    return player
}
