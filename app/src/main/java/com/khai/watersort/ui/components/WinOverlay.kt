package com.khai.watersort.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.khai.watersort.R
import com.khai.watersort.logic.Levels
import com.khai.watersort.ui.theme.WaterColors
import kotlin.math.cos
import kotlin.math.sin

/**
 * Celebratory Vietnamese win dialog with subtle Canvas confetti burst.
 */
@Composable
fun WinOverlayDialog(
    level: Int,
    moves: Int,
    isNewRecord: Boolean,
    bestMoves: Int?,
    onNextLevel: () -> Unit,
    onReplay: () -> Unit,
    onMenu: () -> Unit,
) {
    val hasNextLevel = level < Levels.count
    val popScale = remember { Animatable(0.84f) }
    val confettiProgress = remember { Animatable(0f) }

    LaunchedEffect(level, moves) {
        popScale.animateTo(1f, animationSpec = tween(260, easing = FastOutSlowInEasing))
        confettiProgress.animateTo(1f, animationSpec = tween(1400, easing = LinearEasing))
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF030A14).copy(alpha = 0.72f))
            // Chặn chạm xuyên qua lớp phủ: trước đây bấm vào vùng tối vẫn trúng nút Chơi lại phía sau.
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {},
            ),
        contentAlignment = Alignment.Center,
    ) {
        // Subtle Canvas particle celebration drawn behind the card
        Canvas(modifier = Modifier.fillMaxSize()) {
            val t = confettiProgress.value
            val cx = size.width / 2f
            val cy = size.height * 0.42f
            val count = 28
            for (i in 0 until count) {
                val angle = (i.toFloat() / count) * (Math.PI * 2.0)
                val speed = 180f + (i % 5) * 90f
                val dx = cos(angle).toFloat() * speed * t
                val dy = sin(angle).toFloat() * speed * t + 260f * t * t
                val palette = WaterColors.liquid(i % WaterColors.liquids.size)
                drawCircle(
                    color = palette.top.copy(alpha = (1f - t * 0.78f).coerceIn(0f, 1f)),
                    radius = (6f + (i % 4) * 2.5f) * (1f - t * 0.3f),
                    center = Offset(cx + dx, cy + dy),
                )
            }
        }

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .scale(popScale.value)
                .border(
                    width = 1.dp,
                    brush = Brush.verticalGradient(
                        listOf(
                            WaterColors.AccentCyan.copy(alpha = 0.65f),
                            WaterColors.GlassBorder,
                        )
                    ),
                    shape = RoundedCornerShape(28.dp),
                ),
            shape = RoundedCornerShape(28.dp),
            color = WaterColors.GlassSurfaceStrong.copy(alpha = 0.96f),
            tonalElevation = 10.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .size(68.dp)
                        .background(
                            Brush.radialGradient(
                                listOf(
                                    WaterColors.AccentGold.copy(alpha = 0.35f),
                                    WaterColors.AccentGold.copy(alpha = 0.08f),
                                )
                            ),
                            shape = CircleShape,
                        )
                        .border(1.5.dp, WaterColors.AccentGold.copy(alpha = 0.7f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EmojiEvents,
                        contentDescription = null,
                        tint = WaterColors.AccentGold,
                        modifier = Modifier.size(36.dp),
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = stringResource(R.string.win_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = WaterColors.TextPrimary,
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = if (hasNextLevel) {
                        stringResource(R.string.win_subtitle)
                    } else {
                        stringResource(R.string.win_all_cleared)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = WaterColors.TextSecondary,
                    textAlign = TextAlign.Center,
                )

                Spacer(modifier = Modifier.height(18.dp))

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = WaterColors.BgMid.copy(alpha = 0.8f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 14.dp, horizontal = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = stringResource(R.string.win_moves_label),
                            style = MaterialTheme.typography.labelMedium,
                            color = WaterColors.TextMuted,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.game_moves_count, moves),
                            style = MaterialTheme.typography.displayMedium,
                            color = WaterColors.AccentCyan,
                        )
                        if (isNewRecord) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = stringResource(R.string.win_new_record),
                                style = MaterialTheme.typography.labelLarge,
                                color = WaterColors.AccentGold,
                                fontWeight = FontWeight.Bold,
                            )
                        } else if (bestMoves != null) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = stringResource(R.string.win_best_label, bestMoves),
                                style = MaterialTheme.typography.labelMedium,
                                color = WaterColors.TextSecondary,
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(22.dp))

                if (hasNextLevel) {
                    Button(
                        onClick = onNextLevel,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("win_next_level_button"),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = WaterColors.AccentCyan,
                            contentColor = Color(0xFF031929),
                        ),
                    ) {
                        Text(
                            text = stringResource(R.string.win_next_level),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = onReplay,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("win_replay_button"),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Replay,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.win_replay),
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                    OutlinedButton(
                        onClick = onMenu,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("win_menu_button"),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Home,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.win_menu),
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                }
            }
        }
    }
}
