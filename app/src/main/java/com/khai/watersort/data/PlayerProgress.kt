package com.khai.watersort.data

import com.khai.watersort.games.GameId

/**
 * Aggregated player progress loaded from Jetpack DataStore Preferences.
 * Các trường highestUnlockedLevel và bestMoves là của water sort (giữ như bản cũ);
 * các mini game lưu riêng trong miniUnlocked và miniBest, theo GameId.key.
 */
data class PlayerProgress(
    val highestUnlockedLevel: Int = 1,
    val bestMoves: Map<Int, Int> = emptyMap(),
    val history: List<ScoreEntry> = emptyList(),
    val miniUnlocked: Map<String, Int> = emptyMap(),
    val miniBest: Map<String, Map<Int, Int>> = emptyMap(),
    /** Số sao tốt nhất của từng màn Hành trình (theo chỉ số màn). */
    val journeyStars: Map<Int, Int> = emptyMap(),
) {
    val completedCount: Int get() = bestMoves.size
    val bestOverallMoves: Int? get() = bestMoves.values.minOrNull()

    fun unlockedLevel(game: GameId): Int =
        if (game == GameId.WATER_SORT) highestUnlockedLevel else miniUnlocked[game.key] ?: 1

    fun bestFor(game: GameId, level: Int): Int? =
        if (game == GameId.WATER_SORT) bestMoves[level] else miniBest[game.key]?.get(level)

    fun completedLevels(game: GameId): Int =
        if (game == GameId.WATER_SORT) bestMoves.size else miniBest[game.key]?.size ?: 0
}
