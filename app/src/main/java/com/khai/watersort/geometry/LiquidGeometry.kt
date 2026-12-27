package com.khai.watersort.geometry

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Hình học thuần Kotlin (không import Android) cho hiệu ứng nghiêng ống:
 * khi ống nghiêng, mặt nước phải luôn NẰM NGANG (theo trọng lực) chứ không
 * xoay theo ống. Ta mô tả lòng ống bằng một đa giác, xoay đa giác đó, rồi tìm
 * độ cao mặt nước sao cho diện tích nước (thể tích 2D) giữ nguyên.
 *
 * Hệ tọa độ giống Canvas: trục y hướng xuống, góc dương = xoay theo chiều kim đồng hồ.
 */
data class Vec(val x: Float, val y: Float)

object LiquidGeometry {

    /**
     * Đa giác lòng ống: hai thành thẳng đứng + đáy nửa hình tròn.
     * Đi theo thứ tự: góc trên trái -> góc trên phải -> xuống thành phải -> vòng đáy -> lên thành trái.
     */
    fun capsule(
        left: Float,
        top: Float,
        right: Float,
        bottom: Float,
        segments: Int = 24,
    ): List<Vec> {
        val radius = (right - left) / 2f
        val cx = left + radius
        val arcCenterY = bottom - radius
        val points = ArrayList<Vec>(segments + 3)
        points.add(Vec(left, top))
        points.add(Vec(right, top))
        for (i in 0..segments) {
            val a = PI * i / segments // 0 = bên phải, PI/2 = đáy, PI = bên trái
            points.add(Vec(cx + radius * cos(a).toFloat(), arcCenterY + radius * sin(a).toFloat()))
        }
        return points
    }

    /** Xoay [points] quanh [pivot] một góc [degrees] (dương = chiều kim đồng hồ trên màn hình). */
    fun rotate(points: List<Vec>, pivot: Vec, degrees: Float): List<Vec> {
        if (degrees == 0f) return points
        val rad = degrees * PI / 180.0
        val c = cos(rad).toFloat()
        val s = sin(rad).toFloat()
        return points.map { p ->
            val dx = p.x - pivot.x
            val dy = p.y - pivot.y
            Vec(pivot.x + dx * c - dy * s, pivot.y + dx * s + dy * c)
        }
    }

    fun rotate(point: Vec, pivot: Vec, degrees: Float): Vec = rotate(listOf(point), pivot, degrees)[0]

    /** Diện tích đa giác (công thức dây giày - shoelace). */
    fun area(points: List<Vec>): Float {
        if (points.size < 3) return 0f
        var sum = 0.0
        for (i in points.indices) {
            val a = points[i]
            val b = points[(i + 1) % points.size]
            sum += a.x.toDouble() * b.y - b.x.toDouble() * a.y
        }
        return abs(sum / 2.0).toFloat()
    }

    /**
     * Phần đa giác nằm DƯỚI đường ngang y = [level] (tức các điểm có y >= level),
     * cắt bằng thuật toán Sutherland–Hodgman với một nửa mặt phẳng.
     */
    fun clipBelow(points: List<Vec>, level: Float): List<Vec> {
        val out = ArrayList<Vec>(points.size + 2)
        for (i in points.indices) {
            val cur = points[i]
            val prev = points[(i + points.size - 1) % points.size]
            val curIn = cur.y >= level
            val prevIn = prev.y >= level
            if (curIn != prevIn) {
                val t = (level - prev.y) / (cur.y - prev.y)
                out.add(Vec(prev.x + (cur.x - prev.x) * t, level))
            }
            if (curIn) out.add(cur)
        }
        return out
    }

    fun areaBelow(points: List<Vec>, level: Float): Float = area(clipBelow(points, level))

    /**
     * Tìm độ cao mặt nước (giá trị y) sao cho phần đa giác bên dưới có diện tích [targetArea].
     * Dùng chia đôi (binary search) vì diện tích giảm dần khi mặt nước đi lên.
     */
    fun levelForArea(points: List<Vec>, targetArea: Float): Float {
        val minY = points.minOf { it.y }
        val maxY = points.maxOf { it.y }
        if (targetArea <= 0f) return maxY
        var lo = minY // diện tích lớn nhất
        var hi = maxY // diện tích 0
        repeat(40) {
            val mid = (lo + hi) / 2f
            if (areaBelow(points, mid) > targetArea) lo = mid else hi = mid
        }
        return (lo + hi) / 2f
    }
}

/**
 * Lòng một ống nghiệm cụ thể, cùng với cách quy đổi "số lớp nước" sang diện tích.
 * Khi ống đứng thẳng, n lớp nước chiếm phần lòng ống dưới đường y = bottomY - n * layerHeight,
 * đúng như cách vẽ ống đứng, nên khi góc nghiêng = 0 hình vẽ khớp hoàn toàn.
 */
class TubeCavity(
    val polygon: List<Vec>,
    private val liquidBottomY: Float,
    private val layerHeight: Float,
) {
    private val top: Float = polygon.minOf { it.y }

    /** Diện tích tương ứng với [layers] lớp nước (có thể là số lẻ khi đang rót). */
    fun areaForLayers(layers: Float): Float {
        if (layers <= 0f) return 0f
        val level = (liquidBottomY - layers * layerHeight).coerceAtLeast(top)
        return LiquidGeometry.areaBelow(polygon, level)
    }

    /**
     * Độ cao các mặt phân cách khi ống nghiêng [degrees] quanh [pivot].
     * [layerUnits] là độ dày từng lớp tính từ đáy (thường 1f, lớp đang chảy có thể < 1f).
     * Trả về danh sách y: phần tử 0 là đáy nước, phần tử k là mặt trên của lớp k-1.
     */
    fun surfaceLevels(layerUnits: List<Float>, pivot: Vec, degrees: Float): List<Float> {
        val rotated = LiquidGeometry.rotate(polygon, pivot, degrees)
        val levels = ArrayList<Float>(layerUnits.size + 1)
        levels.add(rotated.maxOf { it.y })
        var cumulative = 0f
        for (units in layerUnits) {
            cumulative += units
            levels.add(LiquidGeometry.levelForArea(rotated, areaForLayers(cumulative)))
        }
        return levels
    }

    /**
     * Góc nghiêng nhỏ nhất để [layers] lớp nước vừa chạm tới [spillCorner] (mép miệng ống phía rót).
     * Ống càng ít nước thì phải nghiêng càng nhiều, giống rót thật.
     * [clockwise] = true khi rót sang phải.
     */
    fun pourAngle(
        layers: Float,
        pivot: Vec,
        spillCorner: Vec,
        clockwise: Boolean,
        minDegrees: Float = 25f,
        maxDegrees: Float = 100f,
    ): Float {
        val targetArea = areaForLayers(layers)
        if (targetArea <= 0f) return if (clockwise) maxDegrees else -maxDegrees
        val sign = if (clockwise) 1f else -1f
        fun reachesCorner(deg: Float): Boolean {
            val rotated = LiquidGeometry.rotate(polygon, pivot, sign * deg)
            val corner = LiquidGeometry.rotate(spillCorner, pivot, sign * deg)
            return LiquidGeometry.levelForArea(rotated, targetArea) <= corner.y
        }
        if (reachesCorner(minDegrees)) return sign * minDegrees
        if (!reachesCorner(maxDegrees)) return sign * maxDegrees
        var lo = minDegrees
        var hi = maxDegrees
        repeat(24) {
            val mid = (lo + hi) / 2f
            if (reachesCorner(mid)) hi = mid else lo = mid
        }
        return sign * hi
    }
}
