package com.example.data

import android.content.Context
import android.content.SharedPreferences

enum class GraphicsQuality {
    LOW,
    MEDIUM,
    HIGH
}

enum class AppLanguage {
    PERSIAN,
    ENGLISH
}

data class GameSettings(
    val musicVolume: Float = 0.70f,
    val sfxVolume: Float = 0.85f,
    val vibrationEnabled: Boolean = true,
    val showControlLabels: Boolean = true,
    val graphicsQuality: GraphicsQuality = GraphicsQuality.HIGH,
    val targetFps: Int = 60,
    val controlSensitivity: Float = 1.0f,
    val buttonScale: Float = 1.0f,
    val buttonPositionOffset: Float = 0f,
    val language: AppLanguage = AppLanguage.PERSIAN
)

data class SavedProgress(
    val hasSave: Boolean = false,
    val checkpointIndex: Int = 0,
    val highestUnlockedStage: Int = 0,
    val collectedCoinIds: Set<Int> = emptySet(),
    val collectedRelicIds: Set<Int> = emptySet(),
    val lives: Int = 3,
    val elapsedSeconds: Float = 0f,
    val bestCoins: Int = 0,
    val bestRelics: Int = 0,
    val bestTimeSeconds: Float = 0f,
    val shadowsDefeated: Int = 0,
    val stealthCount: Int = 0,
    val secretsFound: Int = 0,
    val unlockedAchievements: Set<String> = emptySet(),
    val completed: Boolean = false
)

data class AchievementDef(
    val id: String,
    val titleFa: String,
    val descFa: String,
    val titleEn: String,
    val descEn: String
)

object AchievementCatalog {
    val all: List<AchievementDef> = listOf(
        AchievementDef(
            id = "first_strike",
            titleFa = "ضربه نخست",
            descFa = "اولین موجود سایه را شکست دهید",
            titleEn = "First Strike",
            descEn = "Defeat your first shadow creature"
        ),
        AchievementDef(
            id = "shadow_slayer",
            titleFa = "شکارچی سایه‌ها",
            descFa = "۵ موجود سایه را نابود کنید",
            titleEn = "Shadow Slayer",
            descEn = "Defeat 5 shadow creatures"
        ),
        AchievementDef(
            id = "stealth_master",
            titleFa = "استاد پنهان‌کاری",
            descFa = "۳ بار در سایه‌ها پنهان شوید",
            titleEn = "Stealth Master",
            descEn = "Hide safely in shadows 3 times"
        ),
        AchievementDef(
            id = "coin_seeker",
            titleFa = "گنج‌یاب شب",
            descFa = "۲۰ سکه طلا جمع‌آوری کنید",
            titleEn = "Coin Seeker",
            descEn = "Collect 20 golden coins"
        ),
        AchievementDef(
            id = "secret_finder",
            titleFa = "کاشف رازها",
            descFa = "یک گذرگاه مخفی را پیدا کنید",
            titleEn = "Secret Finder",
            descEn = "Discover a hidden passage"
        ),
        AchievementDef(
            id = "relic_keeper",
            titleFa = "نگهبان یادگارها",
            descFa = "تمام ۳ یادگار مخفی را بیابید",
            titleEn = "Relic Keeper",
            descEn = "Find all 3 hidden relics"
        ),
        AchievementDef(
            id = "cave_walker",
            titleFa = "پیشتاز غارهای تاریک",
            descFa = "به معبد باستانی برسید",
            titleEn = "Temple Reached",
            descEn = "Reach the Ancient Temple"
        ),
        AchievementDef(
            id = "dawn_bringer",
            titleFa = "رهایی‌بخش نور",
            descFa = "گوی طلایی را فعال کنید و آزاد شوید",
            titleEn = "Dawn Bringer",
            descEn = "Activate the Golden Orb"
        )
    )
}

