package com.khai.watersort.ui.games

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp
import com.khai.watersort.R
import com.khai.watersort.games.GameId
import com.khai.watersort.games.journey.Journey
import com.khai.watersort.games.journey.JourneyStage
import com.khai.watersort.games.lights.LightsBoard
import com.khai.watersort.games.lights.LightsLevels
import com.khai.watersort.games.lights.LightsSolver
import com.khai.watersort.games.pipes.PipeBoard
import com.khai.watersort.games.pipes.PipeLevels
import com.khai.watersort.games.slide.SlideBoard
import com.khai.watersort.games.slide.SlideLevels
import com.khai.watersort.ui.theme.WaterColors
import kotlinx.coroutines.delay

/** Bảng của một chặng mini game, kèm số bước chuẩn để chấm sao. */
private sealed class StageState {
    abstract val moves: Int
    abstract val solved: Boolean

    data class Pipes(val board: PipeBoard) : StageState() {
        override val moves get() = board.moves
        override val solved get() = board.isSolved()
    }

    data class Slide(val board: SlideBoard) : StageState() {
        override val moves get() = board.moves
        override val solved get() = board.isSolved()
    }

    data class Lights(val board: LightsBoard) : StageState() {
        override val moves get() = board.moves
        override val solved get() = board.isSolved()
    }
}

private fun startState(stage: JourneyStage): StageState = when (stage.game) {
    GameId.PIPES -> StageState.Pipes(PipeLevels.generate(PipeLevels.forDifficulty(stage.difficulty, stage.variant)))
    GameId.SLIDE -> StageState.Slide(SlideLevels.generate(SlideLevels.forDifficulty(stage.difficulty, stage.variant)))
    else -> StageState.Lights(LightsLevels.generate(LightsLevels.forDifficulty(stage.difficulty, stage.variant)))
}

private fun optimalFor(stage: JourneyStage): Int = when (stage.game) {
    GameId.PIPES -> PipeLevels.parMoves(PipeLevels.forDifficulty(stage.difficulty, stage.variant))
    GameId.SLIDE -> SlideLevels.parMoves(SlideLevels.forDifficulty(stage.difficulty, stage.variant))
    else -> {
        val level = LightsLevels.forDifficulty(stage.difficulty, stage.variant)
        LightsSolver.minimumPresses(LightsLevels.generate(level)) ?: level.presses
    }
}

/**
 * Màn Hành trình cho các mini game (Nối ống, Trượt số, Tắt đèn).
 * Màn ghép có 2 chặng chơi liền: xong chặng 1 thì tự chuyển sang chặng 2, số bước cộng dồn
 * và không được vượt [Journey.chainBudget]. Vượt quá thì phải chơi lại cả màn.
 */
