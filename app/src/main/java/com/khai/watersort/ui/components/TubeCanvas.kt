package com.khai.watersort.ui.components

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import com.khai.watersort.logic.TUBE_CAPACITY
import com.khai.watersort.ui.theme.WaterColors

/**
 * Shared geometry metrics for drawing a fake-3D glass test tube in local coordinates.
 * Origin (0, 0) corresponds to the top-left of the tube bounding box.
 */
data class TubeMetrics(
    val width: Float,
    val height: Float,
) {
    val lipHeight: Float = (height * 0.058f).coerceAtLeast(8f)
    val lipOverhang: Float = (width * 0.13f).coerceAtLeast(4f)
    val bodyLeft: Float = 0f
    val bodyRight: Float = width
    val bodyTop: Float = lipHeight * 0.72f
    val bodyRadius: Float = width / 2f
    val straightBottomY: Float = height - bodyRadius
    val wallThickness: Float = (width * 0.085f).coerceAtLeast(3f)

    val innerLeft: Float = bodyLeft + wallThickness
    val innerRight: Float = bodyRight - wallThickness
    val innerWidth: Float = innerRight - innerLeft
    val innerRadius: Float = innerWidth / 2f
    val innerBottomY: Float = height - wallThickness
    val innerStraightBottomY: Float = innerBottomY - innerRadius

    // Reserve clean headroom inside the glass above the 4th layer
    val liquidTopY: Float = bodyTop + (height - bodyTop) * 0.17f
    val liquidTotalHeight: Float = (innerBottomY - liquidTopY).coerceAtLeast(1f)
    val layerHeight: Float = liquidTotalHeight / TUBE_CAPACITY.toFloat()

    /**
     * Exact lip corner used as the rotation pivot during the pouring animation.
     */
    fun lipPivot(pourRight: Boolean): Offset = Offset(
        x = if (pourRight) bodyRight + lipOverhang * 0.45f else bodyLeft - lipOverhang * 0.45f,
        y = lipHeight * 0.45f,
    )
}

/**
 * Builds the outer glass silhouette path (straight walls + rounded half-circle bottom).
 */
fun TubeMetrics.outerBodyPath(): Path = Path().apply {
    moveTo(bodyLeft, bodyTop)
    lineTo(bodyRight, bodyTop)
    lineTo(bodyRight, straightBottomY)
    arcTo(
        rect = Rect(bodyLeft, straightBottomY - bodyRadius, bodyRight, height),
        startAngleDegrees = 0f,
        sweepAngleDegrees = 180f,
        forceMoveTo = false,
    )
    close()
}

/**
 * Builds the inner cavity path used to clip stacked liquid layers cleanly.
 */
fun TubeMetrics.innerCavityPath(): Path = Path().apply {
    moveTo(innerLeft, bodyTop + wallThickness * 0.4f)
    lineTo(innerRight, bodyTop + wallThickness * 0.4f)
    lineTo(innerRight, innerStraightBottomY)
    arcTo(
        rect = Rect(
            left = innerLeft,
            top = innerStraightBottomY - innerRadius,
            right = innerRight,
            bottom = innerBottomY,
        ),
        startAngleDegrees = 0f,
        sweepAngleDegrees = 180f,
        forceMoveTo = false,
    )
    close()
}

/**
 * Renders a complete fake-3D glass test tube with stacked liquid layers,
 * vertical gradients, meniscus highlight, glass specular strip, rim, and optional selection glow.
 *
 * @param baseLayers intact layers rendered from bottom (0) to top.
 * @param animatedColor optional color of an extra draining/rising top block.
 * @param animatedAmount fractional layer count (0f..4f) of [animatedColor].
 * @param tiltProgress 0f..1f used to gently indicate liquid tilting sheen during pour.
 */
