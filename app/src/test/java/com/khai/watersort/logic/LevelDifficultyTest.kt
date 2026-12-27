package com.khai.watersort.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Kiểm chứng "10 màn tăng dần độ khó" bằng số liệu, không chỉ bằng lời chú thích:
 * số bước tối thiểu (BFS) của màn sau phải lớn hơn màn trước.
 */
class LevelDifficultyTest {

    @Test
    fun minimumMoves_strictlyIncreaseFromLevel1To10() {
        val minimums = Levels.all.map { level ->
            val moves = WaterSortSolver.minimumMoves(level.toInitialState())
            assertNotNull("Màn ${level.number} phải giải được", moves)
            moves!!
        }
        println("Số bước tối thiểu từng màn: $minimums")
        for (i in 1 until minimums.size) {
            assertTrue(
                "Màn ${i + 1} (${minimums[i]} bước) phải khó hơn màn $i (${minimums[i - 1]} bước)",
                minimums[i] > minimums[i - 1],
            )
        }
    }

    @Test
    fun colorCount_neverDecreases_andEveryLevelHasTwoEmptyTubes() {
        var previous = 0
        for (level in Levels.all) {
            assertTrue(level.colorCount >= previous)
            previous = level.colorCount
            assertEquals(level.colorCount + 2, level.tubes.size)
            assertEquals(2, level.tubes.count { it.isEmpty() })
        }
    }

    @Test
    fun noLevelStartsWithAFinishedTube() {
        for (level in Levels.all) {
            for (tube in level.tubes) {
                assertTrue(
                    "Màn ${level.number} có ống đã xong sẵn: $tube",
                    tube.isEmpty() || tube.toSet().size > 1,
                )
            }
        }
    }

    @Test
    fun solver_findsNoSolutionForImpossibleBoard() {
        // 2 màu, không có ống rỗng, hai ống đều đầy và đỉnh khác màu: không rót được gì.
        val stuck = GameState(
            level = 0,
            tubes = listOf(Tube(listOf(0, 1, 0, 1)), Tube(listOf(1, 0, 1, 0))),
        )
        assertEquals(null, WaterSortSolver.solve(stuck))
    }

    @Test
    fun solver_returnsShortestPath() {
        // Chỉ cần 1 nước: rót lớp đỏ cuối cùng vào ống đỏ.
        val oneMove = GameState(
            level = 0,
            tubes = listOf(Tube(listOf(0, 0, 0)), Tube(listOf(1, 1, 1, 1)), Tube(listOf(0))),
        )
        assertEquals(1, WaterSortSolver.minimumMoves(oneMove))
    }
}
