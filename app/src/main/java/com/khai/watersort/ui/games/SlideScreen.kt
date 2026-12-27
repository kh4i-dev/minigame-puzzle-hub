package com.khai.watersort.ui.games

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntOffsetAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.khai.watersort.R
import com.khai.watersort.data.PlayerProgress
import com.khai.watersort.games.GameId
import com.khai.watersort.games.slide.SlideBoard
import com.khai.watersort.games.slide.SlideLevels
import com.khai.watersort.ui.theme.WaterColors
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun SlideScreen(
    progress: PlayerProgress,
    startLevel: Int,
    onBack: () -> Unit,
    onRecordWin: (level: Int, moves: Int, onSaved: (Boolean) -> Unit) -> Unit,
) {
    var levelNumber by remember { mutableStateOf(startLevel.coerceIn(1, SlideLevels.count)) }
    val level = SlideLevels.byNumber(levelNumber)
    var board by remember(levelNumber) { mutableStateOf(SlideLevels.generate(level)) }
    var history by remember(levelNumber) { mutableStateOf(listOf<SlideBoard>()) }
    val par = SlideLevels.parMoves(level)
    val solved = board.isSolved()
    val misplaced = board.tiles.indices.count { i -> board.tiles[i] != 0 && board.tiles[i] != i + 1 }

    MiniGameScaffold(
        game = GameId.SLIDE,
        level = levelNumber,
        unlockedLevel = progress.unlockedLevel(GameId.SLIDE),
        moves = board.moves,
        best = progress.bestFor(GameId.SLIDE, levelNumber),
        status = stringResource(R.string.mini_slide_misplaced, misplaced),
        hint = stringResource(R.string.mini_hint_slide) + " " + stringResource(R.string.mini_par, par),
        solved = solved,
        onBack = onBack,
        onRestart = {
            board = SlideLevels.generate(level)
            history = emptyList()
        },
        onLevelChange = { levelNumber = it.coerceIn(1, SlideLevels.count) },
        onRecordWin = { onSaved -> onRecordWin(levelNumber, board.moves, onSaved) },
        winDelayMillis = 1200,
        canUndo = history.isNotEmpty(),
        onUndo = {
            history.lastOrNull()?.let {
                board = it
                history = history.dropLast(1)
            }
        },
        par = par,
    ) {
        SlideBoardView(
            board = board,
            solved = solved,
            onTap = { index ->
                if (!solved) {
                    board.move(index)?.let {
                        history = history + board
                        board = it
                    }
                }
            },
        )
    }
}

/**
 * Mỗi ô là một composable có vị trí hoạt ảnh bằng lò xo: khi trượt, ô lao nhanh rồi dừng
 * mềm có chút nảy, thay vì dịch chuyển đều đều. Ô đã đúng chỗ có viền xanh để người chơi dễ theo dõi.
 * Khi thắng, các ô nhún lên lần lượt như một làn sóng.
 */
@Composable
internal fun SlideBoardView(
    board: SlideBoard,
    solved: Boolean,
    onTap: (Int) -> Unit,
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth(0.94f)
            .aspectRatio(1f)
            .shadow(18.dp, RoundedCornerShape(26.dp))
            .background(
                Brush.verticalGradient(listOf(Color(0xFF13263F), Color(0xFF0B1A2C))),
                RoundedCornerShape(26.dp),
            )
            .border(1.dp, WaterColors.GlassBorder, RoundedCornerShape(26.dp))
            .padding(8.dp)
            .testTag("slide_board"),
    ) {
        val density = LocalDensity.current
        val cellPx = with(density) { maxWidth.toPx() } / board.size
        val cellDp = maxWidth / board.size

        for (value in 1 until board.size * board.size) {
            key(value) {
                val index = board.tiles.indexOf(value)
                val target = IntOffset(
                    x = ((index % board.size) * cellPx).roundToInt(),
                    y = ((index / board.size) * cellPx).roundToInt(),
                )
                val tilePos by animateIntOffsetAsState(
                    targetValue = target,
                    animationSpec = spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMediumLow),
                    label = "slide_tile_$value",
                )
                val wave by animateFloatAsState(
                    targetValue = if (solved) 1f else 0f,
                    animationSpec = if (solved) tween(520, delayMillis = value * 45) else tween(0),
                    label = "slide_wave_$value",
                )
                val inPlace = index == value - 1
                SlideTile(
                    value = value,
                    inPlace = inPlace,
                    sizeDp = cellDp,
                    modifier = Modifier
                        .offset { tilePos }
                        .scale(1f + 0.14f * sin(PI * wave).toFloat()),
                    onClick = { onTap(board.tiles.indexOf(value)) },
                )
            }
        }
    }
}

@Composable
private fun SlideTile(
    value: Int,
    inPlace: Boolean,
    sizeDp: androidx.compose.ui.unit.Dp,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val base = if (inPlace) Color(0xFF1F7A6B) else Color(0xFF2A4A72)
    val top = if (inPlace) Color(0xFF34D399) else Color(0xFF4F7CB3)
    Box(
        modifier = modifier
            .size(sizeDp)
            .padding(4.dp)
            .shadow(6.dp, RoundedCornerShape(16.dp))
            .background(Brush.verticalGradient(listOf(top, base)), RoundedCornerShape(16.dp))
            .border(
                width = 1.dp,
                color = if (inPlace) WaterColors.SuccessGreen.copy(alpha = 0.8f) else Color.White.copy(alpha = 0.22f),
                shape = RoundedCornerShape(16.dp),
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            )
            .testTag("slide_tile_$value"),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = value.toString(),
            style = MaterialTheme.typography.headlineSmall,
            fontSize = (sizeDp.value * 0.34f).sp,
            fontWeight = FontWeight.ExtraBold,
            color = WaterColors.TextPrimary,
        )
    }
}
