package com.khai.watersort.games.slide

import kotlin.random.Random

/**
 * Game "Trượt số": bảng n x n có một ô trống (giá trị 0).
 * Chạm một ô cùng hàng hoặc cùng cột với ô trống để đẩy cả dãy ô về phía ô trống (tính 1 bước).
 * Thắng khi các số xếp 1, 2, 3... theo hàng, ô trống ở góc dưới phải.
 */
data class SlideBoard(
    val size: Int,
    val tiles: List<Int>,
    val moves: Int = 0,
) {
    init {
        require(tiles.size == size * size)
    }

    val blank: Int get() = tiles.indexOf(0)

    fun canMove(index: Int): Boolean {
        if (index !in tiles.indices || index == blank) return false
        return index / size == blank / size || index % size == blank % size
    }

    /** Đẩy dãy ô từ [index] về phía ô trống. Trả về null nếu không đẩy được. */
    fun move(index: Int): SlideBoard? {
        if (!canMove(index)) return null
        val b = blank
        val step = when {
            index / size == b / size -> if (index < b) 1 else -1
            else -> if (index < b) size else -size
        }
        val updated = tiles.toMutableList()
        var cur = b
        while (cur != index) {
            val next = cur - step
            updated[cur] = updated[next]
            cur = next
        }
        updated[index] = 0
        return copy(tiles = updated, moves = moves + 1)
    }

    fun isSolved(): Boolean = tiles == solved(size).tiles

    companion object {
        fun solved(size: Int): SlideBoard =
            SlideBoard(size, List(size * size) { if (it == size * size - 1) 0 else it + 1 })

        /**
         * Kiểm tra bảng có giải được không bằng tính chẵn lẻ (parity) của số cặp nghịch thế.
         * Một nửa số cách xếp ngẫu nhiên KHÔNG giải được, nên game phải tạo màn bằng cách
         * xáo từ bảng đã giải chứ không xếp bừa.
         */
        fun isSolvable(size: Int, tiles: List<Int>): Boolean {
            val nums = tiles.filter { it != 0 }
            var inversions = 0
            for (i in nums.indices) for (j in i + 1 until nums.size) if (nums[i] > nums[j]) inversions++
            return if (size % 2 == 1) {
                inversions % 2 == 0
            } else {
                val blankRowFromBottom = size - tiles.indexOf(0) / size
                (inversions + blankRowFromBottom) % 2 == 1
            }
        }
    }
}

data class SlideLevel(val number: Int, val size: Int, val shuffleMoves: Int, val seed: Int)

object SlideLevels {
    val all: List<SlideLevel> = listOf(
        SlideLevel(1, 3, 12, 5),
        SlideLevel(2, 3, 40, 17),
        SlideLevel(3, 4, 30, 29),
        SlideLevel(4, 4, 90, 31),
        SlideLevel(5, 5, 120, 43),
    )

    val count: Int get() = all.size

    fun byNumber(number: Int): SlideLevel = all.firstOrNull { it.number == number } ?: all.first()

    private val specByDifficulty = listOf(
        3 to 8, 3 to 16, 3 to 30, 3 to 60, 4 to 30, 4 to 60, 4 to 100, 4 to 160, 5 to 120, 5 to 200,
    )

    fun forDifficulty(difficulty: Int, variant: Int = 0): SlideLevel {
        val d = difficulty.coerceIn(1, 10)
        val (size, shuffles) = specByDifficulty[d - 1]
        return SlideLevel(number = d, size = size, shuffleMoves = shuffles, seed = 2000 * d + 41 * variant + 7)
    }

    /**
     * Số bước chuẩn để chấm sao: số lần trượt dùng khi xáo (giải ngược lại đúng chừng đó bước là xong).
     * Vì một lần chạm có thể đẩy cả dãy ô, người chơi giỏi thường cần ít bước hơn.
     */
    fun parMoves(level: SlideLevel): Int = level.shuffleMoves

    /** Xáo bằng các bước đi hợp lệ từ bảng đã giải, nên màn luôn giải được. */
    fun generate(level: SlideLevel): SlideBoard {
        val rnd = Random(level.seed)
        var board = SlideBoard.solved(level.size)
        var previousBlank = -1
        var done = 0
        while (done < level.shuffleMoves || board.isSolved()) {
            val b = board.blank
            val candidates = listOf(b - level.size, b + level.size, b - 1, b + 1).filter { c ->
                c in board.tiles.indices &&
                    (c / level.size == b / level.size || c % level.size == b % level.size) &&
                    c != previousBlank
            }
            val pick = candidates[rnd.nextInt(candidates.size)]
            previousBlank = b
            board = board.move(pick)!!
            done++
        }
        return board.copy(moves = 0)
    }
}
