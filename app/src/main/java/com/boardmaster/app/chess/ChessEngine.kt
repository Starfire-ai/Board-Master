package com.boardmaster.app.chess

/**
 * Small, dependency-free standard chess rules core.
 * Board indexing: a1 = 0, h8 = 63. Uppercase pieces are White.
 */
data class ChessMove(
    val from: Int,
    val to: Int,
    val promotion: Char? = null,
    val isEnPassant: Boolean = false,
    val isCastle: Boolean = false
) {
    fun toUci(): String = squareName(from) + squareName(to) + (promotion?.lowercaseChar()?.toString() ?: "")
}

data class ChessPosition(
    val board: CharArray,
    val whiteToMove: Boolean = true,
    val castling: String = "KQkq",
    val enPassant: Int? = null,
    val halfmoveClock: Int = 0,
    val fullmoveNumber: Int = 1
) {
    fun copyPosition(): ChessPosition = copy(board = board.copyOf())
    fun pieceAt(square: Int): Char = board[square]
    fun legalMoves(): List<ChessMove> = ChessRules.legalMoves(this)
    fun play(move: ChessMove): ChessPosition = ChessRules.apply(this, move)
    fun isInCheck(white: Boolean = whiteToMove): Boolean = ChessRules.isInCheck(this, white)
    fun toFen(): String = ChessRules.toFen(this)

    companion object {
        fun initial(): ChessPosition = fromFen("rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1")
        fun fromFen(fen: String): ChessPosition = ChessRules.fromFen(fen)
    }
}

object ChessRules {
    private val knightSteps = listOf(-2 to -1, -2 to 1, -1 to -2, -1 to 2, 1 to -2, 1 to 2, 2 to -1, 2 to 1)
    private val kingSteps = listOf(-1 to -1, -1 to 0, -1 to 1, 0 to -1, 0 to 1, 1 to -1, 1 to 0, 1 to 1)
    private val bishopDirs = listOf(-1 to -1, -1 to 1, 1 to -1, 1 to 1)
    private val rookDirs = listOf(-1 to 0, 1 to 0, 0 to -1, 0 to 1)

    fun fromFen(fen: String): ChessPosition {
        val fields = fen.trim().split(Regex("\\s+"))
        require(fields.size == 6) { "FEN must contain six fields" }
        val board = CharArray(64) { '.' }
        val ranks = fields[0].split("/")
        require(ranks.size == 8) { "FEN must contain eight ranks" }
        ranks.forEachIndexed { row, rank ->
            var file = 0
            rank.forEach { token ->
                if (token.isDigit()) {
                    require(token in '1'..'8') { "Invalid FEN empty-square count" }
                    file += token.digitToInt()
                } else {
                    require(token in "pnbrqkPNBRQK" && file < 8) { "Invalid FEN piece placement" }
                    board[(7 - row) * 8 + file] = token
                    file++
                }
            }
            require(file == 8) { "Invalid FEN rank width" }
        }
        require(fields[1] == "w" || fields[1] == "b") { "Invalid FEN active colour" }
        require(board.count { it == 'K' } == 1 && board.count { it == 'k' } == 1) { "FEN must contain one king of each colour" }
        require((0..7).none { board[it] == 'P' || board[it] == 'p' || board[56 + it] == 'P' || board[56 + it] == 'p' }) { "Pawns cannot occupy the first or eighth rank" }
        val castling = if (fields[2] == "-") "" else fields[2]
        require(castling.all { it in "KQkq" } && castling.toSet().size == castling.length) { "Invalid FEN castling rights" }
        val whiteToMove = fields[1] == "w"
        val ep = if (fields[3] == "-") null else parseSquare(fields[3])
        if (ep != null) {
            require(ep / 8 == if (whiteToMove) 5 else 2) { "Invalid FEN en-passant rank" }
            require(board[ep] == '.') { "FEN en-passant target must be empty" }
            val pawnSquare = ep + if (whiteToMove) -8 else 8
            require(board[pawnSquare] == if (whiteToMove) 'p' else 'P') { "FEN en-passant pawn is missing" }
        }
        val halfmove = fields[4].toInt()
        val fullmove = fields[5].toInt()
        require(halfmove >= 0 && fullmove >= 1) { "Invalid FEN move counters" }
        if ('K' in castling) require(board[4] == 'K' && board[7] == 'R') { "Invalid white kingside castling right" }
        if ('Q' in castling) require(board[4] == 'K' && board[0] == 'R') { "Invalid white queenside castling right" }
        if ('k' in castling) require(board[60] == 'k' && board[63] == 'r') { "Invalid black kingside castling right" }
        if ('q' in castling) require(board[60] == 'k' && board[56] == 'r') { "Invalid black queenside castling right" }
        return ChessPosition(
            board = board,
            whiteToMove = whiteToMove,
            castling = castling,
            enPassant = ep,
            halfmoveClock = halfmove,
            fullmoveNumber = fullmove
        )
    }

