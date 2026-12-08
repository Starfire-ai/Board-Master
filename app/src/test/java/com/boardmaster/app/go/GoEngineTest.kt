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
}
