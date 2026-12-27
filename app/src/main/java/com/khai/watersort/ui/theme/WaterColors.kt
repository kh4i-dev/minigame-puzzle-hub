package com.khai.watersort.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * Color-blind-friendly palette for the 10 liquid colors in Water Sort 3D.
 * Each liquid has a lighter top highlight, vibrant midtone, deeper bottom shade,
 * and crisp meniscus rim line to reinforce fake 3D depth.
 */
data class LiquidPalette(
    val id: Int,
    val nameVi: String,
    val top: Color,
    val mid: Color,
    val bottom: Color,
    val rim: Color,
)

object WaterColors {
    // Deep midnight laboratory gradient background
    val BgTop = Color(0xFF06101D)
    val BgMid = Color(0xFF0C1D33)
    val BgBottom = Color(0xFF09243A)
    val AmbientGlowCyan = Color(0xFF22D3EE)
    val AmbientGlowIndigo = Color(0xFF6366F1)

    // UI Surface & Glass Tokens
    val GlassSurface = Color(0xFF132944)
    val GlassSurfaceStrong = Color(0xFF193558)
    val GlassBorder = Color(0x38CBE7FF)
    val TextPrimary = Color(0xFFF1F7FF)
    val TextSecondary = Color(0xFFA9C2DB)
    val TextMuted = Color(0xFF6E8BA8)
    val AccentCyan = Color(0xFF38BDF8)
    val AccentMint = Color(0xFF2DD4BF)
    val AccentGold = Color(0xFFFBBF24)
    val AccentCoral = Color(0xFFFB7185)
    val SuccessGreen = Color(0xFF34D399)

    val liquids: List<LiquidPalette> = listOf(
        // 0: Đỏ san hô (Crimson Red)
        LiquidPalette(
            id = 0,
            nameVi = "Đỏ",
            top = Color(0xFFFF7A7A),
            mid = Color(0xFFE53935),
            bottom = Color(0xFF991B1B),
            rim = Color(0xFFFFB4B4),
        ),
        // 1: Xanh dương đậm (Cobalt Blue)
        LiquidPalette(
            id = 1,
            nameVi = "Xanh dương",
            top = Color(0xFF60A5FA),
            mid = Color(0xFF1D4ED8),
            bottom = Color(0xFF1E3A8A),
            rim = Color(0xFFBFDBFE),
        ),
        // 2: Vàng chanh (Bright Lemon Yellow)
        LiquidPalette(
            id = 2,
            nameVi = "Vàng",
            top = Color(0xFFFEF08A),
            mid = Color(0xFFEAB308),
            bottom = Color(0xFFA16207),
            rim = Color(0xFFFEF9C3),
        ),
        // 3: Xanh ngọc lục bảo (Emerald Teal - Okabe-Ito bluish green)
        LiquidPalette(
            id = 3,
            nameVi = "Xanh ngọc",
            top = Color(0xFF5EEAD4),
            mid = Color(0xFF0D9488),
            bottom = Color(0xFF115E59),
            rim = Color(0xFFCCFBF1),
        ),
        // 4: Cam rực (Vivid Orange)
        LiquidPalette(
            id = 4,
            nameVi = "Cam",
            top = Color(0xFFFDBA74),
            mid = Color(0xFFEA580C),
            bottom = Color(0xFF9A3412),
            rim = Color(0xFFFFEDD5),
        ),
        // 5: Tím oải hương (Royal Violet)
        LiquidPalette(
            id = 5,
            nameVi = "Tím",
            top = Color(0xFFD8B4FE),
            mid = Color(0xFF9333EA),
            bottom = Color(0xFF581C87),
            rim = Color(0xFFF3E8FF),
        ),
        // 6: Hồng cánh sen (Rose Magenta)
        LiquidPalette(
            id = 6,
            nameVi = "Hồng",
            top = Color(0xFFF9A8D4),
            mid = Color(0xFFDB2777),
            bottom = Color(0xFF831843),
            rim = Color(0xFFFCE7F3),
        ),
        // 7: Xanh băng (Bright Aqua Cyan)
        LiquidPalette(
            id = 7,
            nameVi = "Xanh băng",
            top = Color(0xFFA5F3FC),
            mid = Color(0xFF06B6D4),
            bottom = Color(0xFF155E75),
            rim = Color(0xFFCFFAFE),
        ),
        // 8: Xanh cốm (Fresh Lime)
        LiquidPalette(
            id = 8,
            nameVi = "Xanh cốm",
            top = Color(0xFFBEF264),
            mid = Color(0xFF65A30D),
            bottom = Color(0xFF365314),
            rim = Color(0xFFECFCCB),
        ),
        // 9: Bạc ngọc trai (Pearl Silver)
        LiquidPalette(
            id = 9,
            nameVi = "Bạc",
            top = Color(0xFFF8FAFC),
            mid = Color(0xFFCBD5E1),
            bottom = Color(0xFF64748B),
            rim = Color(0xFFFFFFFF),
        ),
    )

    fun liquid(colorId: Int): LiquidPalette =
        liquids.getOrElse(colorId) { liquids.first() }
}
