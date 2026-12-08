package com.boardmaster.app.draughts

enum class DraughtsSide { WHITE, BLACK }

data class DraughtsMove(
    val from: Int,
    val landings: List<Int>,
    val captured: List<Int> = emptyList()
) {
    val isCapture: Boolean get() = captured.isNotEmpty()
    val destination: Int get() = landings.last()
}

data class DraughtsRuleset(
    val id: String,
    val boardSize: Int,
    val startingRows: Int,
    val darkSquareParity: Int = 1,
    val whiteStarts: Boolean,
    val menCaptureBackward: Boolean,
    val flyingKings: Boolean,
    val maximumCapture: Boolean,
    val promotionStopsSequence: Boolean = true,
    val promoteImmediatelyDuringCapture: Boolean = false
) {
    init {
        require(boardSize >= 6 && boardSize % 2 == 0)
        require(startingRows > 0 && startingRows * 2 < boardSize)
        require(darkSquareParity in 0..1)
    }
}

object DraughtsVariants {
    val ENGLISH = DraughtsRuleset(
        id = "english",
        boardSize = 8,
        startingRows = 3,
        whiteStarts = false,
        menCaptureBackward = false,
        flyingKings = false,
        maximumCapture = false
    )

    val RUSSIAN = DraughtsRuleset(
        id = "russian",
        boardSize = 8,
        startingRows = 3,
        whiteStarts = true,
        menCaptureBackward = true,
        flyingKings = true,
        maximumCapture = false,
        promotionStopsSequence = false,
        promoteImmediatelyDuringCapture = true
    )

    val INTERNATIONAL = DraughtsRuleset(
        id = "international",
        boardSize = 10,
        startingRows = 4,
        whiteStarts = true,
        menCaptureBackward = true,
        flyingKings = true,
        maximumCapture = true,
        promotionStopsSequence = false
    )
}

data class DraughtsPosition(
    val size: Int,
    val board: CharArray,
    val sideToMove: DraughtsSide,
    val quietKingPlies: Int = 0,
    val historyKeys: List<String> = emptyList()
) {
    fun legalMoves(rules: DraughtsRuleset): List<DraughtsMove> = DraughtsEngine.legalMoves(this, rules)
    fun play(move: DraughtsMove, rules: DraughtsRuleset): DraughtsPosition = DraughtsEngine.apply(this, move, rules)
    fun pieceAt(square: Int): Char = board[square]

    companion object {
        fun initial(rules: DraughtsRuleset): DraughtsPosition {
            val board = CharArray(rules.boardSize * rules.boardSize) { '.' }
            for (row in 0 until rules.startingRows) {
                for (col in 0 until rules.boardSize) {
                    if ((row + col) % 2 == rules.darkSquareParity) board[row * rules.boardSize + col] = 'b'
                }
            }
            for (row in rules.boardSize - rules.startingRows until rules.boardSize) {
                for (col in 0 until rules.boardSize) {
                    if ((row + col) % 2 == rules.darkSquareParity) board[row * rules.boardSize + col] = 'w'
                }
            }
            val side = if (rules.whiteStarts) DraughtsSide.WHITE else DraughtsSide.BLACK
            val key = DraughtsEngine.positionKey(board, side)
            return DraughtsPosition(
                size = rules.boardSize,
                board = board,
                sideToMove = side,
                historyKeys = listOf(key)
            )
        }
    }
}

object DraughtsEngine {
    private val diagonals = listOf(-1 to -1, -1 to 1, 1 to -1, 1 to 1)

