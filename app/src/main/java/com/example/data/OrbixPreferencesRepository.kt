package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.game.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.orbixDataStore: DataStore<Preferences> by preferencesDataStore(name = "orbix_prefs")

data class OrbixUserProgress(
    val bestScore: Int = 0,
    val currentLevel: Int = 1,
    val highestLevel: Int = 1,
    val bestStreak: Int = 0,
    val totalPinsAttached: Int = 0,
    val dailyCompletedDate: String = "",
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val soundEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val unlockedAchievements: Set<String> = emptySet()
)

object AchievementIds {
    const val FIRST_ORBIT = "first_orbit"
    const val LEVEL_10 = "level_10"
    const val LEVEL_25 = "level_25"
    const val STREAK_5 = "streak_5"
    const val DAILY_CHALLENGER = "daily_challenger"
    const val CENTURION = "century"
}

class OrbixPreferencesRepository(private val context: Context) {

    private object Keys {
        val BEST_SCORE = intPreferencesKey("best_score")
        val CURRENT_LEVEL = intPreferencesKey("current_level")
        val HIGHEST_LEVEL = intPreferencesKey("highest_level")
        val BEST_STREAK = intPreferencesKey("best_streak")
        val TOTAL_PINS = intPreferencesKey("total_pins_attached")
        val DAILY_COMPLETED_DATE = stringPreferencesKey("daily_completed_date")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val VIBRATION_ENABLED = booleanPreferencesKey("vibration_enabled")
        val ACHIEVEMENTS = stringSetPreferencesKey("unlocked_achievements")
    }

    val progressFlow: Flow<OrbixUserProgress> = context.orbixDataStore.data.map { prefs ->
        val modeName = prefs[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.name
        val themeMode = runCatching { ThemeMode.valueOf(modeName) }.getOrDefault(ThemeMode.SYSTEM)
        OrbixUserProgress(
            bestScore = prefs[Keys.BEST_SCORE] ?: 0,
            currentLevel = (prefs[Keys.CURRENT_LEVEL] ?: 1).coerceAtLeast(1),
            highestLevel = (prefs[Keys.HIGHEST_LEVEL] ?: 1).coerceAtLeast(1),
            bestStreak = prefs[Keys.BEST_STREAK] ?: 0,
            totalPinsAttached = prefs[Keys.TOTAL_PINS] ?: 0,
            dailyCompletedDate = prefs[Keys.DAILY_COMPLETED_DATE] ?: "",
            themeMode = themeMode,
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
            vibrationEnabled = prefs[Keys.VIBRATION_ENABLED] ?: true,
            unlockedAchievements = prefs[Keys.ACHIEVEMENTS] ?: emptySet()
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.orbixDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.name
        }
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        context.orbixDataStore.edit { prefs ->
            prefs[Keys.SOUND_ENABLED] = enabled
        }
    }

    suspend fun setVibrationEnabled(enabled: Boolean) {
        context.orbixDataStore.edit { prefs ->
            prefs[Keys.VIBRATION_ENABLED] = enabled
        }
    }

    suspend fun recordPinAttached(runScore: Int) {
        context.orbixDataStore.edit { prefs ->
            val currentTotal = (prefs[Keys.TOTAL_PINS] ?: 0) + 1
            prefs[Keys.TOTAL_PINS] = currentTotal
            val best = prefs[Keys.BEST_SCORE] ?: 0
            if (runScore > best) {
                prefs[Keys.BEST_SCORE] = runScore
            }
            if (currentTotal >= 100) {
                val ach = (prefs[Keys.ACHIEVEMENTS] ?: emptySet()) + AchievementIds.CENTURION
                prefs[Keys.ACHIEVEMENTS] = ach
            }
        }
    }

    suspend fun recordLevelCleared(
        clearedLevel: Int,
        runScore: Int,
        currentStreak: Int
    ) {
        context.orbixDataStore.edit { prefs ->
            val nextLevel = clearedLevel + 1
            prefs[Keys.CURRENT_LEVEL] = nextLevel
            val prevHighest = prefs[Keys.HIGHEST_LEVEL] ?: 1
            if (nextLevel > prevHighest) {
                prefs[Keys.HIGHEST_LEVEL] = nextLevel
            }
            val prevBest = prefs[Keys.BEST_SCORE] ?: 0
            if (runScore > prevBest) {
                prefs[Keys.BEST_SCORE] = runScore
            }
            val prevBestStreak = prefs[Keys.BEST_STREAK] ?: 0
            if (currentStreak > prevBestStreak) {
                prefs[Keys.BEST_STREAK] = currentStreak
            }
            val ach = (prefs[Keys.ACHIEVEMENTS] ?: emptySet()).toMutableSet()
            if (clearedLevel >= 1) ach.add(AchievementIds.FIRST_ORBIT)
            if (nextLevel >= 10) ach.add(AchievementIds.LEVEL_10)
            if (nextLevel >= 25) ach.add(AchievementIds.LEVEL_25)
            if (currentStreak >= 5) ach.add(AchievementIds.STREAK_5)
            prefs[Keys.ACHIEVEMENTS] = ach
        }
    }

    suspend fun recordDailyCleared(dateKey: String, runScore: Int) {
        context.orbixDataStore.edit { prefs ->
            prefs[Keys.DAILY_COMPLETED_DATE] = dateKey
            val prevBest = prefs[Keys.BEST_SCORE] ?: 0
            if (runScore > prevBest) {
                prefs[Keys.BEST_SCORE] = runScore
            }
            val ach = (prefs[Keys.ACHIEVEMENTS] ?: emptySet()) + AchievementIds.DAILY_CHALLENGER
            prefs[Keys.ACHIEVEMENTS] = ach
        }
    }

    suspend fun resetProgress() {
        context.orbixDataStore.edit { prefs ->
            val theme = prefs[Keys.THEME_MODE]
            val sound = prefs[Keys.SOUND_ENABLED]
            val vib = prefs[Keys.VIBRATION_ENABLED]
            prefs.clear()
            if (theme != null) prefs[Keys.THEME_MODE] = theme
            if (sound != null) prefs[Keys.SOUND_ENABLED] = sound
            if (vib != null) prefs[Keys.VIBRATION_ENABLED] = vib
        }
    }
}