fun DrawScope.drawGlassTube(
    metrics: TubeMetrics,
    baseLayers: List<Int>,
    isSelected: Boolean = false,
    isSolvedFull: Boolean = false,
    animatedColor: Int? = null,
    animatedAmount: Float = 0f,
    showShadow: Boolean = true,
    selectionGlowAlpha: Float = if (isSelected) 1f else 0f,
    surfaceRipple: Float = 0f,
) {
    val w = metrics.width
    val h = metrics.height

    // 1. Soft elliptical floor shadow directly beneath upright tubes
    if (showShadow) {
        drawOval(
            color = Color.Black.copy(alpha = 0.34f),
            topLeft = Offset(w * 0.08f, h + h * 0.025f),
            size = Size(w * 0.84f, (h * 0.065f).coerceAtLeast(6f)),
        )
    }

    // 2. Luminous halo when selected or completed
    if (selectionGlowAlpha > 0.01f) {
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    WaterColors.AccentCyan.copy(alpha = 0.34f * selectionGlowAlpha),
                    WaterColors.AccentMint.copy(alpha = 0.14f * selectionGlowAlpha),
                )
            ),
            topLeft = Offset(-w * 0.14f, -h * 0.03f),
            size = Size(w * 1.28f, h * 1.08f),
            cornerRadius = CornerRadius(w * 0.64f, w * 0.64f),
        )
    } else if (isSolvedFull) {
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    WaterColors.SuccessGreen.copy(alpha = 0.22f),
                    Color.Transparent,
                )
            ),
            topLeft = Offset(-w * 0.10f, -h * 0.02f),
            size = Size(w * 1.20f, h * 1.05f),
            cornerRadius = CornerRadius(w * 0.60f, w * 0.60f),
        )
    }

    val outerPath = metrics.outerBodyPath()
    val innerPath = metrics.innerCavityPath()

    // 3. Semi-transparent glass back fill
    drawPath(
        path = outerPath,
        brush = Brush.horizontalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.15f),
                Color.White.copy(alpha = 0.05f),
                Color.White.copy(alpha = 0.03f),
                Color(0xFF020617).copy(alpha = 0.26f),
            ),
            startX = 0f,
            endX = w,
        ),
    )

    // 4. Stacked liquid layers clipped neatly to the inner cavity
    clipPath(innerPath) {
        val totalAnimated = if (animatedColor != null && animatedAmount > 0.005f) animatedAmount else 0f
        val totalHeightUnits = baseLayers.size + totalAnimated

        // Draw each intact layer from bottom to top
        baseLayers.forEachIndexed { index, colorId ->
            val palette = WaterColors.liquid(colorId)
            val bottomY = metrics.innerBottomY - index * metrics.layerHeight
            val topY = metrics.innerBottomY - (index + 1) * metrics.layerHeight
            val drawTopY = topY - 0.8f // Tiny overlap prevents hairline seams
            val layerRectHeight = (bottomY - drawTopY).coerceAtLeast(1f)

            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(palette.top, palette.mid, palette.bottom),
                    startY = drawTopY,
                    endY = bottomY,
                ),
                topLeft = Offset(metrics.innerLeft, drawTopY),
                size = Size(metrics.innerWidth, layerRectHeight),
            )

            // Thin lighter separator/meniscus line at top of each layer
            drawLine(
                color = palette.rim.copy(alpha = if (index == baseLayers.lastIndex && totalAnimated <= 0.005f) 0.82f else 0.36f),
                start = Offset(metrics.innerLeft, topY + 1f),
                end = Offset(metrics.innerRight, topY + 1f),
                strokeWidth = if (index == baseLayers.lastIndex && totalAnimated <= 0.005f) 2.2f else 1.4f,
            )
        }

        // Draw animated pouring/draining block on top of base layers
        if (animatedColor != null && totalAnimated > 0.005f) {
            val palette = WaterColors.liquid(animatedColor)
            val bottomY = metrics.innerBottomY - baseLayers.size * metrics.layerHeight + 0.8f
            val topY = metrics.innerBottomY - totalHeightUnits * metrics.layerHeight
            val heightPx = (bottomY - topY).coerceAtLeast(1f)

            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(palette.top, palette.mid, palette.bottom),
                    startY = topY,
                    endY = bottomY,
                ),
                topLeft = Offset(metrics.innerLeft, topY),
                size = Size(metrics.innerWidth, heightPx),
            )
        }

        // Topmost 3D liquid meniscus ellipse + optional pour ripple
        if (totalHeightUnits > 0.01f) {
            val topColorId = if (totalAnimated > 0.005f && animatedColor != null) animatedColor else baseLayers.last()
            val topPalette = WaterColors.liquid(topColorId)
            val surfaceY = metrics.innerBottomY - totalHeightUnits * metrics.layerHeight
            val meniscusH = (metrics.innerWidth * 0.22f).coerceIn(5f, 12f)

            drawOval(
                color = topPalette.rim.copy(alpha = 0.72f),
                topLeft = Offset(metrics.innerLeft, surfaceY - meniscusH * 0.5f),
                size = Size(metrics.innerWidth, meniscusH),
            )
            if (surfaceRipple > 0.01f) {
                val rippleW = metrics.innerWidth * (0.35f + 0.5f * surfaceRipple)
                drawOval(
                    color = Color.White.copy(alpha = 0.55f * (1f - surfaceRipple)),
                    topLeft = Offset(w / 2f - rippleW / 2f, surfaceY - meniscusH * 0.4f),
                    size = Size(rippleW, meniscusH * 0.8f),
                    style = Stroke(width = 1.6f),
                )
            }
        }

        // Subtle inner left reflection running over the liquid for realistic glass depth
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.16f),
                    Color.White.copy(alpha = 0.08f),
                )
            ),
            topLeft = Offset(metrics.innerLeft + metrics.innerWidth * 0.09f, metrics.bodyTop),
            size = Size(metrics.innerWidth * 0.14f, metrics.innerBottomY - metrics.bodyTop),
        )
    }

    // 5. Glass edge shadow on the right (fake 3D curvature)
    drawLine(
        color = Color(0xFF020617).copy(alpha = 0.35f),
        start = Offset(w * 0.87f, metrics.bodyTop + 6f),
        end = Offset(w * 0.87f, metrics.straightBottomY - 2f),
        strokeWidth = (w * 0.09f).coerceAtLeast(3f),
        cap = StrokeCap.Round,
    )

    // 6. Crisp vertical white glass highlight strip on the left
    drawLine(
        color = Color.White.copy(alpha = 0.58f),
        start = Offset(w * 0.18f, metrics.bodyTop + 8f),
        end = Offset(w * 0.18f, metrics.straightBottomY - 4f),
        strokeWidth = (w * 0.068f).coerceAtLeast(2.2f),
        cap = StrokeCap.Round,
    )
    // Tiny secondary specular dot near bottom-left curve
    drawCircle(
        color = Color.White.copy(alpha = 0.44f),
        radius = (w * 0.042f).coerceAtLeast(1.8f),
        center = Offset(w * 0.25f, metrics.straightBottomY + metrics.bodyRadius * 0.45f),
    )

    // 7. Outer glass rim outline
    drawPath(
        path = outerPath,
        color = when {
            isSelected -> WaterColors.AccentCyan.copy(alpha = 0.96f)
            isSolvedFull -> WaterColors.SuccessGreen.copy(alpha = 0.90f)
            else -> Color(0xFFD8F0FF).copy(alpha = 0.62f)
        },
        style = Stroke(width = if (isSelected) 3.4f else 2.2f),
    )

    // 8. Slightly wider flared 3D lip at the top
    val lipRectLeft = -metrics.lipOverhang
    val lipRectWidth = w + metrics.lipOverhang * 2f
    drawRoundRect(
        brush = Brush.horizontalGradient(
            colors = listOf(
                Color(0xFFFFFFFF).copy(alpha = 0.56f),
                Color(0xFFCBEAFF).copy(alpha = 0.28f),
                Color(0xFFE0F2FE).copy(alpha = 0.42f),
                Color(0xFF0F172A).copy(alpha = 0.24f),
            ),
            startX = lipRectLeft,
            endX = lipRectLeft + lipRectWidth,
        ),
        topLeft = Offset(lipRectLeft, 0f),
        size = Size(lipRectWidth, metrics.lipHeight),
        cornerRadius = CornerRadius(metrics.lipHeight * 0.5f, metrics.lipHeight * 0.5f),
    )
    drawRoundRect(
        color = when {
            isSelected -> WaterColors.AccentCyan
            isSolvedFull -> WaterColors.SuccessGreen.copy(alpha = 0.92f)
            else -> Color(0xFFEAF7FF).copy(alpha = 0.78f)
        },
        topLeft = Offset(lipRectLeft, 0f),
        size = Size(lipRectWidth, metrics.lipHeight),
        cornerRadius = CornerRadius(metrics.lipHeight * 0.5f, metrics.lipHeight * 0.5f),
        style = Stroke(width = if (isSelected) 2.6f else 1.8f),
    )
    // Bright top rim glint
    drawLine(
        color = Color.White.copy(alpha = 0.72f),
        start = Offset(lipRectLeft + metrics.lipHeight * 0.4f, metrics.lipHeight * 0.24f),
        end = Offset(lipRectLeft + lipRectWidth * 0.42f, metrics.lipHeight * 0.24f),
        strokeWidth = 1.6f,
        cap = StrokeCap.Round,
    )

    // 9. Small sparkling indicator above solved full tubes
    if (isSolvedFull) {
        val starCenter = Offset(w / 2f, -h * 0.085f)
        val arm = (w * 0.14f).coerceAtLeast(6f)
        drawCircle(
            color = WaterColors.SuccessGreen.copy(alpha = 0.28f),
            radius = arm * 1.15f,
            center = starCenter,
        )
        drawLine(
            color = WaterColors.SuccessGreen,
            start = Offset(starCenter.x - arm, starCenter.y),
            end = Offset(starCenter.x + arm, starCenter.y),
            strokeWidth = 2.6f,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = WaterColors.SuccessGreen,
            start = Offset(starCenter.x, starCenter.y - arm),
            end = Offset(starCenter.x, starCenter.y + arm),
            strokeWidth = 2.6f,
            cap = StrokeCap.Round,
        )
    }
}
