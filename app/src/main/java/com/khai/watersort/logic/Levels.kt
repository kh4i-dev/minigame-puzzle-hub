package com.khai.watersort.logic

/**
 * 10 handcrafted Water Sort 3D levels with increasing difficulty:
 * Level 1 starts at 2 colors + 2 empty tubes and progresses up to Level 10 (9 colors + 2 empty tubes).
 * Every color appears exactly 4 times in each level.
 */
object Levels {
    val all: List<LevelData> = listOf(
        // Level 1: 2 colors + 2 empty (4 tubes)
        LevelData(
            number = 1,
            colorCount = 2,
            emptyTubes = 2,
            tubes = listOf(
                listOf(0, 1, 0, 1),
                listOf(1, 0, 1, 0),
                emptyList(),
                emptyList(),
            ),
        ),
        // Level 2: 3 colors + 2 empty (5 tubes)
        LevelData(
            number = 2,
            colorCount = 3,
            emptyTubes = 2,
            tubes = listOf(
                listOf(0, 1, 2, 0),
                listOf(2, 0, 1, 2),
                listOf(1, 2, 0, 1),
                emptyList(),
                emptyList(),
            ),
        ),
        // Level 3: 4 colors + 2 empty (6 tubes)
        LevelData(
            number = 3,
            colorCount = 4,
            emptyTubes = 2,
            tubes = listOf(
                listOf(0, 1, 2, 3),
                listOf(3, 2, 1, 0),
                listOf(1, 3, 0, 2),
                listOf(2, 0, 3, 1),
                emptyList(),
                emptyList(),
            ),
        ),
        // Level 4: 5 colors + 2 empty (7 tubes)
        LevelData(
            number = 4,
            colorCount = 5,
            emptyTubes = 2,
            tubes = listOf(
                listOf(0, 2, 4, 1),
                listOf(3, 1, 0, 4),
                listOf(4, 3, 2, 0),
                listOf(1, 4, 3, 2),
                listOf(2, 0, 1, 3),
                emptyList(),
                emptyList(),
            ),
        ),
        // Level 5: 5 colors + 2 empty (7 tubes, harder mix)
        LevelData(
            number = 5,
            colorCount = 5,
            emptyTubes = 2,
            tubes = listOf(
                listOf(2, 4, 1, 3),
                listOf(0, 3, 4, 2),
                listOf(4, 1, 2, 0),
                listOf(3, 0, 4, 1),
                listOf(1, 2, 0, 3),
                emptyList(),
                emptyList(),
            ),
        ),
        // Level 6: 6 colors + 2 empty (8 tubes)
        LevelData(
            number = 6,
            colorCount = 6,
            emptyTubes = 2,
            tubes = listOf(
                listOf(0, 3, 5, 1),
                listOf(2, 4, 0, 5),
                listOf(4, 1, 3, 0),
                listOf(5, 2, 1, 4),
                listOf(3, 0, 4, 2),
                listOf(1, 5, 2, 3),
                emptyList(),
                emptyList(),
            ),
        ),
        // Level 7: 7 colors + 2 empty (9 tubes)
        LevelData(
            number = 7,
            colorCount = 7,
            emptyTubes = 2,
            tubes = listOf(
                listOf(0, 2, 3, 6),
                listOf(1, 4, 5, 0),
                listOf(3, 4, 6, 1),
                listOf(3, 6, 0, 2),
                listOf(4, 6, 1, 2),
                listOf(5, 3, 2, 4),
                listOf(5, 1, 0, 5),
                emptyList(),
                emptyList(),
            ),
        ),
        // Level 8: 7 colors + 2 empty (9 tubes, harder mix)
        LevelData(
            number = 8,
            colorCount = 7,
            emptyTubes = 2,
            tubes = listOf(
                listOf(6, 1, 4, 2),
                listOf(0, 3, 5, 1),
                listOf(1, 4, 6, 3),
                listOf(2, 5, 0, 4),
                listOf(3, 6, 1, 5),
                listOf(4, 0, 2, 6),
                listOf(5, 2, 3, 0),
                emptyList(),
                emptyList(),
            ),
        ),
        // Level 9: 8 colors + 2 empty (10 tubes)
        LevelData(
            number = 9,
            colorCount = 8,
            emptyTubes = 2,
            tubes = listOf(
                listOf(6, 3, 5, 2),
                listOf(1, 2, 6, 3),
                listOf(2, 5, 0, 4),
                listOf(3, 6, 0, 5),
                listOf(4, 7, 1, 0),
                listOf(5, 0, 4, 7),
                listOf(6, 1, 3, 7),
                listOf(7, 2, 4, 1),
                emptyList(),
                emptyList(),
            ),
        ),
        // Level 10: 9 colors + 2 empty (11 tubes)
        LevelData(
            number = 10,
            colorCount = 9,
            emptyTubes = 2,
            tubes = listOf(
                listOf(0, 4, 7, 7),
                listOf(1, 5, 5, 3),
                listOf(2, 0, 0, 4),
                listOf(3, 2, 1, 5),
                listOf(4, 8, 3, 6),
                listOf(8, 0, 3, 7),
                listOf(6, 1, 4, 8),
                listOf(7, 2, 5, 6),
                listOf(8, 2, 6, 1),
                emptyList(),
                emptyList(),
            ),
        ),
    )

    val count: Int get() = all.size

    fun byNumber(levelNumber: Int): LevelData =
        all.firstOrNull { it.number == levelNumber } ?: all.first()
}