    fun toFen(position: ChessPosition): String {
        val placement = (7 downTo 0).joinToString("/") { rank ->
            var empty = 0
            buildString {
                for (file in 0..7) {
                    val piece = position.board[rank * 8 + file]
                    if (piece == '.') empty++ else {
                        if (empty > 0) append(empty)
                        empty = 0
                        append(piece)
                    }
                }
                if (empty > 0) append(empty)
            }
        }
        return "$placement ${if (position.whiteToMove) "w" else "b"} ${position.castling.ifEmpty { "-" }} ${position.enPassant?.let(::squareName) ?: "-"} ${position.halfmoveClock} ${position.fullmoveNumber}"
    }

    fun legalMoves(position: ChessPosition): List<ChessMove> {
        val pseudo = pseudoLegalMoves(position)
        return pseudo.filter { move ->
            val next = applyUnchecked(position, move)
            !isInCheck(next, position.whiteToMove)
        }
    }

    fun isInCheck(position: ChessPosition, white: Boolean): Boolean {
        val king = if (white) 'K' else 'k'
        val kingSquare = position.board.indexOf(king)
        if (kingSquare < 0) return true
        return isSquareAttacked(position, kingSquare, byWhite = !white)
    }

    fun isCheckmate(position: ChessPosition): Boolean =
        isInCheck(position, position.whiteToMove) && legalMoves(position).isEmpty()

    fun isStalemate(position: ChessPosition): Boolean =
        !isInCheck(position, position.whiteToMove) && legalMoves(position).isEmpty()

    fun apply(position: ChessPosition, move: ChessMove): ChessPosition {
        require(move in pseudoLegalMoves(position)) { "Illegal move" }
        val next = applyUnchecked(position, move)
        require(!isInCheck(next, position.whiteToMove)) { "Move leaves the moving side's king in check" }
        return next
    }

    /**
     * Simulates a pseudo-legal move without rejecting self-check.
     * Used by legalMoves() to test candidates and discard moves that expose the king.
     */
    private fun applyUnchecked(position: ChessPosition, move: ChessMove): ChessPosition {
        val board = position.board.copyOf()
        val piece = board[move.from]
        val captured = if (move.isEnPassant) {
            board[move.to + if (position.whiteToMove) -8 else 8]
        } else board[move.to]
        board[move.from] = '.'
        if (move.isEnPassant) board[move.to + if (position.whiteToMove) -8 else 8] = '.'
        if (move.isCastle) {
            if (move.to > move.from) {
                board[move.from + 1] = board[move.from + 3]
                board[move.from + 3] = '.'
            } else {
                board[move.from - 1] = board[move.from - 4]
                board[move.from - 4] = '.'
            }
        }
        board[move.to] = move.promotion?.let { if (position.whiteToMove) it.uppercaseChar() else it.lowercaseChar() } ?: piece

        var rights = position.castling
        when (move.from) {
            0 -> rights = rights.replace("Q", "")
            7 -> rights = rights.replace("K", "")
            56 -> rights = rights.replace("q", "")
            63 -> rights = rights.replace("k", "")
            4 -> rights = rights.replace("K", "").replace("Q", "")
            60 -> rights = rights.replace("k", "").replace("q", "")
        }
        when (move.to) {
            0 -> rights = rights.replace("Q", "")
            7 -> rights = rights.replace("K", "")
            56 -> rights = rights.replace("q", "")
            63 -> rights = rights.replace("k", "")
        }
        val nextEp = if (piece.lowercaseChar() == 'p' && kotlin.math.abs(move.to - move.from) == 16)
            (move.from + move.to) / 2 else null
        val pawnMove = piece.lowercaseChar() == 'p'
        return ChessPosition(
            board = board,
            whiteToMove = !position.whiteToMove,
            castling = rights,
            enPassant = nextEp,
            halfmoveClock = if (pawnMove || captured != '.') 0 else position.halfmoveClock + 1,
            fullmoveNumber = position.fullmoveNumber + if (!position.whiteToMove) 1 else 0
        )
    }

