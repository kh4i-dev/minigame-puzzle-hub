package com.khai.watersort.ui.screens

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import com.khai.watersort.logic.Levels
import com.khai.watersort.games.Stars
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.khai.watersort.R
import com.khai.watersort.ui.components.LabBackground
import com.khai.watersort.ui.components.WaterSortBoard
import com.khai.watersort.ui.components.WinOverlayDialog
import com.khai.watersort.ui.theme.WaterColors
import com.khai.watersort.viewmodel.GameUiState
import kotlinx.coroutines.delay

/**
 * Main gameplay screen with top bar (back, level, moves), full-height Canvas board,
 * bottom control dock (Undo, Restart, Add Tube), and celebratory Win overlay.
 */
@Composable
fun GameScreen(
    uiState: GameUiState,
    onBackClick: () -> Unit,
    onTubeClick: (Int) -> Unit,
    onPourFinished: (Long) -> Unit,
    onShakeFinished: (Long) -> Unit,
    onUndoClick: () -> Unit,
    onRestartClick: () -> Unit,
    onAddTubeClick: () -> Unit,
    onNextLevelClick: () -> Unit,
    onMenuClick: () -> Unit,
    titleOverride: String? = null,
    hasNextLevelOverride: Boolean? = null,
    nextLabelOverride: String? = null,
) {
    val haptic = LocalHapticFeedback.current

    // Gentle haptic pulse on invalid pour shake
    LaunchedEffect(uiState.shake?.id) {
        if (uiState.shake != null) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    // Rung nhẹ khi rót: chờ tới lúc ống nghiêng xong và dòng nước bắt đầu chảy
    // (khoảng 36% của hoạt ảnh rót 900 ms), rồi rung một nhịp ngắn, nhẹ.
    LaunchedEffect(uiState.activePour?.id) {
        if (uiState.activePour != null) {
            delay(POUR_STREAM_START_MS)
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    // Gentle haptic pulse when winning
    LaunchedEffect(uiState.isWon) {
        if (uiState.isWon) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    LabBackground {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Top Bar: Back | Level Badge | Moves Counter
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier.testTag("game_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                            tint = WaterColors.TextPrimary,
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = WaterColors.GlassSurface.copy(alpha = 0.9f),
                        modifier = Modifier.border(
                            1.dp,
                            WaterColors.AccentCyan.copy(alpha = 0.35f),
                            RoundedCornerShape(16.dp),
                        ),
                    ) {
                        Text(
                            text = when {
                                titleOverride != null -> titleOverride
                                uiState.isRandom -> stringResource(R.string.random_title)
                                else -> stringResource(R.string.game_level_title, uiState.level)
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = WaterColors.TextPrimary,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = WaterColors.GlassSurface.copy(alpha = 0.85f),
                        modifier = Modifier
                            .border(1.dp, WaterColors.GlassBorder, RoundedCornerShape(16.dp))
                            .testTag("moves_counter"),
                    ) {
                        Text(
                            text = stringResource(R.string.game_moves_count, uiState.moves),
                            style = MaterialTheme.typography.labelLarge,
                            color = WaterColors.AccentCyan,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        )
                    }
                }

                // Subtle instruction hint
                Text(
                    text = stringResource(
                        if (uiState.selectedTubeIndex == null) R.string.game_hint_select
                        else R.string.game_hint_pour
                    ) + (uiState.minimumMoves?.let { "  ·  " + stringResource(R.string.random_min_moves, it) } ?: ""),
                    style = MaterialTheme.typography.bodyMedium,
                    color = WaterColors.TextSecondary.copy(alpha = 0.82f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 2.dp),
                )

                // Canvas Board (khi đang tạo màn ngẫu nhiên thì hiện vòng chờ)
                if (uiState.isGenerating) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        CircularProgressIndicator(color = WaterColors.AccentCoral)
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = stringResource(R.string.random_generating),
                            style = MaterialTheme.typography.bodyMedium,
                            color = WaterColors.TextSecondary,
                        )
                    }
                } else WaterSortBoard(
                    tubes = uiState.tubes,
                    selectedTubeIndex = uiState.selectedTubeIndex,
                    activePour = uiState.activePour,
                    shake = uiState.shake,
                    onTubeClick = onTubeClick,
                    onPourFinished = onPourFinished,
                    onShakeFinished = onShakeFinished,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                )

                // Bottom Control Dock
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = WaterColors.GlassSurface.copy(alpha = 0.88f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 12.dp)
                        .border(1.dp, WaterColors.GlassBorder, RoundedCornerShape(24.dp)),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        GameActionButton(
                            label = stringResource(R.string.game_undo),
                            icon = Icons.AutoMirrored.Rounded.Undo,
                            enabled = uiState.canUndo && !uiState.isAnimating && !uiState.isWon,
                            accentColor = WaterColors.AccentCyan,
                            onClick = onUndoClick,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("undo_button"),
                        )
                        GameActionButton(
                            label = stringResource(R.string.game_restart),
                            icon = Icons.Rounded.Refresh,
                            enabled = !uiState.isAnimating,
                            accentColor = WaterColors.AccentGold,
                            onClick = onRestartClick,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("restart_button"),
                        )
                        GameActionButton(
                            label = stringResource(
                                if (uiState.addedTubeUsed) R.string.game_add_tube_used
                                else R.string.game_add_tube
                            ),
                            icon = if (uiState.addedTubeUsed) Icons.Rounded.Check
                            else Icons.Rounded.AddCircleOutline,
                            enabled = !uiState.addedTubeUsed && !uiState.isAnimating && !uiState.isWon,
                            accentColor = WaterColors.AccentMint,
                            onClick = onAddTubeClick,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("add_tube_button"),
                        )
                    }
                }
            }

            if (uiState.isWon) {
                WinOverlayDialog(
                    level = uiState.level,
                    moves = uiState.moves,
                    isNewRecord = uiState.isNewRecord,
                    bestMoves = uiState.bestMovesForLevel,
                    onNextLevel = onNextLevelClick,
                    onReplay = onRestartClick,
                    onMenu = onMenuClick,
                    hasNextLevel = hasNextLevelOverride ?: (uiState.isRandom || uiState.level < Levels.count),
                    nextLabel = nextLabelOverride ?: if (uiState.isRandom) stringResource(R.string.random_next) else null,
                    stars = uiState.minimumMoves?.let { Stars.of(uiState.moves, it) },
                )
            }
        }
    }
}

/** Thời điểm dòng nước bắt đầu chảy trong hoạt ảnh rót (khớp với tiltInEnd = 0.36 của WaterSortBoard). */
private const val POUR_STREAM_START_MS = 324L

@Composable
private fun GameActionButton(
    label: String,
    icon: ImageVector,
    enabled: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(16.dp),
        color = if (enabled) accentColor.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.03f),
        modifier = modifier
            .height(58.dp)
            .border(
                width = 1.dp,
                color = if (enabled) accentColor.copy(alpha = 0.4f) else Color.White.copy(alpha = 0.07f),
                shape = RoundedCornerShape(16.dp),
            ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 6.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (enabled) accentColor else WaterColors.TextMuted.copy(alpha = 0.5f),
                modifier = Modifier.size(21.dp),
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (enabled) WaterColors.TextPrimary else WaterColors.TextMuted.copy(alpha = 0.55f),
                maxLines = 1,
                textAlign = TextAlign.Center,
            )
        }
    }
}
