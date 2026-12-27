package com.khai.watersort.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.khai.watersort.games.GameId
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

        val JOURNEY_STARS_JSON = stringPreferencesKey("journey_stars_json")

        fun miniUnlocked(game: GameId) = intPreferencesKey("unlocked_${game.key}")
        fun miniBest(game: GameId) = stringPreferencesKey("best_moves_${game.key}_json")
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
                miniUnlocked = GameId.miniGames.associate { game ->
                    game.key to (prefs[Keys.miniUnlocked(game)] ?: 1).coerceIn(1, game.levelCount)
                },
                miniBest = GameId.miniGames.associate { game ->
                    game.key to decodeBestMoves(prefs[Keys.miniBest(game)])
                },
                journeyStars = decodeBestMoves(prefs[Keys.JOURNEY_STARS_JSON]),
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
     * Ghi nhận một lần thắng mini game: mở màn tiếp theo, cập nhật kỷ lục, thêm vào lịch sử.
     * Trả về true nếu là kỷ lục mới của màn đó.
     */
    suspend fun recordMiniGameWin(game: GameId, level: Int, moves: Int): Boolean {
        if (game == GameId.WATER_SORT) return recordWin(level, moves)
        var isNewRecord = false
        val formattedTime = currentDateTimeString()
        context.waterSortDataStore.edit { prefs ->
            val currentUnlocked = (prefs[Keys.miniUnlocked(game)] ?: 1).coerceIn(1, game.levelCount)
            val nextUnlocked = (level + 1).coerceAtMost(game.levelCount)
            if (nextUnlocked > currentUnlocked) prefs[Keys.miniUnlocked(game)] = nextUnlocked

            val best = decodeBestMoves(prefs[Keys.miniBest(game)]).toMutableMap()
            val previous = best[level]
            if (previous == null || moves < previous) {
                best[level] = moves
                isNewRecord = true
                prefs[Keys.miniBest(game)] = json.encodeToString(best)
            }

            val history = decodeHistory(prefs[Keys.SCORE_HISTORY_JSON]).toMutableList()
            history.add(0, ScoreEntry(level = level, moves = moves, dateTime = formattedTime, game = game.key))
            prefs[Keys.SCORE_HISTORY_JSON] = json.encodeToString(history.take(200))
        }
        return isNewRecord
    }

    /** Lưu số sao của một màn Hành trình (chỉ ghi đè khi nhiều sao hơn lần trước). */
    suspend fun recordJourneyResult(index: Int, stars: Int) {
        context.waterSortDataStore.edit { prefs ->
            val map = decodeBestMoves(prefs[Keys.JOURNEY_STARS_JSON]).toMutableMap()
            if (stars > (map[index] ?: 0)) {
                map[index] = stars
                prefs[Keys.JOURNEY_STARS_JSON] = json.encodeToString(map)
            }
        }
    }

    /**
     * "Chơi lại từ đầu" cho Xếp nước: khóa lại màn 2-10 và xóa kỷ lục của 10 màn.
     * Lịch sử điểm và tiến trình các game khác được giữ nguyên.
     */
    suspend fun resetWaterSortProgress() {
        context.waterSortDataStore.edit { prefs ->
            prefs.remove(Keys.HIGHEST_UNLOCKED_LEVEL)
            prefs.remove(Keys.BEST_MOVES_JSON)
        }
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
