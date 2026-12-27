package com.khai.watersort.logic

/**
 * Result of a valid pour operation, used to drive the pouring animation and state update.
 */
data class PourResult(
    val newState: GameState,
    val fromIndex: Int,
    val toIndex: Int,
    val color: Int,
    val pouredCount: Int,
)

/**
 * Immutable snapshot of a Water Sort 3D game board.
 */
data class GameState(
    val level: Int,
    val tubes: List<Tube>,
    val moves: Int = 0,
    val addedTubeUsed: Boolean = false,
) {
    /**
     * Returns true if pouring from [fromIndex] into [toIndex] is allowed by game rules.
     */
    fun canPour(fromIndex: Int, toIndex: Int): Boolean {
        if (fromIndex == toIndex) return false
        if (fromIndex !in tubes.indices || toIndex !in tubes.indices) return false
        val from = tubes[fromIndex]
        val to = tubes[toIndex]
        if (from.isEmpty || to.isFull) return false
        val sourceColor = from.topColor ?: return false
        return to.isEmpty || to.topColor == sourceColor
    }

    /**
     * Number of layers that would transfer on a pour from [fromIndex] to [toIndex].
     */
    fun pourAmount(fromIndex: Int, toIndex: Int): Int {
        if (!canPour(fromIndex, toIndex)) return 0
        val from = tubes[fromIndex]
        val to = tubes[toIndex]
        return minOf(from.topBlockSize, to.freeSpace)
    }

    /**
     * Applies a pour from [fromIndex] to [toIndex] if legal, returning null otherwise.
     */
    fun pour(fromIndex: Int, toIndex: Int): PourResult? {
        val amount = pourAmount(fromIndex, toIndex)
        if (amount <= 0) return null
        val from = tubes[fromIndex]
        val to = tubes[toIndex]
        val color = from.topColor ?: return null

        val updatedTubes = tubes.toMutableList()
        updatedTubes[fromIndex] = Tube(from.layers.dropLast(amount))
        updatedTubes[toIndex] = Tube(to.layers + List(amount) { color })

        val nextState = copy(
            tubes = updatedTubes,
            moves = moves + 1,
        )
        return PourResult(
            newState = nextState,
            fromIndex = fromIndex,
            toIndex = toIndex,
            color = color,
            pouredCount = amount,
        )
    }

    /**
     * Returns a new state with one additional empty tube appended, if not already used.
     */
    fun withExtraTube(): GameState? {
        if (addedTubeUsed) return null
        return copy(
            tubes = tubes + Tube(emptyList()),
            addedTubeUsed = true,
        )
    }

    /**
     * Win condition: every tube is either empty or full of one single color.
     */
    fun isWon(): Boolean = tubes.all { it.isSolvedOrEmpty }

    /**
     * Order-independent canonical key for graph search / solver memoization.
     */
    fun canonicalKey(): String = tubes.map { it.signature() }.sorted().joinToString("|")
}
