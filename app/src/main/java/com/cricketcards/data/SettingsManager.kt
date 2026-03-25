package com.cricketcards.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Central settings manager. Persists user preferences via SharedPreferences
 * and exposes reactive StateFlows for UI consumption.
 */
class SettingsManager(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("cricket_cards_settings", Context.MODE_PRIVATE)

    // --- Sound ---
    private val _sfxEnabled = MutableStateFlow(prefs.getBoolean(KEY_SFX_ENABLED, true))
    val sfxEnabled: StateFlow<Boolean> = _sfxEnabled.asStateFlow()

    private val _musicEnabled = MutableStateFlow(prefs.getBoolean(KEY_MUSIC_ENABLED, true))
    val musicEnabled: StateFlow<Boolean> = _musicEnabled.asStateFlow()

    private val _sfxVolume = MutableStateFlow(prefs.getFloat(KEY_SFX_VOLUME, 0.8f))
    val sfxVolume: StateFlow<Float> = _sfxVolume.asStateFlow()

    private val _musicVolume = MutableStateFlow(prefs.getFloat(KEY_MUSIC_VOLUME, 0.5f))
    val musicVolume: StateFlow<Float> = _musicVolume.asStateFlow()

    // --- Haptics ---
    private val _hapticsEnabled = MutableStateFlow(prefs.getBoolean(KEY_HAPTICS_ENABLED, true))
    val hapticsEnabled: StateFlow<Boolean> = _hapticsEnabled.asStateFlow()

    // --- Theme ---
    private val _themeId = MutableStateFlow(prefs.getString(KEY_THEME_ID, "dark") ?: "dark")
    val themeId: StateFlow<String> = _themeId.asStateFlow()

    // --- Accessibility ---
    private val _fontScale = MutableStateFlow(prefs.getFloat(KEY_FONT_SCALE, 1.0f))
    val fontScale: StateFlow<Float> = _fontScale.asStateFlow()

    private val _highContrast = MutableStateFlow(prefs.getBoolean(KEY_HIGH_CONTRAST, false))
    val highContrast: StateFlow<Boolean> = _highContrast.asStateFlow()

    private val _colorBlindMode = MutableStateFlow(prefs.getBoolean(KEY_COLOR_BLIND, false))
    val colorBlindMode: StateFlow<Boolean> = _colorBlindMode.asStateFlow()

    // --- Confirm stat pick ---
    private val _confirmStatPick = MutableStateFlow(prefs.getBoolean(KEY_CONFIRM_STAT, false))
    val confirmStatPick: StateFlow<Boolean> = _confirmStatPick.asStateFlow()

    // --- Setters ---

    fun setSfxEnabled(enabled: Boolean) {
        _sfxEnabled.value = enabled
        prefs.edit().putBoolean(KEY_SFX_ENABLED, enabled).apply()
    }

    fun setMusicEnabled(enabled: Boolean) {
        _musicEnabled.value = enabled
        prefs.edit().putBoolean(KEY_MUSIC_ENABLED, enabled).apply()
    }

    fun setSfxVolume(volume: Float) {
        _sfxVolume.value = volume
        prefs.edit().putFloat(KEY_SFX_VOLUME, volume).apply()
    }

    fun setMusicVolume(volume: Float) {
        _musicVolume.value = volume
        prefs.edit().putFloat(KEY_MUSIC_VOLUME, volume).apply()
    }

    fun setHapticsEnabled(enabled: Boolean) {
        _hapticsEnabled.value = enabled
        prefs.edit().putBoolean(KEY_HAPTICS_ENABLED, enabled).apply()
    }

    fun setThemeId(id: String) {
        _themeId.value = id
        prefs.edit().putString(KEY_THEME_ID, id).apply()
    }

    fun setFontScale(scale: Float) {
        _fontScale.value = scale
        prefs.edit().putFloat(KEY_FONT_SCALE, scale).apply()
    }

    fun setHighContrast(enabled: Boolean) {
        _highContrast.value = enabled
        prefs.edit().putBoolean(KEY_HIGH_CONTRAST, enabled).apply()
    }

    fun setColorBlindMode(enabled: Boolean) {
        _colorBlindMode.value = enabled
        prefs.edit().putBoolean(KEY_COLOR_BLIND, enabled).apply()
    }

    fun setConfirmStatPick(enabled: Boolean) {
        _confirmStatPick.value = enabled
        prefs.edit().putBoolean(KEY_CONFIRM_STAT, enabled).apply()
    }

    // --- Match History ---

    fun getMatchHistory(): List<String> {
        val raw = prefs.getString(KEY_MATCH_HISTORY, "") ?: ""
        return if (raw.isEmpty()) emptyList() else raw.split("|||")
    }

    fun addMatchResult(result: String) {
        val current = getMatchHistory().toMutableList()
        current.add(0, result) // newest first
        if (current.size > 50) current.removeLast() // cap at 50
        prefs.edit().putString(KEY_MATCH_HISTORY, current.joinToString("|||")).apply()
    }

    fun clearMatchHistory() {
        prefs.edit().remove(KEY_MATCH_HISTORY).apply()
    }

    companion object {
        private const val KEY_SFX_ENABLED = "sfx_enabled"
        private const val KEY_MUSIC_ENABLED = "music_enabled"
        private const val KEY_SFX_VOLUME = "sfx_volume"
        private const val KEY_MUSIC_VOLUME = "music_volume"
        private const val KEY_HAPTICS_ENABLED = "haptics_enabled"
        private const val KEY_THEME_ID = "theme_id"
        private const val KEY_FONT_SCALE = "font_scale"
        private const val KEY_HIGH_CONTRAST = "high_contrast"
        private const val KEY_COLOR_BLIND = "color_blind"
        private const val KEY_CONFIRM_STAT = "confirm_stat"
        private const val KEY_MATCH_HISTORY = "match_history"

        @Volatile
        private var instance: SettingsManager? = null

        fun getInstance(context: Context): SettingsManager {
            return instance ?: synchronized(this) {
                instance ?: SettingsManager(context.applicationContext).also { instance = it }
            }
        }
    }
}
