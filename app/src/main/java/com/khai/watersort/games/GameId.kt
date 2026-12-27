package com.khai.watersort.games

import com.khai.watersort.games.lights.LightsLevels
import com.khai.watersort.games.pipes.PipeLevels
import com.khai.watersort.games.slide.SlideLevels
import com.khai.watersort.logic.Levels

/** Danh sách các game trong hub. [key] dùng làm khóa lưu dữ liệu, không được đổi về sau. */
enum class GameId(val key: String, val levelCount: Int) {
    WATER_SORT("water_sort", Levels.count),
    PIPES("pipes", PipeLevels.count),
    SLIDE("slide", SlideLevels.count),
    LIGHTS("lights", LightsLevels.count),

    /** Chế độ Khó ngẫu nhiên của Xếp nước: mọi ván ghi vào "màn 1". */
    WATER_SORT_RANDOM("water_sort_random", 1);

    companion object {
        fun fromKey(key: String): GameId = entries.firstOrNull { it.key == key } ?: WATER_SORT

        /** Các game lưu tiến trình riêng (water sort thường dùng khóa cũ để không mất dữ liệu bản trước). */
        val miniGames: List<GameId> get() = listOf(PIPES, SLIDE, LIGHTS, WATER_SORT_RANDOM)

        /** Các thẻ hiện trên màn hình chọn game. */
        val hubGames: List<GameId> get() = listOf(WATER_SORT, PIPES, SLIDE, LIGHTS)
    }
}
