package com.khai.watersort.ui.games

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.khai.watersort.R
import com.khai.watersort.games.GameId
import com.khai.watersort.games.Stars
import com.khai.watersort.ui.components.LabBackground
import com.khai.watersort.ui.components.WinOverlayDialog
import com.khai.watersort.ui.theme.WaterColors
import kotlinx.coroutines.delay

@Composable
fun gameName(game: GameId): String = stringResource(
    when (game) {
        GameId.WATER_SORT -> R.string.game_name_water_sort
        GameId.PIPES -> R.string.game_name_pipes
        GameId.SLIDE -> R.string.game_name_slide
        GameId.LIGHTS -> R.string.game_name_lights
        GameId.WATER_SORT_RANDOM -> R.string.game_name_water_sort_random
    }
)

fun gameAccent(game: GameId): Color = when (game) {
    GameId.WATER_SORT -> WaterColors.AccentCyan
    GameId.PIPES -> Color(0xFF38BDF8)
    GameId.SLIDE -> WaterColors.AccentGold
    GameId.LIGHTS -> WaterColors.AccentMint
    GameId.WATER_SORT_RANDOM -> WaterColors.AccentCoral
}

/**
 * Khung chung cho các mini game: thanh trên (quay lại, tên game, chọn màn), dòng số liệu,
 * gợi ý, bảng chơi ở giữa, nút Chơi lại, và hộp thoại thắng.
 *
 * Khi [solved] chuyển sang true, khung chờ [winDelayMillis] cho hoạt ảnh trên bảng chạy xong,
 * gọi [onRecordWin] để lưu điểm rồi mới hiện hộp thoại.
 */
@Composable
fun MiniGameScaffold(
    game: GameId,
    level: Int,
    unlockedLevel: Int,
    moves: Int,
    best: Int?,
    status: String,
    hint: String,
    solved: Boolean,
    onBack: () -> Unit,
    onRestart: () -> Unit,
    onLevelChange: (Int) -> Unit,
    onRecordWin: (onSaved: (Boolean) -> Unit) -> Unit,
    winDelayMillis: Long = 900,
    canUndo: Boolean = false,
    onUndo: () -> Unit = {},
    /** Số bước chuẩn để chấm sao (null = không chấm). */
    par: Int? = null,
    /** Tiêu đề thay cho "Màn x / n" (dùng ở chế độ Hành trình). */
    levelLabel: String? = null,
    showLevelPicker: Boolean = true,
    hasNextOverride: Boolean? = null,
    onNextOverride: (() -> Unit)? = null,
    board: @Composable BoxScope.() -> Unit,
) {
    val accent = gameAccent(game)
    var showWin by remember(level) { mutableStateOf(false) }
    var newRecord by remember(level) { mutableStateOf(false) }

    // Rung nhẹ ngay khi giải xong, trước khi hộp thoại thắng hiện ra.
    val haptic = LocalHapticFeedback.current
    LaunchedEffect(solved, level) {
        if (solved && !showWin) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            delay(winDelayMillis)
            onRecordWin { isNew -> newRecord = isNew }
            showWin = true
        }
    }

    LabBackground {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("mini_back_button")) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                            tint = WaterColors.TextPrimary,
                        )
                    }
                    Text(
                        text = gameName(game),
                        style = MaterialTheme.typography.titleLarge,
                        color = WaterColors.TextPrimary,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                    )
                    if (showLevelPicker) {
                        IconButton(onClick = { onLevelChange(level - 1) }, enabled = level > 1) {
                            Icon(
                                imageVector = Icons.Rounded.ChevronLeft,
                                contentDescription = stringResource(R.string.mini_prev_level),
                                tint = if (level > 1) WaterColors.TextPrimary else WaterColors.TextMuted.copy(alpha = 0.4f),
                            )
                        }
                        Text(
                            text = stringResource(R.string.mini_level, level, game.levelCount),
                            style = MaterialTheme.typography.titleSmall,
                            color = accent,
                        )
                        val canNext = level < minOf(unlockedLevel, game.levelCount)
                        IconButton(onClick = { onLevelChange(level + 1) }, enabled = canNext) {
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = stringResource(R.string.mini_next_level),
                                tint = if (canNext) WaterColors.TextPrimary else WaterColors.TextMuted.copy(alpha = 0.4f),
                            )
                        }
                    } else if (levelLabel != null) {
                        Text(
                            text = levelLabel,
                            style = MaterialTheme.typography.titleSmall,
                            color = accent,
                            modifier = Modifier.padding(end = 12.dp),
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    StatChip(stringResource(R.string.game_moves_count, moves), accent, Modifier.weight(1f))
                    StatChip(
                        if (best != null) stringResource(R.string.mini_best, best) else stringResource(R.string.mini_best_none),
                        WaterColors.AccentGold,
                        Modifier.weight(1f),
                    )
                    StatChip(status, WaterColors.TextSecondary, Modifier.weight(1.2f))
                }

                Text(
                    text = hint,
                    style = MaterialTheme.typography.bodySmall,
                    color = WaterColors.TextSecondary.copy(alpha = 0.85f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 10.dp),
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.Center,
                    content = board,
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    BottomAction(
                        label = stringResource(R.string.mini_undo),
                        icon = Icons.AutoMirrored.Rounded.Undo,
                        tint = accent,
                        enabled = canUndo && !solved,
                        onClick = onUndo,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("mini_undo_button"),
                    )
                    BottomAction(
                        label = stringResource(R.string.game_restart),
                        icon = Icons.Rounded.Refresh,
                        tint = WaterColors.AccentGold,
                        enabled = true,
                        onClick = {
                            showWin = false
                            newRecord = false
                            onRestart()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("mini_restart_button"),
                    )
                }
            }

            if (showWin) {
                val hasNext = hasNextOverride ?: (level < game.levelCount)
                WinOverlayDialog(
                    level = level,
                    moves = moves,
                    isNewRecord = newRecord,
                    bestMoves = best,
                    onNextLevel = onNextOverride ?: { onLevelChange(level + 1) },
                    onReplay = {
                        showWin = false
                        newRecord = false
                        onRestart()
                    },
                    onMenu = onBack,
                    hasNextLevel = hasNext,
                    allClearedMessage = stringResource(R.string.mini_all_cleared),
                    stars = par?.let { Stars.of(moves, it) },
                )
            }
        }
    }
}

@Composable
private fun BottomAction(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(18.dp),
        color = WaterColors.GlassSurface.copy(alpha = if (enabled) 0.88f else 0.4f),
        modifier = modifier
            .height(52.dp)
            .border(1.dp, WaterColors.GlassBorder, RoundedCornerShape(18.dp)),
    ) {
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = null, tint = if (enabled) tint else WaterColors.TextMuted)
            Spacer(Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (enabled) WaterColors.TextPrimary else WaterColors.TextMuted,
            )
        }
    }
}

@Composable
private fun StatChip(text: String, color: Color, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = WaterColors.GlassSurface.copy(alpha = 0.85f),
        modifier = modifier.border(1.dp, WaterColors.GlassBorder, RoundedCornerShape(14.dp)),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = color,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
        )
    }
}

/** Tìm ô lưới bị chạm: trả về chỉ số ô hoặc null nếu chạm ra ngoài lưới. */
fun gridIndexAt(
    x: Float,
    y: Float,
    originX: Float,
    originY: Float,
    cell: Float,
    columns: Int,
    rows: Int,
): Int? {
    val col = ((x - originX) / cell).toInt()
    val row = ((y - originY) / cell).toInt()
    if (x < originX || y < originY || col !in 0 until columns || row !in 0 until rows) return null
    return row * columns + col
}
