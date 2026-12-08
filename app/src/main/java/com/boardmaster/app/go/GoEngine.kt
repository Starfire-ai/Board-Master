package com.boardmaster.app.go

enum class GoScoring { TERRITORY, AREA }
enum class GoRepetition { SIMPLE_KO, POSITIONAL_SUPERKO, SITUATIONAL_SUPERKO }

data class GoRuleset(
    val id: String,
    val scoring: GoScoring,
    val repetition: GoRepetition,
    val allowSuicide: Boolean,
    val endByAgreement: Boolean = false
)

object GoRulesets {
    val JAPANESE = GoRuleset("japanese", GoScoring.TERRITORY, GoRepetition.SIMPLE_KO, false)
    val CHINESE = GoRuleset("chinese", GoScoring.AREA, GoRepetition.POSITIONAL_SUPERKO, false)
    val AGA = GoRuleset("aga", GoScoring.AREA, GoRepetition.SITUATIONAL_SUPERKO, false)
    val NEW_ZEALAND = GoRuleset("new_zealand", GoScoring.AREA, GoRepetition.SITUATIONAL_SUPERKO, true, endByAgreement = true)
}

data class GoMove(val point: Int?) {
    val isPass: Boolean get() = point == null
    companion object { fun pass() = GoMove(null) }
}

data class GoPosition(
    val size: Int,
    val board: IntArray,
    val blackToMove: Boolean = true,
    val prisonersBlack: Int = 0,
    val prisonersWhite: Int = 0,
    val consecutivePasses: Int = 0,
    val previousBoardKey: String? = null,
    val historyPositionKeys: List<String> = emptyList(),
    val historySituationKeys: List<String> = emptyList(),
    val finished: Boolean = false
) {
    fun play(move: GoMove, rules: GoRuleset): GoPosition = GoEngine.play(this, move, rules)
    fun legalMoves(rules: GoRuleset): List<GoMove> = GoEngine.legalMoves(this, rules)

    companion object {
        fun initial(size: Int, rules: GoRuleset): GoPosition {
            require(size == 9 || size == 13 || size == 19) { "Go boards must be 9x9, 13x13 or 19x19" }
            val board = IntArray(size * size)
            val key = GoEngine.boardKey(board)
            return GoPosition(
                size = size,
                board = board,
                historyPositionKeys = listOf(key),
                historySituationKeys = listOf("$key|B")
            )
        }
    }
}

data class GoScore(
    val black: Double,
    val white: Double,
    val komi: Double
) {
    val winner: String get() = when {
        black > white -> "Black"
        white > black -> "White"
        else -> "Draw"
    }
    val margin: Double get() = kotlin.math.abs(black - white)
}

object GoEngine {
    private data class Group(val stones: Set<Int>, val liberties: Set<Int>)

    fun play(position: GoPosition, move: GoMove, rules: GoRuleset): GoPosition {
        require(position.size == 9 || position.size == 13 || position.size == 19)
        require(position.board.size == position.size * position.size)
        require(!position.finished) { "The game has been finished" }
        require(position.consecutivePasses < 2 || rules.endByAgreement) { "Both players have passed; resume or finish the game" }
        if (move.isPass) return pass(position, rules)
        val point = requireNotNull(move.point)
        require(point in position.board.indices && position.board[point] == 0) { "Intersection is occupied or outside the board" }

        val player = if (position.blackToMove) 1 else 2
        val opponent = 3 - player
        val board = position.board.copyOf()
        board[point] = player
        var captured = 0

        for (neighbor in neighbors(point, position.size)) {
            if (board[neighbor] == opponent) {
                val group = groupAt(board, neighbor, position.size)
                if (group.liberties.isEmpty()) {
                    group.stones.forEach { board[it] = 0 }
                    captured += group.stones.size
                }
            }
        }

        val ownGroup = groupAt(board, point, position.size)
        var selfCaptured = 0
        if (ownGroup.liberties.isEmpty()) {
            require(rules.allowSuicide) { "Suicide is not legal under this ruleset" }
            selfCaptured = ownGroup.stones.size
            ownGroup.stones.forEach { board[it] = 0 }
        }

        val nextBlackToMove = !position.blackToMove
        val key = boardKey(board)
        val situationKey = "$key|${if (nextBlackToMove) "B" else "W"}"
        when (rules.repetition) {
            GoRepetition.SIMPLE_KO ->
                require(key != position.previousBoardKey) { "Illegal ko recapture" }
            GoRepetition.POSITIONAL_SUPERKO ->
                require(key !in position.historyPositionKeys) { "Move repeats a previous board position" }
            GoRepetition.SITUATIONAL_SUPERKO ->
                require(situationKey !in position.historySituationKeys) { "Move repeats a previous board situation" }
        }

        var blackPrisoners = position.prisonersBlack
        var whitePrisoners = position.prisonersWhite
        if (position.blackToMove) {
            blackPrisoners += captured
            whitePrisoners += selfCaptured
        } else {
            whitePrisoners += captured
            blackPrisoners += selfCaptured
        }

        return GoPosition(
            size = position.size,
            board = board,
            blackToMove = nextBlackToMove,
            prisonersBlack = blackPrisoners,
            prisonersWhite = whitePrisoners,
            consecutivePasses = 0,
            previousBoardKey = boardKey(position.board),
            historyPositionKeys = position.historyPositionKeys + key,
            historySituationKeys = position.historySituationKeys + situationKey
        )
    }

