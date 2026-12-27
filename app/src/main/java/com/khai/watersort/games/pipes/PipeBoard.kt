package com.khai.watersort.games.pipes

import kotlin.random.Random

/**
 * Game "Nối ống": lưới ô ống nước, chạm một ô để xoay 90° theo chiều kim đồng hồ.
 * Thắng khi mọi ô nối thành MỘT mạng duy nhất từ nguồn nước và không còn đầu ống nào hở.
 *
 * Mỗi ô lưu một mặt nạ bit (bitmask) các hướng có ống: Bắc = 1, Đông = 2, Nam = 4, Tây = 8.
 * Ví dụ ống thẳng dọc = 1 + 4 = 5, ống cong Bắc-Đông = 1 + 2 = 3.
 */
object PipeDir {
    const val N = 1
    const val E = 2
    const val S = 4
    const val W = 8
    val all = intArrayOf(N, E, S, W)

    fun opposite(dir: Int): Int = when (dir) {
        N -> S
        E -> W
        S -> N
        else -> E
    }

    /** Xoay mặt nạ 90° theo chiều kim đồng hồ: N->E->S->W->N. */
    fun rotateCw(mask: Int): Int = ((mask shl 1) or (mask shr 3)) and 0xF
}

data class PipeBoard(
    val width: Int,
    val height: Int,
    val tiles: List<Int>,
    val source: Int,
    val moves: Int = 0,
) {
    init {
        require(tiles.size == width * height)
    }

    fun neighbor(index: Int, dir: Int): Int? {
        val x = index % width
        val y = index / width
        return when (dir) {
            PipeDir.N -> if (y > 0) index - width else null
            PipeDir.E -> if (x < width - 1) index + 1 else null
            PipeDir.S -> if (y < height - 1) index + width else null
            else -> if (x > 0) index - 1 else null
        }
    }

    /** Hai ô kề nhau thông nhau khi cả hai cùng có ống hướng vào nhau. */
    fun linked(index: Int, dir: Int): Boolean {
        if (tiles[index] and dir == 0) return false
        val other = neighbor(index, dir) ?: return false
        return tiles[other] and PipeDir.opposite(dir) != 0
    }

    fun rotate(index: Int): PipeBoard {
        val updated = tiles.toMutableList()
        updated[index] = PipeDir.rotateCw(updated[index])
        return copy(tiles = updated, moves = moves + 1)
    }

    /**
     * Khoảng cách (số ô) từ nguồn tới từng ô đang có nước, tính bằng BFS.
     * Giao diện dùng số này để nước chảy lan dần ra từ nguồn.
     */
    fun flowDistances(): Map<Int, Int> {
        val dist = HashMap<Int, Int>()
        dist[source] = 0
        val queue = ArrayDeque<Int>()
        queue.add(source)
        while (queue.isNotEmpty()) {
            val cur = queue.removeFirst()
            for (dir in PipeDir.all) {
                if (!linked(cur, dir)) continue
                val next = neighbor(cur, dir)!!
                if (next !in dist) {
                    dist[next] = dist.getValue(cur) + 1
                    queue.add(next)
                }
            }
        }
        return dist
    }

    /** Số đầu ống đang hở (chĩa ra mép lưới hoặc vào ô không nối lại). */
    fun openEnds(): Int {
        var count = 0
        for (i in tiles.indices) for (dir in PipeDir.all) {
            if (tiles[i] and dir != 0 && !linked(i, dir)) count++
        }
        return count
    }

    fun isSolved(): Boolean = openEnds() == 0 && flowDistances().size == tiles.size
}

data class PipeLevel(val number: Int, val width: Int, val height: Int, val seed: Int)

object PipeLevels {
    val all: List<PipeLevel> = listOf(
        PipeLevel(1, 3, 3, 11),
        PipeLevel(2, 4, 4, 23),
        PipeLevel(3, 4, 5, 37),
        PipeLevel(4, 5, 5, 41),
        PipeLevel(5, 5, 6, 59),
        PipeLevel(6, 6, 7, 73),
    )

    val count: Int get() = all.size

    fun byNumber(number: Int): PipeLevel = all.firstOrNull { it.number == number } ?: all.first()

    /** Kích thước lưới theo thang độ khó 1-10 (độ khó càng cao lưới càng lớn). */
    private val sizeByDifficulty = listOf(3 to 3, 3 to 4, 4 to 4, 4 to 5, 5 to 5, 5 to 6, 6 to 6, 6 to 7, 7 to 7, 7 to 8)

    /** Màn theo độ khó [difficulty]; [variant] đổi hạt giống để mỗi lần gặp lại là một màn khác. */
    fun forDifficulty(difficulty: Int, variant: Int = 0): PipeLevel {
        val d = difficulty.coerceIn(1, 10)
        val (w, h) = sizeByDifficulty[d - 1]
        return PipeLevel(number = d, width = w, height = h, seed = 1000 * d + 37 * variant + 5)
    }

    /**
     * Số lần xoay ít nhất để đưa màn bắt đầu về lời giải gốc, có tính đối xứng
     * (ống thẳng xoay 2 lần là như cũ, ống chữ thập không cần xoay).
     * Đây là số bước chuẩn để chấm sao; có thể có lời giải khác ngắn hơn, khi đó người chơi vẫn được 3 sao.
     */
    fun parMoves(level: PipeLevel): Int {
        val solved = solution(level).tiles
        val start = generate(level).tiles
        var total = 0
        for (i in solved.indices) {
            var m = start[i]
            var turns = 0
            while (m != solved[i] && turns < 4) {
                m = PipeDir.rotateCw(m)
                turns++
            }
            total += turns
        }
        return total
    }

    /** Bản đã giải: cây khung ngẫu nhiên phủ kín lưới (luôn có lời giải). */
    fun solution(level: PipeLevel): PipeBoard {
        val w = level.width
        val h = level.height
        val rnd = Random(level.seed)
        val masks = IntArray(w * h)
        val visited = BooleanArray(w * h)
        val template = PipeBoard(w, h, List(w * h) { 0 }, source = 0)
        // DFS ngẫu nhiên (randomized depth-first search) tạo cây khung: mỗi ô nối đúng một đường tới ô khác.
        val stack = ArrayDeque<Int>()
        val start = (h / 2) * w + w / 2
        stack.addLast(start)
        visited[start] = true
        while (stack.isNotEmpty()) {
            val cur = stack.last()
            val options = PipeDir.all.filter { d ->
                val n = template.neighbor(cur, d)
                n != null && !visited[n]
            }
            if (options.isEmpty()) {
                stack.removeLast()
                continue
            }
            val dir = options[rnd.nextInt(options.size)]
            val next = template.neighbor(cur, dir)!!
            masks[cur] = masks[cur] or dir
            masks[next] = masks[next] or PipeDir.opposite(dir)
            visited[next] = true
            stack.addLast(next)
        }
        return PipeBoard(w, h, masks.toList(), source = start)
    }

    /** Màn chơi: lấy bản đã giải rồi xoay ngẫu nhiên từng ô. */
    fun generate(level: PipeLevel): PipeBoard {
        val solved = solution(level)
        val rnd = Random(level.seed * 7919 + 1)
        val tiles = solved.tiles.map { mask ->
            var m = mask
            repeat(rnd.nextInt(4)) { m = PipeDir.rotateCw(m) }
            m
        }.toMutableList()
        var board = solved.copy(tiles = tiles)
        var i = 0
        while (board.isSolved()) {
            board = board.rotate(i % tiles.size).copy(moves = 0)
            i++
        }
        return board
    }
}