    private fun pseudoLegalMoves(p: ChessPosition): List<ChessMove> {
        val moves = mutableListOf<ChessMove>()
        for (from in 0..63) {
            val piece = p.board[from]
            if (piece == '.' || piece.isUpperCase() != p.whiteToMove) continue
            val row = from / 8
            val col = from % 8
            when (piece.lowercaseChar()) {
                'p' -> {
                    val dir = if (p.whiteToMove) 1 else -1
                    val start = if (p.whiteToMove) 1 else 6
                    val oneRow = row + dir
                    if (inside(oneRow, col) && p.board[oneRow * 8 + col] == '.') {
                        addPawnMove(moves, from, oneRow * 8 + col, p.whiteToMove)
                        val twoRow = row + 2 * dir
                        if (row == start && p.board[twoRow * 8 + col] == '.') moves += ChessMove(from, twoRow * 8 + col)
                    }
                    for (dc in listOf(-1, 1)) {
                        val nr = row + dir
                        val nc = col + dc
                        if (!inside(nr, nc)) continue
                        val to = nr * 8 + nc
                        val target = p.board[to]
                        if (target != '.' && target.isUpperCase() != p.whiteToMove && target.lowercaseChar() != 'k') addPawnMove(moves, from, to, p.whiteToMove)
                        else if (p.enPassant == to) moves += ChessMove(from, to, isEnPassant = true)
                    }
                }
                'n' -> knightSteps.forEach { (dr, dc) ->
                    val r = row + dr; val c = col + dc
                    if (inside(r, c)) addIfAvailable(moves, p, from, r * 8 + c)
                }
                'k' -> {
                    kingSteps.forEach { (dr, dc) ->
                        val r = row + dr; val c = col + dc
                        if (inside(r, c)) addIfAvailable(moves, p, from, r * 8 + c)
                    }
                    addCastles(moves, p, from)
                }
                'b' -> addSliding(moves, p, from, row, col, bishopDirs)
                'r' -> addSliding(moves, p, from, row, col, rookDirs)
                'q' -> addSliding(moves, p, from, row, col, bishopDirs + rookDirs)
            }
        }
        return moves
    }

    private fun addPawnMove(moves: MutableList<ChessMove>, from: Int, to: Int, white: Boolean) {
        if (to / 8 == if (white) 7 else 0) listOf('q', 'r', 'b', 'n').forEach { moves += ChessMove(from, to, it) }
        else moves += ChessMove(from, to)
    }

    private fun addIfAvailable(moves: MutableList<ChessMove>, p: ChessPosition, from: Int, to: Int) {
        val target = p.board[to]
        if (target == '.' || (target.isUpperCase() != p.whiteToMove && target.lowercaseChar() != 'k')) moves += ChessMove(from, to)
    }

    private fun addSliding(moves: MutableList<ChessMove>, p: ChessPosition, from: Int, row: Int, col: Int, dirs: List<Pair<Int, Int>>) {
        dirs.forEach { (dr, dc) ->
            var r = row + dr; var c = col + dc
            while (inside(r, c)) {
                val to = r * 8 + c
                val target = p.board[to]
                if (target == '.') moves += ChessMove(from, to)
                else {
                    if (target.isUpperCase() != p.whiteToMove && target.lowercaseChar() != 'k') moves += ChessMove(from, to)
                    break
                }
                r += dr; c += dc
            }
        }
    }

    private fun addCastles(moves: MutableList<ChessMove>, p: ChessPosition, from: Int) {
        val white = p.whiteToMove
        val home = if (white) 4 else 60
        if (from != home || isInCheck(p, white)) return
        val enemy = !white
        val kingSide = if (white) "K" else "k"
        val queenSide = if (white) "Q" else "q"
        if (kingSide in p.castling) {
            val rook = if (white) 7 else 63
            if (p.board[rook] == (if (white) 'R' else 'r') &&
                p.board[home + 1] == '.' && p.board[home + 2] == '.' &&
                !isSquareAttacked(p, home + 1, enemy) && !isSquareAttacked(p, home + 2, enemy)
            ) moves += ChessMove(home, home + 2, isCastle = true)
        }
        if (queenSide in p.castling) {
            val rook = if (white) 0 else 56
            if (p.board[rook] == (if (white) 'R' else 'r') &&
                p.board[home - 1] == '.' && p.board[home - 2] == '.' && p.board[home - 3] == '.' &&
                !isSquareAttacked(p, home - 1, enemy) && !isSquareAttacked(p, home - 2, enemy)
            ) moves += ChessMove(home, home - 2, isCastle = true)
        }
    }

