package com.boardmaster.app.draughts

object DraughtsNotation {
    fun squareNumber(square: Int, rules: DraughtsRuleset): Int {
        require(square in 0 until rules.boardSize * rules.boardSize)
        val row = square / rules.boardSize
        val col = square % rules.boardSize
        require((row + col) % 2 == rules.darkSquareParity) { "Only playable squares have draughts numbers" }
        return row * (rules.boardSize / 2) + col / 2 + 1
    }

    fun format(move: DraughtsMove, rules: DraughtsRuleset): String {
        val route = listOf(move.from) + move.landings
        val separator = if (move.isCapture) "x" else "-"
        return route.joinToString(separator) { squareNumber(it, rules).toString() }
    }
}
