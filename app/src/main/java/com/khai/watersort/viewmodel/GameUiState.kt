package com.khai.watersort.viewmodel

import com.khai.watersort.logic.Tube

/**
 * Snapshot of an active pouring animation between two tubes.
 */
data class ActivePourAnimation(
    val fromIndex: Int,
    val toIndex: Int,
    val color: Int,
    val amount: Int,
    val id: Long,
)

/**
 * Snapshot of an invalid-pour horizontal shake animation on a target tube.
 */
data class ShakeAnimation(
    val tubeIndex: Int,
    val id: Long,
)

/**
 * UI state rendered by the Game screen.
 */
data class GameUiState(
    val level: Int = 1,
    val colorCount: Int = 2,
    val tubes: List<Tube> = emptyList(),
    val moves: Int = 0,
    val selectedTubeIndex: Int? = null,
    val canUndo: Boolean = false,
    val undoDepth: Int = 0,
    val addedTubeUsed: Boolean = false,
    val isAnimating: Boolean = false,
    val activePour: ActivePourAnimation? = null,
    val shake: ShakeAnimation? = null,
    val isWon: Boolean = false,
    val isNewRecord: Boolean = false,
    val bestMovesForLevel: Int? = null,
    /** true khi đang chơi chế độ Khó ngẫu nhiên. */
    val isRandom: Boolean = false,
    /** true trong lúc đang tạo và kiểm tra màn ngẫu nhiên (hiện vòng chờ). */
    val isGenerating: Boolean = false,
    /** Số bước tối thiểu của màn (bộ giải BFS tính), null nếu chưa biết. */
    val minimumMoves: Int? = null,
)
