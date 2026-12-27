package com.khai.watersort.ui.games

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import com.khai.watersort.R
import com.khai.watersort.data.PlayerProgress
import com.khai.watersort.games.GameId
import com.khai.watersort.games.lights.LightsBoard
import com.khai.watersort.games.lights.LightsLevels
import com.khai.watersort.games.lights.LightsSolver
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

private val Warm = Color(0xFFFFD166)
private val WarmCore = Color(0xFFFFF4D6)
private val WarmEdge = Color(0xFFF59E0B)

@Composable
fun LightsScreen(
    progress: PlayerProgress,
    startLevel: Int,
    onBack: () -> Unit,
    onRecordWin: (level: Int, moves: Int, onSaved: (Boolean) -> Unit) -> Unit,
) {
    var levelNumber by remember { mutableStateOf(startLevel.coerceIn(1, LightsLevels.count)) }
    val level = LightsLevels.byNumber(levelNumber)
    var board by remember(levelNumber) { mutableStateOf(LightsLevels.generate(level)) }
    var history by remember(levelNumber) { mutableStateOf(listOf<LightsBoard>()) }
    // Số lần bấm ít nhất (bộ giải GF(2) chính xác) làm chuẩn chấm sao.
    val par = remember(levelNumber) { LightsSolver.minimumPresses(LightsLevels.generate(level)) ?: level.presses }
    val solved = board.isSolved()

    MiniGameScaffold(
        game = GameId.LIGHTS,
        level = levelNumber,
        unlockedLevel = progress.unlockedLevel(GameId.LIGHTS),
        moves = board.moves,
        best = progress.bestFor(GameId.LIGHTS, levelNumber),
        status = stringResource(R.string.mini_lights_lit, board.litCount),
        hint = stringResource(R.string.mini_hint_lights) + " " + stringResource(R.string.mini_par, par),
        solved = solved,
        onBack = onBack,
        onRestart = {
            board = LightsLevels.generate(level)
            history = emptyList()
        },
        onLevelChange = { levelNumber = it.coerceIn(1, LightsLevels.count) },
        onRecordWin = { onSaved -> onRecordWin(levelNumber, board.moves, onSaved) },
        winDelayMillis = 900,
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
            LightsBoardView(
                board = board,
                solved = solved,
                onPress = { index ->
                    if (!solved) {
                        history = history + board
                        board = board.press(index)
                    }
                },
            )
        }
    }
}

/**
 * Đèn vẽ bằng Canvas:
 * - Độ sáng mỗi đèn chạy bằng lò xo nên khi bật có lóe nhẹ rồi ổn định, khi tắt thì lịm dần.
 * - Mỗi lần chạm tạo một vòng sóng lan ra từ ô được chạm, đi qua đúng 4 ô bị đảo.
 * - Đèn đang sáng nhấp nháy rất nhẹ như bóng đèn thật.
 */