class GamePreferences(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadSettings(): GameSettings {
        val qName = prefs.getString(KEY_GRAPHICS, GraphicsQuality.HIGH.name)
        val langName = prefs.getString(KEY_LANGUAGE, AppLanguage.PERSIAN.name)
        return GameSettings(
            musicVolume = prefs.getFloat(KEY_MUSIC_VOLUME, 0.70f).coerceIn(0f, 1f),
            sfxVolume = prefs.getFloat(KEY_SFX_VOLUME, 0.85f).coerceIn(0f, 1f),
            vibrationEnabled = prefs.getBoolean(KEY_VIBRATION, true),
            showControlLabels = prefs.getBoolean(KEY_SHOW_LABELS, true),
            graphicsQuality = runCatching { GraphicsQuality.valueOf(qName ?: "") }.getOrDefault(GraphicsQuality.HIGH),
            targetFps = if (prefs.getInt(KEY_TARGET_FPS, 60) == 30) 30 else 60,
            controlSensitivity = prefs.getFloat(KEY_SENSITIVITY, 1.0f).coerceIn(0.6f, 1.6f),
            buttonScale = prefs.getFloat(KEY_BUTTON_SCALE, 1.0f).coerceIn(0.8f, 1.3f),
            buttonPositionOffset = prefs.getFloat(KEY_BUTTON_POS_OFFSET, 0f).coerceIn(-16f, 24f),
            language = runCatching { AppLanguage.valueOf(langName ?: "") }.getOrDefault(AppLanguage.PERSIAN)
        )
    }

    fun saveSettings(settings: GameSettings) {
        prefs.edit()
            .putFloat(KEY_MUSIC_VOLUME, settings.musicVolume.coerceIn(0f, 1f))
            .putFloat(KEY_SFX_VOLUME, settings.sfxVolume.coerceIn(0f, 1f))
            .putBoolean(KEY_VIBRATION, settings.vibrationEnabled)
            .putBoolean(KEY_SHOW_LABELS, settings.showControlLabels)
            .putString(KEY_GRAPHICS, settings.graphicsQuality.name)
            .putInt(KEY_TARGET_FPS, if (settings.targetFps == 30) 30 else 60)
            .putFloat(KEY_SENSITIVITY, settings.controlSensitivity.coerceIn(0.6f, 1.6f))
            .putFloat(KEY_BUTTON_SCALE, settings.buttonScale.coerceIn(0.8f, 1.3f))
            .putFloat(KEY_BUTTON_POS_OFFSET, settings.buttonPositionOffset.coerceIn(-16f, 24f))
            .putString(KEY_LANGUAGE, settings.language.name)
            .apply()
    }

    fun loadProgress(): SavedProgress {
        val hasSave = prefs.getBoolean(KEY_HAS_SAVE, false)
        val coinsStr = prefs.getString(KEY_SAVED_COINS, "") ?: ""
        val relicsStr = prefs.getString(KEY_SAVED_RELICS, "") ?: ""
        val achStr = prefs.getString(KEY_ACHIEVEMENTS, "") ?: ""
        return SavedProgress(
            hasSave = hasSave,
            checkpointIndex = prefs.getInt(KEY_CHECKPOINT_INDEX, 0),
            highestUnlockedStage = prefs.getInt(KEY_HIGHEST_STAGE, 0).coerceIn(0, 4),
            collectedCoinIds = parseIntSet(coinsStr),
            collectedRelicIds = parseIntSet(relicsStr),
            lives = prefs.getInt(KEY_SAVED_LIVES, 3).coerceIn(1, 3),
            elapsedSeconds = prefs.getFloat(KEY_SAVED_TIME, 0f),
            bestCoins = prefs.getInt(KEY_BEST_COINS, 0),
            bestRelics = prefs.getInt(KEY_BEST_RELICS, 0),
            bestTimeSeconds = prefs.getFloat(KEY_BEST_TIME, 0f),
            shadowsDefeated = prefs.getInt(KEY_SHADOWS_DEFEATED, 0),
            stealthCount = prefs.getInt(KEY_STEALTH_COUNT, 0),
            secretsFound = prefs.getInt(KEY_SECRETS_FOUND, 0),
            unlockedAchievements = parseStringSet(achStr),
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
        val prevHighest = prefs.getInt(KEY_HIGHEST_STAGE, 0)
        val unlockedAch = parseStringSet(prefs.getString(KEY_ACHIEVEMENTS, "") ?: "").toMutableSet()
        if (checkpointIndex >= 3) unlockedAch.add("cave_walker")
        if (collectedCoinIds.size >= 20) unlockedAch.add("coin_seeker")
        if (collectedRelicIds.size >= 3) unlockedAch.add("relic_keeper")

        prefs.edit()
            .putBoolean(KEY_HAS_SAVE, true)
            .putInt(KEY_CHECKPOINT_INDEX, checkpointIndex)
            .putInt(KEY_HIGHEST_STAGE, maxOf(prevHighest, checkpointIndex.coerceIn(0, 4)))
            .putString(KEY_SAVED_COINS, collectedCoinIds.joinToString(","))
            .putString(KEY_SAVED_RELICS, collectedRelicIds.joinToString(","))
            .putInt(KEY_SAVED_LIVES, lives.coerceIn(1, 3))
            .putFloat(KEY_SAVED_TIME, elapsedSeconds)
            .putInt(KEY_BEST_COINS, maxOf(prevBestCoins, collectedCoinIds.size))
            .putInt(KEY_BEST_RELICS, maxOf(prevBestRelics, collectedRelicIds.size))
            .putString(KEY_ACHIEVEMENTS, unlockedAch.joinToString(","))
            .apply()
    }

    fun recordEnemyDefeated(): List<String> {
        val count = prefs.getInt(KEY_SHADOWS_DEFEATED, 0) + 1
        val ach = parseStringSet(prefs.getString(KEY_ACHIEVEMENTS, "") ?: "").toMutableSet()
        val newly = mutableListOf<String>()
        if (ach.add("first_strike")) newly.add("first_strike")
        if (count >= 5 && ach.add("shadow_slayer")) newly.add("shadow_slayer")
        prefs.edit()
            .putInt(KEY_SHADOWS_DEFEATED, count)
            .putString(KEY_ACHIEVEMENTS, ach.joinToString(","))
            .apply()
        return newly
    }

    fun recordStealthHide(): List<String> {
        val count = prefs.getInt(KEY_STEALTH_COUNT, 0) + 1
        val ach = parseStringSet(prefs.getString(KEY_ACHIEVEMENTS, "") ?: "").toMutableSet()
        val newly = mutableListOf<String>()
        if (count >= 3 && ach.add("stealth_master")) newly.add("stealth_master")
        prefs.edit()
            .putInt(KEY_STEALTH_COUNT, count)
            .putString(KEY_ACHIEVEMENTS, ach.joinToString(","))
            .apply()
        return newly
    }

    fun recordSecretFound(): List<String> {
        val count = prefs.getInt(KEY_SECRETS_FOUND, 0) + 1
        val ach = parseStringSet(prefs.getString(KEY_ACHIEVEMENTS, "") ?: "").toMutableSet()
        val newly = mutableListOf<String>()
        if (ach.add("secret_finder")) newly.add("secret_finder")
        prefs.edit()
            .putInt(KEY_SECRETS_FOUND, count)
            .putString(KEY_ACHIEVEMENTS, ach.joinToString(","))
            .apply()
        return newly
    }

    fun recordCoinMilestone(totalCoins: Int): List<String> {
        val prevBest = prefs.getInt(KEY_BEST_COINS, 0)
        val ach = parseStringSet(prefs.getString(KEY_ACHIEVEMENTS, "") ?: "").toMutableSet()
        val newly = mutableListOf<String>()
        if (totalCoins >= 20 && ach.add("coin_seeker")) newly.add("coin_seeker")
        prefs.edit()
            .putInt(KEY_BEST_COINS, maxOf(prevBest, totalCoins))
            .putString(KEY_ACHIEVEMENTS, ach.joinToString(","))
            .apply()
        return newly
    }

    fun recordRelicMilestone(totalRelics: Int): List<String> {
        val prevBest = prefs.getInt(KEY_BEST_RELICS, 0)
        val ach = parseStringSet(prefs.getString(KEY_ACHIEVEMENTS, "") ?: "").toMutableSet()
        val newly = mutableListOf<String>()
        if (totalRelics >= 3 && ach.add("relic_keeper")) newly.add("relic_keeper")
        prefs.edit()
            .putInt(KEY_BEST_RELICS, maxOf(prevBest, totalRelics))
            .putString(KEY_ACHIEVEMENTS, ach.joinToString(","))
            .apply()
        return newly
    }

    fun recordCompletion(coinCount: Int, relicCount: Int, elapsedSeconds: Float) {
        val prevBestCoins = prefs.getInt(KEY_BEST_COINS, 0)
        val prevBestRelics = prefs.getInt(KEY_BEST_RELICS, 0)
        val prevBestTime = prefs.getFloat(KEY_BEST_TIME, 0f)
        val newBestTime = if (prevBestTime <= 0f || elapsedSeconds < prevBestTime) elapsedSeconds else prevBestTime
        val ach = parseStringSet(prefs.getString(KEY_ACHIEVEMENTS, "") ?: "").toMutableSet()
        ach.add("dawn_bringer")
        if (coinCount >= 20) ach.add("coin_seeker")
        if (relicCount >= 3) ach.add("relic_keeper")
        ach.add("cave_walker")

        prefs.edit()
            .putBoolean(KEY_HAS_SAVE, false)
            .putInt(KEY_CHECKPOINT_INDEX, 0)
            .putInt(KEY_HIGHEST_STAGE, 4)
            .putString(KEY_SAVED_COINS, "")
            .putString(KEY_SAVED_RELICS, "")
            .putInt(KEY_SAVED_LIVES, 3)
            .putFloat(KEY_SAVED_TIME, 0f)
            .putInt(KEY_BEST_COINS, maxOf(prevBestCoins, coinCount))
            .putInt(KEY_BEST_RELICS, maxOf(prevBestRelics, relicCount))
            .putFloat(KEY_BEST_TIME, newBestTime)
            .putString(KEY_ACHIEVEMENTS, ach.joinToString(","))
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
            .putInt(KEY_HIGHEST_STAGE, 0)
            .putString(KEY_SAVED_COINS, "")
            .putString(KEY_SAVED_RELICS, "")
            .putInt(KEY_SAVED_LIVES, 3)
            .putFloat(KEY_SAVED_TIME, 0f)
            .putInt(KEY_BEST_COINS, 0)
            .putInt(KEY_BEST_RELICS, 0)
            .putFloat(KEY_BEST_TIME, 0f)
            .putInt(KEY_SHADOWS_DEFEATED, 0)
            .putInt(KEY_STEALTH_COUNT, 0)
            .putInt(KEY_SECRETS_FOUND, 0)
            .putString(KEY_ACHIEVEMENTS, "")
            .putBoolean(KEY_COMPLETED, false)
            .apply()
    }

    private fun parseIntSet(raw: String): Set<Int> {
        if (raw.isBlank()) return emptySet()
        return raw.split(",").mapNotNull { it.trim().toIntOrNull() }.toSet()
    }

    private fun parseStringSet(raw: String): Set<String> {
        if (raw.isBlank()) return emptySet()
        return raw.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
    }

    companion object {
        private const val PREFS_NAME = "shadow_escape_prefs"
        private const val KEY_MUSIC_VOLUME = "music_volume"
        private const val KEY_SFX_VOLUME = "sfx_volume"
        private const val KEY_VIBRATION = "vibration_enabled"
        private const val KEY_SHOW_LABELS = "show_control_labels"
        private const val KEY_GRAPHICS = "graphics_quality"
        private const val KEY_TARGET_FPS = "target_fps"
        private const val KEY_SENSITIVITY = "control_sensitivity"
        private const val KEY_BUTTON_SCALE = "button_scale"
        private const val KEY_BUTTON_POS_OFFSET = "button_pos_offset"
        private const val KEY_LANGUAGE = "language"
        private const val KEY_HAS_SAVE = "has_save"
        private const val KEY_CHECKPOINT_INDEX = "checkpoint_index"
        private const val KEY_HIGHEST_STAGE = "highest_unlocked_stage"
        private const val KEY_SAVED_COINS = "saved_coins"
        private const val KEY_SAVED_RELICS = "saved_relics"
        private const val KEY_SAVED_LIVES = "saved_lives"
        private const val KEY_SAVED_TIME = "saved_time"
        private const val KEY_BEST_COINS = "best_coins"
        private const val KEY_BEST_RELICS = "best_relics"
        private const val KEY_BEST_TIME = "best_time"
        private const val KEY_SHADOWS_DEFEATED = "shadows_defeated"
        private const val KEY_STEALTH_COUNT = "stealth_count"
        private const val KEY_SECRETS_FOUND = "secrets_found"
        private const val KEY_ACHIEVEMENTS = "achievements"
        private const val KEY_COMPLETED = "completed"
    }
}
