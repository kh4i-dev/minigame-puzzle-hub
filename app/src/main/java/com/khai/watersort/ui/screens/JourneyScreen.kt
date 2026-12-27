package com.khai.watersort.ui.screens

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.khai.watersort.R
import com.khai.watersort.data.PlayerProgress
import com.khai.watersort.games.Stars
import com.khai.watersort.games.journey.Journey
import com.khai.watersort.games.journey.JourneyLevel
import com.khai.watersort.ui.components.LabBackground
import com.khai.watersort.ui.games.gameAccent
import com.khai.watersort.ui.games.gameName
import com.khai.watersort.ui.theme.WaterColors

/** Bản đồ Hành trình: 10 chương, mỗi chương 5 nút màn; màn nên chơi tiếp nhấp nháy nhẹ. */
@Composable
fun JourneyScreen(
    progress: PlayerProgress,
    onBack: () -> Unit,
    onLevelClick: (Int) -> Unit,
) {
    val stars = progress.journeyStars
    val next = Journey.nextLevelToPlay(stars)
    val nextLevel = Journey.level(next)
    val listState = rememberLazyListState()
    LaunchedEffect(Unit) { listState.scrollToItem((nextLevel.chapter - 1).coerceAtLeast(0)) }
    val pulse by rememberInfiniteTransition(label = "journey_pulse").animateFloat(
        initialValue = 1f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(tween(700), RepeatMode.Reverse),
        label = "journey_pulse_scale",
    )

    LabBackground {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(modifier = Modifier.widthIn(max = 560.dp).fillMaxSize()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("journey_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.cd_back), tint = WaterColors.TextPrimary)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.journey_title),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = WaterColors.TextPrimary,
                        )
                        Text(
                            text = stringResource(R.string.journey_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = WaterColors.TextSecondary,
                        )
                    }
                }

                Button(
                    onClick = { onLevelClick(next) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .height(54.dp)
                        .testTag("journey_continue_button"),
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = WaterColors.AccentCyan, contentColor = Color(0xFF031929)),
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(
                            R.string.journey_continue,
                            stringResource(R.string.journey_level_short, nextLevel.chapter, nextLevel.slot + 1),
                        ),
                        fontWeight = FontWeight.Bold,
                    )
                }

                LazyColumn(
                    state = listState,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
                ) {
                    items((1..Journey.CHAPTERS).toList()) { chapter ->
                        ChapterCard(
                            chapter = chapter,
                            stars = stars,
                            nextIndex = next,
                            pulse = pulse,
                            onLevelClick = onLevelClick,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChapterCard(
    chapter: Int,
    stars: Map<Int, Int>,
    nextIndex: Int,
    pulse: Float,
    onLevelClick: (Int) -> Unit,
) {
    val unlocked = Journey.isChapterUnlocked(chapter, stars)
    val earned = Journey.chapterStars(chapter, stars)
    val max = Journey.LEVELS_PER_CHAPTER * Stars.MAX
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = WaterColors.GlassSurface.copy(alpha = if (unlocked) 0.9f else 0.5f),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, WaterColors.GlassBorder, RoundedCornerShape(22.dp))
            .testTag("journey_chapter_$chapter"),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.journey_chapter, chapter),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (unlocked) WaterColors.TextPrimary else WaterColors.TextMuted,
                    modifier = Modifier.weight(1f),
                )
                if (!unlocked) Icon(Icons.Rounded.Lock, contentDescription = null, tint = WaterColors.TextMuted, modifier = Modifier.size(18.dp))
                Icon(Icons.Rounded.Star, contentDescription = null, tint = WaterColors.AccentGold, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text(
                    text = stringResource(R.string.journey_chapter_stars, earned, max),
                    style = MaterialTheme.typography.labelMedium,
                    color = WaterColors.AccentGold,
                )
            }
            if (!unlocked) {
                Text(
                    text = stringResource(R.string.journey_chapter_locked, Journey.STARS_TO_UNLOCK_NEXT),
                    style = MaterialTheme.typography.bodySmall,
                    color = WaterColors.TextMuted,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                for (level in Journey.chapterLevels(chapter)) {
                    LevelNode(
                        level = level,
                        stars = stars[level.index] ?: 0,
                        unlocked = Journey.isLevelUnlocked(level.index, stars),
                        isNext = level.index == nextIndex,
                        pulse = pulse,
                        onClick = { onLevelClick(level.index) },
                    )
                }
            }
        }
    }
}

@Composable
private fun LevelNode(
    level: JourneyLevel,
    stars: Int,
    unlocked: Boolean,
    isNext: Boolean,
    pulse: Float,
    onClick: () -> Unit,
) {
    val accent = gameAccent(level.stages.first().game)
    val second = level.stages.getOrNull(1)?.let { gameAccent(it.game) } ?: accent
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.width(60.dp),
    ) {
        Box(
            modifier = Modifier
                .size(52.dp)
                .scale(if (isNext) pulse else 1f)
                .background(
                    if (unlocked) Brush.linearGradient(listOf(accent.copy(alpha = 0.9f), second.copy(alpha = 0.6f)))
                    else Brush.linearGradient(listOf(Color(0x33FFFFFF), Color(0x1AFFFFFF))),
                    CircleShape,
                )
                .border(if (isNext) 2.dp else 1.dp, if (isNext) Color.White else WaterColors.GlassBorder, CircleShape)
                .clickable(enabled = unlocked, onClick = onClick)
                .testTag("journey_level_${level.index}"),
            contentAlignment = Alignment.Center,
        ) {
            if (unlocked) {
                Text(
                    text = "${level.slot + 1}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFF06101D),
                )
            } else {
                Icon(Icons.Rounded.Lock, contentDescription = null, tint = WaterColors.TextMuted, modifier = Modifier.size(18.dp))
            }
        }
        Spacer(Modifier.height(4.dp))
        Row {
            for (k in 1..Stars.MAX) {
                Icon(
                    Icons.Rounded.Star,
                    contentDescription = null,
                    tint = if (k <= stars) WaterColors.AccentGold else WaterColors.TextMuted.copy(alpha = 0.35f),
                    modifier = Modifier.size(12.dp),
                )
            }
        }
        Text(
            text = if (level.isChain) stringResource(R.string.journey_chain) else gameName(level.stages.first().game),
            style = MaterialTheme.typography.labelSmall,
            color = WaterColors.TextSecondary,
            textAlign = TextAlign.Center,
            maxLines = 1,
        )
    }
}
