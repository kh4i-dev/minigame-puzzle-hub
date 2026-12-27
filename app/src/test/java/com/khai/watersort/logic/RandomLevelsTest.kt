package com.khai.watersort.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class RandomLevelsTest {

    @Test
    fun randomHardLevels_areSolvableAndHarderThanLevel10() {
        for (seed in 1..5) {
            val result = RandomLevels.generate(Random(seed))
            assertFalse(result.fellBack)
            val level = result.level
            assertEquals(10, level.colorCount)
            assertEquals(12, level.tubes.size)
            val counts = level.tubes.flatten().groupingBy { it }.eachCount()
            assertTrue(counts.values.all { it == TUBE_CAPACITY })
            val moves = WaterSortSolver.minimumMoves(level.toInitialState())
            assertEquals(result.minimumMoves, moves)
            assertTrue("seed $seed: $moves bước", moves!! >= 32)
        }
    }

    @Test
    fun impossibleRequirement_fallsBackInsteadOfHanging() {
        val start = System.currentTimeMillis()
        val result = RandomLevels.generate(
            Random(1),
            RandomConfig(minMoves = 1_000, maxAttempts = 3),
        )
        assertTrue(result.fellBack)
        assertTrue(WaterSortSolver.solve(result.level.toInitialState()) != null)
        assertTrue("phải dừng nhanh", System.currentTimeMillis() - start < 20_000)
    }
}