    private fun isSquareAttacked(p: ChessPosition, square: Int, byWhite: Boolean): Boolean {
        val r = square / 8; val c = square % 8
        val pawnSourceRow = r + if (byWhite) -1 else 1
        for (dc in listOf(-1, 1)) {
            val pc = c + dc
            if (inside(pawnSourceRow, pc) && p.board[pawnSourceRow * 8 + pc] == if (byWhite) 'P' else 'p') return true
        }
        for ((dr, dc) in knightSteps) {
            val nr = r + dr; val nc = c + dc
            if (inside(nr, nc) && p.board[nr * 8 + nc] == if (byWhite) 'N' else 'n') return true
        }
        for ((dr, dc) in kingSteps) {
            val nr = r + dr; val nc = c + dc
            if (inside(nr, nc) && p.board[nr * 8 + nc] == if (byWhite) 'K' else 'k') return true
        }
        for ((dirs, pieces) in listOf(bishopDirs to "bq", rookDirs to "rq")) {
            dirs.forEach { (dr, dc) ->
                var nr = r + dr; var nc = c + dc
                while (inside(nr, nc)) {
                    val piece = p.board[nr * 8 + nc]
                    if (piece != '.') {
                        if (piece.isUpperCase() == byWhite && piece.lowercaseChar() in pieces) return true
                        break
                    }
                    nr += dr; nc += dc
                }
            }
        }
        return false
    }

    private fun inside(row: Int, col: Int) = row in 0..7 && col in 0..7
}

fun squareName(square: Int): String = "${'a' + square % 8}${square / 8 + 1}"
fun parseSquare(name: String): Int {
    require(name.length == 2 && name[0] in 'a'..'h' && name[1] in '1'..'8') { "Invalid square: $name" }
    return (name[1] - '1') * 8 + (name[0] - 'a')
}


/**
 * FIDE draw conditions that depend on the position or the sequence of positions.
 * Repetition accepts the complete position history, including the current position.
 */
object ChessDrawRules {
    fun positionKey(position: ChessPosition): String {
        val placement = position.board.concatToString()
        val effectiveEnPassant = position.enPassant?.takeIf { target ->
            position.legalMoves().any { it.isEnPassant && it.to == target }
        }
        return listOf(
            placement,
            if (position.whiteToMove) "w" else "b",
            position.castling.toSortedSet().joinToString(""),
            effectiveEnPassant?.let(::squareName) ?: "-"
        ).joinToString("|")
    }

    fun isThreefoldRepetition(history: List<ChessPosition>): Boolean = repetitionCount(history) >= 3

    /** Fivefold repetition is an automatic draw under the FIDE rules. */
    fun isFivefoldRepetition(history: List<ChessPosition>): Boolean = repetitionCount(history) >= 5

    private fun repetitionCount(history: List<ChessPosition>): Int {
        val current = history.lastOrNull() ?: return 0
        val key = positionKey(current)
        return history.count { positionKey(it) == key }
    }

    /** A player may claim a draw after 50 moves by each side without a pawn move or capture. */
    fun canClaimFiftyMoveDraw(position: ChessPosition): Boolean =
        position.halfmoveClock >= 100 && !ChessRules.isCheckmate(position)

    /** The game is automatically drawn after 75 moves by each side, unless the last move checkmated. */
    fun isSeventyFiveMoveDraw(position: ChessPosition): Boolean =
        position.halfmoveClock >= 150 && !ChessRules.isCheckmate(position)

    fun isInsufficientMaterial(position: ChessPosition): Boolean {
        val pieces = position.board.filter { it != '.' }
        if (pieces.any { it.lowercaseChar() in "pqr" }) return false
        val minors = pieces.filter { it.lowercaseChar() in "bn" }
        if (minors.isEmpty()) return true
        if (minors.size == 1) return true
        if (minors.all { it.lowercaseChar() == 'b' }) {
            val bishopSquares = position.board.indices.filter { position.board[it].lowercaseChar() == 'b' }
            val squareColours = bishopSquares.map { (it / 8 + it % 8) % 2 }.toSet()
            return squareColours.size == 1
        }
        return false
    }
}
