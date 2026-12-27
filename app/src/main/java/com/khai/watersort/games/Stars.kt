package com.khai.watersort.games

import kotlin.math.ceil

/**
 * Chấm sao theo số bước so với số bước chuẩn [optimal]
 * (lời giải ngắn nhất do bộ giải tìm ra, hoặc số bước đã dùng để tạo màn).
 * - 3 sao: không quá chuẩn
 * - 2 sao: không quá 1,5 lần chuẩn
 * - 1 sao: thắng nhưng nhiều bước hơn
 */
object Stars {
    const val MAX = 3

    fun of(moves: Int, optimal: Int): Int {
        if (optimal <= 0) return MAX
        return when {
            moves <= optimal -> 3
            moves <= ceil(optimal * 1.5).toInt() -> 2
            else -> 1
        }
    }
}

object Difficulty {
    const val MIN = 1
    const val MAX = 10

    fun clamp(d: Int): Int = d.coerceIn(MIN, MAX)
}
