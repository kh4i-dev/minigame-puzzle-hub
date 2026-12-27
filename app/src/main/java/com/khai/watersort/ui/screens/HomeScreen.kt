package com.khai.watersort.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.material3.Icon
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.khai.watersort.R
import com.khai.watersort.logic.Levels
import com.khai.watersort.ui.components.LabBackground
import com.khai.watersort.ui.components.TubeMetrics
import com.khai.watersort.ui.components.drawGlassTube
import com.khai.watersort.ui.theme.WaterColors

/**
 * Home screen displaying an animated Canvas trio of 3D test tubes, title,
 * progress badge, and Vietnamese navigation buttons (Play, Levels, Score History).
 */
@Composable
fun HomeScreen(
    highestUnlockedLevel: Int,
    onPlayClick: () -> Unit,
    onLevelsClick: () -> Unit,
    onHistoryClick: () -> Unit,
    onBackClick: (() -> Unit)? = null,
    onRandomClick: () -> Unit = {},
    onResetProgress: () -> Unit = {},
) {
    var showResetDialog by remember { mutableStateOf(false) }

    val infiniteTransition = rememberInfiniteTransition(label = "home_tubes_float")
    val floatOffset by infiniteTransition.animateFloat(
        initialValue = -6f,
        targetValue = 6f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "float_offset",
    )

    LabBackground {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 460.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                // Top offline badge
                Surface(
                    shape = CircleShape,
                    color = WaterColors.GlassSurface.copy(alpha = 0.72f),
                    modifier = Modifier.border(1.dp, WaterColors.GlassBorder, CircleShape),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WifiOff,
                            contentDescription = null,
                            tint = WaterColors.AccentMint,
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.home_offline_tag),
                            style = MaterialTheme.typography.labelSmall,
                            color = WaterColors.TextSecondary,
                        )
                    }
                }

                // Hero animated Canvas tubes + Title
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(vertical = 16.dp),
                ) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(190.dp)
                    ) {
                        val centerX = size.width / 2f
                        val tubeW = minOf(size.width * 0.16f, 58.dp.toPx())
                        val tubeH = tubeW * 2.8f
                        val metrics = TubeMetrics(tubeW, tubeH)
                        val baseY = (size.height - tubeH) / 2f + 10f

                        // Left tilted coral-amber-yellow tube
                        translate(
                            left = centerX - tubeW * 1.95f,
                            top = baseY + floatOffset * 0.8f,
                        ) {
                            rotate(degrees = -12f, pivot = androidx.compose.ui.geometry.Offset(tubeW / 2f, tubeH / 2f)) {
                                drawGlassTube(
                                    metrics = metrics,
                                    baseLayers = listOf(0, 4, 2),
                                    showShadow = true,
                                )
                            }
                        }

                        // Center highlighted cyan-blue-violet tube
                        translate(
                            left = centerX - tubeW / 2f,
                            top = baseY - 14f - floatOffset,
                        ) {
                            drawGlassTube(
                                metrics = metrics,
                                baseLayers = listOf(3, 7, 1, 5),
                                isSelected = true,
                                showShadow = true,
                                selectionGlowAlpha = 0.72f,
                            )
                        }

                        // Right tilted emerald-lime-rose tube
                        translate(
                            left = centerX + tubeW * 0.95f,
                            top = baseY + floatOffset * 0.6f,
                        ) {
                            rotate(degrees = 12f, pivot = androidx.compose.ui.geometry.Offset(tubeW / 2f, tubeH / 2f)) {
                                drawGlassTube(
                                    metrics = metrics,
                                    baseLayers = listOf(6, 8, 3),
                                    isSolvedFull = false,
                                    showShadow = true,
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.displayLarge,
                        color = WaterColors.TextPrimary,
                        textAlign = TextAlign.Center,
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = stringResource(R.string.app_subtitle),
                        style = MaterialTheme.typography.titleMedium,
                        color = WaterColors.AccentCyan,
                        textAlign = TextAlign.Center,
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = WaterColors.GlassSurface.copy(alpha = 0.85f),
                        modifier = Modifier.border(
                            1.dp,
                            WaterColors.AccentCyan.copy(alpha = 0.32f),
                            RoundedCornerShape(14.dp),
                        ),
                    ) {
                        Text(
                            text = stringResource(
                                R.string.home_highest_level_badge,
                                highestUnlockedLevel,
                                Levels.count,
                            ),
                            style = MaterialTheme.typography.labelLarge,
                            color = WaterColors.TextPrimary,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        )
                    }
                }

                // Bottom CTA Buttons
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Button(
                        onClick = onPlayClick,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(58.dp)
                            .testTag("home_play_button"),
                        shape = RoundedCornerShape(20.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = WaterColors.AccentCyan,
                            contentColor = Color(0xFF031929),
                        ),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(28.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(
                                if (highestUnlockedLevel > 1) R.string.home_play_continue
                                else R.string.home_play_start
                            ),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        HomeSecondaryCardButton(
                            text = stringResource(R.string.home_levels),
                            icon = Icons.Rounded.GridView,
                            accentColor = WaterColors.AccentMint,
                            onClick = onLevelsClick,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("home_levels_button"),
                        )
                        HomeSecondaryCardButton(
                            text = stringResource(R.string.home_history),
                            icon = Icons.Rounded.History,
                            accentColor = WaterColors.AccentGold,
                            onClick = onHistoryClick,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("home_history_button"),
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        HomeSecondaryCardButton(
                            text = stringResource(R.string.home_random_hard),
                            icon = Icons.Rounded.Shuffle,
                            accentColor = WaterColors.AccentCoral,
                            onClick = onRandomClick,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("home_random_button"),
                        )
                        HomeSecondaryCardButton(
                            text = stringResource(R.string.home_reset_progress),
                            icon = Icons.Rounded.RestartAlt,
                            accentColor = WaterColors.TextSecondary,
                            onClick = { showResetDialog = true },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("home_reset_button"),
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                }
            }

            if (onBackClick != null) {
                IconButton(
                    onClick = onBackClick,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(4.dp)
                        .testTag("home_back_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = WaterColors.TextPrimary,
                    )
                }
            }
        }
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text(stringResource(R.string.home_reset_dialog_title)) },
            text = { Text(stringResource(R.string.home_reset_dialog_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showResetDialog = false
                        onResetProgress()
                    },
                    modifier = Modifier.testTag("home_reset_confirm"),
                ) {
                    Text(stringResource(R.string.home_reset_confirm), color = WaterColors.AccentCoral)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text(stringResource(R.string.dialog_cancel))
                }
            },
            containerColor = WaterColors.GlassSurfaceStrong,
            titleContentColor = WaterColors.TextPrimary,
            textContentColor = WaterColors.TextSecondary,
        )
    }
}

@Composable
private fun HomeSecondaryCardButton(
    text: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = modifier
            .height(56.dp)
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    listOf(
                        accentColor.copy(alpha = 0.45f),
                        WaterColors.GlassBorder,
                    )
                ),
                shape = RoundedCornerShape(18.dp),
            ),
        shape = RoundedCornerShape(18.dp),
        color = WaterColors.GlassSurface.copy(alpha = 0.86f),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = WaterColors.TextPrimary,
                maxLines = 1,
            )
        }
    }
}
