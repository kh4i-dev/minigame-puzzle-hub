package com.khai.watersort.data

/**
 * Aggregated player progress loaded from Jetpack DataStore Preferences.
 */
data class PlayerProgress(
    val highestUnlockedLevel: Int = 1,
    val bestMoves: Map<Int, Int> = emptyMap(),
    val history: List<ScoreEntry> = emptyList(),
) {
    val completedCount: Int get() = bestMoves.size
    val bestOverallMoves: Int? get() = bestMoves.values.minOrNull()
}
