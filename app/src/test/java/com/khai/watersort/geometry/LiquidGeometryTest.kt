package com.khai.watersort.geometry

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.abs

class LiquidGeometryTest {
    // Lòng ống rộng 40, từ y = 0 tới y = 160, đáy tròn bán kính 20.
    private val poly = LiquidGeometry.capsule(left = 0f, top = 0f, right = 40f, bottom = 160f, segments = 64)
    private val cavity = TubeCavity(poly, liquidBottomY = 160f, layerHeight = 35f)
    private val pivot = Vec(44f, -4f) // mép miệng ống bên phải (phía ngoài)
    private val spill = Vec(40f, 0f) // góc trong của miệng ống bên phải

    @Test
    fun capsuleArea_matchesRectanglePlusHalfCircle() {
        val expected = 40f * 140f + (PI * 20 * 20 / 2).toFloat()
        assertEquals(expected, LiquidGeometry.area(poly), expected * 0.002f)
    }

    @Test
    fun rotation_preservesArea() {
        val rotated = LiquidGeometry.rotate(poly, pivot, 63f)
        assertEquals(LiquidGeometry.area(poly), LiquidGeometry.area(rotated), 0.5f)
    }

    @Test
    fun levelForArea_isInverseOfAreaBelow() {
        val rotated = LiquidGeometry.rotate(poly, pivot, 40f)
        val target = 2500f
        val level = LiquidGeometry.levelForArea(rotated, target)
        assertEquals(target, LiquidGeometry.areaBelow(rotated, level), 1f)
    }

    @Test
    fun uprightLevels_matchStraightLayerLines() {
        // Khi không nghiêng, mặt lớp thứ 3 phải ở đúng y = 160 - 3 * 35.
        val levels = cavity.surfaceLevels(listOf(1f, 1f, 1f), pivot, 0f)
        assertEquals(160f - 3 * 35f, levels[3], 0.05f)
    }

    @Test
    fun tiltedLiquid_keepsSameAmountOfWater() {
        val layers = listOf(1f, 1f, 0.5f)
        val levels = cavity.surfaceLevels(layers, pivot, 55f)
        val rotated = LiquidGeometry.rotate(poly, pivot, 55f)
        assertEquals(cavity.areaForLayers(2.5f), LiquidGeometry.areaBelow(rotated, levels.last()), 1f)
        // Các mặt phân cách phải xếp từ dưới lên (y giảm dần).
        for (i in 1 until levels.size) assertTrue(levels[i] < levels[i - 1])
    }

    @Test
    fun pourAngle_growsAsTubeEmpties() {
        val full = cavity.pourAngle(4f, pivot, spill, clockwise = true)
        val half = cavity.pourAngle(2f, pivot, spill, clockwise = true)
        val little = cavity.pourAngle(0.5f, pivot, spill, clockwise = true)
        assertTrue("đầy: $full, nửa: $half, ít: $little", full < half && half < little)
        // Nghiêng sang trái cho góc đối xứng (âm).
        val leftPivot = Vec(-4f, -4f)
        val leftSpill = Vec(0f, 0f)
        assertEquals(-half, cavity.pourAngle(2f, leftPivot, leftSpill, clockwise = false), 0.5f)
    }

    @Test
    fun pourAngle_liquidSurfaceTouchesSpillCorner() {
        val deg = cavity.pourAngle(3f, pivot, spill, clockwise = true)
        val rotated = LiquidGeometry.rotate(poly, pivot, deg)
        val corner = LiquidGeometry.rotate(spill, pivot, deg)
        val level = LiquidGeometry.levelForArea(rotated, cavity.areaForLayers(3f))
        assertTrue("mặt nước $level, mép ${corner.y}", abs(level - corner.y) < 1.5f)
    }
}
