package com.khai.watersort.data

import kotlinx.serialization.Serializable

/**
 * Serializable record representing a completed game session.
 */
@Serializable
data class ScoreEntry(
    val level: Int,
    val moves: Int,
    val dateTime: String,
)
