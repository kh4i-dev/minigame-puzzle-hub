package com.khai.watersort.games.journey

import com.khai.watersort.games.Difficulty
import com.khai.watersort.games.GameId
import com.khai.watersort.games.Stars

/** Một chặng trong một màn Hành trình: game nào, ở độ khó nào. */
data class JourneyStage(val game: GameId, val difficulty: Int, val variant: Int)

/**
 * Một màn Hành trình. Màn thường có 1 chặng; màn cuối chương có 2 chặng chơi liền nhau
 * và dùng chung [moveBudget] (vượt quá số bước cho phép thì phải chơi lại).
 */
data class JourneyLevel(
    val index: Int,
    val chapter: Int,
    val slot: Int,
    val stages: List<JourneyStage>,
) {
    val isChain: Boolean get() = stages.size > 1
}

/**
 * Thiết kế "Hành trình":
 * - 10 chương, mỗi chương 5 màn. 4 màn đầu mỗi chương là 4 game khác nhau, thứ tự xoay vòng theo chương.
 * - Độ khó nền của chương c là c (thang 1-10): mỗi chương, mỗi game tăng 1 bậc.
 * - Đường cong răng cưa (sawtooth): độ lệch so với nền theo vị trí là 0, +1, -1, +1,
 *   tức sau một màn khó luôn có một màn nhẹ hơn để nghỉ.
 * - Màn 5 ghép 2 mini game liền nhau ở độ khó nền, chung số bước cho phép.
 * - Mở khóa: trong chương phải qua màn trước mới chơi màn sau; qua đủ 5 màn và có ít nhất
 *   [STARS_TO_UNLOCK_NEXT] / 15 sao mới mở chương sau.
 */
object Journey {
    const val CHAPTERS = 10
    const val LEVELS_PER_CHAPTER = 5
    const val STARS_TO_UNLOCK_NEXT = 9
    val SLOT_OFFSETS = intArrayOf(0, 1, -1, 1, 0)

    private val rotation = listOf(GameId.WATER_SORT, GameId.PIPES, GameId.SLIDE, GameId.LIGHTS)
    private val chainGames = listOf(GameId.PIPES, GameId.SLIDE, GameId.LIGHTS)

    val levels: List<JourneyLevel> = buildList {
        for (chapter in 1..CHAPTERS) {
            val base = chapter
            for (slot in 0 until LEVELS_PER_CHAPTER) {
                val index = (chapter - 1) * LEVELS_PER_CHAPTER + slot
                val difficulty = Difficulty.clamp(base + SLOT_OFFSETS[slot])
                val stages = if (slot < 4) {
                    listOf(JourneyStage(rotation[(slot + chapter - 1) % rotation.size], difficulty, chapter))
                } else {
                    val first = chainGames[(chapter - 1) % chainGames.size]
                    val second = chainGames[chapter % chainGames.size]
                    listOf(
                        JourneyStage(first, difficulty, 100 + chapter),
                        JourneyStage(second, difficulty, 200 + chapter),
                    )
                }
                add(JourneyLevel(index, chapter, slot, stages))
            }
        }
    }

    val count: Int get() = levels.size

    fun level(index: Int): JourneyLevel = levels[index.coerceIn(0, levels.lastIndex)]

    fun chapterLevels(chapter: Int): List<JourneyLevel> = levels.filter { it.chapter == chapter }

    /**
     * Số bước cho phép của màn ghép: gấp đôi tổng số bước chuẩn của hai chặng,
     * đủ rộng để người mới vẫn qua được nhưng không thể bấm bừa.
     */
    fun chainBudget(optimals: List<Int>): Int = optimals.sum() * 2

    fun starsFor(moves: Int, optimals: List<Int>): Int = Stars.of(moves, optimals.sum())

    // ---------- Mở khóa ----------

    fun chapterStars(chapter: Int, stars: Map<Int, Int>): Int =
        chapterLevels(chapter).sumOf { stars[it.index] ?: 0 }

    fun isChapterUnlocked(chapter: Int, stars: Map<Int, Int>): Boolean {
        if (chapter <= 1) return true
        if (!isChapterUnlocked(chapter - 1, stars)) return false
        val previous = chapterLevels(chapter - 1)
        return previous.all { (stars[it.index] ?: 0) > 0 } &&
            chapterStars(chapter - 1, stars) >= STARS_TO_UNLOCK_NEXT
    }

    fun isLevelUnlocked(index: Int, stars: Map<Int, Int>): Boolean {
        val level = level(index)
        if (!isChapterUnlocked(level.chapter, stars)) return false
        if (level.slot == 0) return true
        return (stars[index - 1] ?: 0) > 0
    }

    /** Màn nên chơi tiếp: màn đầu tiên đã mở mà chưa qua; nếu đã qua hết thì là màn cuối cùng đã mở. */
    fun nextLevelToPlay(stars: Map<Int, Int>): Int {
        val open = levels.filter { isLevelUnlocked(it.index, stars) }
        return (open.firstOrNull { (stars[it.index] ?: 0) == 0 } ?: open.lastOrNull())?.index ?: 0
    }
}
