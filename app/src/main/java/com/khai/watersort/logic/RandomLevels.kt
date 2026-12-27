package com.khai.watersort.logic

import kotlin.random.Random

/**
 * Chế độ "Khó ngẫu nhiên": tạo màn mới mỗi lần chơi.
 *
 * Cách làm: xáo ngẫu nhiên các lớp màu, loại cách xáo quá dễ (ống đã xong sẵn, ống có 3 lớp cùng màu),
 * rồi cho bộ giải BFS kiểm tra. Chỉ nhận màn GIẢI ĐƯỢC và cần ít nhất [RandomConfig.minMoves] bước.
 *
 * Không bao giờ bị treo: mỗi lần kiểm tra bị giới hạn số trạng thái, số lần thử cũng có giới hạn,
 * hết lượt thử thì trả về màn 10 (đã biết chắc giải được).
 */
data class RandomConfig(
    val colors: Int = 10,
    val emptyTubes: Int = 2,
    val minMoves: Int = 32,
    val maxAttempts: Int = 40,
    val maxSolverStates: Int = 400_000,
)

data class RandomLevelResult(
    val level: LevelData,
    val minimumMoves: Int,
    val attempts: Int,
    val fellBack: Boolean,
)

object RandomLevels {
    const val RANDOM_LEVEL_NUMBER = 0

    fun generate(random: Random, config: RandomConfig = RandomConfig()): RandomLevelResult {
        require(config.colors in 2..10) { "Bảng màu chỉ có 10 màu" }
        repeat(config.maxAttempts) { attempt ->
            val pool = (0 until config.colors).flatMap { c -> List(TUBE_CAPACITY) { c } }.shuffled(random)
            val filled = pool.chunked(TUBE_CAPACITY)
            val tooEasy = filled.any { tube -> tube.groupingBy { it }.eachCount().values.any { it >= 3 } }
            if (tooEasy) return@repeat
            val level = LevelData(
                number = RANDOM_LEVEL_NUMBER,
                colorCount = config.colors,
                emptyTubes = config.emptyTubes,
                tubes = filled + List(config.emptyTubes) { emptyList() },
            )
            val moves = WaterSortSolver.solve(level.toInitialState(), config.maxSolverStates)?.size
            if (moves != null && moves >= config.minMoves) {
                return RandomLevelResult(level, moves, attempt + 1, fellBack = false)
            }
        }
        val fallback = Levels.byNumber(Levels.count)
        return RandomLevelResult(
            level = fallback.copy(number = RANDOM_LEVEL_NUMBER),
            minimumMoves = WaterSortSolver.minimumMoves(fallback.toInitialState()) ?: 0,
            attempts = config.maxAttempts,
            fellBack = true,
        )
    }
}