    fun legalMoves(position: DraughtsPosition, rules: DraughtsRuleset): List<DraughtsMove> {
        require(position.size == rules.boardSize && position.board.size == position.size * position.size)
        val captures = mutableListOf<DraughtsMove>()
        for (square in position.board.indices) {
            val piece = position.board[square]
            if (piece == '.' || sideOf(piece) != position.sideToMove) continue
            collectCaptures(position.board, square, square, piece, emptySet(), emptyList(), emptyList(), rules, captures)
        }
        if (captures.isNotEmpty()) {
            return if (rules.maximumCapture) {
                val maximum = captures.maxOf { it.captured.size }
                captures.filter { it.captured.size == maximum }
            } else captures
        }

        val quiet = mutableListOf<DraughtsMove>()
        for (from in position.board.indices) {
            val piece = position.board[from]
            if (piece == '.' || sideOf(piece) != position.sideToMove) continue
            quietMoves(position.board, from, piece, rules).forEach { to ->
                quiet += DraughtsMove(from, listOf(to))
            }
        }
        return quiet
    }

    fun apply(position: DraughtsPosition, move: DraughtsMove, rules: DraughtsRuleset): DraughtsPosition {
        require(move in legalMoves(position, rules)) { "Illegal draughts move" }
        return applyGenerated(position, move, rules)
    }

    internal fun applyGenerated(position: DraughtsPosition, move: DraughtsMove, rules: DraughtsRuleset): DraughtsPosition {
        val board = position.board.copyOf()
        val piece = board[move.from]
        board[move.from] = '.'
        move.captured.forEach { board[it] = '.' }
        var finalPiece = piece
        val finalRow = move.destination / position.size
        val crossedPromotionRow = move.landings.any { landing ->
            val row = landing / position.size
            (piece == 'w' && row == 0) || (piece == 'b' && row == position.size - 1)
        }
        if (piece == 'w' && (finalRow == 0 || (rules.promoteImmediatelyDuringCapture && crossedPromotionRow))) finalPiece = 'W'
        if (piece == 'b' && (finalRow == position.size - 1 || (rules.promoteImmediatelyDuringCapture && crossedPromotionRow))) finalPiece = 'B'
        board[move.destination] = finalPiece
        val nextSide = if (position.sideToMove == DraughtsSide.WHITE) DraughtsSide.BLACK else DraughtsSide.WHITE
        val quietKingPlies = if (move.isCapture || piece == 'w' || piece == 'b') 0 else position.quietKingPlies + 1
        val key = positionKey(board, nextSide)
        return DraughtsPosition(
            size = position.size,
            board = board,
            sideToMove = nextSide,
            quietKingPlies = quietKingPlies,
            historyKeys = position.historyKeys + key
        )
    }

    fun isGameOver(position: DraughtsPosition, rules: DraughtsRuleset): Boolean =
        legalMoves(position, rules).isEmpty() ||
            position.board.none { it != '.' && sideOf(it) == position.sideToMove }

    fun positionKey(board: CharArray, side: DraughtsSide): String =
        board.concatToString() + if (side == DraughtsSide.WHITE) "|W" else "|B"

    private fun collectCaptures(
        board: CharArray,
        origin: Int,
        current: Int,
        piece: Char,
        captured: Set<Int>,
        landings: List<Int>,
        capturedOrder: List<Int>,
        rules: DraughtsRuleset,
        output: MutableList<DraughtsMove>
    ) {
        val options = captureOptions(board, current, piece, captured, rules)
        if (options.isEmpty()) {
            if (capturedOrder.isNotEmpty()) output += DraughtsMove(origin, landings, capturedOrder)
            return
        }

        for ((victim, landing) in options) {
            val nextBoard = board.copyOf()
            nextBoard[current] = '.'
            nextBoard[landing] = piece
            val nextCaptured = captured + victim
            val nextLandings = landings + landing
            val nextCapturedOrder = capturedOrder + victim
            val promotedOnThisLanding =
                (piece == 'w' && landing / rules.boardSize == 0) ||
                (piece == 'b' && landing / rules.boardSize == rules.boardSize - 1)

            if (promotedOnThisLanding && rules.promotionStopsSequence) {
                output += DraughtsMove(origin, nextLandings, nextCapturedOrder)
            } else {
                val nextPiece = if (promotedOnThisLanding && rules.promoteImmediatelyDuringCapture) {
                    if (piece == 'w') 'W' else 'B'
                } else piece
                collectCaptures(
                    nextBoard, origin, landing, nextPiece, nextCaptured,
                    nextLandings, nextCapturedOrder, rules, output
                )
            }
        }
    }

