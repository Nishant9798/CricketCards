package com.cricketcards.ui.sound

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.cricketcards.data.SettingsManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.sin

class GameSoundPlayer {
    private val sampleRate = 44100

    private var victoryTrack: AudioTrack? = null
    private var defeatTrack: AudioTrack? = null

    /** @param volume 0.0f to 1.0f */
    suspend fun playVictorySound(volume: Float = 0.8f) = withContext(Dispatchers.Default) {
        try {
            victoryTrack?.release()
            val vol = (volume * 0.6).coerceIn(0.0, 1.0)
            val frequencies = listOf(523.25, 659.25, 783.99, 1046.50)
            val noteDuration = 0.22
            val totalSamples = (frequencies.size * noteDuration * sampleRate).toInt()
            val buffer = ShortArray(totalSamples)

            for ((i, freq) in frequencies.withIndex()) {
                val startSample = (i * noteDuration * sampleRate).toInt()
                val numSamples = (noteDuration * sampleRate).toInt()
                generateNote(buffer, startSample, numSamples, freq, vol)
            }

            val track = createTrack(buffer)
            victoryTrack = track
            track.play()
        } catch (_: Exception) {}
    }

    /** @param volume 0.0f to 1.0f */
    suspend fun playDefeatSound(volume: Float = 0.8f) = withContext(Dispatchers.Default) {
        try {
            defeatTrack?.release()
            val vol = (volume * 0.5).coerceIn(0.0, 1.0)
            val frequencies = listOf(329.63, 311.13, 293.66)
            val noteDuration = 0.35
            val totalSamples = (frequencies.size * noteDuration * sampleRate).toInt()
            val buffer = ShortArray(totalSamples)

            for ((i, freq) in frequencies.withIndex()) {
                val startSample = (i * noteDuration * sampleRate).toInt()
                val numSamples = (noteDuration * sampleRate).toInt()
                generateNote(buffer, startSample, numSamples, freq, vol)
            }

            val track = createTrack(buffer)
            defeatTrack = track
            track.play()
        } catch (_: Exception) {}
    }

    private fun generateNote(buffer: ShortArray, startSample: Int, numSamples: Int, freq: Double, volume: Double) {
        val attackSamples = (0.01 * sampleRate).toInt()
        val decaySamples = (0.08 * sampleRate).toInt()

        for (i in 0 until numSamples) {
            val idx = startSample + i
            if (idx >= buffer.size) break

            val t = i.toDouble() / sampleRate
            val wave = sin(2.0 * PI * freq * t)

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
        val bufferSize = buffer.size * 2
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