    fun legalMoves(position: GoPosition, rules: GoRuleset): List<GoMove> {
        if (position.finished || (position.consecutivePasses >= 2 && !rules.endByAgreement)) return emptyList()
        return position.board.indices.asSequence()
            .filter { position.board[it] == 0 }
            .map { GoMove(it) }
            .filter { move -> runCatching { play(position, move, rules) }.isSuccess }
            .toList()
    }

    fun pass(position: GoPosition, rules: GoRuleset): GoPosition {
        require(!position.finished) { "The game has been finished" }
        require(position.consecutivePasses < 2 || rules.endByAgreement) { "Both players have already passed" }
        val nextBlackToMove = !position.blackToMove
        var blackPrisoners = position.prisonersBlack
        var whitePrisoners = position.prisonersWhite
        if (rules.id == "aga") {
            if (position.blackToMove) whitePrisoners++ else blackPrisoners++
        }
        val key = boardKey(position.board)
        val situationKey = "$key|${if (nextBlackToMove) "B" else "W"}"
        return GoPosition(
            size = position.size,
            board = position.board.copyOf(),
            blackToMove = nextBlackToMove,
            prisonersBlack = blackPrisoners,
            prisonersWhite = whitePrisoners,
            consecutivePasses = position.consecutivePasses + 1,
            previousBoardKey = key,
            historyPositionKeys = position.historyPositionKeys + key,
            historySituationKeys = position.historySituationKeys + situationKey
        )
    }

    fun finish(position: GoPosition): GoPosition {
        require(position.consecutivePasses >= 2) { "Both players must pass before finishing" }
        return position.copy(finished = true)
    }

    fun resume(position: GoPosition): GoPosition = position.copy(consecutivePasses = 0, finished = false)

    fun groupStones(position: GoPosition, point: Int): Set<Int> {
        require(point in position.board.indices && position.board[point] != 0)
        return groupAt(position.board, point, position.size).stones
    }

    fun score(position: GoPosition, rules: GoRuleset, komi: Double, deadStones: Set<Int> = emptySet()): GoScore {
        val scoringBoard = position.board.copyOf()
        var prisonersBlack = position.prisonersBlack
        var prisonersWhite = position.prisonersWhite
        val deadGroup = deadStones.filter { it in scoringBoard.indices && scoringBoard[it] != 0 }
            .flatMap { groupAt(scoringBoard, it, position.size).stones }.toSet()
        deadGroup.forEach { point ->
            if (scoringBoard[point] == 1) prisonersWhite++ else prisonersBlack++
            scoringBoard[point] = 0
        }

        val visited = BooleanArray(scoringBoard.size)
        var blackTerritory = 0
        var whiteTerritory = 0
        var blackStones = 0
        var whiteStones = 0

        scoringBoard.forEach {
            if (it == 1) blackStones++
            if (it == 2) whiteStones++
        }

        for (point in scoringBoard.indices) {
            if (scoringBoard[point] != 0 || visited[point]) continue
            val region = mutableSetOf<Int>()
            val borderingColours = mutableSetOf<Int>()
            val queue = ArrayDeque<Int>()
            queue.add(point)
            visited[point] = true
            while (queue.isNotEmpty()) {
                val current = queue.removeFirst()
                region += current
                for (neighbor in neighbors(current, position.size)) {
                    val value = scoringBoard[neighbor]
                    if (value == 0 && !visited[neighbor]) {
                        visited[neighbor] = true
                        queue.add(neighbor)
                    } else if (value != 0) borderingColours += value
                }
            }
            if (borderingColours == setOf(1)) blackTerritory += region.size
            if (borderingColours == setOf(2)) whiteTerritory += region.size
        }

        val blackScore: Double
        val whiteScore: Double
        if (rules.scoring == GoScoring.AREA) {
            blackScore = (blackStones + blackTerritory).toDouble()
            whiteScore = (whiteStones + whiteTerritory + komi)
        } else {
            blackScore = (blackTerritory + prisonersBlack).toDouble()
            whiteScore = (whiteTerritory + prisonersWhite + komi)
        }
        return GoScore(blackScore, whiteScore, komi)
    }

    fun boardKey(board: IntArray): String = board.joinToString("")

    private fun groupAt(board: IntArray, start: Int, size: Int): Group {
        val colour = board[start]
        val stones = mutableSetOf<Int>()
        val liberties = mutableSetOf<Int>()
        val queue = ArrayDeque<Int>()
        queue.add(start)
        stones += start
        while (queue.isNotEmpty()) {
            val current = queue.removeFirst()
            for (neighbor in neighbors(current, size)) {
                when (board[neighbor]) {
                    0 -> liberties += neighbor
                    colour -> if (stones.add(neighbor)) queue.add(neighbor)
                }
            }
        }
        return Group(stones, liberties)
    }

    private fun neighbors(point: Int, size: Int): List<Int> {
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
