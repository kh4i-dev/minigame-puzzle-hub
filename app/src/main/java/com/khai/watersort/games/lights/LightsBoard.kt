package com.khai.watersort.games.lights

import kotlin.random.Random

/**
 * Game "Tắt đèn": lưới đèn, chạm một ô sẽ đảo trạng thái ô đó và 4 ô kề (trên, dưới, trái, phải).
 * Thắng khi tắt hết đèn.
 */
data class LightsBoard(
    val size: Int,
    val lights: List<Boolean>,
    val moves: Int = 0,
) {
    init {
        require(lights.size == size * size)
    }

    /** Các ô bị đảo khi chạm [index]: chính nó và các ô kề trong lưới. */
    fun affected(index: Int): List<Int> {
        val x = index % size
        val y = index / size
        val out = ArrayList<Int>(5)
        out.add(index)
        if (y > 0) out.add(index - size)
        if (y < size - 1) out.add(index + size)
        if (x > 0) out.add(index - 1)
        if (x < size - 1) out.add(index + 1)
        return out
    }

    fun press(index: Int): LightsBoard {
        val updated = lights.toMutableList()
        for (i in affected(index)) updated[i] = !updated[i]
        return copy(lights = updated, moves = moves + 1)
    }

    val litCount: Int get() = lights.count { it }

    fun isSolved(): Boolean = lights.none { it }

    companion object {
        fun dark(size: Int): LightsBoard = LightsBoard(size, List(size * size) { false })
    }
}

/** [presses] = số ô được bấm khi tạo màn, cũng là "số bước chuẩn" (par) người chơi có thể đạt. */
data class LightsLevel(val number: Int, val size: Int, val presses: Int, val seed: Int)

object LightsLevels {
    val all: List<LightsLevel> = listOf(
        LightsLevel(1, 3, 2, 3),
        LightsLevel(2, 3, 4, 8),
        LightsLevel(3, 4, 5, 13),
        LightsLevel(4, 5, 7, 21),
        LightsLevel(5, 5, 10, 34),
        LightsLevel(6, 6, 13, 55),
    )

    val count: Int get() = all.size

    fun byNumber(number: Int): LightsLevel = all.firstOrNull { it.number == number } ?: all.first()

    private val specByDifficulty = listOf(
        3 to 2, 3 to 3, 4 to 4, 4 to 6, 5 to 6, 5 to 8, 5 to 10, 6 to 10, 6 to 13, 7 to 15,
    )

    fun forDifficulty(difficulty: Int, variant: Int = 0): LightsLevel {
        val d = difficulty.coerceIn(1, 10)
        val (size, presses) = specByDifficulty[d - 1]
        return LightsLevel(number = d, size = size, presses = presses, seed = 3000 * d + 43 * variant + 11)
    }

    /** Danh sách ô đã bấm để tạo màn; bấm lại đúng các ô đó sẽ tắt hết đèn. */
    fun solution(level: LightsLevel): List<Int> {
        var attempt = 0
        while (true) {
            val rnd = Random(level.seed + attempt * 1000)
            val cells = (0 until level.size * level.size).shuffled(rnd).take(level.presses)
            val board = cells.fold(LightsBoard.dark(level.size)) { b, i -> b.press(i) }
            if (!board.isSolved()) return cells
            attempt++
        }
    }

    fun generate(level: LightsLevel): LightsBoard =
        solution(level).fold(LightsBoard.dark(level.size)) { b, i -> b.press(i) }.copy(moves = 0)
}

/**
 * Bộ giải chính xác cho Tắt đèn bằng đại số tuyến tính trên trường GF(2) (chỉ có 0 và 1, cộng là XOR).
 * Mỗi ô là một ẩn "có bấm hay không"; bấm 2 lần coi như không bấm nên chỉ cần biết bấm hay không.
 * Khử Gauss tìm một nghiệm, rồi thử mọi tổ hợp của không gian nghiệm thuần nhất (null space)
 * để lấy nghiệm ít lần bấm nhất. Với lưới tới 7x7, null space rất nhỏ nên chạy tức thì.
 */
object LightsSolver {

    /** Danh sách ô cần bấm ít nhất để tắt hết đèn, hoặc null nếu không thể. */
    fun solve(board: LightsBoard): List<Int>? {
        val n = board.size * board.size
        require(n <= 63) { "Lưới quá lớn cho bộ giải" }
        // Mỗi hàng: bit j = bấm ô j có đảo đèn ô i không; bit n = đèn i đang sáng.
        val rows = LongArray(n) { i ->
            var row = 0L
            for (j in board.affected(i)) row = row or (1L shl j) // ma trận đối xứng
            if (board.lights[i]) row = row or (1L shl n)
            row
        }
        val pivotCol = IntArray(n) { -1 }
        var r = 0
        for (col in 0 until n) {
            val pivot = (r until n).firstOrNull { rows[it] shr col and 1L == 1L } ?: continue
            val tmp = rows[r]; rows[r] = rows[pivot]; rows[pivot] = tmp
            for (k in 0 until n) if (k != r && rows[k] shr col and 1L == 1L) rows[k] = rows[k] xor rows[r]
            pivotCol[r] = col
            r++
        }
        // Hàng toàn 0 nhưng vế phải 1 -> vô nghiệm
        for (k in r until n) if (rows[k] shr n and 1L == 1L) return null

        val pivotCols = (0 until r).map { pivotCol[it] }.toSet()
        val freeCols = (0 until n).filter { it !in pivotCols }
        var best: Long? = null
        val combos = 1L shl freeCols.size
        for (mask in 0 until combos) {
            var x = 0L
            freeCols.forEachIndexed { b, col -> if (mask shr b and 1L == 1L) x = x or (1L shl col) }
            for (k in r - 1 downTo 0) {
                val col = pivotCol[k]
                // x_col = vế phải XOR tổng các ẩn tự do có mặt trong hàng
                val others = rows[k] and ((1L shl n) - 1) and (1L shl col).inv()
                val parity = java.lang.Long.bitCount(others and x) and 1
                val rhs = (rows[k] shr n and 1L).toInt()
                if ((rhs xor parity) == 1) x = x or (1L shl col)
            }
            if (best == null || java.lang.Long.bitCount(x) < java.lang.Long.bitCount(best)) best = x
        }
        val sol = best ?: return null
        return (0 until n).filter { sol shr it and 1L == 1L }
    }

    fun minimumPresses(board: LightsBoard): Int? = solve(board)?.size
}
