package com.boardmaster.app.draughts

import org.junit.Assert.*
import org.junit.Test

class DraughtsEngineTest {
    private fun board(size: Int) = CharArray(size * size) { '.' }
    private fun square(size: Int, row: Int, col: Int) = row * size + col

    @Test fun englishInitialPositionHasTwelvePiecesEachAndSevenMoves() {
        val position = DraughtsPosition.initial(DraughtsVariants.ENGLISH)
        assertEquals(12, position.board.count { it == 'w' })
        assertEquals(12, position.board.count { it == 'b' })
        assertEquals(DraughtsSide.BLACK, position.sideToMove)
        assertEquals(7, position.legalMoves(DraughtsVariants.ENGLISH).size)
    }

    @Test fun mandatoryCaptureRemovesQuietMoves() {
        val rules = DraughtsVariants.ENGLISH
        val board = board(8)
        board[square(8, 2, 1)] = 'b'
        board[square(8, 3, 2)] = 'w'
        val position = DraughtsPosition(8, board, DraughtsSide.BLACK)

        val moves = position.legalMoves(rules)
        assertEquals(1, moves.size)
        assertTrue(moves.single().isCapture)
        assertEquals(listOf(square(8, 4, 3)), moves.single().landings)
    }

    @Test fun multiCaptureMustContinueUntilNoFurtherJumpExists() {
        val rules = DraughtsVariants.ENGLISH
        val board = board(8)
        board[square(8, 2, 1)] = 'b'
        board[square(8, 3, 2)] = 'w'
        board[square(8, 5, 4)] = 'w'
        val position = DraughtsPosition(8, board, DraughtsSide.BLACK)

        val move = position.legalMoves(rules).single()
        assertEquals(2, move.captured.size)
        assertEquals(listOf(square(8, 4, 3), square(8, 6, 5)), move.landings)
        val next = position.play(move, rules)
        assertEquals('b', next.pieceAt(square(8, 6, 5)))
        assertEquals(0, next.board.count { it == 'w' })
    }

    @Test fun manPromotesWhenItFinishesOnTheLastRank() {
        val rules = DraughtsVariants.ENGLISH
        val board = board(8)
        board[square(8, 1, 2)] = 'w'
        val position = DraughtsPosition(8, board, DraughtsSide.WHITE)
        val move = position.legalMoves(rules).first { it.destination == square(8, 0, 1) }
        val next = position.play(move, rules)
        assertEquals('W', next.pieceAt(square(8, 0, 1)))
    }

    @Test fun internationalRulesRequireTheMaximumCaptureSequence() {
        val rules = DraughtsVariants.INTERNATIONAL
        val board = board(10)
        board[square(10, 2, 1)] = 'b'
        board[square(10, 3, 2)] = 'w'
        board[square(10, 5, 4)] = 'w'
        board[square(10, 2, 7)] = 'b'
        board[square(10, 3, 8)] = 'w'
        val position = DraughtsPosition(10, board, DraughtsSide.BLACK)

        val moves = position.legalMoves(rules)
        assertTrue(moves.isNotEmpty())
        assertTrue(moves.all { it.captured.size == 2 })
    }

    @Test fun internationalFlyingKingCanLandBeyondTheCapturedPiece() {
        val rules = DraughtsVariants.INTERNATIONAL
        val board = board(10)
        board[square(10, 2, 1)] = 'B'
        board[square(10, 4, 3)] = 'w'
        val position = DraughtsPosition(10, board, DraughtsSide.BLACK)

        val moves = position.legalMoves(rules).filter { it.from == square(10, 2, 1) }
        assertTrue(moves.any { it.destination == square(10, 5, 4) })
        assertTrue(moves.any { it.destination == square(10, 8, 7) })
    }
    @Test fun internationalCaptureHasNoKingPriorityWhenPieceCountTies() {
        val rules = DraughtsVariants.INTERNATIONAL
        val board = board(10)
        board[square(10, 2, 3)] = 'b'
        board[square(10, 3, 2)] = 'W'
        board[square(10, 3, 4)] = 'w'
        val position = DraughtsPosition(10, board, DraughtsSide.BLACK)

        val moves = position.legalMoves(rules)
        assertEquals(2, moves.size)
        assertEquals(setOf(1), moves.map { it.captured.size }.toSet())
        assertEquals(setOf('W', 'w'), moves.map { board[it.captured.single()] }.toSet())
    }

