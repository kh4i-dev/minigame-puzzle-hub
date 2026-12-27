package com.khai.watersort.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import com.khai.watersort.games.journey.Journey
import com.khai.watersort.games.Stars
import androidx.compose.material.icons.rounded.Star
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.khai.watersort.R
import com.khai.watersort.data.PlayerProgress
import com.khai.watersort.games.GameId
import com.khai.watersort.ui.components.LabBackground
import com.khai.watersort.ui.components.TubeMetrics
import com.khai.watersort.ui.components.drawGlassTube
import com.khai.watersort.ui.games.gameAccent
import com.khai.watersort.ui.games.gameName
import com.khai.watersort.ui.theme.WaterColors
import kotlin.math.PI
import kotlin.math.sin

/** Màn hình đầu tiên: chọn một trong 4 trò. Mỗi thẻ có hình xem trước chuyển động vẽ bằng Canvas. */
@Composable
fun HubScreen(
    progress: PlayerProgress,
    onGameClick: (GameId) -> Unit,
    onHistoryClick: () -> Unit,
    onJourneyClick: () -> Unit = {},
) {
    val time by rememberInfiniteTransition(label = "hub_time").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(4000, easing = LinearEasing), RepeatMode.Restart),
        label = "hub_phase",
    )

    LabBackground {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(
                    text = stringResource(R.string.hub_title),
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = WaterColors.TextPrimary,
                )
                Text(
                    text = stringResource(R.string.hub_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = WaterColors.TextSecondary,
                )
                Spacer(Modifier.height(4.dp))

                JourneyCard(progress = progress, time = time, onClick = onJourneyClick)

                for (game in GameId.hubGames) {
                    GameCard(
                        game = game,
                        completed = progress.completedLevels(game),
                        time = time,
                        onClick = { onGameClick(game) },
                    )
                }

                Surface(
                    onClick = onHistoryClick,
                    shape = RoundedCornerShape(18.dp),
                    color = WaterColors.GlassSurface.copy(alpha = 0.86f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .border(1.dp, WaterColors.GlassBorder, RoundedCornerShape(18.dp))
                        .testTag("hub_history_button"),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.History, contentDescription = null, tint = WaterColors.AccentGold)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.hub_history),
                            style = MaterialTheme.typography.labelLarge,
                            color = WaterColors.TextPrimary,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun JourneyCard(progress: PlayerProgress, time: Float, onClick: () -> Unit) {
    val totalStars = progress.journeyStars.values.sum()
    val maxStars = Journey.count * Stars.MAX
    val chaptersOpen = (1..Journey.CHAPTERS).count { Journey.isChapterUnlocked(it, progress.journeyStars) }
    val shimmer = (sin(time * 2 * PI).toFloat() + 1f) / 2f
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(26.dp),
        color = Color.Transparent,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("hub_journey_button"),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        listOf(
                            Color(0xFF0EA5E9).copy(alpha = 0.85f),
                            Color(0xFF6366F1).copy(alpha = 0.75f + 0.15f * shimmer),
                            Color(0xFF14B8A6).copy(alpha = 0.8f),
                        )
                    ),
                    RoundedCornerShape(26.dp),
                )
                .padding(18.dp),
        ) {
            Column {
                Text(
                    text = stringResource(R.string.hub_journey_card),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                )
                Text(
                    text = stringResource(R.string.journey_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.85f),
                )
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Star, contentDescription = null, tint = WaterColors.AccentGold, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.hub_journey_progress, totalStars, maxStars, chaptersOpen),
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                    )
                }
            }
        }
    }
}

@Composable
private fun GameCard(
    game: GameId,
    completed: Int,
    time: Float,
    onClick: () -> Unit,
) {
    val accent = gameAccent(game)
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(24.dp),
        color = WaterColors.GlassSurface.copy(alpha = 0.88f),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                1.dp,
                Brush.horizontalGradient(listOf(accent.copy(alpha = 0.55f), WaterColors.GlassBorder)),
                RoundedCornerShape(24.dp),
            )
            .testTag("hub_game_${game.key}"),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Canvas(modifier = Modifier.size(76.dp)) {
                drawRoundRect(
                    color = accent.copy(alpha = 0.10f),
                    cornerRadius = CornerRadius(size.minDimension * 0.25f),
                )
                when (game) {
                    GameId.WATER_SORT, GameId.WATER_SORT_RANDOM -> drawWaterPreview(time)
                    GameId.PIPES -> drawPipesPreview(time)
                    GameId.SLIDE -> drawSlidePreview(time)
                    GameId.LIGHTS -> drawLightsPreview(time)
                }
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = gameName(game),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = WaterColors.TextPrimary,
                )
                Text(
                    text = stringResource(
                        when (game) {
                            GameId.WATER_SORT, GameId.WATER_SORT_RANDOM -> R.string.game_desc_water_sort
                            GameId.PIPES -> R.string.game_desc_pipes
                            GameId.SLIDE -> R.string.game_desc_slide
                            GameId.LIGHTS -> R.string.game_desc_lights
                        }
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = WaterColors.TextSecondary,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.hub_progress, completed, game.levelCount),
                    style = MaterialTheme.typography.labelMedium,
                    color = accent,
                )
            }
        }
    }
}

