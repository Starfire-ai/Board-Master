package com.boardmaster.app.chess

import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChessAiTest {
    @Test
    fun aiReturnsLegalMoveWhenPlayingBlack() {
        val afterWhiteOpens = ChessPosition.initial().play(ChessMove(12, 28))
        val response = ChessAi.bestMove(afterWhiteOpens, 1)
        assertNotNull(response)
        assertTrue(afterWhiteOpens.legalMoves().contains(response!!))
        assertTrue(afterWhiteOpens.board[response!!.from].isLowerCase())
    }

    @Test
    fun aiReturnsLegalMoveForEveryDifficulty() {
        val position = ChessPosition.initial()
        for (level in 1..8) {
            val response = ChessAi.bestMove(position, level)
            assertNotNull("No move at level $level", response)
            assertTrue(position.legalMoves().contains(response!!))
        }
    }
}
