package com.khai.watersort.logic

import java.util.PriorityQueue

/**
 * Pure Kotlin Water Sort solver using best-first / heuristic BFS with canonical state pruning.
 * Verifies level solvability and returns a winning sequence of (fromIndex, toIndex) moves.
 */
object WaterSortSolver {
    private data class Node(
        val state: GameState,
        val path: List<Pair<Int, Int>>,
        val score: Int,
    )

    /**
     * Searches for a valid solution path from [initialState].
     * Uses canonical sorted tube signatures and symmetry pruning to handle up to 9-color levels quickly.
     */
    fun solve(initialState: GameState, maxVisitedStates: Int = 150_000): List<Pair<Int, Int>>? {
        if (initialState.isWon()) return emptyList()

        val visited = HashSet<String>(minOf(maxVisitedStates, 16_384))
        val queue = PriorityQueue<Node>(compareBy<Node> { it.score }.thenBy { it.path.size })

        val startKey = initialState.canonicalKey()
        visited.add(startKey)
        queue.add(Node(initialState, emptyList(), heuristic(initialState)))

        while (queue.isNotEmpty() && visited.size < maxVisitedStates) {
            val current = queue.poll() ?: break
            val state = current.state
            val tubes = state.tubes

            var seenEmptyTarget = false
            for (from in tubes.indices) {
                val src = tubes[from]
                if (src.isEmpty || src.isSolvedFull) continue

                seenEmptyTarget = false
                for (to in tubes.indices) {
                    if (from == to) continue
                    val dst = tubes[to]
                    if (!state.canPour(from, to)) continue

                    // Prune pointless move: pouring a single-color tube into an empty tube
                    if (dst.isEmpty && src.isSingleColor) continue

                    // Prune duplicate empty target tubes (all empty tubes are equivalent)
                    if (dst.isEmpty) {
                        if (seenEmptyTarget) continue
                        seenEmptyTarget = true
                    }

                    // Prune partial pours that leave same color behind unless target fills a single color
                    val pourAmount = state.pourAmount(from, to)
                    if (pourAmount < src.topBlockSize && dst.isEmpty) continue

                    val result = state.pour(from, to) ?: continue
                    val next = result.newState
                    if (next.isWon()) {
                        return current.path + (from to to)
                    }

                    val key = next.canonicalKey()
                    if (visited.add(key)) {
                        val nextPath = current.path + (from to to)
                        val priority = heuristic(next) + nextPath.size / 4
                        queue.add(Node(next, nextPath, priority))
                    }
                }
            }
        }
        return null
    }

    /**
     * Lower score = closer to solved state.
     * Counts color transitions inside tubes plus rewards completed tubes and empty tubes.
     */
    private fun heuristic(state: GameState): Int {
        var score = 0
        for (tube in state.tubes) {
            if (tube.isEmpty) {
                score -= 2
                continue
            }
            if (tube.isSolvedFull) {
                score -= 6
                continue
            }
            var transitions = 0
            for (i in 1 until tube.layers.size) {
                if (tube.layers[i] != tube.layers[i - 1]) {
                    transitions++
                }
            }
            score += transitions * 4 + (if (tube.isSingleColor) 0 else 2)
        }
        return score
    }
}
