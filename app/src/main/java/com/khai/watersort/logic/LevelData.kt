package com.khai.watersort.logic

/**
 * Static definition of a handcrafted level.
 * Each inner list in [tubes] stores color IDs from bottom (0) to top (lastIndex).
 */
data class LevelData(
    val number: Int,
    val colorCount: Int,
    val emptyTubes: Int,
    val tubes: List<List<Int>>,
) {
    fun toInitialState(): GameState = GameState(
        level = number,
        tubes = tubes.map { Tube(it) },
        moves = 0,
        addedTubeUsed = false,
    )
}
