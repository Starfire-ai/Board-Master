package com.boardmaster.app.go

import org.junit.Assert.*
import org.junit.Test

class GoEngineTest {
    private fun emptyBoard(size: Int) = IntArray(size * size)
    private fun point(size: Int, row: Int, col: Int) = row * size + col

    private fun position(
        size: Int,
        board: IntArray,
        blackToMove: Boolean = true,
        rules: GoRuleset = GoRulesets.CHINESE,
        history: List<String> = listOf(GoEngine.boardKey(board))
    ) = GoPosition(
        size = size,
        board = board,
        blackToMove = blackToMove,
        historyPositionKeys = history,
        historySituationKeys = listOf("${GoEngine.boardKey(board)}|${if (blackToMove) "B" else "W"}")
    )

    @Test fun supportedBoardSizesAreCreatedWithBlackToMove() {
        listOf(9, 13, 19).forEach { size ->
            val game = GoPosition.initial(size, GoRulesets.JAPANESE)
            assertEquals(size * size, game.board.size)
            assertTrue(game.blackToMove)
        }
    }

    @Test fun placingStoneCapturesAnAdjacentGroupWithNoLiberties() {
        val board = emptyBoard(9)
        board[point(9, 1, 1)] = 2
        board[point(9, 0, 1)] = 1
        board[point(9, 1, 0)] = 1
        board[point(9, 2, 1)] = 1
        val start = position(9, board)
        val next = start.play(GoMove(point(9, 1, 2)), GoRulesets.CHINESE)

        assertEquals(0, next.board[point(9, 1, 1)])
        assertEquals(1, next.board[point(9, 1, 2)])
        assertEquals(1, next.prisonersBlack)
    }

    @Test fun suicideIsRejectedByJapaneseRules() {
        val board = emptyBoard(9)
        board[point(9, 0, 1)] = 2
        board[point(9, 1, 0)] = 2
        board[point(9, 2, 1)] = 2
        board[point(9, 1, 2)] = 2
        val start = position(9, board)

        assertThrows(IllegalArgumentException::class.java) {
            start.play(GoMove(point(9, 1, 1)), GoRulesets.JAPANESE)
        }
    }

    @Test fun newZealandRulesAllowSelfCapture() {
        val board = emptyBoard(9)
        board[point(9, 0, 1)] = 2
        board[point(9, 1, 0)] = 2
        board[point(9, 2, 1)] = 2
        board[point(9, 1, 2)] = 2
        val start = position(9, board, rules = GoRulesets.NEW_ZEALAND)
        val next = start.play(GoMove(point(9, 1, 1)), GoRulesets.NEW_ZEALAND)

        assertEquals(0, next.board[point(9, 1, 1)])
        assertEquals(1, next.prisonersWhite)
    }

    @Test fun positionalSuperkoRejectsPreviouslySeenBoard() {
        val board = emptyBoard(9)
        val candidate = board.copyOf().also { it[point(9, 4, 4)] = 1 }
        val start = position(
            9, board,
            history = listOf(GoEngine.boardKey(board), GoEngine.boardKey(candidate))
        )

        assertThrows(IllegalArgumentException::class.java) {
            start.play(GoMove(point(9, 4, 4)), GoRulesets.CHINESE)
        }
    }

    @Test fun twoConsecutivePassesEndTheGame() {
        val start = GoPosition.initial(9, GoRulesets.CHINESE)
        val afterOne = start.play(GoMove.pass(), GoRulesets.CHINESE)
        val afterTwo = afterOne.play(GoMove.pass(), GoRulesets.CHINESE)

        assertEquals(2, afterTwo.consecutivePasses)
        assertTrue(afterTwo.legalMoves(GoRulesets.CHINESE).isEmpty())
    }
    @Test fun newZealandGameRequiresAgreementAfterTwoPasses() {
        val start = GoPosition.initial(9, GoRulesets.NEW_ZEALAND)
        val afterPasses = start.play(GoMove.pass(), GoRulesets.NEW_ZEALAND)
            .play(GoMove.pass(), GoRulesets.NEW_ZEALAND)
        assertFalse(afterPasses.finished)
        assertTrue(afterPasses.legalMoves(GoRulesets.NEW_ZEALAND).isEmpty())

        val finished = GoEngine.finish(afterPasses)
        assertTrue(finished.finished)
        val resumed = GoEngine.resume(finished)
        assertFalse(resumed.finished)
        assertEquals(0, resumed.consecutivePasses)
    }

