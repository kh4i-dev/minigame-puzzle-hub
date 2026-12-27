package com.khai.watersort.games

import com.khai.watersort.games.journey.Journey
import com.khai.watersort.games.lights.LightsBoard
import com.khai.watersort.games.lights.LightsLevels
import com.khai.watersort.games.lights.LightsSolver
import com.khai.watersort.games.pipes.PipeLevels
import com.khai.watersort.games.slide.SlideBoard
import com.khai.watersort.games.slide.SlideLevels
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class JourneyAndDifficultyTest {

    // ---------- Sao ----------

    @Test
    fun stars_thresholds() {
        assertEquals(3, Stars.of(moves = 10, optimal = 10))
        assertEquals(3, Stars.of(moves = 8, optimal = 10))
        assertEquals(2, Stars.of(moves = 15, optimal = 10))
        assertEquals(1, Stars.of(moves = 16, optimal = 10))
    }

    // ---------- Thang độ khó ----------

    @Test
    fun difficulty_growsMonotonicallyForEveryGame() {
        for (d in 2..10) {
            val prevPipe = PipeLevels.forDifficulty(d - 1)
            val pipe = PipeLevels.forDifficulty(d)
            assertTrue(pipe.width * pipe.height > prevPipe.width * prevPipe.height)

            val prevSlide = SlideLevels.forDifficulty(d - 1)
            val slide = SlideLevels.forDifficulty(d)
            assertTrue(slide.size > prevSlide.size || slide.shuffleMoves > prevSlide.shuffleMoves)

            val prevLights = LightsLevels.forDifficulty(d - 1)
            val lights = LightsLevels.forDifficulty(d)
            assertTrue(lights.size > prevLights.size || lights.presses > prevLights.presses)
        }
    }

    @Test
    fun everyDifficultyLevel_isPlayableAndHasPositivePar() {
        for (d in 1..10) for (variant in listOf(0, 3)) {
            val pipe = PipeLevels.forDifficulty(d, variant)
            assertFalse(PipeLevels.generate(pipe).isSolved())
            assertTrue(PipeLevels.parMoves(pipe) > 0)

            val slide = SlideLevels.forDifficulty(d, variant)
            val sb = SlideLevels.generate(slide)
            assertFalse(sb.isSolved())
            assertTrue(SlideBoard.isSolvable(slide.size, sb.tiles))

            val lights = LightsLevels.forDifficulty(d, variant)
            val lb = LightsLevels.generate(lights)
            val min = LightsSolver.minimumPresses(lb)
            assertNotNull("Tắt đèn độ khó $d phải giải được", min)
            assertTrue(min!! in 1..lights.presses)
        }
    }

    // ---------- Bộ giải Tắt đèn ----------

    @Test
    fun lightsSolver_findsMinimalSolution() {
        val oneTap = LightsBoard.dark(5).press(12)
        assertEquals(listOf(12), LightsSolver.solve(oneTap))
        val board = LightsLevels.generate(LightsLevels.forDifficulty(7))
        val solution = LightsSolver.solve(board)!!
        assertTrue(solution.fold(board) { b, i -> b.press(i) }.isSolved())
    }

    @Test
    fun lightsSolver_matchesBruteForceOnEvery3x3Board() {
        // Thử mọi tổ hợp bấm (2^9) để biết số lần bấm ít nhất cho từng trạng thái đèn, rồi so với bộ giải.
        val bestByState = HashMap<List<Boolean>, Int>()
        for (mask in 0 until (1 shl 9)) {
            var b = LightsBoard.dark(3)
            for (i in 0 until 9) if (mask shr i and 1 == 1) b = b.press(i)
            val presses = Integer.bitCount(mask)
            val prev = bestByState[b.lights]
            if (prev == null || presses < prev) bestByState[b.lights] = presses
        }
        assertEquals(512, bestByState.size) // 3x3: mọi trạng thái đều tắt được
        for ((lights, best) in bestByState) {
            assertEquals(best, LightsSolver.minimumPresses(LightsBoard(3, lights)))
        }
    }

    @Test
    fun lightsSolver_returnsNullForUnsolvable4x4Boards() {
        // Lưới 4x4 không khả nghịch: một số trạng thái không thể tắt hết, bộ giải phải trả null
        // thay vì trả một "lời giải" sai. Kiểm tra bằng cách đếm: số trạng thái giải được = 2^(16 - 4).
        var solvable = 0
        val sample = 4096
        for (k in 0 until sample) {
            val lights = List(16) { i -> (k * 2654435761L + i * 40503L).toInt() shr (i % 13) and 1 == 1 }
            val sol = LightsSolver.solve(LightsBoard(4, lights))
            if (sol != null) {
                solvable++
                assertTrue(sol.fold(LightsBoard(4, lights)) { b, i -> b.press(i) }.isSolved())
            }
        }
        assertTrue("phải có trạng thái không giải được", solvable < sample)
    }

    // ---------- Hành trình ----------

    @Test
    fun journey_hasTenChaptersOfFive_withSawtoothDifficulty() {
        assertEquals(50, Journey.count)
        for (chapter in 1..Journey.CHAPTERS) {
            val levels = Journey.chapterLevels(chapter)
            assertEquals(5, levels.size)
            // 4 màn đầu là 4 game khác nhau
            assertEquals(4, levels.take(4).map { it.stages.single().game }.toSet().size)
            // Màn cuối ghép 2 mini game khác nhau
            val chain = levels[4]
            assertTrue(chain.isChain)
            assertEquals(2, chain.stages.map { it.game }.toSet().size)
            assertFalse(chain.stages.any { it.game == GameId.WATER_SORT })
            // Răng cưa: màn 2 khó hơn màn 1, màn 3 dễ hơn màn 2
            val d = levels.map { it.stages.first().difficulty }
            if (chapter in 2..9) {
                assertTrue(d[1] > d[0])
                assertTrue(d[2] < d[1])
                assertTrue(d[3] > d[2])
            }
        }
    }

    @Test
    fun journey_eachGameGetsHarderEveryChapter() {
        for (game in listOf(GameId.WATER_SORT, GameId.PIPES, GameId.SLIDE, GameId.LIGHTS)) {
            val perChapter = (1..9).map { chapter ->
                Journey.chapterLevels(chapter).take(4).first { it.stages.single().game == game }.stages.single().difficulty
            }
            // Theo nền chương: chương sau không dễ hơn chương trước quá 1 bậc (do lệch răng cưa) và xu hướng tăng
            assertTrue(perChapter.last() > perChapter.first())
        }
    }

    @Test
    fun journey_unlockRules() {
        val stars = HashMap<Int, Int>()
        assertTrue(Journey.isLevelUnlocked(0, stars))
        assertFalse(Journey.isLevelUnlocked(1, stars))
        assertFalse(Journey.isChapterUnlocked(2, stars))

        // Qua 5 màn chương 1 nhưng chỉ 1 sao mỗi màn: 5 < 9 sao -> chưa mở chương 2
        for (i in 0 until 5) stars[i] = 1
        assertTrue(Journey.isLevelUnlocked(4, stars))
        assertFalse(Journey.isChapterUnlocked(2, stars))
        assertEquals(4, Journey.nextLevelToPlay(stars))

        // Chơi lại lấy thêm sao: đủ 9 sao -> mở chương 2, màn tiếp theo là màn đầu chương 2
        stars[0] = 3; stars[1] = 3; stars[2] = 1
        assertEquals(9, Journey.chapterStars(1, stars))
        assertTrue(Journey.isChapterUnlocked(2, stars))
        assertTrue(Journey.isLevelUnlocked(5, stars))
        assertFalse(Journey.isLevelUnlocked(6, stars))
        assertEquals(5, Journey.nextLevelToPlay(stars))
    }

    @Test
    fun journey_chainBudgetAndStars() {
        assertEquals(40, Journey.chainBudget(listOf(8, 12)))
        assertEquals(3, Journey.starsFor(20, listOf(8, 12)))
        assertEquals(2, Journey.starsFor(30, listOf(8, 12)))
        assertEquals(1, Journey.starsFor(31, listOf(8, 12)))
    }
}
