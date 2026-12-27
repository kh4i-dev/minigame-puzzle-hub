package com.khai.watersort.games

import com.khai.watersort.games.lights.LightsBoard
import com.khai.watersort.games.lights.LightsLevels
import com.khai.watersort.games.pipes.PipeBoard
import com.khai.watersort.games.pipes.PipeDir
import com.khai.watersort.games.pipes.PipeLevels
import com.khai.watersort.games.slide.SlideBoard
import com.khai.watersort.games.slide.SlideLevels
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MiniGamesLogicTest {

    // ---------- Nối ống ----------

    @Test
    fun pipe_rotateCw_cyclesThroughFourDirections() {
        assertEquals(PipeDir.E, PipeDir.rotateCw(PipeDir.N))
        assertEquals(PipeDir.N, PipeDir.rotateCw(PipeDir.W))
        val corner = PipeDir.N or PipeDir.E
        assertEquals(PipeDir.E or PipeDir.S, PipeDir.rotateCw(corner))
        var m = corner
        repeat(4) { m = PipeDir.rotateCw(m) }
        assertEquals(corner, m)
    }

    @Test
    fun pipe_twoTilesFacingEachOther_areSolved_andRotatingBreaksIt() {
        // Ô trái chĩa sang Đông, ô phải chĩa sang Tây.
        val board = PipeBoard(2, 1, listOf(PipeDir.E, PipeDir.W), source = 0)
        assertTrue(board.isSolved())
        val broken = board.rotate(1)
        assertFalse(broken.isSolved())
        assertEquals(1, broken.moves)
        assertEquals(setOf(0), broken.flowDistances().keys)
    }

    @Test
    fun pipe_allLevels_solutionIsSolved_andStartIsScrambledButSolvable() {
        var previousTiles = 0
        for (level in PipeLevels.all) {
            val solution = PipeLevels.solution(level)
            assertTrue("Màn ${level.number}: lời giải gốc phải hợp lệ", solution.isSolved())
            val start = PipeLevels.generate(level)
            assertFalse("Màn ${level.number} không được thắng sẵn", start.isSolved())
            assertEquals(0, start.moves)
            // Xoay từng ô về đúng hướng của lời giải -> phải thắng.
            var board = start
            for (i in board.tiles.indices) {
                var guard = 0
                while (board.tiles[i] != solution.tiles[i] && guard < 4) {
                    board = board.rotate(i)
                    guard++
                }
                assertEquals(solution.tiles[i], board.tiles[i])
            }
            assertTrue(board.isSolved())
            val tiles = level.width * level.height
            assertTrue("Màn sau phải có nhiều ô hơn", tiles > previousTiles)
            previousTiles = tiles
        }
    }

    @Test
    fun pipe_generationIsDeterministic() {
        val level = PipeLevels.byNumber(3)
        assertEquals(PipeLevels.generate(level), PipeLevels.generate(level))
    }

    // ---------- Trượt số ----------

    @Test
    fun slide_moveWholeRowTowardBlank() {
        // 1 2 3 / 4 5 6 / 7 8 _  -> chạm ô 7 (chỉ số 6) đẩy 7 và 8 sang phải.
        val board = SlideBoard.solved(3)
        val moved = board.move(6)
        assertNotNull(moved)
        assertEquals(listOf(1, 2, 3, 4, 5, 6, 0, 7, 8), moved!!.tiles)
        assertEquals(1, moved.moves)
    }

    @Test
    fun slide_cannotMoveTileNotInLineWithBlank() {
        val board = SlideBoard.solved(3)
        assertFalse(board.canMove(0))
        assertNull(board.move(0))
        assertNull(board.move(board.blank))
    }

    @Test
    fun slide_solvabilityParity() {
        assertTrue(SlideBoard.isSolvable(3, SlideBoard.solved(3).tiles))
        assertTrue(SlideBoard.isSolvable(4, SlideBoard.solved(4).tiles))
        // Đổi chỗ hai số cạnh nhau -> không giải được.
        val swapped = SlideBoard.solved(4).tiles.toMutableList().also { it[0] = 2; it[1] = 1 }
        assertFalse(SlideBoard.isSolvable(4, swapped))
    }

    @Test
    fun slide_allLevels_areShuffledSolvableAndGrowing() {
        var previousSize = 0
        for (level in SlideLevels.all) {
            val board = SlideLevels.generate(level)
            assertFalse("Màn ${level.number} không được thắng sẵn", board.isSolved())
            assertTrue("Màn ${level.number} phải giải được", SlideBoard.isSolvable(level.size, board.tiles))
            assertEquals((0 until level.size * level.size).toList(), board.tiles.sorted())
            assertTrue(level.size >= previousSize)
            previousSize = level.size
        }
    }

    // ---------- Tắt đèn ----------

    @Test
    fun lights_pressTogglesPlusShape_andPressingTwiceUndoes() {
        val dark = LightsBoard.dark(3)
        val centre = dark.press(4)
        assertEquals(5, centre.litCount)
        val corner = dark.press(0)
        assertEquals(3, corner.litCount)
        assertEquals(dark.lights, centre.press(4).lights)
    }

    @Test
    fun lights_allLevels_solvedByReplayingGeneratedPresses() {
        for (level in LightsLevels.all) {
            val start = LightsLevels.generate(level)
            assertFalse("Màn ${level.number} không được tắt sẵn", start.isSolved())
            val solved = LightsLevels.solution(level).fold(start) { b, i -> b.press(i) }
            assertTrue("Màn ${level.number} phải tắt hết được", solved.isSolved())
            assertEquals(level.presses, solved.moves)
        }
    }
}
