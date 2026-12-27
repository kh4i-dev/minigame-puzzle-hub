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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.khai.watersort.logic.LevelData
import com.khai.watersort.logic.Levels
import com.khai.watersort.ui.components.LabBackground
import com.khai.watersort.ui.theme.WaterColors

/**
 * Levels selection screen showing all 10 handcrafted levels in a responsive grid.
 * Locked levels are greyed out with a lock icon; completed levels show best moves underneath.
 */
@Composable
fun LevelsScreen(
    progress: PlayerProgress,
    onBackClick: () -> Unit,
    onLevelSelected: (Int) -> Unit,
) {
    LabBackground {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxSize()
            ) {
                // Top Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier.testTag("levels_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                            tint = WaterColors.TextPrimary,
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.levels_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = WaterColors.TextPrimary,
                    )
                }

                // Progress summary pill
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = WaterColors.GlassSurface.copy(alpha = 0.85f),
                    modifier = Modifier
                        .padding(horizontal = 20.dp, vertical = 4.dp)
                        .fillMaxWidth()
                        .border(1.dp, WaterColors.GlassBorder, RoundedCornerShape(16.dp)),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(
                                R.string.levels_progress_summary,
                                progress.completedCount,
                                Levels.count,
                            ),
                            style = MaterialTheme.typography.labelLarge,
                            color = WaterColors.TextPrimary,
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.WaterDrop,
                                contentDescription = null,
                                tint = WaterColors.AccentCyan,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "${progress.highestUnlockedLevel}/${Levels.count}",
                                style = MaterialTheme.typography.labelLarge,
                                color = WaterColors.AccentCyan,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 104.dp),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(Levels.all, key = { it.number }) { level ->
                        val isUnlocked = level.number <= progress.highestUnlockedLevel
                        val bestMoves = progress.bestMoves[level.number]
                        val isCurrent = isUnlocked && bestMoves == null && level.number == progress.highestUnlockedLevel

                        LevelGridTile(
                            level = level,
                            isUnlocked = isUnlocked,
                            isCurrent = isCurrent,
                            bestMoves = bestMoves,
                            onClick = {
                                if (isUnlocked) onLevelSelected(level.number)
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LevelGridTile(
    level: LevelData,
    isUnlocked: Boolean,
    isCurrent: Boolean,
    bestMoves: Int?,
    onClick: () -> Unit,
) {
    val borderBrush = when {
        !isUnlocked -> Brush.verticalGradient(listOf(Color(0x26FFFFFF), Color(0x12FFFFFF)))
        bestMoves != null -> Brush.verticalGradient(
            listOf(WaterColors.SuccessGreen.copy(alpha = 0.72f), WaterColors.GlassBorder)
        )
        isCurrent -> Brush.verticalGradient(
            listOf(WaterColors.AccentCyan, WaterColors.AccentMint.copy(alpha = 0.55f))
        )
        else -> Brush.verticalGradient(listOf(WaterColors.GlassBorder, WaterColors.GlassBorder))
    }

    val containerColor = when {
        !isUnlocked -> Color(0xFF0E1B2B).copy(alpha = 0.65f)
        bestMoves != null -> WaterColors.GlassSurface.copy(alpha = 0.92f)
        isCurrent -> WaterColors.GlassSurfaceStrong.copy(alpha = 0.95f)
        else -> WaterColors.GlassSurface.copy(alpha = 0.85f)
    }

    Surface(
        onClick = onClick,
        enabled = isUnlocked,
        shape = RoundedCornerShape(22.dp),
        color = containerColor,
        modifier = Modifier
            .aspectRatio(0.92f)
            .testTag("level_button_${level.number}")
            .border(
                width = if (isCurrent) 2.dp else 1.dp,
                brush = borderBrush,
                shape = RoundedCornerShape(22.dp),
            ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp),
        ) {
            if (bestMoves != null) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = stringResource(R.string.cd_completed_level),
                    tint = WaterColors.SuccessGreen,
                    modifier = Modifier
                        .size(18.dp)
                        .align(Alignment.TopEnd),
                )
            } else if (!isUnlocked) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = stringResource(R.string.cd_locked_level),
                    tint = WaterColors.TextMuted.copy(alpha = 0.72f),
                    modifier = Modifier
                        .size(18.dp)
                        .align(Alignment.TopEnd),
                )
            }

            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .background(
                            color = when {
                                !isUnlocked -> Color.White.copy(alpha = 0.04f)
                                bestMoves != null -> WaterColors.SuccessGreen.copy(alpha = 0.16f)
                                else -> WaterColors.AccentCyan.copy(alpha = 0.18f)
                            },
                            shape = CircleShape,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = level.number.toString(),
                        style = MaterialTheme.typography.headlineMedium,
                        color = if (isUnlocked) WaterColors.TextPrimary else WaterColors.TextMuted,
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = stringResource(R.string.levels_item_colors, level.colorCount),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isUnlocked) WaterColors.TextSecondary else WaterColors.TextMuted.copy(alpha = 0.6f),
                    textAlign = TextAlign.Center,
                )

                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = when {
                        !isUnlocked -> stringResource(R.string.levels_item_locked)
                        bestMoves != null -> stringResource(R.string.levels_item_best, bestMoves)
                        else -> stringResource(R.string.levels_item_unlocked)
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = when {
                        !isUnlocked -> WaterColors.TextMuted.copy(alpha = 0.55f)
                        bestMoves != null -> WaterColors.AccentGold
                        else -> WaterColors.AccentCyan
                    },
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                )
            }
        }
    }
}
