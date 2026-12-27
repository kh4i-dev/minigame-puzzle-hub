package com.khai.watersort.data

import com.khai.watersort.games.GameId
import kotlinx.serialization.Serializable

/**
 * Serializable record representing a completed game session.
 * [game] có giá trị mặc định là water sort nên lịch sử lưu từ bản cũ vẫn đọc được.
 */
@Serializable
data class ScoreEntry(
    val level: Int,
    val moves: Int,
    val dateTime: String,
    val game: String = GameId.WATER_SORT.key,
)
