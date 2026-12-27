package com.khai.watersort.logic

/**
 * Bộ giải chính xác bằng BFS (tìm kiếm theo chiều rộng).
 *
 * BFS duyệt mọi trạng thái theo từng "lớp" số bước: 0 bước, 1 bước, 2 bước...
 * nên lời giải đầu tiên tìm thấy luôn là lời giải NGẮN NHẤT. Nếu duyệt hết mà
 * không thắng được thì màn đó chắc chắn không giải được (không phụ thuộc may rủi
 * như bộ giải heuristic cũ).
 *
 * Hai trạng thái chỉ khác thứ tự các ống được coi là một (canonicalKey), nhờ vậy
 * số trạng thái của 10 màn chỉ vài chục nghìn, chạy dưới 1 giây.
 */
object WaterSortSolver {

    /**
     * Trả về danh sách nước đi (ống nguồn, ống đích) ngắn nhất để thắng,
     * hoặc null nếu không thể thắng (hoặc vượt quá [maxStates] trạng thái).
     */
    fun solve(initialState: GameState, maxStates: Int = 2_000_000): List<Pair<Int, Int>>? {
        if (initialState.isWon()) return emptyList()

        val startKey = initialState.canonicalKey()
        // key -> (key trạng thái cha, nước đi dẫn tới nó)
        val parent = HashMap<String, Pair<String, Pair<Int, Int>>?>()
        parent[startKey] = null

        var frontier = listOf(initialState)
        while (frontier.isNotEmpty()) {
            val next = ArrayList<GameState>()
            for (state in frontier) {
                val stateKey = state.canonicalKey()
                for (from in state.tubes.indices) {
                    val src = state.tubes[from]
                    if (src.isEmpty || src.isSolvedFull) continue
                    for (to in state.tubes.indices) {
                        val result = state.pour(from, to) ?: continue
                        val nextState = result.newState
                        val key = nextState.canonicalKey()
                        if (key in parent) continue
                        parent[key] = stateKey to (from to to)
                        if (nextState.isWon()) return buildPath(parent, key)
                        if (parent.size > maxStates) return null
                        next.add(nextState)
                    }
                }
            }
            frontier = next
        }
        return null
    }

    /** Số bước tối thiểu để thắng, hoặc null nếu không giải được. */
    fun minimumMoves(initialState: GameState): Int? = solve(initialState)?.size

    private fun buildPath(
        parent: Map<String, Pair<String, Pair<Int, Int>>?>,
        endKey: String,
    ): List<Pair<Int, Int>> {
        val moves = ArrayList<Pair<Int, Int>>()
        var key = endKey
        while (true) {
            val link = parent[key] ?: break
            moves.add(link.second)
            key = link.first
        }
        return moves.reversed()
    }
}