@Composable
internal fun LightsBoardView(
    board: LightsBoard,
    solved: Boolean,
    onPress: (Int) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val ripple = remember { Animatable(1f) }
    var rippleIndex by remember { mutableStateOf(-1) }
    val layout = remember { FloatArray(3) }
    val currentSolved by rememberUpdatedState(solved)
    val currentOnPress by rememberUpdatedState(onPress)

    val glows = board.lights.indices.map { i ->
        animateFloatAsState(
            targetValue = if (board.lights[i]) 1f else 0f,
            animationSpec = if (board.lights[i]) {
                spring(dampingRatio = 0.4f, stiffness = 260f)
            } else {
                tween(durationMillis = 320, easing = FastOutSlowInEasing)
            },
            label = "light_$i",
        ).value
    }
    val flicker by rememberInfiniteTransition(label = "light_flicker").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2600, easing = LinearEasing), RepeatMode.Restart),
        label = "light_flicker_phase",
    )
    val winPulse by animateFloatAsState(
        targetValue = if (solved) 1f else 0f,
        animationSpec = tween(800, delayMillis = 200),
        label = "lights_win",
    )

    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .testTag("lights_board")
            .pointerInput(board.size) {
                detectTapGestures { pos ->
                    val index = gridIndexAt(pos.x, pos.y, layout[0], layout[1], layout[2], board.size, board.size)
                    if (index != null && !currentSolved) {
                        currentOnPress(index)
                        rippleIndex = index
                        scope.launch {
                            ripple.snapTo(0f)
                            ripple.animateTo(1f, tween(650, easing = FastOutSlowInEasing))
                        }
                    }
                }
            },
    ) {
        val cell = minOf(size.width, size.height) / board.size
        val originX = (size.width - cell * board.size) / 2f
        val originY = (size.height - cell * board.size) / 2f
        layout[0] = originX
        layout[1] = originY
        layout[2] = cell

        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color(0xFF14233A), Color(0xFF0A1424))),
            topLeft = Offset(originX - 10f, originY - 10f),
            size = Size(cell * board.size + 20f, cell * board.size + 20f),
            cornerRadius = CornerRadius(30f, 30f),
        )

        for (i in board.lights.indices) {
            val cx = originX + (i % board.size + 0.5f) * cell
            val cy = originY + (i / board.size + 0.5f) * cell
            val center = Offset(cx, cy)
            val g = glows[i].coerceIn(0f, 1.25f)
            val r = cell * 0.36f

            // Đế đèn
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(Color(0xFF223650), Color(0xFF15253A)), startY = cy - r, endY = cy + r),
                topLeft = Offset(cx - r * 1.12f, cy - r * 1.12f),
                size = Size(r * 2.24f, r * 2.24f),
                cornerRadius = CornerRadius(r * 0.5f, r * 0.5f),
            )
            // Bóng đèn tắt: kính tối có vệt phản sáng
            drawCircle(Color(0xFF0E1A2B), radius = r * 0.82f, center = center)
            drawCircle(Color.White.copy(alpha = 0.08f), radius = r * 0.25f, center = center + Offset(-r * 0.3f, -r * 0.3f))

            if (g > 0.01f) {
                val shimmer = 0.94f + 0.06f * sin((flicker + i * 0.137f) * 2 * PI).toFloat()
                val intensity = (g * shimmer).coerceIn(0f, 1.25f)
                // Quầng sáng lan ra ngoài (bloom)
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Warm.copy(alpha = 0.45f * intensity.coerceAtMost(1f)), Color.Transparent),
                        center = center,
                        radius = r * (1.5f + 0.35f * intensity),
                    ),
                    radius = r * (1.5f + 0.35f * intensity),
                    center = center,
                )
                // Lõi đèn
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(WarmCore, Warm, WarmEdge),
                        center = center + Offset(-r * 0.12f, -r * 0.12f),
                        radius = r * 0.9f,
                    ),
                    radius = r * 0.82f * (0.85f + 0.15f * intensity.coerceAtMost(1.15f)),
                    center = center,
                    alpha = intensity.coerceAtMost(1f),
                )
                drawCircle(Color.White.copy(alpha = 0.6f * intensity.coerceAtMost(1f)), radius = r * 0.16f, center = center + Offset(-r * 0.28f, -r * 0.28f))
            }

            if (winPulse > 0f) {
                val wave = sin(((winPulse * 2f) - (i % board.size + i / board.size) * 0.12f).coerceIn(0f, 1f) * PI).toFloat()
                drawCircle(Color(0xFF34D399).copy(alpha = 0.35f * wave), radius = r * (0.9f + 0.3f * wave), center = center, style = Stroke(width = 3f))
            }
        }

        // Vòng sóng lan ra từ ô vừa chạm
        if (rippleIndex in board.lights.indices && ripple.value < 1f) {
            val cx = originX + (rippleIndex % board.size + 0.5f) * cell
            val cy = originY + (rippleIndex / board.size + 0.5f) * cell
            val t = ripple.value
            drawCircle(
                color = Warm.copy(alpha = 0.5f * (1f - t)),
                radius = cell * (0.3f + 1.1f * t),
                center = Offset(cx, cy),
                style = Stroke(width = 6f * (1f - t) + 1f),
            )
        }
    }
}
