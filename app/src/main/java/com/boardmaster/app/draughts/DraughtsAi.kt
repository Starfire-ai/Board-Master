package com.boardmaster.app.draughts

data class DraughtsAiResult(
    val move: DraughtsMove,
    val completedDepth: Int,
    val nodes: Long,
    val evaluation: Int
)

/**
 * Offline negamax/alpha-beta search. It consumes the same ruleset as the game
 * and never generates moves outside that ruleset.
 */
object DraughtsAi {
    private const val INFINITY = 1_000_000
    private const val MATE = 100_000

    private data class Entry(val depth: Int, val score: Int, val best: DraughtsMove, val exact: Boolean)
    private object SearchTimeout : RuntimeException()

    fun chooseMove(
        position: DraughtsPosition,
        rules: DraughtsRuleset,
        level: Int
    ): DraughtsAiResult? {
        val rootMoves = DraughtsEngine.legalMoves(position, rules)
        if (rootMoves.isEmpty()) return null
        if (rootMoves.size == 1) return DraughtsAiResult(rootMoves.first(), 1, 1, 0)

        val safeLevel = level.coerceIn(1, 8)
        val budgetMillis = longArrayOf(70, 120, 220, 350, 550, 850, 1300, 1900)[safeLevel - 1]
        val deadline = System.nanoTime() + budgetMillis * 1_000_000L
        val table = HashMap<String, Entry>(32_768)
        var bestMove = rootMoves.first()
        var bestScore = -INFINITY
        var completedDepth = 0
        var nodes = 0L

        for (depth in 1..10) {
            try {
                var iterationBest = bestMove
                var iterationScore = -INFINITY
                var alpha = -INFINITY
                val ordered = orderMoves(position, rootMoves, rules, table[searchKey(position, rules)]?.best)
                for (move in ordered) {
                    checkTime(deadline, nodes)
                    val child = DraughtsEngine.applyGenerated(position, move, rules)
                    val score = -negamax(child, depth - 1, -INFINITY, -alpha, 1, rules, deadline, table, Counter(nodes))
                    nodes = searchNodes
                    if (score > iterationScore) {
                        iterationScore = score
                        iterationBest = move
                    }
                    if (score > alpha) alpha = score
                }
                bestMove = iterationBest
                bestScore = iterationScore
                completedDepth = depth
            } catch (_: SearchTimeout) {
                break
            }
        }
        return DraughtsAiResult(bestMove, completedDepth, nodes, bestScore)
    }

    private data class Counter(var value: Long)
    private var searchNodes: Long = 0

    private fun negamax(
        position: DraughtsPosition,
        depth: Int,
        alphaStart: Int,
        beta: Int,
        ply: Int,
        rules: DraughtsRuleset,
        deadline: Long,
        table: MutableMap<String, Entry>,
        counter: Counter
    ): Int {
        counter.value++
        searchNodes = counter.value
        if ((counter.value and 127L) == 0L && System.nanoTime() >= deadline) throw SearchTimeout

        if (DraughtsDrawRules.isThreefoldRepetition(position) ||
            (rules.id == "english" && DraughtsDrawRules.isEnglishFortyMoveDraw(position)) ||
            (rules.id == "international" && DraughtsDrawRules.isInternationalTwentyFiveMoveDraw(position))
        ) return 0

        if (depth <= 0) return evaluate(position)
        val moves = DraughtsEngine.legalMoves(position, rules)
        if (moves.isEmpty()) return -MATE + ply

        val key = searchKey(position, rules)
        val cached = table[key]
        if (cached != null && cached.depth >= depth && cached.exact) return cached.score

        var alpha = alphaStart
        var bestScore = -INFINITY
        var bestMove = moves.first()
        var cutoff = false
        val ordered = orderMoves(position, moves, rules, cached?.best)
        for (move in ordered) {
            val child = DraughtsEngine.applyGenerated(position, move, rules)
            val score = -negamax(child, depth - 1, -beta, -alpha, ply + 1, rules, deadline, table, counter)
            if (score > bestScore) {
                bestScore = score
                bestMove = move
            }
            if (score > alpha) alpha = score
            if (alpha >= beta) {
                cutoff = true
                break
            }
        }
        if (!cutoff) table[key] = Entry(depth, bestScore, bestMove, true)
        return bestScore
    }

    private fun evaluate(position: DraughtsPosition): Int {
        var score = 0
        val center = (position.size - 1) / 2.0
        for (square in position.board.indices) {
            val piece = position.board[square]
            if (piece == '.') continue
            val row = square / position.size
            val col = square % position.size
            val king = piece.isUpperCase()
            val white = piece.lowercaseChar() == 'w'
            val material = if (king) 310 else 100
            val advancement = if (king) 0 else if (white) (position.size - 1 - row) * 3 else row * 3
            val centrality = (position.size - (kotlin.math.abs(col - center) + kotlin.math.abs(row - center))).toInt()
            val value = material + advancement + centrality
            score += if (white == (position.sideToMove == DraughtsSide.WHITE)) value else -value
        }
        return score
    }

    private fun orderMoves(
        position: DraughtsPosition,
        moves: List<DraughtsMove>,
        rules: DraughtsRuleset,
        preferred: DraughtsMove?
    ): List<DraughtsMove> = moves.sortedByDescending { move ->
        val piece = position.board[move.from]
        val promotionRow = if (piece.lowercaseChar() == 'w') 0 else position.size - 1
        val promotes = !piece.isUpperCase() && move.destination / position.size == promotionRow
        (if (move == preferred) 1_000_000 else 0) +
            move.captured.size * 10_000 +
            (if (promotes) 2_000 else 0) +
            (if (piece.isUpperCase()) 100 else 0)
    }

    private fun searchKey(position: DraughtsPosition, rules: DraughtsRuleset): String {
        val boardKey = DraughtsEngine.positionKey(position.board, position.sideToMove)
        val repeats = position.historyKeys.count { it == boardKey }
        return "${rules.id}|$boardKey|${position.quietKingPlies}|$repeats"
    }

    private fun checkTime(deadline: Long, nodes: Long) {
        if ((nodes and 127L) == 0L && System.nanoTime() >= deadline) throw SearchTimeout
    }
}
