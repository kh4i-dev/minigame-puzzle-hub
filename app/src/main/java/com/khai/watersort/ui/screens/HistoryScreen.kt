package com.khai.watersort.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.HistoryToggleOff
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.khai.watersort.R
import com.khai.watersort.data.PlayerProgress
import com.khai.watersort.data.ScoreEntry
import com.khai.watersort.games.GameId
import com.khai.watersort.ui.games.gameName
import com.khai.watersort.logic.Levels
import com.khai.watersort.ui.components.LabBackground
import com.khai.watersort.ui.theme.WaterColors

/**
 * Score History screen displaying highest reached level at the top, followed by
 * completed games (newest first), with a confirmation dialog to clear history.
 */
@Composable
fun HistoryScreen(
    progress: PlayerProgress,
    onBackClick: () -> Unit,
    onClearHistory: () -> Unit,
) {
    var showConfirmDialog by remember { mutableStateOf(false) }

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
            ) {
                // Top Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onBackClick,
                            modifier = Modifier.testTag("history_back_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = stringResource(R.string.cd_back),
                                tint = WaterColors.TextPrimary,
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.history_title),
                            style = MaterialTheme.typography.titleLarge,
                            color = WaterColors.TextPrimary,
                        )
                    }

                    IconButton(
                        onClick = { showConfirmDialog = true },
                        enabled = progress.history.isNotEmpty(),
                        modifier = Modifier.testTag("clear_history_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = stringResource(R.string.cd_clear_history),
                            tint = if (progress.history.isNotEmpty()) {
                                WaterColors.AccentCoral
                            } else {
                                WaterColors.TextMuted.copy(alpha = 0.4f)
                            },
                        )
                    }
                }

                // Highest level hero summary card
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = WaterColors.GlassSurfaceStrong.copy(alpha = 0.9f),
                    modifier = Modifier
                        .padding(horizontal = 20.dp, vertical = 6.dp)
                        .fillMaxWidth()
                        .border(
                            width = 1.dp,
                            brush = Brush.verticalGradient(
                                listOf(
                                    WaterColors.AccentGold.copy(alpha = 0.55f),
                                    WaterColors.GlassBorder,
                                )
                            ),
                            shape = RoundedCornerShape(24.dp),
                        ),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(52.dp)
                                    .background(
                                        WaterColors.AccentGold.copy(alpha = 0.16f),
                                        shape = CircleShape,
                                    )
                                    .border(1.dp, WaterColors.AccentGold.copy(alpha = 0.45f), CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.EmojiEvents,
                                    contentDescription = null,
                                    tint = WaterColors.AccentGold,
                                    modifier = Modifier.size(28.dp),
                                )
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column {
                                Text(
                                    text = stringResource(R.string.history_highest_label),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = WaterColors.TextSecondary,
                                )
                                Text(
                                    text = "${progress.highestUnlockedLevel} / ${Levels.count}",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = WaterColors.TextPrimary,
                                )
                            }
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = stringResource(R.string.history_total_wins),
                                style = MaterialTheme.typography.labelSmall,
                                color = WaterColors.TextMuted,
                            )
                            Text(
                                text = progress.history.size.toString(),
                                style = MaterialTheme.typography.titleLarge,
                                color = WaterColors.AccentCyan,
                            )
                            if (progress.bestOverallMoves != null) {
                                Text(
                                    text = "${stringResource(R.string.history_best_overall)}: ${progress.bestOverallMoves}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = WaterColors.AccentMint,
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                if (progress.history.isEmpty()) {
                    // Friendly empty state
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 32.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                modifier = Modifier
                                    .size(76.dp)
                                    .background(
                                        WaterColors.GlassSurface.copy(alpha = 0.85f),
                                        shape = CircleShape,
                                    )
                                    .border(1.dp, WaterColors.GlassBorder, CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.HistoryToggleOff,
                                    contentDescription = null,
                                    tint = WaterColors.TextMuted,
                                    modifier = Modifier.size(38.dp),
                                )
                            }
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = stringResource(R.string.history_empty_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = WaterColors.TextPrimary,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = stringResource(R.string.history_empty_subtitle),
                                style = MaterialTheme.typography.bodyMedium,
                                color = WaterColors.TextSecondary,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        itemsIndexed(progress.history) { index, entry ->
                            HistoryRowCard(entry = entry, index = index)
                        }
                    }
                }
            }
        }
    }

    if (showConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showConfirmDialog = false },
            containerColor = WaterColors.GlassSurfaceStrong,
            title = {
                Text(
                    text = stringResource(R.string.history_clear_dialog_title),
                    color = WaterColors.TextPrimary,
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.history_clear_dialog_message),
                    color = WaterColors.TextSecondary,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showConfirmDialog = false
                        onClearHistory()
                    },
                    modifier = Modifier.testTag("confirm_clear_history_button"),
                ) {
                    Text(
                        text = stringResource(R.string.dialog_delete),
                        color = WaterColors.AccentCoral,
                        fontWeight = FontWeight.Bold,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmDialog = false }) {
                    Text(
                        text = stringResource(R.string.dialog_cancel),
                        color = WaterColors.TextSecondary,
                    )
                }
            },
        )
    }
}

@Composable
private fun HistoryRowCard(
    entry: ScoreEntry,
    index: Int,
) {
    val game = GameId.fromKey(entry.game)
    val accent = when (game) {
        GameId.WATER_SORT -> WaterColors.liquid((entry.level - 1) % WaterColors.liquids.size).top
        GameId.PIPES -> WaterColors.AccentCyan
        GameId.SLIDE -> WaterColors.AccentGold
        GameId.LIGHTS -> WaterColors.AccentMint
        GameId.WATER_SORT_RANDOM -> WaterColors.AccentCoral
    }
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = WaterColors.GlassSurface.copy(alpha = 0.85f),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("history_entry_$index")
            .border(1.dp, WaterColors.GlassBorder, RoundedCornerShape(18.dp)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .background(accent.copy(alpha = 0.18f), shape = CircleShape)
                        .border(1.dp, accent.copy(alpha = 0.45f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (game == GameId.WATER_SORT_RANDOM) "?" else entry.level.toString(),
                        style = MaterialTheme.typography.titleMedium,
                        color = accent,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = if (game == GameId.WATER_SORT) {
                            stringResource(R.string.history_entry_level, entry.level)
                        } else if (game == GameId.WATER_SORT_RANDOM) {
                            gameName(game)
                        } else {
                            stringResource(R.string.history_entry_game_level, gameName(game), entry.level)
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = WaterColors.TextPrimary,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = WaterColors.TextMuted,
                            modifier = Modifier.size(13.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = entry.dateTime,
                            style = MaterialTheme.typography.labelSmall,
                            color = WaterColors.TextMuted,
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = WaterColors.AccentCyan.copy(alpha = 0.14f),
            ) {
                Text(
                    text = stringResource(R.string.history_entry_moves, entry.moves),
                    style = MaterialTheme.typography.labelLarge,
                    color = WaterColors.AccentCyan,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
        }
    }
}
