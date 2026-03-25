package com.cricketcards.ui

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import com.cricketcards.data.SettingsManager

/**
 * Haptic feedback utility for game interactions.
 */
class HapticHelper(private val context: Context) {
    private val settings = SettingsManager.getInstance(context)

    private val vibrator: Vibrator? by lazy {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            manager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    /** Light tap - button press, card select */
    fun lightTap() {
        if (!settings.hapticsEnabled.value) return
        vibrate(30L, VibrationEffect.EFFECT_TICK)
    }

    /** Medium tap - card flip */
    fun mediumTap() {
        if (!settings.hapticsEnabled.value) return
        vibrate(50L, VibrationEffect.EFFECT_CLICK)
    }

    /** Strong buzz - win/loss */
    fun strongBuzz() {
        if (!settings.hapticsEnabled.value) return
        vibrate(100L, VibrationEffect.EFFECT_HEAVY_CLICK)
    }

    /** Victory pattern - triple pulse */
    fun victoryPattern() {
        if (!settings.hapticsEnabled.value) return
        val pattern = longArrayOf(0, 60, 80, 60, 80, 100)
        try {
            vibrator?.vibrate(VibrationEffect.createWaveform(pattern, -1))
        } catch (_: Exception) {}
    }

    /** Defeat pattern - single long buzz */
    fun defeatPattern() {
        if (!settings.hapticsEnabled.value) return
        vibrate(200L, VibrationEffect.EFFECT_HEAVY_CLICK)
    }

    private fun vibrate(durationMs: Long, @Suppress("UNUSED_PARAMETER") effectId: Int) {
        try {
            vibrator?.vibrate(
                VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE)
            )
        } catch (_: Exception) {}
    }
}

@Composable
fun rememberHapticHelper(): HapticHelper {
    val context = LocalContext.current
    return remember { HapticHelper(context) }
}
