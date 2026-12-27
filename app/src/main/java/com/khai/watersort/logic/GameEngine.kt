package com.khai.watersort.logic

/**
 * Pure Kotlin game engine encapsulating level state and unlimited undo history stack.
 */
class GameEngine(initialLevel: LevelData) {
    private var levelData: LevelData = initialLevel
    private val undoStack: ArrayDeque<GameState> = ArrayDeque()

    var state: GameState = initialLevel.toInitialState()
        private set

    val canUndo: Boolean get() = undoStack.isNotEmpty()
    val undoDepth: Int get() = undoStack.size

    fun loadLevel(level: LevelData) {
        levelData = level
        undoStack.clear()
        state = level.toInitialState()
    }

    fun tryPour(fromIndex: Int, toIndex: Int): PourResult? {
        val result = state.pour(fromIndex, toIndex) ?: return null
        undoStack.addLast(state)
        state = result.newState
        return result
    }

    /**
     * Reverts the latest state change (pour or extra tube), restoring moves count too.
     */
    fun undo(): Boolean {
        if (undoStack.isEmpty()) return false
        state = undoStack.removeLast()
        return true
    }

    /**
     * Resets the current level to its starting configuration and clears undo history.
     */
    fun restart() {
        undoStack.clear()
        state = levelData.toInitialState()
    }

    /**
     * Adds one empty tube (once per level). Can be undone or reset on restart.
     */
    fun addExtraTube(): Boolean {
        val updated = state.withExtraTube() ?: return false
        undoStack.addLast(state)
        state = updated
        return true
    }
}
