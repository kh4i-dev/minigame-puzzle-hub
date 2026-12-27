package com.khai.watersort.ui.games

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import com.khai.watersort.R
import com.khai.watersort.data.PlayerProgress
import com.khai.watersort.games.GameId
import com.khai.watersort.games.pipes.PipeBoard
import com.khai.watersort.games.pipes.PipeDir
import com.khai.watersort.games.pipes.PipeLevels
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

private val WaterBlue = Color(0xFF38BDF8)
private val WaterDeep = Color(0xFF0EA5E9)
private val PipeMetal = Color(0xFF4A6285)
private val PipeMetalLight = Color(0xFF8FA8C8)

@Composable
fun PipesScreen(
    progress: PlayerProgress,
    startLevel: Int,
    onBack: () -> Unit,
    onRecordWin: (level: Int, moves: Int, onSaved: (Boolean) -> Unit) -> Unit,
) {
    var levelNumber by remember { mutableStateOf(startLevel.coerceIn(1, PipeLevels.count)) }
    val level = PipeLevels.byNumber(levelNumber)
    var board by remember(levelNumber) { mutableStateOf(PipeLevels.generate(level)) }
    var history by remember(levelNumber) { mutableStateOf(listOf<PipeBoard>()) }
    val par = remember(levelNumber) { PipeLevels.parMoves(level) }
    val solved = board.isSolved()

    MiniGameScaffold(
        game = GameId.PIPES,
        level = levelNumber,
        unlockedLevel = progress.unlockedLevel(GameId.PIPES),
        moves = board.moves,
        best = progress.bestFor(GameId.PIPES, levelNumber),
        status = stringResource(R.string.mini_pipes_open_ends, board.openEnds()),
        hint = stringResource(R.string.mini_hint_pipes) + " " + stringResource(R.string.mini_par, par),
        solved = solved,
        onBack = onBack,
        onRestart = {
            board = PipeLevels.generate(level)
            history = emptyList()
        },
        onLevelChange = { levelNumber = it.coerceIn(1, PipeLevels.count) },
        onRecordWin = { onSaved -> onRecordWin(levelNumber, board.moves, onSaved) },
        winDelayMillis = 1100,
        canUndo = history.isNotEmpty(),
        onUndo = {
            history.lastOrNull()?.let {
                board = it
                history = history.dropLast(1)
            }
        },
        par = par,
    ) {
        key(levelNumber) {
            PipesBoard(
                board = board,
                solved = solved,
                onRotate = { index ->
                    if (!solved) {
                        history = history + board
                        board = board.rotate(index)
                    }
                },
            )
        }
    }
}

/**
 * Bảng ống vẽ bằng Canvas.
 * - Xoay ô dùng hoạt ảnh lò xo (spring): ô quay quá đà một chút rồi bật về, giống vật thật có quán tính.
 * - Nước lan dần từ nguồn: ô xa nguồn hơn sẽ đầy nước muộn hơn (độ trễ theo khoảng cách BFS),
 *   ô bị ngắt khỏi nguồn thì rút nước nhanh.
 * - Các đốm sáng chạy dọc ống tạo cảm giác nước đang chảy.
 */
