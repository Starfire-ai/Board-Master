package com.boardmaster.app.chess

import kotlin.math.abs

/**
 * Offline fallback chess opponent. This is a compact alpha-beta engine, not Stockfish.
 * Difficulty controls search depth and a hard time budget prevents unbounded searches.
 */
object ChessAi {
    private const val MATE = 100_000
    private val values = mapOf('p' to 100, 'n' to 320, 'b' to 335, 'r' to 500, 'q' to 900, 'k' to 20_000)

    fun bestMove(position: ChessPosition, difficulty: Int): ChessMove? {
        require(difficulty in 1..8)
        val maxDepth = when (difficulty) {
            1 -> 1
            2 -> 2
            3 -> 2
            4 -> 3
            5 -> 3
            6 -> 4
            7 -> 4
            else -> 5
        }
        val budgetMs = 250L + difficulty * 180L
        val deadline = System.nanoTime() + budgetMs * 1_000_000L
        val moves = orderedMoves(position)
        if (moves.isEmpty()) return null
        var best = moves.first()
        for (depth in 1..maxDepth) {
            try {
                var alpha = -MATE
                var iterationBest = best
                for (move in orderedMoves(position)) {
                    checkTime(deadline)
                    val score = -search(position.play(move), depth - 1, -MATE, -alpha, 1, deadline)
                    if (score > alpha) {
                        alpha = score
                        iterationBest = move
                    }
                }
                best = iterationBest
            } catch (_: SearchTimeout) {
                break
            }
        }
        return best
    }

    private fun search(
        position: ChessPosition,
        depth: Int,
        alphaInput: Int,
        beta: Int,
        ply: Int,
        deadline: Long
    ): Int {
        checkTime(deadline)
        val legal = position.legalMoves()
        if (legal.isEmpty()) return if (position.isInCheck()) -MATE + ply else 0
        if (depth <= 0) return evaluate(position)
        var alpha = alphaInput
        for (move in orderedMoves(position, legal)) {
            val score = -search(position.play(move), depth - 1, -beta, -alpha, ply + 1, deadline)
            if (score > alpha) alpha = score
            if (alpha >= beta) break
        }
        return alpha
    }

    private fun evaluate(position: ChessPosition): Int {
        var whiteScore = 0
        position.board.forEachIndexed { square, piece ->
            if (piece == '.') return@forEachIndexed
            val base = values.getValue(piece.lowercaseChar())
            val row = square / 8
            val col = square % 8
            val center = 7 - (abs(3 - row) + abs(3 - col))
            val positional = when (piece.lowercaseChar()) {
                'p' -> if (piece.isUpperCase()) row * 5 + center else (7 - row) * 5 + center
                'n', 'b' -> center * 5
                else -> 0
            }
            val score = base + positional
            whiteScore += if (piece.isUpperCase()) score else -score
        }
        val mobility = position.legalMoves().size * 2
        whiteScore += if (position.whiteToMove) mobility else -mobility
        return if (position.whiteToMove) whiteScore else -whiteScore
    }

    private fun orderedMoves(position: ChessPosition, source: List<ChessMove> = position.legalMoves()): List<ChessMove> =
        source.sortedByDescending { move ->
            val captured = position.board[move.to]
            val captureScore = if (captured == '.') 0 else values.getValue(captured.lowercaseChar()) * 10 -
                values.getValue(position.board[move.from].lowercaseChar())
            captureScore + (move.promotion?.let { values.getValue(it.lowercaseChar()) } ?: 0)
        }

    private fun checkTime(deadline: Long) {
        if (System.nanoTime() >= deadline) throw SearchTimeout
    }

    private object SearchTimeout : RuntimeException()
}
