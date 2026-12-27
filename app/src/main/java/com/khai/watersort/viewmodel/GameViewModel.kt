package com.khai.watersort.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.khai.watersort.data.ProgressRepository
import com.khai.watersort.logic.GameEngine
import com.khai.watersort.logic.Levels
import com.khai.watersort.logic.PourResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Coordinates the pure Kotlin [GameEngine], pouring/shake animation gating,
 * and persistent win recording via [ProgressRepository].
 */
class GameViewModel(
    initialLevel: Int,
    private val progressRepository: ProgressRepository,
) : ViewModel() {
    private val engine = GameEngine(Levels.byNumber(initialLevel))
    private var animationToken = 0L
    private var pendingPourResult: PourResult? = null

    private val _uiState = MutableStateFlow(buildInitialUiState(initialLevel))
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    init {
        refreshBestMoves(initialLevel)
    }

    private fun buildInitialUiState(levelNumber: Int): GameUiState {
        val levelData = Levels.byNumber(levelNumber)
        return GameUiState(
            level = levelData.number,
            colorCount = levelData.colorCount,
            tubes = engine.state.tubes,
            moves = engine.state.moves,
            canUndo = engine.canUndo,
            undoDepth = engine.undoDepth,
            addedTubeUsed = engine.state.addedTubeUsed,
        )
    }

    private fun refreshBestMoves(levelNumber: Int) {
        viewModelScope.launch {
            val progress = progressRepository.progressFlow.first()
            _uiState.update { state ->
                if (state.level == levelNumber) {
                    state.copy(bestMovesForLevel = progress.bestMoves[levelNumber])
                } else {
                    state
                }
            }
        }
    }

    fun loadLevel(levelNumber: Int) {
        val levelData = Levels.byNumber(levelNumber)
        engine.loadLevel(levelData)
        pendingPourResult = null
        _uiState.value = buildInitialUiState(levelData.number)
        refreshBestMoves(levelData.number)
    }

    /**
     * Handles a player tap on tube [index].
     * Ignored while any animation is active or after winning.
     */
    fun onTubeTapped(index: Int) {
        val current = _uiState.value
        if (current.isAnimating || current.isWon) return
        if (index !in current.tubes.indices) return

        val selected = current.selectedTubeIndex
        when {
            selected == null -> {
                // Only select non-empty tubes
                if (!current.tubes[index].isEmpty) {
                    _uiState.update { it.copy(selectedTubeIndex = index) }
                }
            }
            selected == index -> {
                // Tap same tube again to deselect
                _uiState.update { it.copy(selectedTubeIndex = null) }
            }
            else -> {
                val pourResult = engine.tryPour(selected, index)
                if (pourResult != null) {
                    pendingPourResult = pourResult
                    val token = ++animationToken
                    _uiState.update {
                        it.copy(
                            selectedTubeIndex = null,
                            isAnimating = true,
                            activePour = ActivePourAnimation(
                                fromIndex = pourResult.fromIndex,
                                toIndex = pourResult.toIndex,
                                color = pourResult.color,
                                amount = pourResult.pouredCount,
                                id = token,
                            ),
                            shake = null,
                        )
                    }
                } else {
                    // Invalid pour: shake target tube briefly, no move counted
                    val token = ++animationToken
                    _uiState.update {
                        it.copy(
                            isAnimating = true,
                            shake = ShakeAnimation(tubeIndex = index, id = token),
                            activePour = null,
                        )
                    }
                }
            }
        }
    }

    /**
     * Called by the UI once the ~900 ms pour animation completes.
     */
    fun onPourAnimationFinished(animationId: Long) {
        val active = _uiState.value.activePour ?: return
        if (active.id != animationId) return
        pendingPourResult = null
        val nextState = engine.state
        val won = nextState.isWon()

        _uiState.update {
            it.copy(
                tubes = nextState.tubes,
                moves = nextState.moves,
                canUndo = engine.canUndo,
                undoDepth = engine.undoDepth,
                addedTubeUsed = nextState.addedTubeUsed,
                isAnimating = false,
                activePour = null,
                isWon = won,
            )
        }

        if (won) {
            viewModelScope.launch {
                val isNewBest = progressRepository.recordWin(
                    level = nextState.level,
                    moves = nextState.moves,
                )
                val latestBest = progressRepository.progressFlow.first().bestMoves[nextState.level]
                _uiState.update {
                    it.copy(
                        isNewRecord = isNewBest,
                        bestMovesForLevel = latestBest,
                    )
                }
            }
        }
    }

    /**
     * Called by the UI once the invalid-pour shake finishes.
     */
    fun onShakeAnimationFinished(animationId: Long) {
        val active = _uiState.value.shake ?: return
        if (active.id != animationId) return
        _uiState.update {
            it.copy(
                isAnimating = false,
                shake = null,
            )
        }
    }

    fun undo() {
        val current = _uiState.value
        if (current.isAnimating || !engine.canUndo || current.isWon) return
        if (!engine.undo()) return
        val restored = engine.state
        _uiState.update {
            it.copy(
                tubes = restored.tubes,
                moves = restored.moves,
                selectedTubeIndex = null,
                canUndo = engine.canUndo,
                undoDepth = engine.undoDepth,
                addedTubeUsed = restored.addedTubeUsed,
            )
        }
    }

    fun restart() {
        if (_uiState.value.isAnimating) return
        engine.restart()
        pendingPourResult = null
        val reset = engine.state
        _uiState.update {
            it.copy(
                tubes = reset.tubes,
                moves = reset.moves,
                selectedTubeIndex = null,
                canUndo = engine.canUndo,
                undoDepth = engine.undoDepth,
                addedTubeUsed = reset.addedTubeUsed,
                isWon = false,
                isNewRecord = false,
                activePour = null,
                shake = null,
            )
        }
    }

    fun addExtraTube() {
        val current = _uiState.value
        if (current.isAnimating || current.addedTubeUsed || current.isWon) return
        if (!engine.addExtraTube()) return
        val updated = engine.state
        _uiState.update {
            it.copy(
                tubes = updated.tubes,
                selectedTubeIndex = null,
                canUndo = engine.canUndo,
                undoDepth = engine.undoDepth,
                addedTubeUsed = updated.addedTubeUsed,
            )
        }
    }

    class Factory(
        private val initialLevel: Int,
        private val progressRepository: ProgressRepository,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return GameViewModel(initialLevel, progressRepository) as T
        }
    }
}