private fun DrawScope.drawWaterPreview(time: Float) {
    val w = size.width * 0.24f
    val metrics = TubeMetrics(width = w, height = size.height * 0.74f)
    // Hai ống, nước sóng sánh nhẹ nhờ góc nghiêng mặt nước dao động
    val slosh = 6f * sin(time * 2 * PI * 2).toFloat()
    translate(size.width * 0.2f, size.height * 0.16f) {
        drawGlassTube(metrics, listOf(0, 1, 0), showShadow = false, tiltDegrees = slosh, tiltPivot = Offset(w / 2f, 0f))
    }
    translate(size.width * 0.56f, size.height * 0.16f) {
        drawGlassTube(metrics, listOf(2, 2, 1), showShadow = false, tiltDegrees = -slosh, tiltPivot = Offset(w / 2f, 0f))
    }
}

private fun DrawScope.drawPipesPreview(time: Float) {
    val c = center
    val len = size.minDimension * 0.36f
    val angle = (time * 4f).let { t -> (t.toInt() * 90f) + 90f * smoothStep((t % 1f) * 3f) }
    rotate(angle, c) {
        drawLine(Color(0xFF3B4F6B), c, c + Offset(len, 0f), strokeWidth = len * 0.5f)
        drawLine(Color(0xFF3B4F6B), c, c + Offset(0f, -len), strokeWidth = len * 0.5f)
        drawCircle(Color(0xFF3B4F6B), radius = len * 0.25f, center = c)
        drawLine(Color(0xFF38BDF8), c, c + Offset(len, 0f), strokeWidth = len * 0.26f, cap = StrokeCap.Round)
        drawLine(Color(0xFF38BDF8), c, c + Offset(0f, -len), strokeWidth = len * 0.26f, cap = StrokeCap.Round)
    }
}

private fun DrawScope.drawSlidePreview(time: Float) {
    val cell = size.minDimension * 0.34f
    val ox = (size.width - cell * 2) / 2f
    val oy = (size.height - cell * 2) / 2f
    // Ô thứ ba trượt qua lại vào chỗ trống
    val slide = smoothStep(((sin(time * 2 * PI).toFloat() + 1f) / 2f) * 1.4f - 0.2f)
    val tiles = listOf(Offset(0f, 0f), Offset(1f, 0f), Offset(slide, 1f))
    tiles.forEachIndexed { k, p ->
        drawRoundRect(
            brush = Brush.verticalGradient(
                listOf(Color(0xFF4F7CB3), Color(0xFF2A4A72)),
                startY = oy + p.y * cell,
                endY = oy + (p.y + 1) * cell,
            ),
            topLeft = Offset(ox + p.x * cell + 3f, oy + p.y * cell + 3f),
            size = Size(cell - 6f, cell - 6f),
            cornerRadius = CornerRadius(cell * 0.22f),
        )
        drawCircle(Color.White.copy(alpha = 0.85f), radius = cell * 0.08f * (k + 1) / 2f + cell * 0.04f, center = Offset(ox + (p.x + 0.5f) * cell, oy + (p.y + 0.5f) * cell))
    }
}

private fun DrawScope.drawLightsPreview(time: Float) {
    val cell = size.minDimension * 0.3f
    val ox = (size.width - cell * 3) / 2f
    val oy = (size.height - cell * 3) / 2f
    for (i in 0 until 9) {
        val on = ((i * 5 + (time * 6).toInt()) % 3) == 0
        val c = Offset(ox + (i % 3 + 0.5f) * cell, oy + (i / 3 + 0.5f) * cell)
        drawCircle(Color(0xFF0E1A2B), radius = cell * 0.36f, center = c)
        if (on) {
            drawCircle(Color(0xFFFFD166).copy(alpha = 0.35f), radius = cell * 0.55f, center = c)
            drawCircle(Color(0xFFFFE8A3), radius = cell * 0.3f, center = c)
        }
    }
}

private fun smoothStep(x: Float): Float {
    val t = x.coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}
