package com.boardmaster.app.go

import kotlin.math.abs

/**
 * Lightweight offline tactical opponent. It is a rules-aware baseline, not KataGo.
 * Difficulty selects progressively stronger candidates from a one-ply tactical ranking.
 */
object GoAi {
    private data class Group(val stones: Set<Int>, val liberties: Set<Int>)

    fun bestMove(position: GoPosition, rules: GoRuleset, difficulty: Int): GoMove? {
        require(difficulty in 1..8)
        val candidates = position.legalMoves(rules).filterNot { it.isPass }
        if (candidates.isEmpty()) return GoMove.pass()
        val ranked = candidates.map { move ->
            val next = position.play(move, rules)
            move to evaluate(position, next, move, rules)
        }.sortedByDescending { it.second }
        val rank = (8 - difficulty).coerceAtMost(ranked.lastIndex)
        return ranked[rank].first
    }

    private fun evaluate(before: GoPosition, after: GoPosition, move: GoMove, rules: GoRuleset): Int {
        val point = requireNotNull(move.point)
        val size = after.size
        val colour = if (before.blackToMove) 1 else 2
        val enemy = 3 - colour
        val ownPrisoners = if (colour == 1) after.prisonersBlack - before.prisonersBlack
            else after.prisonersWhite - before.prisonersWhite
        val ownGroup = groupAt(after.board, point, size)
        var score = ownPrisoners * 140 + ownGroup.stones.size * 3 + ownGroup.liberties.size * 12
        if (ownGroup.liberties.size == 1) score -= 240
        if (ownGroup.liberties.size == 2) score -= 35

        val visited = mutableSetOf<Int>()
        for (index in after.board.indices) {
            if (after.board[index] != enemy || index in visited) continue
            val group = groupAt(after.board, index, size)
            visited += group.stones
            if (group.liberties.size == 1) score += 55 + group.stones.size * 12
        }

        val row = point / size
        val col = point % size
        val neighbours = neighbours(point, size)
        val friendly = neighbours.count { after.board[it] == colour }
        val opposing = neighbours.count { after.board[it] == enemy }
        score += friendly * 14 + opposing * 5

        // Favour useful extension points around the third and fourth lines rather than filling the centre.
        val edgeDistance = minOf(row, col, size - 1 - row, size - 1 - col)
        val preferred = if (size == 9) 2 else 3
        score += (4 - abs(edgeDistance - preferred)).coerceAtLeast(-2) * 3
        if (rules.scoring == GoScoring.AREA && ownGroup.liberties.size >= 3) score += 4
        return score
    }

    private fun groupAt(board: IntArray, start: Int, size: Int): Group {
        val colour = board[start]
        val stones = mutableSetOf<Int>()
        val liberties = mutableSetOf<Int>()
        val queue = ArrayDeque<Int>()
        queue.add(start)
        stones.add(start)
        while (queue.isNotEmpty()) {
            val point = queue.removeFirst()
            for (next in neighbours(point, size)) {
                when (board[next]) {
                    0 -> liberties += next
                    colour -> if (stones.add(next)) queue.add(next)
                }
            }
        }
        return Group(stones, liberties)
    }

    private fun neighbours(point: Int, size: Int): List<Int> {
        val row = point / size
        val col = point % size
        return buildList(4) {
            if (row > 0) add(point - size)
            if (row < size - 1) add(point + size)
            if (col > 0) add(point - 1)
            if (col < size - 1) add(point + 1)
        }
    }
}
