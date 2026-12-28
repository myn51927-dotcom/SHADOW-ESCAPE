package com.example.data

import android.content.Context
import android.content.SharedPreferences

data class GameSettings(
    val musicVolume: Float = 0.70f,
    val sfxVolume: Float = 0.85f,
    val vibrationEnabled: Boolean = true,
    val showControlLabels: Boolean = true
)

data class SavedProgress(
    val hasSave: Boolean = false,
    val checkpointIndex: Int = 0,
    val collectedCoinIds: Set<Int> = emptySet(),
    val collectedRelicIds: Set<Int> = emptySet(),
    val lives: Int = 3,
    val elapsedSeconds: Float = 0f,
    val bestCoins: Int = 0,
    val bestRelics: Int = 0,
    val bestTimeSeconds: Float = 0f,
    val completed: Boolean = false
)

class GamePreferences(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadSettings(): GameSettings = GameSettings(
        musicVolume = prefs.getFloat(KEY_MUSIC_VOLUME, 0.70f).coerceIn(0f, 1f),
        sfxVolume = prefs.getFloat(KEY_SFX_VOLUME, 0.85f).coerceIn(0f, 1f),
        vibrationEnabled = prefs.getBoolean(KEY_VIBRATION, true),
        showControlLabels = prefs.getBoolean(KEY_SHOW_LABELS, true)
    )

    fun saveSettings(settings: GameSettings) {
        prefs.edit()
            .putFloat(KEY_MUSIC_VOLUME, settings.musicVolume.coerceIn(0f, 1f))
            .putFloat(KEY_SFX_VOLUME, settings.sfxVolume.coerceIn(0f, 1f))
            .putBoolean(KEY_VIBRATION, settings.vibrationEnabled)
            .putBoolean(KEY_SHOW_LABELS, settings.showControlLabels)
            .apply()
    }

    fun loadProgress(): SavedProgress {
        val hasSave = prefs.getBoolean(KEY_HAS_SAVE, false)
        val coinsStr = prefs.getString(KEY_SAVED_COINS, "") ?: ""
        val relicsStr = prefs.getString(KEY_SAVED_RELICS, "") ?: ""
        return SavedProgress(
            hasSave = hasSave,
            checkpointIndex = prefs.getInt(KEY_CHECKPOINT_INDEX, 0),
            collectedCoinIds = parseIntSet(coinsStr),
            collectedRelicIds = parseIntSet(relicsStr),
            lives = prefs.getInt(KEY_SAVED_LIVES, 3).coerceIn(1, 3),
            elapsedSeconds = prefs.getFloat(KEY_SAVED_TIME, 0f),
            bestCoins = prefs.getInt(KEY_BEST_COINS, 0),
            bestRelics = prefs.getInt(KEY_BEST_RELICS, 0),
            bestTimeSeconds = prefs.getFloat(KEY_BEST_TIME, 0f),
            completed = prefs.getBoolean(KEY_COMPLETED, false)
        )
    }

    fun saveCheckpoint(
        checkpointIndex: Int,
        collectedCoinIds: Set<Int>,
        collectedRelicIds: Set<Int>,
        lives: Int,
        elapsedSeconds: Float
    ) {
        val prevBestCoins = prefs.getInt(KEY_BEST_COINS, 0)
        val prevBestRelics = prefs.getInt(KEY_BEST_RELICS, 0)
        prefs.edit()
            .putBoolean(KEY_HAS_SAVE, true)
            .putInt(KEY_CHECKPOINT_INDEX, checkpointIndex)
            .putString(KEY_SAVED_COINS, collectedCoinIds.joinToString(","))
            .putString(KEY_SAVED_RELICS, collectedRelicIds.joinToString(","))
            .putInt(KEY_SAVED_LIVES, lives.coerceIn(1, 3))
            .putFloat(KEY_SAVED_TIME, elapsedSeconds)
            .putInt(KEY_BEST_COINS, maxOf(prevBestCoins, collectedCoinIds.size))
            .putInt(KEY_BEST_RELICS, maxOf(prevBestRelics, collectedRelicIds.size))
            .apply()
    }

    fun recordCompletion(coinCount: Int, relicCount: Int, elapsedSeconds: Float) {
        val prevBestCoins = prefs.getInt(KEY_BEST_COINS, 0)
        val prevBestRelics = prefs.getInt(KEY_BEST_RELICS, 0)
        val prevBestTime = prefs.getFloat(KEY_BEST_TIME, 0f)
        val newBestTime = if (prevBestTime <= 0f || elapsedSeconds < prevBestTime) elapsedSeconds else prevBestTime
        prefs.edit()
            .putBoolean(KEY_HAS_SAVE, false)
            .putInt(KEY_CHECKPOINT_INDEX, 0)
            .putString(KEY_SAVED_COINS, "")
            .putString(KEY_SAVED_RELICS, "")
            .putInt(KEY_SAVED_LIVES, 3)
            .putFloat(KEY_SAVED_TIME, 0f)
            .putInt(KEY_BEST_COINS, maxOf(prevBestCoins, coinCount))
            .putInt(KEY_BEST_RELICS, maxOf(prevBestRelics, relicCount))
            .putFloat(KEY_BEST_TIME, newBestTime)
            .putBoolean(KEY_COMPLETED, true)
            .apply()
    }

    fun clearActiveSave() {
        prefs.edit()
            .putBoolean(KEY_HAS_SAVE, false)
            .putInt(KEY_CHECKPOINT_INDEX, 0)
            .putString(KEY_SAVED_COINS, "")
            .putString(KEY_SAVED_RELICS, "")
            .putInt(KEY_SAVED_LIVES, 3)
            .putFloat(KEY_SAVED_TIME, 0f)
            .apply()
    }

    fun resetAllProgress() {
        prefs.edit()
            .putBoolean(KEY_HAS_SAVE, false)
            .putInt(KEY_CHECKPOINT_INDEX, 0)
            .putString(KEY_SAVED_COINS, "")
            .putString(KEY_SAVED_RELICS, "")
            .putInt(KEY_SAVED_LIVES, 3)
            .putFloat(KEY_SAVED_TIME, 0f)
            .putInt(KEY_BEST_COINS, 0)
            .putInt(KEY_BEST_RELICS, 0)
            .putFloat(KEY_BEST_TIME, 0f)
            .putBoolean(KEY_COMPLETED, false)
            .apply()
    }

    private fun parseIntSet(raw: String): Set<Int> {
        if (raw.isBlank()) return emptySet()
        return raw.split(",").mapNotNull { it.trim().toIntOrNull() }.toSet()
    }

    companion object {
        private const val PREFS_NAME = "shadow_escape_prefs"
        private const val KEY_MUSIC_VOLUME = "music_volume"
        private const val KEY_SFX_VOLUME = "sfx_volume"
        private const val KEY_VIBRATION = "vibration_enabled"
        private const val KEY_SHOW_LABELS = "show_control_labels"
        private const val KEY_HAS_SAVE = "has_save"
        private const val KEY_CHECKPOINT_INDEX = "checkpoint_index"
        private const val KEY_SAVED_COINS = "saved_coins"
        private const val KEY_SAVED_RELICS = "saved_relics"
        private const val KEY_SAVED_LIVES = "saved_lives"
        private const val KEY_SAVED_TIME = "saved_time"
        private const val KEY_BEST_COINS = "best_coins"
        private const val KEY_BEST_RELICS = "best_relics"
        private const val KEY_BEST_TIME = "best_time"
        private const val KEY_COMPLETED = "completed"
    }
}
