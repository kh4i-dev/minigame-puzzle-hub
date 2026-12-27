package com.khai.watersort.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.khai.watersort.data.ProgressRepository
import com.khai.watersort.games.GameId
import com.khai.watersort.logic.GameEngine
import com.khai.watersort.logic.RandomLevels
import com.khai.watersort.logic.WaterSortSolver
import com.khai.watersort.games.Stars
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.random.Random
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
    private val randomMode: Boolean = false,
    /** Khi khác null: đang chơi màn Hành trình có chỉ số này (dùng màn Xếp nước [initialLevel]). */
    private val journeyIndex: Int? = null,
) : ViewModel() {
    private val engine = GameEngine(Levels.byNumber(initialLevel.coerceAtLeast(1)))
    private var currentMinimumMoves: Int? = null
    private var animationToken = 0L
    private var pendingPourResult: PourResult? = null

    private val _uiState = MutableStateFlow(buildInitialUiState(initialLevel))
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    init {
        if (randomMode) {
            newRandomLevel()
        } else {
            refreshBestMoves(initialLevel)
            computeMinimumMoves()
        }
    }

    /** Tính số bước tối thiểu của màn hiện tại trên luồng nền (dùng để chấm sao). */
    private fun computeMinimumMoves() {
        val start = engine.state
        viewModelScope.launch {
            val min = withContext(Dispatchers.Default) { WaterSortSolver.minimumMoves(start) }
            currentMinimumMoves = min
            _uiState.update { if (it.level == start.level) it.copy(minimumMoves = min) else it }
        }
    }

    private fun buildInitialUiState(levelNumber: Int): GameUiState {
        val levelData = if (randomMode) null else Levels.byNumber(levelNumber)
        return GameUiState(
            level = levelData?.number ?: RandomLevels.RANDOM_LEVEL_NUMBER,
            colorCount = levelData?.colorCount ?: engine.state.tubes.flatMap { it.layers }.toSet().size,
            tubes = engine.state.tubes,
            moves = engine.state.moves,
            canUndo = engine.canUndo,
            undoDepth = engine.undoDepth,
            addedTubeUsed = engine.state.addedTubeUsed,
            isRandom = randomMode,
            isGenerating = randomMode && currentMinimumMoves == null,
            minimumMoves = currentMinimumMoves,
        )
    }

    private fun refreshBestMoves(levelNumber: Int) {
        viewModelScope.launch {
            val progress = progressRepository.progressFlow.first()
            _uiState.update { state ->
                if (state.level == levelNumber) {
                    state.copy(bestMovesForLevel = progress.bestFor(currentGame, levelKey(levelNumber)))
                } else {
                    state
                }
            }
        }
    }

    private val currentGame: GameId get() = if (randomMode) GameId.WATER_SORT_RANDOM else GameId.WATER_SORT

    /** Chế độ ngẫu nhiên lưu mọi ván vào "màn 1" của GameId.WATER_SORT_RANDOM. */
    private fun levelKey(levelNumber: Int): Int = if (randomMode) 1 else levelNumber

    /**
     * Tạo một ván Khó ngẫu nhiên mới. Việc tạo và kiểm tra (chạy bộ giải BFS) làm trên luồng nền
     * (Dispatchers.Default) để giao diện không bị đứng; trong lúc đó màn hình hiện vòng chờ.
     */
    fun newRandomLevel() {
        if (!randomMode) return
        currentMinimumMoves = null
        _uiState.update {
            it.copy(
                isGenerating = true,
                isWon = false,
                isNewRecord = false,
                selectedTubeIndex = null,
                activePour = null,
                shake = null,
                isAnimating = false,
            )
        }
        viewModelScope.launch {
            val result = withContext(Dispatchers.Default) {
                RandomLevels.generate(Random(System.nanoTime()))
            }
            engine.loadLevel(result.level)
            pendingPourResult = null
            currentMinimumMoves = result.minimumMoves
            _uiState.value = buildInitialUiState(RandomLevels.RANDOM_LEVEL_NUMBER)
            refreshBestMoves(RandomLevels.RANDOM_LEVEL_NUMBER)
        }
    }

    fun loadLevel(levelNumber: Int) {
        val levelData = Levels.byNumber(levelNumber)
        engine.loadLevel(levelData)
        pendingPourResult = null
        currentMinimumMoves = null
        _uiState.value = buildInitialUiState(levelData.number)
        refreshBestMoves(levelData.number)
        computeMinimumMoves()
    }

    /**
     * Handles a player tap on tube [index].
     * Ignored while any animation is active or after winning.
     */
    fun onTubeTapped(index: Int) {
        val current = _uiState.value
        if (current.isAnimating || current.isWon || current.isGenerating) return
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
                val journey = journeyIndex
                if (journey != null) {
                    val stars = Stars.of(nextState.moves, currentMinimumMoves ?: nextState.moves)
                    progressRepository.recordJourneyResult(journey, stars)
                }
                val key = levelKey(nextState.level)
                val isNewBest = progressRepository.recordMiniGameWin(
                    game = currentGame,
                    level = key,
                    moves = nextState.moves,
                )
                val latestBest = progressRepository.progressFlow.first().bestFor(currentGame, key)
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
        if (_uiState.value.isAnimating || _uiState.value.isGenerating) return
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
        if (current.isAnimating || current.addedTubeUsed || current.isWon || current.isGenerating) return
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
        private val randomMode: Boolean = false,
        private val journeyIndex: Int? = null,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return GameViewModel(initialLevel, progressRepository, randomMode, journeyIndex) as T
        }
    }
}
