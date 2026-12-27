package com.khai.watersort.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WaterSortLogicTest {

    @Test
    fun pour_intoEmptyTube_movesWholeTopBlock() {
        val state = GameState(
            level = 1,
            tubes = listOf(
                Tube(listOf(0, 1, 1)),
                Tube(emptyList()),
            ),
        )

        val result = state.pour(0, 1)
        assertNotNull(result)
        assertEquals(2, result!!.pouredCount)
        assertEquals(1, result.color)
        assertEquals(listOf(0), result.newState.tubes[0].layers)
        assertEquals(listOf(1, 1), result.newState.tubes[1].layers)
        assertEquals(1, result.newState.moves)
    }

    @Test
    fun pour_intoMatchingColor_limitedByFreeSpace() {
        val state = GameState(
            level = 1,
            tubes = listOf(
                Tube(listOf(0, 2, 2, 2)), // 3 contiguous twos on top
                Tube(listOf(1, 1, 2)),    // only 1 free space
            ),
        )

        val result = state.pour(0, 1)
        assertNotNull(result)
        assertEquals(1, result!!.pouredCount)
        assertEquals(listOf(0, 2, 2), result.newState.tubes[0].layers)
        assertEquals(listOf(1, 1, 2, 2), result.newState.tubes[1].layers)
    }

    @Test
    fun pour_invalidMoves_returnNullAndDoNotIncrementMoves() {
        val state = GameState(
            level = 1,
            tubes = listOf(
                Tube(listOf(0, 1)),
                Tube(listOf(2, 2)),
                Tube(listOf(1, 1, 1, 1)), // full
                Tube(emptyList()),
            ),
        )

        // Mismatched top colors
        assertFalse(state.canPour(0, 1))
        assertNull(state.pour(0, 1))

        // Target full (even same color)
        assertFalse(state.canPour(0, 2))
        assertNull(state.pour(0, 2))

        // Same tube
        assertFalse(state.canPour(0, 0))
        assertNull(state.pour(0, 0))

        // Empty source
        assertFalse(state.canPour(3, 0))
        assertNull(state.pour(3, 0))

        assertEquals(0, state.moves)
    }

    @Test
    fun winCheck_requiresEveryTubeEmptyOrFullSingleColor() {
        val wonState = GameState(
            level = 1,
            tubes = listOf(
                Tube(listOf(0, 0, 0, 0)),
                Tube(listOf(1, 1, 1, 1)),
                Tube(emptyList()),
                Tube(emptyList()),
            ),
        )
        assertTrue(wonState.isWon())

        // Partially filled single color is NOT a win
        val partialState = GameState(
            level = 1,
            tubes = listOf(
                Tube(listOf(0, 0, 0)),
                Tube(listOf(0)),
                Tube(listOf(1, 1, 1, 1)),
                Tube(emptyList()),
            ),
        )
        assertFalse(partialState.isWon())

        // Mixed colors is NOT a win
        val mixedState = GameState(
            level = 1,
            tubes = listOf(
                Tube(listOf(0, 1, 0, 1)),
                Tube(listOf(1, 0, 1, 0)),
                Tube(emptyList()),
                Tube(emptyList()),
            ),
        )
        assertFalse(mixedState.isWon())
    }

    @Test
    fun undo_restoresBoardAndMoveCount_andSupportsMultipleSteps() {
        val level = LevelData(
            number = 1,
            colorCount = 2,
            emptyTubes = 2,
            tubes = listOf(
                listOf(0, 1, 0, 1),
                listOf(1, 0, 1, 0),
                emptyList(),
                emptyList(),
            ),
        )
        val engine = GameEngine(level)
        val initial = engine.state

        assertFalse(engine.canUndo)
        assertNotNull(engine.tryPour(0, 2))
        assertEquals(1, engine.state.moves)
        assertNotNull(engine.tryPour(1, 3))
        assertEquals(2, engine.state.moves)
        assertTrue(engine.addExtraTube())
        assertEquals(5, engine.state.tubes.size)
        assertTrue(engine.state.addedTubeUsed)
        assertFalse(engine.addExtraTube()) // Only once per level

        // Undo extra tube
        assertTrue(engine.undo())
        assertEquals(4, engine.state.tubes.size)
        assertFalse(engine.state.addedTubeUsed)
        assertEquals(2, engine.state.moves)

        // Undo pour 2
        assertTrue(engine.undo())
        assertEquals(1, engine.state.moves)

        // Undo pour 1
        assertTrue(engine.undo())
        assertEquals(initial, engine.state)
        assertFalse(engine.canUndo)
        assertFalse(engine.undo())
    }

    @Test
    fun restart_resetsLevelStateMovesAndUndoStack() {
        val engine = GameEngine(Levels.byNumber(1))
        val initial = engine.state

        assertNotNull(engine.tryPour(0, 2))
        assertTrue(engine.addExtraTube())
        engine.restart()

        assertEquals(initial, engine.state)
        assertFalse(engine.canUndo)
        assertFalse(engine.state.addedTubeUsed)
    }

    @Test
    fun allLevels_haveValidCountsAndColorDistribution() {
        assertEquals(10, Levels.count)
        assertEquals(2, Levels.byNumber(1).colorCount)
        assertEquals(2, Levels.byNumber(1).emptyTubes)
        assertEquals(9, Levels.byNumber(10).colorCount)
        assertEquals(2, Levels.byNumber(10).emptyTubes)

        for (level in Levels.all) {
            val counts = mutableMapOf<Int, Int>()
            for (tube in level.tubes) {
                assertTrue(
                    "Level ${level.number} tube size must be 0 or 4",
                    tube.isEmpty() || tube.size == TUBE_CAPACITY,
                )
                for (color in tube) {
                    counts[color] = (counts[color] ?: 0) + 1
                }
            }
            assertEquals(
                "Level ${level.number} colorCount mismatch",
                level.colorCount,
                counts.size,
            )
            counts.forEach { (color, count) ->
                assertEquals(
                    "Level ${level.number} color $color must appear exactly 4 times",
                    4,
                    count,
                )
            }
            assertFalse(
                "Level ${level.number} should not start already won",
                level.toInitialState().isWon(),
            )
        }
    }

    @Test
    fun allTenLevels_areSolvableBySolverAndReplayToWin() {
        for (level in Levels.all) {
            val initial = level.toInitialState()
            val solution = WaterSortSolver.solve(initial)
            assertNotNull(
                "Level ${level.number} (${level.colorCount} colors) must be solvable!",
                solution,
            )

            var state = initial
            for ((from, to) in solution!!) {
                val res = state.pour(from, to)
                assertNotNull(
                    "Invalid solver move ($from -> $to) in level ${level.number}",
                    res,
                )
                state = res!!.newState
            }
            assertTrue(
                "Solver path for level ${level.number} must end in winning state",
                state.isWon(),
            )
        }
    }
}
