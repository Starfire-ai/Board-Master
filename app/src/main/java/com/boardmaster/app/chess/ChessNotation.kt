package com.boardmaster.app.chess

/** Standard Algebraic Notation for legal moves in a standard chess position. */
object ChessNotation {
    fun toSan(position: ChessPosition, move: ChessMove): String {
        require(move in position.legalMoves()) { "Cannot write notation for an illegal move" }
        if (move.isCastle) {
            val castle = if (move.to > move.from) "O-O" else "O-O-O"
            val next = position.play(move)
            return castle + when {
                ChessRules.isCheckmate(next) -> "#"
                next.isInCheck() -> "+"
                else -> ""
            }
        }

        val piece = position.board[move.from]
        val isPawn = piece.lowercaseChar() == 'p'
        val isCapture = position.board[move.to] != '.' || move.isEnPassant
        val competitors = position.legalMoves().filter { candidate ->
            candidate.from != move.from &&
                candidate.to == move.to &&
                position.board[candidate.from].lowercaseChar() == piece.lowercaseChar()
        }

        val disambiguation = if (isPawn) {
            if (isCapture) ('a' + move.from % 8).toString() else ""
        } else if (competitors.isEmpty()) {
            ""
        } else {
            val sameFile = competitors.any { it.from % 8 == move.from % 8 }
            val sameRank = competitors.any { it.from / 8 == move.from / 8 }
            when {
                !sameFile -> ('a' + move.from % 8).toString()
                !sameRank -> ('1' + move.from / 8).toString()
                else -> "${'a' + move.from % 8}${'1' + move.from / 8}"
            }
        }

        val san = buildString {
            if (!isPawn) append(piece.uppercaseChar())
            append(disambiguation)
            if (isCapture) append('x')
            append(squareName(move.to))
            move.promotion?.let { append('=').append(it.uppercaseChar()) }
        }
        val next = position.play(move)
        return san + when {
            ChessRules.isCheckmate(next) -> "#"
            next.isInCheck() -> "+"
            else -> ""
        }
    }
    fun toPgn(sanMoves: List<String>, result: String = "*"): String {
        require(result in setOf("1-0", "0-1", "1/2-1/2", "*")) { "Invalid PGN result" }
        return buildString {
            sanMoves.chunked(2).forEachIndexed { index, pair ->
                append(index + 1).append(". ").append(pair.first())
                if (pair.size > 1) append(' ').append(pair[1])
                append(' ')
            }
            append(result)
        }
    }

}
