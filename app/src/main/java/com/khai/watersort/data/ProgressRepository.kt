package com.khai.watersort.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.khai.watersort.logic.Levels
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val Context.waterSortDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "water_sort_progress"
)

/**
 * Persists game progression, best moves per level, and JSON score history using DataStore Preferences.
 */
class ProgressRepository(private val context: Context) {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private object Keys {
        val HIGHEST_UNLOCKED_LEVEL = intPreferencesKey("highest_unlocked_level")
        val BEST_MOVES_JSON = stringPreferencesKey("best_moves_json")
        val SCORE_HISTORY_JSON = stringPreferencesKey("score_history_json")
    }

    val progressFlow: Flow<PlayerProgress> = context.waterSortDataStore.data
        .catch { error ->
            if (error is IOException) {
                emit(emptyPreferences())
            } else {
                throw error
            }
        }
        .map { prefs ->
            val highest = (prefs[Keys.HIGHEST_UNLOCKED_LEVEL] ?: 1)
                .coerceIn(1, Levels.count)
            val bestMoves = decodeBestMoves(prefs[Keys.BEST_MOVES_JSON])
            val history = decodeHistory(prefs[Keys.SCORE_HISTORY_JSON])
            PlayerProgress(
                highestUnlockedLevel = highest,
                bestMoves = bestMoves,
                history = history,
            )
        }

    /**
     * Records a level completion, unlocks the next level if applicable, updates best moves,
     * and prepends a new timestamped [ScoreEntry] to the history list.
     * Returns true if this completion achieved a new personal best for [level].
     */
    suspend fun recordWin(level: Int, moves: Int): Boolean {
        var isNewRecord = false
        val formattedTime = currentDateTimeString()
        context.waterSortDataStore.edit { prefs ->
            val currentHighest = (prefs[Keys.HIGHEST_UNLOCKED_LEVEL] ?: 1)
                .coerceIn(1, Levels.count)
            val nextUnlocked = (level + 1).coerceAtMost(Levels.count)
            if (nextUnlocked > currentHighest) {
                prefs[Keys.HIGHEST_UNLOCKED_LEVEL] = nextUnlocked
            }

            val bestMoves = decodeBestMoves(prefs[Keys.BEST_MOVES_JSON]).toMutableMap()
            val prevBest = bestMoves[level]
            if (prevBest == null || moves < prevBest) {
                bestMoves[level] = moves
                isNewRecord = true
                prefs[Keys.BEST_MOVES_JSON] = json.encodeToString(bestMoves)
            }

            val history = decodeHistory(prefs[Keys.SCORE_HISTORY_JSON]).toMutableList()
            history.add(
                index = 0,
                element = ScoreEntry(
                    level = level,
                    moves = moves,
                    dateTime = formattedTime,
                ),
            )
            // Keep history bounded to avoid unbounded DataStore file growth
            val trimmed = if (history.size > 200) history.take(200) else history
            prefs[Keys.SCORE_HISTORY_JSON] = json.encodeToString(trimmed)
        }
        return isNewRecord
    }

    /**
     * Clears only the completed-games history list while preserving unlocked levels and best scores.
     */
    suspend fun clearHistory() {
        context.waterSortDataStore.edit { prefs ->
            prefs[Keys.SCORE_HISTORY_JSON] = "[]"
        }
    }

    private fun decodeBestMoves(raw: String?): Map<Int, Int> {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching {
            json.decodeFromString<Map<Int, Int>>(raw)
        }.getOrDefault(emptyMap())
    }

    private fun decodeHistory(raw: String?): List<ScoreEntry> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            json.decodeFromString<List<ScoreEntry>>(raw)
        }.getOrDefault(emptyList())
    }

    private fun currentDateTimeString(): String {
        val formatter = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.forLanguageTag("vi-VN"))
        return formatter.format(Date())
    }
}