@Composable
internal fun PipesBoard(
    board: PipeBoard,
    solved: Boolean,
    onRotate: (Int) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val angles = remember { List(board.tiles.size) { Animatable(0f) } }
    // So sánh với lần vẽ trước để biết ô nào vừa xoay (kể cả khi Hoàn tác) và xoay theo chiều nào.
    val previousTiles = remember { board.tiles.toIntArray() }
    LaunchedEffect(board.tiles) {
        val changed = board.tiles.indices.filter { board.tiles[it] != previousTiles[it] }
        if (changed.size in 1..2) {
            for (i in changed) {
                val from = if (board.tiles[i] == PipeDir.rotateCw(previousTiles[i])) -90f else 90f
                scope.launch {
                    val a = angles[i]
                    a.snapTo(a.value + from)
                    a.animateTo(0f, spring(dampingRatio = 0.45f, stiffness = 420f))
                }
            }
        }
        board.tiles.forEachIndexed { i, m -> previousTiles[i] = m }
    }
    val distances = board.flowDistances()

    val fills = board.tiles.indices.map { i ->
        val dist = distances[i]
        animateFloatAsState(
            targetValue = if (dist != null) 1f else 0f,
            animationSpec = if (dist != null) tween(durationMillis = 260, delayMillis = dist * 70) else tween(180),
            label = "pipe_fill_$i",
        ).value
    }
    val glow by animateFloatAsState(
        targetValue = if (solved) 1f else 0f,
        animationSpec = tween(durationMillis = 700, delayMillis = 300),
        label = "pipe_win_glow",
    )
    val time by rememberInfiniteTransition(label = "pipe_flow").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1400, easing = LinearEasing), RepeatMode.Restart),
        label = "pipe_flow_phase",
    )

    // Vị trí lưới tính lúc vẽ, dùng lại khi xử lý chạm (mảng thường, không phải state, để không vẽ lại thừa).
    val layout = remember { FloatArray(3) } // originX, originY, cell
    // Lambda chạm chỉ tạo một lần, nên phải đọc giá trị mới nhất qua rememberUpdatedState.
    val currentSolved by rememberUpdatedState(solved)
    val currentOnRotate by rememberUpdatedState(onRotate)

    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .testTag("pipes_board")
            .pointerInput(board.width, board.height) {
                detectTapGestures { pos ->
                    val index = gridIndexAt(pos.x, pos.y, layout[0], layout[1], layout[2], board.width, board.height)
                    if (index != null && !currentSolved) currentOnRotate(index)
                }
            },
    ) {
        val cell = minOf(size.width / board.width, size.height / board.height)
        val originX = (size.width - cell * board.width) / 2f
        val originY = (size.height - cell * board.height) / 2f
        layout[0] = originX
        layout[1] = originY
        layout[2] = cell

        // Khay nền
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color(0xFF0F2238), Color(0xFF0A1828))),
            topLeft = Offset(originX - 8f, originY - 8f),
            size = Size(cell * board.width + 16f, cell * board.height + 16f),
            cornerRadius = CornerRadius(28f, 28f),
        )

        for (i in board.tiles.indices) {
            val x = originX + (i % board.width) * cell
            val y = originY + (i / board.width) * cell
            translate(x, y) {
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.035f + 0.05f * glow),
                    topLeft = Offset(cell * 0.04f, cell * 0.04f),
                    size = Size(cell * 0.92f, cell * 0.92f),
                    cornerRadius = CornerRadius(cell * 0.18f, cell * 0.18f),
                )
                rotate(degrees = angles[i].value, pivot = Offset(cell / 2f, cell / 2f)) {
                    drawPipeTile(
                        mask = board.tiles[i],
                        cell = cell,
                        fill = fills[i],
                        isSource = i == board.source,
                        time = time,
                        glow = glow,
                        phaseOffset = (distances[i] ?: 0) * 0.18f,
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawPipeTile(
    mask: Int,
    cell: Float,
    fill: Float,
    isSource: Boolean,
    time: Float,
    glow: Float,
    phaseOffset: Float,
) {
    val c = Offset(cell / 2f, cell / 2f)
    val outer = cell * 0.30f
    val inner = cell * 0.17f
    val arms = PipeDir.all.filter { mask and it != 0 }.map { dir ->
        when (dir) {
            PipeDir.N -> Offset(cell / 2f, 0f)
            PipeDir.E -> Offset(cell, cell / 2f)
            PipeDir.S -> Offset(cell / 2f, cell)
            else -> Offset(0f, cell / 2f)
        }
    }

    // Thân ống kim loại: viền tối + lõi sáng hơn để trông có khối
    for (end in arms) drawLine(PipeMetal, c, end, strokeWidth = outer, cap = StrokeCap.Butt)
    drawCircle(PipeMetal, radius = outer / 2f, center = c)
    for (end in arms) {
        drawLine(PipeMetalLight.copy(alpha = 0.55f), c + Offset(-outer * 0.18f, -outer * 0.18f), end + Offset(-outer * 0.18f, -outer * 0.18f), strokeWidth = outer * 0.16f)
    }

    // Lòng ống: tối khi khô, xanh dần khi có nước
    val empty = Color(0xFF0B1626)
    for (end in arms) drawLine(empty, c, end, strokeWidth = inner, cap = StrokeCap.Butt)
    drawCircle(empty, radius = inner / 2f, center = c)
    if (fill > 0.01f) {
        val water = lerpColor(WaterDeep, Color(0xFF7DD3FC), glow * 0.6f).copy(alpha = fill)
        for (end in arms) {
            // Nước tiến từ tâm ra đầu ống theo tiến độ fill
            val tip = c + (end - c) * fill
            drawLine(water, c, tip, strokeWidth = inner, cap = StrokeCap.Round)
        }
        drawCircle(water, radius = inner / 2f, center = c)
        // Đốm sáng chạy dọc ống: cảm giác dòng chảy
        if (fill > 0.95f) {
            for (end in arms) {
                for (k in 0..1) {
                    val t = ((time + phaseOffset + k * 0.5f) % 1f)
                    val p = c + (end - c) * t
                    drawCircle(Color.White.copy(alpha = 0.55f * (1f - t)), radius = inner * 0.22f, center = p)
                }
            }
        }
    }

    // Khớp nối ở mép ô
    for (end in arms) {
        val ring = (end - c) * 0.88f + c
        drawCircle(PipeMetalLight, radius = outer * 0.52f, center = ring, alpha = 0.22f)
    }

    if (isSource) {
        val pulse = (sin(time * 2 * PI).toFloat() + 1f) / 2f
        drawCircle(WaterBlue.copy(alpha = 0.18f + 0.12f * pulse), radius = cell * 0.36f, center = c)
        drawCircle(Brush.radialGradient(listOf(Color(0xFFE0F2FE), WaterBlue, WaterDeep), center = c, radius = cell * 0.2f), radius = cell * 0.2f, center = c)
        drawCircle(Color.White.copy(alpha = 0.8f), radius = cell * 0.05f, center = c + Offset(-cell * 0.06f, -cell * 0.06f))
    }
}

private fun lerpColor(a: Color, b: Color, t: Float): Color = Color(
    red = a.red + (b.red - a.red) * t,
    green = a.green + (b.green - a.green) * t,
    blue = a.blue + (b.blue - a.blue) * t,
    alpha = a.alpha + (b.alpha - a.alpha) * t,
)
