package com.khai.watersort.logic

/**
 * 10 màn chơi, độ khó tăng dần.
 * Mỗi ống liệt kê màu từ đáy (chỉ số 0) lên miệng ống; mỗi màu xuất hiện đúng 4 lần.
 *
 * Độ khó được đo bằng số bước tối thiểu để thắng (tìm bằng BFS duyệt hết mọi trạng thái).
 * Số bước tối thiểu tăng dần qua từng màn: 7, 10, 13, 15, 18, 19, 21, 25, 26, 31.
 * Bài test LevelDifficultyTest kiểm tra lại điều này mỗi lần chạy test.
 */
object Levels {
    val all: List<LevelData> = listOf(
        // Màn 1: Làm quen: 2 màu + 2 ống rỗng (tối thiểu 7 bước)
        LevelData(
            number = 1,
            colorCount = 2,
            emptyTubes = 2,
            tubes = listOf(
                listOf(1, 0, 1, 0),
                listOf(1, 0, 1, 0),
                emptyList(),
                emptyList(),
            ),
        ),
        // Màn 2: 3 màu + 2 ống rỗng (tối thiểu 10 bước)
        LevelData(
            number = 2,
            colorCount = 3,
            emptyTubes = 2,
            tubes = listOf(
                listOf(2, 0, 2, 1),
                listOf(0, 2, 0, 1),
                listOf(1, 0, 2, 1),
                emptyList(),
                emptyList(),
            ),
        ),
        // Màn 3: 4 màu + 2 ống rỗng (tối thiểu 13 bước)
        LevelData(
            number = 3,
            colorCount = 4,
            emptyTubes = 2,
            tubes = listOf(
                listOf(1, 3, 2, 3),
                listOf(0, 2, 2, 1),
                listOf(0, 3, 0, 2),
                listOf(3, 1, 0, 1),
                emptyList(),
                emptyList(),
            ),
        ),
        // Màn 4: 5 màu, dễ + 2 ống rỗng (tối thiểu 15 bước)
        LevelData(
            number = 4,
            colorCount = 5,
            emptyTubes = 2,
            tubes = listOf(
                listOf(1, 2, 3, 4),
                listOf(4, 3, 0, 0),
                listOf(3, 1, 4, 1),
                listOf(0, 2, 1, 2),
                listOf(2, 0, 3, 4),
                emptyList(),
                emptyList(),
            ),
        ),
        // Màn 5: 5 màu, trộn kỹ hơn + 2 ống rỗng (tối thiểu 18 bước)
        LevelData(
            number = 5,
            colorCount = 5,
            emptyTubes = 2,
            tubes = listOf(
                listOf(2, 0, 1, 4),
                listOf(2, 4, 3, 0),
                listOf(3, 1, 4, 2),
                listOf(3, 4, 0, 1),
                listOf(2, 1, 3, 0),
                emptyList(),
                emptyList(),
            ),
        ),
        // Màn 6: 6 màu + 2 ống rỗng (tối thiểu 19 bước)
        LevelData(
            number = 6,
            colorCount = 6,
            emptyTubes = 2,
            tubes = listOf(
                listOf(4, 1, 3, 4),
                listOf(0, 5, 2, 5),
                listOf(3, 2, 0, 4),
                listOf(1, 2, 0, 5),
                listOf(3, 3, 1, 0),
                listOf(1, 5, 4, 2),
                emptyList(),
                emptyList(),
            ),
        ),
        // Màn 7: 7 màu + 2 ống rỗng (tối thiểu 21 bước)
        LevelData(
            number = 7,
            colorCount = 7,
            emptyTubes = 2,
            tubes = listOf(
                listOf(0, 4, 2, 6),
                listOf(4, 5, 5, 3),
                listOf(6, 2, 1, 4),
                listOf(5, 0, 6, 2),
                listOf(3, 6, 1, 3),
                listOf(4, 1, 0, 0),
                listOf(2, 3, 1, 5),
                emptyList(),
                emptyList(),
            ),
        ),
        // Màn 8: 7 màu, nhiều ngõ cụt + 2 ống rỗng (tối thiểu 25 bước)
        LevelData(
            number = 8,
            colorCount = 7,
            emptyTubes = 2,
            tubes = listOf(
                listOf(1, 6, 3, 1),
                listOf(5, 4, 2, 5),
                listOf(3, 2, 6, 2),
                listOf(0, 6, 4, 0),
                listOf(0, 5, 2, 1),
                listOf(1, 4, 3, 0),
                listOf(3, 6, 5, 4),
                emptyList(),
                emptyList(),
            ),
        ),
        // Màn 9: 8 màu + 2 ống rỗng (tối thiểu 26 bước)
        LevelData(
            number = 9,
            colorCount = 8,
            emptyTubes = 2,
            tubes = listOf(
                listOf(5, 1, 6, 4),
                listOf(4, 2, 6, 1),
                listOf(3, 1, 6, 0),
                listOf(3, 5, 6, 0),
                listOf(2, 1, 2, 0),
                listOf(3, 5, 4, 7),
                listOf(0, 4, 7, 7),
                listOf(3, 7, 2, 5),
                emptyList(),
                emptyList(),
            ),
        ),
        // Màn 10: 9 màu, khó nhất + 2 ống rỗng (tối thiểu 31 bước)
        LevelData(
            number = 10,
            colorCount = 9,
            emptyTubes = 2,
            tubes = listOf(
                listOf(5, 2, 7, 1),
                listOf(5, 3, 0, 2),
                listOf(3, 6, 2, 0),
                listOf(8, 0, 3, 4),
                listOf(0, 6, 8, 7),
                listOf(1, 5, 4, 3),
                listOf(8, 7, 4, 8),
                listOf(5, 6, 1, 2),
                listOf(1, 6, 7, 4),
                emptyList(),
                emptyList(),
            ),
        ),
    )

    val count: Int get() = all.size

    fun byNumber(levelNumber: Int): LevelData =
        all.firstOrNull { it.number == levelNumber } ?: all.first()
}