    @Test fun deadGroupMarkingRemovesTheWholeGroupAndAwardsPrisoners() {
        val board = emptyBoard(9)
        board[point(9, 4, 4)] = 1
        board[point(9, 4, 5)] = 1
        val start = position(9, board, rules = GoRulesets.JAPANESE)
        val dead = GoEngine.groupStones(start, point(9, 4, 4))
        val score = GoEngine.score(start, GoRulesets.JAPANESE, 6.5, dead)

        assertEquals(2, dead.size)
        assertEquals(8.5, score.white, 0.001)
    }

    @Test fun agaPassGivesTheOpponentAPassStone() {
        val start = GoPosition.initial(9, GoRulesets.AGA)
        val afterBlackPass = start.play(GoMove.pass(), GoRulesets.AGA)
        assertEquals(1, afterBlackPass.prisonersWhite)
        val afterWhitePass = afterBlackPass.play(GoMove.pass(), GoRulesets.AGA)
        assertEquals(1, afterWhitePass.prisonersBlack)
    }

    @Test fun japaneseSimpleKoRejectsImmediateBoardRepetition() {
        val board = emptyBoard(9)
        val candidate = board.copyOf().also { it[point(9, 4, 4)] = 1 }
        val start = GoPosition(
            size = 9,
            board = board,
            blackToMove = true,
            previousBoardKey = GoEngine.boardKey(candidate),
            historyPositionKeys = listOf(GoEngine.boardKey(board)),
            historySituationKeys = listOf("${GoEngine.boardKey(board)}|B")
        )
        assertThrows(IllegalArgumentException::class.java) {
            start.play(GoMove(point(9, 4, 4)), GoRulesets.JAPANESE)
        }
    }

    @Test fun sgfExporterWritesBoardSizeRulesKomiAndPasses() {
        val sgf = GoNotation.toSgf(
            9,
            GoRulesets.JAPANESE,
            6.5,
            listOf(
                GoRecordedMove(black = true, point = point(9, 2, 3)),
                GoRecordedMove(black = false, point = null)
            )
        )
        assertEquals("(;GM[1]FF[4]CA[UTF-8]AP[BoardMaster]SZ[9]KM[6.5]RU[Japanese];B[dc];W[])", sgf)
    }

    @Test fun offlineGoAiReturnsLegalPlacementForAllStandardRulesets() {
        listOf(
            GoRulesets.JAPANESE,
            GoRulesets.CHINESE,
            GoRulesets.AGA,
            GoRulesets.NEW_ZEALAND
        ).forEach { rules ->
            val position = GoPosition.initial(9, rules)
            val move = GoAi.bestMove(position, rules, 5)
            assertNotNull(move)
            assertFalse(move!!.isPass)
            assertTrue(move in position.legalMoves(rules))
        }
    }

    @Test fun offlineGoAiCanSelectAForcedCapture() {
        val rules = GoRulesets.JAPANESE
        val board = IntArray(81)
        board[point(9, 0, 1)] = 1
        board[point(9, 1, 1)] = 2
        board[point(9, 2, 1)] = 1
        board[point(9, 1, 0)] = 1
        val key = GoEngine.boardKey(board)
        val position = GoPosition(
            size = 9,
            board = board,
            blackToMove = true,
            historyPositionKeys = listOf(key),
            historySituationKeys = listOf("$key|B")
        )
        val move = GoAi.bestMove(position, rules, 8)
        assertEquals(point(9, 1, 2), move?.point)
    }

}
