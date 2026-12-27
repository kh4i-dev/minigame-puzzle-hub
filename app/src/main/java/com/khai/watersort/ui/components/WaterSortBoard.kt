package com.khai.watersort.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import kotlinx.coroutines.launch
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.mutableStateOf
import androidx.compose.animation.core.spring
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.khai.watersort.R
import com.khai.watersort.logic.Tube
import com.khai.watersort.ui.theme.WaterColors
import com.khai.watersort.viewmodel.ActivePourAnimation
import com.khai.watersort.viewmodel.ShakeAnimation
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Interactive Water Sort 3D game board rendered entirely with Compose Canvas.
 * Dynamically arranges tubes into 1 or 2 centered rows fitting any portrait screen.
 */
@Composable
fun WaterSortBoard(
    tubes: List<Tube>,
    selectedTubeIndex: Int?,
    activePour: ActivePourAnimation?,
    shake: ShakeAnimation?,
    onTubeClick: (Int) -> Unit,
    onPourFinished: (Long) -> Unit,
    onShakeFinished: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current

    // Sóng sánh (slosh): mặt nước nghiêng qua lại với biên độ giảm dần, như nước thật sau khi bị rung.
    val sloshScope = rememberCoroutineScope()
    val slosh = remember { Animatable(1f) }
    var sloshTubes by remember { mutableStateOf(emptySet<Int>()) }
    var sloshAmplitude by remember { mutableStateOf(0f) }
    LaunchedEffect(selectedTubeIndex) {
        val picked = selectedTubeIndex ?: return@LaunchedEffect
        sloshTubes = setOf(picked)
        sloshAmplitude = 5f
        slosh.snapTo(0f)
        slosh.animateTo(1f, tween(durationMillis = 800, easing = LinearEasing))
    }

    // Master timeline for the ~900ms pouring sequence
    val pourProgress = remember { Animatable(0f) }
    LaunchedEffect(activePour?.id) {
        val current = activePour ?: run {
            pourProgress.snapTo(0f)
            return@LaunchedEffect
        }
        pourProgress.snapTo(0f)
        pourProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 900, easing = LinearEasing),
        )
        // Nước trong ống đích và ống nguồn sóng sánh rồi lặng dần sau khi rót.
        // Chạy trong scope riêng vì onPourFinished đổi activePour -> LaunchedEffect này sẽ bị hủy.
        sloshScope.launch {
            sloshTubes = setOf(current.fromIndex, current.toIndex)
            sloshAmplitude = 11f
            slosh.snapTo(0f)
            slosh.animateTo(1f, tween(durationMillis = 1100, easing = LinearEasing))
        }
        onPourFinished(current.id)
    }

    // Master timeline for invalid-pour horizontal shake (~340ms)
    val shakeProgress = remember { Animatable(0f) }
    LaunchedEffect(shake?.id) {
        val current = shake ?: run {
            shakeProgress.snapTo(0f)
            return@LaunchedEffect
        }
        shakeProgress.snapTo(0f)
        shakeProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 340, easing = LinearEasing),
        )
        onShakeFinished(current.id)
    }

    // Smooth per-tube lift (~30 dp upward with ease-out when selected)
    val liftTargetPx = with(density) { 30.dp.toPx() }
    val liftFractions = tubes.indices.map { index ->
        val selected = selectedTubeIndex == index && activePour == null
        animateFloatAsState(
            targetValue = if (selected) 1f else 0f,
            // Lò xo hơi nảy: ống bật lên quá một chút rồi dừng, trông có trọng lượng hơn tween đều.
            animationSpec = spring(dampingRatio = 0.55f, stiffness = 380f),
            label = "tube_lift_$index",
        ).value
    }

    BoxWithConstraints(modifier = modifier) {
        val boardW = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val boardH = constraints.maxHeight.toFloat().coerceAtLeast(1f)

        val tubeCount = tubes.size.coerceAtLeast(1)
        val rowCounts = remember(tubeCount) {
            if (tubeCount <= 5) {
                listOf(tubeCount)
            } else {
                val topCount = (tubeCount + 1) / 2
                listOf(topCount, tubeCount - topCount)
            }
        }
        val maxPerRow = rowCounts.maxOrNull() ?: 1
        val numRows = rowCounts.size

        // Leave generous vertical headroom for selection lift and pouring tilt
        val horizontalPaddingPx = with(density) { 18.dp.toPx() }
        val minSpacingPx = with(density) { 12.dp.toPx() }
        val topHeadroomPx = with(density) { if (numRows == 1) 76.dp.toPx() else 64.dp.toPx() }
        val rowGapPx = with(density) { 46.dp.toPx() }
        val bottomPaddingPx = with(density) { 26.dp.toPx() }

        val availW = (boardW - horizontalPaddingPx * 2f).coerceAtLeast(1f)
        val availH = (boardH - topHeadroomPx - bottomPaddingPx - rowGapPx * (numRows - 1)).coerceAtLeast(1f)

        val maxTubeWByWidth = ((availW - minSpacingPx * (maxPerRow - 1)) / maxPerRow).coerceAtLeast(36f)
        val maxTubeHByHeight = (availH / numRows).coerceAtLeast(100f)

        // Sleek test-tube ratio ~ 1 : 3.1
        val aspectRatio = 3.1f
        val idealWFromHeight = maxTubeHByHeight / aspectRatio
        val maxTubeCapPx = with(density) { 64.dp.toPx() }
        val tubeWidth = minOf(maxTubeWByWidth, idealWFromHeight, maxTubeCapPx).coerceAtLeast(32f)
        val tubeHeight = (tubeWidth * aspectRatio).coerceAtMost(maxTubeHByHeight)
        val metrics = TubeMetrics(width = tubeWidth, height = tubeHeight)

        // Compute slot top-left positions for each tube, vertically & horizontally centered
        val totalRowsHeight = numRows * tubeHeight + (numRows - 1) * rowGapPx
        val startY = topHeadroomPx + ((boardH - topHeadroomPx - bottomPaddingPx - totalRowsHeight) * 0.52f).coerceAtLeast(0f)

        val slotOffsets = remember(tubeCount, boardW, boardH, tubeWidth, tubeHeight) {
            val positions = mutableListOf<Offset>()
            var idx = 0
            rowCounts.forEachIndexed { rowIdx, countInRow ->
                val spacing = if (countInRow <= 1) {
                    0f
                } else {
                    minOf(
                        with(density) { 26.dp.toPx() },
                        ((availW - countInRow * tubeWidth) / (countInRow - 1)).coerceAtLeast(minSpacingPx),
                    )
                }
                val rowWidth = countInRow * tubeWidth + (countInRow - 1) * spacing
                val rowStartX = (boardW - rowWidth) / 2f
                val rowY = startY + rowIdx * (tubeHeight + rowGapPx)
                repeat(countInRow) { colIdx ->
                    positions.add(Offset(rowStartX + colIdx * (tubeWidth + spacing), rowY))
                    idx++
                }
            }
            positions
        }

        // Canvas draws all static/shaking tubes first, then the active pouring source tube & stream on top
        Canvas(modifier = Modifier.fillMaxSize()) {
            val p = pourProgress.value
            val s = shakeProgress.value

            // Pour phase breakdown (0..1 -> 900 ms total)
            val travelInEnd = 0.28f
            val tiltInEnd = 0.36f
            val pourEnd = 0.68f
            val tiltOutEnd = 0.76f

            val pourTransfer = if (activePour != null) {
                when {
                    p < tiltInEnd -> 0f
                    p < pourEnd -> ((p - tiltInEnd) / (pourEnd - tiltInEnd)).coerceIn(0f, 1f)
                    else -> 1f
                }
            } else {
                0f
            }

            // 1. Draw all tubes except the actively moving source tube
            tubes.forEachIndexed { index, tube ->
                if (activePour != null && index == activePour.fromIndex) return@forEachIndexed
                val baseOffset = slotOffsets.getOrNull(index) ?: return@forEachIndexed

                val liftY = -liftFractions.getOrElse(index) { 0f } * liftTargetPx
                val shakeX = if (shake != null && shake.tubeIndex == index) {
                    val decay = 1f - s
                    sin(s * PI * 6.0).toFloat() * with(density) { 10.dp.toPx() } * decay
                } else {
                    0f
                }

                val isTarget = activePour != null && index == activePour.toIndex
                val animatedColor = if (isTarget) activePour.color else null
                val animatedAmount = if (isTarget) activePour.amount * pourTransfer else 0f
                val ripple = if (isTarget && p in tiltInEnd..pourEnd) {
                    ((p - tiltInEnd) * 5f) % 1f
                } else {
                    0f
                }

                val sloshDeg = if (index in sloshTubes && slosh.value < 1f && !isTarget) {
                    val t = slosh.value
                    sloshAmplitude * (1f - t) * (1f - t) * sin(t * PI * 6.0).toFloat()
                } else {
                    0f
                }

                translate(left = baseOffset.x + shakeX, top = baseOffset.y + liftY) {
                    drawGlassTube(
                        metrics = metrics,
                        baseLayers = tube.layers,
                        isSelected = selectedTubeIndex == index && activePour == null,
                        isSolvedFull = tube.isSolvedFull && !isTarget,
                        animatedColor = animatedColor,
                        animatedAmount = animatedAmount,
                        showShadow = true,
                        surfaceRipple = ripple,
                        tiltDegrees = sloshDeg,
                        tiltPivot = if (sloshDeg != 0f) Offset(tubeWidth / 2f, tubeHeight / 2f) else null,
                    )
                }
            }

            // 2. Draw active pouring source tube & falling liquid stream on top
            if (activePour != null &&
                activePour.fromIndex in slotOffsets.indices &&
                activePour.toIndex in slotOffsets.indices
            ) {
                val srcSlot = slotOffsets[activePour.fromIndex]
                val dstSlot = slotOffsets[activePour.toIndex]
                val srcTube = tubes[activePour.fromIndex]
                val dstTube = tubes[activePour.toIndex]

                val dstCenterX = dstSlot.x + tubeWidth / 2f
                // Thân ống nguồn ngả về phía còn nhiều chỗ trống trên màn hình:
                // ống đích ở nửa phải -> ống nguồn đứng bên trái, nghiêng sang phải (chiều kim đồng hồ).
                val pourFromLeft = dstCenterX >= boardW / 2f

                val lipPivot = metrics.lipPivot(pourRight = pourFromLeft)
                val targetLipY = dstSlot.y - with(density) { 18.dp.toPx() }
                // Desired top-left position of source tube while hovering so its lip sits dead-center over target opening
                val hoverTopLeft = Offset(
                    x = dstCenterX - lipPivot.x,
                    y = targetLipY - lipPivot.y,
                )

                // Ống nguồn đang được nhấc lên lúc người chơi chọn, nên bắt đầu bay từ vị trí đã nhấc
                // (tránh bị "giật" xuống 30dp), rồi trở về đúng chỗ cũ khi rót xong.
                val liftedSrc = Offset(srcSlot.x, srcSlot.y - liftTargetPx)
                val (curX, curY) = when {
                    p < travelInEnd -> {
                        val f = FastOutSlowInEasing.transform((p / travelInEnd).coerceIn(0f, 1f))
                        liftedSrc.x + (hoverTopLeft.x - liftedSrc.x) * f to
                            liftedSrc.y + (hoverTopLeft.y - liftedSrc.y) * f
                    }
                    p < tiltOutEnd -> hoverTopLeft.x to hoverTopLeft.y
                    else -> {
                        val f = FastOutSlowInEasing.transform(((p - tiltOutEnd) / (1f - tiltOutEnd)).coerceIn(0f, 1f))
                        hoverTopLeft.x + (srcSlot.x - hoverTopLeft.x) * f to
                            hoverTopLeft.y + (srcSlot.y - hoverTopLeft.y) * f
                    }
                }

                // Góc nghiêng thay đổi theo lượng nước: đầy thì nghiêng ít (~50°), gần cạn thì gần 90°,
                // giống rót thật. Trong lúc rót, góc tăng dần khi nước trong ống nguồn vơi đi.
                val remainingBaseCount = (srcTube.size - activePour.amount).coerceAtLeast(0)
                val remainingAnimated = activePour.amount * (1f - pourTransfer)
                val startAngle = metrics.pourAngle(srcTube.size.toFloat(), pourRight = pourFromLeft)
                val endAngle = metrics.pourAngle(remainingBaseCount.toFloat(), pourRight = pourFromLeft)
                val angleDeg = when {
                    p < travelInEnd -> 0f
                    p < tiltInEnd -> startAngle * FastOutSlowInEasing.transform(
                        ((p - travelInEnd) / (tiltInEnd - travelInEnd)).coerceIn(0f, 1f)
                    )
                    p < pourEnd -> metrics.pourAngle(remainingBaseCount + remainingAnimated, pourRight = pourFromLeft)
                    p < tiltOutEnd -> endAngle * (1f - FastOutSlowInEasing.transform(
                        ((p - pourEnd) / (tiltOutEnd - pourEnd)).coerceIn(0f, 1f)
                    ))
                    else -> 0f
                }

                // Draw falling liquid stream right underneath the lip during active pour phase
                if (p in tiltInEnd..pourEnd) {
                    val streamColor = WaterColors.liquid(activePour.color)
                    val streamStartX = dstCenterX
                    val streamStartY = targetLipY + 2f

                    val targetFillUnits = dstTube.size + activePour.amount * pourTransfer
                    val streamEndY = dstSlot.y + metrics.innerBottomY - targetFillUnits * metrics.layerHeight + 2f
                    val streamWidth = (tubeWidth * 0.14f).coerceIn(4f, 9f)

                    // Stream elongates quickly in the first moment and thins slightly as pour finishes
                    val streamIn = ((p - tiltInEnd) / 0.06f).coerceIn(0f, 1f)
                    val streamOut = ((pourEnd - p) / 0.06f).coerceIn(0f, 1f)
                    val activeEndY = streamStartY + (streamEndY - streamStartY) * streamIn
                    val thickness = streamWidth * minOf(streamIn, streamOut).coerceAtLeast(0.35f)

                    drawLine(
                        color = streamColor.mid,
                        start = Offset(streamStartX, streamStartY),
                        end = Offset(streamStartX, activeEndY),
                        strokeWidth = thickness,
                        cap = StrokeCap.Round,
                    )
                    // Giọt bắn tóe ở chỗ dòng nước chạm mặt nước ống đích (quỹ đạo parabol)
                    if (streamIn >= 1f) {
                        val spread = metrics.innerWidth * 0.32f
                        val hop = metrics.layerHeight * 0.55f
                        for (k in 0 until 6) {
                            val t = (((p - tiltInEnd) * 7f) + k / 6f) % 1f
                            val side = if (k % 2 == 0) 1f else -1f
                            val dx = side * spread * t * (0.5f + 0.1f * k)
                            val dy = -4f * hop * t * (1f - t)
                            drawCircle(
                                color = streamColor.rim.copy(alpha = 0.85f * (1f - t)),
                                radius = (thickness * 0.28f) * (1f - 0.5f * t),
                                center = Offset(streamStartX + dx, streamEndY + dy),
                            )
                        }
                    }
                    // Bright inner specular streak inside the falling stream
                    drawLine(
                        color = streamColor.rim.copy(alpha = 0.78f),
                        start = Offset(streamStartX - thickness * 0.18f, streamStartY),
                        end = Offset(streamStartX - thickness * 0.18f, activeEndY - 2f),
                        strokeWidth = (thickness * 0.34f).coerceAtLeast(1.2f),
                        cap = StrokeCap.Round,
                    )
                }

                // Remaining layers in the source tube after draining the moving block
                val remainingBase = srcTube.layers.take(remainingBaseCount)

                translate(left = curX, top = curY) {
                    rotate(degrees = angleDeg, pivot = lipPivot) {
                        drawGlassTube(
                            metrics = metrics,
                            baseLayers = remainingBase,
                            isSelected = false,
                            isSolvedFull = false,
                            animatedColor = activePour.color,
                            animatedAmount = remainingAnimated,
                            showShadow = false,
                            tiltDegrees = angleDeg,
                            tiltPivot = lipPivot,
                        )
                    }
                }
            }
        }

        // Invisible accessible touch targets (>= 48.dp) aligned directly over each tube slot
        val minTouchPx = with(density) { 48.dp.toPx() }
        val hitW = maxOf(tubeWidth + with(density) { 8.dp.toPx() }, minTouchPx)
        val hitH = maxOf(tubeHeight + with(density) { 20.dp.toPx() }, minTouchPx)

        slotOffsets.forEachIndexed { index, offset ->
            val isSelected = selectedTubeIndex == index
            val cd = if (isSelected) {
                stringResource(R.string.cd_selected_tube, index + 1)
            } else {
                stringResource(R.string.cd_tube, index + 1)
            }
            val liftY = if (isSelected && activePour == null) -liftTargetPx else 0f
            val hitLeft = offset.x - (hitW - tubeWidth) / 2f
            val hitTop = offset.y + liftY - with(density) { 10.dp.toPx() }

            Box(
                modifier = Modifier
                    .offset { IntOffset(hitLeft.roundToInt(), hitTop.roundToInt()) }
                    .size(
                        width = with(density) { hitW.toDp() },
                        height = with(density) { hitH.toDp() },
                    )
                    .testTag("tube_$index")
                    .semantics {
                        contentDescription = cd
                    }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = Role.Button,
                        onClick = { onTubeClick(index) },
                    )
            )
        }
    }
}