    @Test fun russianManPromotesImmediatelyAndContinuesAsFlyingKing() {
        val rules = DraughtsVariants.RUSSIAN
        val board = board(8)
        board[square(8, 2, 1)] = 'w'
        board[square(8, 1, 2)] = 'b'
        board[square(8, 1, 4)] = 'b'
        val position = DraughtsPosition(8, board, DraughtsSide.WHITE)

        val move = position.legalMoves(rules).first { it.landings.size == 2 }
        assertEquals(2, move.captured.size)
        assertEquals(square(8, 0, 3), move.landings.first())
        val next = position.play(move, rules)
        assertEquals('W', next.pieceAt(move.destination))
    }

    @Test fun repetitionAndVariantSpecificQuietKingDrawLimitsAreDetected() {
        val board = board(8)
        board[square(8, 3, 2)] = 'W'
        val key = DraughtsEngine.positionKey(board, DraughtsSide.WHITE)
        val repeated = DraughtsPosition(8, board, DraughtsSide.WHITE, historyKeys = listOf(key, key, key))
        assertTrue(DraughtsDrawRules.isThreefoldRepetition(repeated))

        val english = repeated.copy(quietKingPlies = 80)
        val international = repeated.copy(quietKingPlies = 50)
        assertTrue(DraughtsDrawRules.isEnglishFortyMoveDraw(english))
        assertTrue(DraughtsDrawRules.isInternationalTwentyFiveMoveDraw(international))
        assertFalse(DraughtsDrawRules.isInternationalTwentyFiveMoveDraw(repeated.copy(quietKingPlies = 49)))
    }

    @Test fun offlineAiReturnsALegalMoveForEnglishAndInternational() {
        val english = DraughtsPosition.initial(DraughtsVariants.ENGLISH)
        val englishResult = DraughtsAi.chooseMove(english, DraughtsVariants.ENGLISH, 1)
        assertNotNull(englishResult)
        assertTrue(englishResult!!.move in english.legalMoves(DraughtsVariants.ENGLISH))

        val international = DraughtsPosition.initial(DraughtsVariants.INTERNATIONAL)
        val internationalResult = DraughtsAi.chooseMove(international, DraughtsVariants.INTERNATIONAL, 1)
        assertNotNull(internationalResult)
        assertTrue(internationalResult!!.move in international.legalMoves(DraughtsVariants.INTERNATIONAL))
    }

    @Test fun draughtsAiReturnsNullWhenThereAreNoLegalMoves() {
        val empty = DraughtsPosition(8, board(8), DraughtsSide.WHITE)
        assertNull(DraughtsAi.chooseMove(empty, DraughtsVariants.ENGLISH, 1))
    }

    @Test fun offlineAiNeverIgnoresAForcedCapture() {
        val board = board(8)
        board[square(8, 2, 1)] = 'b'
        board[square(8, 3, 2)] = 'w'
        val position = DraughtsPosition(8, board, DraughtsSide.BLACK)
        val result = DraughtsAi.chooseMove(position, DraughtsVariants.ENGLISH, 1)
        assertNotNull(result)
        assertTrue(result!!.move.isCapture)
    }

    @Test fun draughtsNotationNumbersPlayableSquaresAndCaptureRoutes() {
        val english = DraughtsVariants.ENGLISH
        assertEquals(1, DraughtsNotation.squareNumber(square(8, 0, 1), english))
        assertEquals(5, DraughtsNotation.squareNumber(square(8, 1, 0), english))
        assertEquals(32, DraughtsNotation.squareNumber(square(8, 7, 6), english))

        val international = DraughtsVariants.INTERNATIONAL
        assertEquals(50, DraughtsNotation.squareNumber(square(10, 9, 9), international))
        val move = DraughtsMove(
            from = square(8, 2, 1),
            landings = listOf(square(8, 4, 3), square(8, 6, 5)),
            captured = listOf(square(8, 3, 2), square(8, 5, 4))
        )
        assertEquals("9x18x27", DraughtsNotation.format(move, english))
    }

}
