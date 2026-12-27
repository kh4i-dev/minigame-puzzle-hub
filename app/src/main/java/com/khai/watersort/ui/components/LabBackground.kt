package com.khai.watersort.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.khai.watersort.ui.theme.WaterColors

/**
 * Full-screen dark midnight gradient background with soft ambient light pools
 * drawn purely with Compose Canvas so glass tubes stand out with depth.
 */
@Composable
fun LabBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        WaterColors.BgTop,
                        WaterColors.BgMid,
                        WaterColors.BgBottom,
                    )
                )
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Soft cyan atmospheric pool near upper center
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        WaterColors.AmbientGlowCyan.copy(alpha = 0.14f),
                        Color.Transparent,
                    ),
                    center = Offset(w * 0.5f, h * 0.18f),
                    radius = w * 0.72f,
                ),
                center = Offset(w * 0.5f, h * 0.18f),
                radius = w * 0.72f,
            )

            // Soft indigo glow near lower left
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        WaterColors.AmbientGlowIndigo.copy(alpha = 0.12f),
                        Color.Transparent,
                    ),
                    center = Offset(w * 0.12f, h * 0.78f),
                    radius = w * 0.6f,
                ),
                center = Offset(w * 0.12f, h * 0.78f),
                radius = w * 0.6f,
            )

            // Faint teal rim glow near bottom right
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        WaterColors.AccentMint.copy(alpha = 0.10f),
                        Color.Transparent,
                    ),
                    center = Offset(w * 0.88f, h * 0.62f),
                    radius = w * 0.52f,
                ),
                center = Offset(w * 0.88f, h * 0.62f),
                radius = w * 0.52f,
            )

            // Subtle laboratory shelf reflection ovals
            drawOval(
                color = Color.White.copy(alpha = 0.025f),
                topLeft = Offset(w * 0.08f, h * 0.86f),
                size = androidx.compose.ui.geometry.Size(w * 0.84f, h * 0.06f),
            )
        }
        content()
    }
}
