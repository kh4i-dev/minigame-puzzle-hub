package com.khai.watersort.logic

const val TUBE_CAPACITY = 4

/**
 * Pure Kotlin representation of a single test tube.
 * [layers] stores color IDs from bottom (index 0) to top (lastIndex).
 */
data class Tube(val layers: List<Int> = emptyList()) {
    val size: Int get() = layers.size
    val isEmpty: Boolean get() = layers.isEmpty()
    val isFull: Boolean get() = layers.size >= TUBE_CAPACITY
    val freeSpace: Int get() = (TUBE_CAPACITY - layers.size).coerceAtLeast(0)
    val topColor: Int? get() = layers.lastOrNull()

    /**
     * Number of contiguous layers at the top of the tube sharing the same color.
     */
    val topBlockSize: Int
        get() {
            val top = topColor ?: return 0
            var count = 0
            for (i in layers.lastIndex downTo 0) {
                if (layers[i] == top) count++ else break
            }
            return count
        }

    /**
     * True if the tube holds only a single color (even if partially filled).
     */
    val isSingleColor: Boolean
        get() = layers.isNotEmpty() && layers.all { it == layers[0] }

    /**
     * True if the tube is completely filled with a single color.
     */
    val isSolvedFull: Boolean
        get() = isFull && isSingleColor

    /**
     * True if the tube satisfies the win condition (empty or full single color).
     */
    val isSolvedOrEmpty: Boolean
        get() = isEmpty || isSolvedFull

    fun signature(): String = layers.joinToString(",")
}