    private fun captureOptions(
        board: CharArray,
        from: Int,
        piece: Char,
        captured: Set<Int>,
        rules: DraughtsRuleset
    ): List<Pair<Int, Int>> {
        val row = from / rules.boardSize
        val col = from % rules.boardSize
        val isKing = piece == 'W' || piece == 'B'
        val directions = if (isKing || rules.menCaptureBackward) diagonals
            else forwardDirections(piece)
        val options = mutableListOf<Pair<Int, Int>>()

        for ((dr, dc) in directions) {
            var r = row + dr
            var c = col + dc
            if (rules.flyingKings && isKing) {
                var victim = -1
                while (inside(r, c, rules.boardSize)) {
                    val square = r * rules.boardSize + c
                    val occupant = board[square]
                    if (occupant != '.') {
                        if (victim != -1 || sideOf(occupant) == sideOf(piece) || square in captured) break
                        victim = square
                    } else if (victim != -1) {
                        options += victim to square
                    }
                    r += dr
                    c += dc
                }
            } else {
                val victimRow = r
                val victimCol = c
                val landingRow = r + dr
                val landingCol = c + dc
                if (inside(victimRow, victimCol, rules.boardSize) &&
                    inside(landingRow, landingCol, rules.boardSize)
                ) {
                    val victim = victimRow * rules.boardSize + victimCol
                    val landing = landingRow * rules.boardSize + landingCol
                    if (board[victim] != '.' && sideOf(board[victim]) != sideOf(piece) &&
                        victim !in captured && board[landing] == '.'
                    ) options += victim to landing
                }
            }
        }
        return options
    }

    private fun quietMoves(board: CharArray, from: Int, piece: Char, rules: DraughtsRuleset): List<Int> {
        val row = from / rules.boardSize
        val col = from % rules.boardSize
        val isKing = piece == 'W' || piece == 'B'
        val directions = if (isKing) diagonals else forwardDirections(piece)
        val moves = mutableListOf<Int>()
        for ((dr, dc) in directions) {
            var r = row + dr
            var c = col + dc
            while (inside(r, c, rules.boardSize) && board[r * rules.boardSize + c] == '.') {
                moves += r * rules.boardSize + c
                if (!rules.flyingKings || !isKing) break
                r += dr
                c += dc
            }
        }
        return moves
    }

    private fun forwardDirections(piece: Char): List<Pair<Int, Int>> =
        if (piece == 'w' || piece == 'W') listOf(-1 to -1, -1 to 1)
        else listOf(1 to -1, 1 to 1)

    private fun sideOf(piece: Char): DraughtsSide =
        if (piece.lowercaseChar() == 'w') DraughtsSide.WHITE else DraughtsSide.BLACK

    private fun inside(row: Int, col: Int, size: Int) = row in 0 until size && col in 0 until size
}


object DraughtsDrawRules {
    fun isThreefoldRepetition(position: DraughtsPosition): Boolean {
        val key = DraughtsEngine.positionKey(position.board, position.sideToMove)
        return position.historyKeys.count { it == key } >= 3
    }

    /** WCDF English rules: 40 moves by each player without a man advance or capture. */
    fun isEnglishFortyMoveDraw(position: DraughtsPosition): Boolean = position.quietKingPlies >= 80

    /** FMJD International rules: 25 moves by each player with only kings and no captures. */
    fun isInternationalTwentyFiveMoveDraw(position: DraughtsPosition): Boolean = position.quietKingPlies >= 50
}