@Composable
fun JourneyMiniLevelScreen(
    index: Int,
    onBack: () -> Unit,
    onRecordStars: (index: Int, stars: Int) -> Unit,
    hasNext: Boolean,
    onNext: () -> Unit,
) {
    val level = Journey.level(index)
    val optimals = remember(index) { level.stages.map { optimalFor(it) } }
    val budget = if (level.isChain) Journey.chainBudget(optimals) else null

    var stageIndex by remember(index) { mutableStateOf(0) }
    var state by remember(index) { mutableStateOf(startState(level.stages[0])) }
    var history by remember(index) { mutableStateOf(listOf<StageState>()) }
    var movesBefore by remember(index) { mutableStateOf(0) }
    var showStageClear by remember(index) { mutableStateOf(false) }

    val stage = level.stages[stageIndex]
    val totalMoves = movesBefore + state.moves
    val isLastStage = stageIndex == level.stages.lastIndex
    val finalSolved = isLastStage && state.solved
    val outOfMoves = budget != null && totalMoves > budget && !finalSolved

    fun restartAll() {
        stageIndex = 0
        movesBefore = 0
        history = emptyList()
        showStageClear = false
        state = startState(level.stages[0])
    }

    // Xong chặng 1 của màn ghép: dừng một nhịp cho hoạt ảnh thắng chạy, rồi sang chặng 2.
    LaunchedEffect(stageIndex, state.solved) {
        if (state.solved && !isLastStage) {
            showStageClear = true
            delay(1300)
            movesBefore += state.moves
            stageIndex += 1
            history = emptyList()
            state = startState(level.stages[stageIndex])
            showStageClear = false
        }
    }

    val status = when {
        budget != null -> stringResource(R.string.journey_budget_left, (budget - totalMoves).coerceAtLeast(0))
        state is StageState.Pipes -> stringResource(R.string.mini_pipes_open_ends, (state as StageState.Pipes).board.openEnds())
        state is StageState.Lights -> stringResource(R.string.mini_lights_lit, (state as StageState.Lights).board.litCount)
        else -> {
            val b = (state as StageState.Slide).board
            stringResource(R.string.mini_slide_misplaced, b.tiles.indices.count { b.tiles[it] != 0 && b.tiles[it] != it + 1 })
        }
    }
    val hint = buildString {
        if (level.isChain) append(stringResource(R.string.journey_stage, stageIndex + 1, level.stages.size)).append(" · ")
        append(
            stringResource(
                when (stage.game) {
                    GameId.PIPES -> R.string.mini_hint_pipes
                    GameId.SLIDE -> R.string.mini_hint_slide
                    else -> R.string.mini_hint_lights
                }
            )
        )
        append(" ").append(stringResource(R.string.mini_par, optimals.sum()))
    }

    MiniGameScaffold(
        game = stage.game,
        level = level.slot + 1,
        unlockedLevel = 1,
        moves = totalMoves,
        best = null,
        status = status,
        hint = hint,
        solved = finalSolved,
        onBack = onBack,
        onRestart = { restartAll() },
        onLevelChange = {},
        onRecordWin = { onSaved ->
            onRecordStars(index, Journey.starsFor(totalMoves, optimals))
            onSaved(false)
        },
        canUndo = history.isNotEmpty() && !showStageClear,
        onUndo = {
            history.lastOrNull()?.let {
                state = it
                history = history.dropLast(1)
            }
        },
        par = optimals.sum(),
        levelLabel = stringResource(R.string.journey_level_label, level.chapter, level.slot + 1),
        showLevelPicker = false,
        hasNextOverride = hasNext,
        onNextOverride = onNext,
    ) {
        val blocked = outOfMoves || showStageClear
        key(index, stageIndex) {
            when (val s = state) {
                is StageState.Pipes -> PipesBoard(s.board, s.board.isSolved()) { i ->
                    if (!blocked && !s.board.isSolved()) {
                        history = history + s
                        state = StageState.Pipes(s.board.rotate(i))
                    }
                }
                is StageState.Slide -> SlideBoardView(s.board, s.board.isSolved()) { i ->
                    if (!blocked && !s.board.isSolved()) {
                        s.board.move(i)?.let {
                            history = history + s
                            state = StageState.Slide(it)
                        }
                    }
                }
                is StageState.Lights -> LightsBoardView(s.board, s.board.isSolved()) { i ->
                    if (!blocked && !s.board.isSolved()) {
                        history = history + s
                        state = StageState.Lights(s.board.press(i))
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = showStageClear,
            enter = fadeIn() + scaleIn(initialScale = 0.8f),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center),
        ) {
            Surface(shape = RoundedCornerShape(20.dp), color = WaterColors.GlassSurfaceStrong.copy(alpha = 0.95f)) {
                Text(
                    text = stringResource(R.string.journey_stage_clear),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = WaterColors.SuccessGreen,
                    modifier = Modifier.padding(horizontal = 22.dp, vertical = 14.dp),
                )
            }
        }
    }

    if (outOfMoves && budget != null) {
        AlertDialog(
            onDismissRequest = {},
            title = { Text(stringResource(R.string.journey_out_of_moves_title)) },
            text = { Text(stringResource(R.string.journey_out_of_moves_message, budget)) },
            confirmButton = {
                TextButton(onClick = { restartAll() }) { Text(stringResource(R.string.game_restart)) }
            },
            dismissButton = {
                TextButton(onClick = onBack) { Text(stringResource(R.string.journey_back_to_map)) }
            },
            containerColor = WaterColors.GlassSurfaceStrong,
            titleContentColor = WaterColors.TextPrimary,
            textContentColor = WaterColors.TextSecondary,
        )
    }
}
