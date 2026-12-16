package com.boardmaster.app.chess

import org.junit.Assert.*
import org.junit.Test

class ChessRulesTest {
    @Test fun initialPositionHasTwentyLegalMoves() {
        assertEquals(20, ChessPosition.initial().legalMoves().size)
    }

    @Test fun openingMovesUpdateTurnAndFen() {
        val start = ChessPosition.initial()
        val e4 = start.legalMoves().first { it.toUci() == "e2e4" }
        val next = start.play(e4)
        assertFalse(next.whiteToMove)
        assertEquals(20, next.legalMoves().size)
        assertTrue(next.toFen().contains(" b KQkq e3 0 1"))
    }

    @Test fun castlingIsGeneratedWhenPathIsClearAndSafe() {
        val position = ChessPosition.fromFen("r3k2r/8/8/8/8/8/8/R3K2R w KQkq - 0 1")
        val moves = position.legalMoves().map { it.toUci() }
        assertTrue("e1g1" in moves)
        assertTrue("e1c1" in moves)
    }

    @Test fun enPassantCaptureIsGenerated() {
        val position = ChessPosition.fromFen("4k3/8/8/3pP3/8/8/8/4K3 w - d6 0 1")
        assertTrue(position.legalMoves().any { it.toUci() == "e5d6" && it.isEnPassant })
    }

    @Test fun pinnedPieceCannotExposeItsKing() {
        val position = ChessPosition.fromFen("k3r3/8/8/8/8/8/4R3/4K3 w - - 0 1")
        assertFalse(position.legalMoves().any { it.toUci() == "e2f2" })
    }

    @Test fun kingCannotCastleThroughAnAttackedSquare() {
        val position = ChessPosition.fromFen("k4r2/8/8/8/8/8/8/4K2R w K - 0 1")
        assertFalse(position.legalMoves().any { it.toUci() == "e1g1" })
    }

    @Test fun enPassantIsRejectedWhenItOpensARookAttackOnItsKing() {
        val position = ChessPosition.fromFen("k7/8/8/r4Ppk/8/8/8/8 w - g6 0 1")
        assertFalse(position.legalMoves().any { it.toUci() == "f5g6" && it.isEnPassant })
    }

    @Test fun promotionOffersAllFourPieces() {
        val position = ChessPosition.fromFen("4k3/P7/8/8/8/8/8/4K3 w - - 0 1")
        val promotions = position.legalMoves().filter { it.from == parseSquare("a7") }
        assertEquals(setOf('q', 'r', 'b', 'n'), promotions.mapNotNull { it.promotion }.toSet())
    }

    @Test fun foolsMateIsCheckmate() {
        var p = ChessPosition.initial()
        listOf("f2f3", "e7e5", "g2g4", "d8h4").forEach { uci ->
            p = p.play(p.legalMoves().first { it.toUci() == uci })
        }
        assertTrue(ChessRules.isCheckmate(p))
    }
    @Test fun threefoldRepetitionCountsRepeatedPositions() {
        var position = ChessPosition.initial()
        val history = mutableListOf(position)
        repeat(2) {
            listOf("g1f3", "g8f6", "f3g1", "f6g8").forEach { uci ->
                position = position.play(position.legalMoves().first { it.toUci() == uci })
                history += position
            }
        }
        assertTrue(ChessDrawRules.isThreefoldRepetition(history))
    }

    @Test fun fiftyAndSeventyFiveMoveThresholdsAreDistinct() {
        val claimable = ChessPosition.fromFen("4k3/8/8/8/8/8/8/4K3 w - - 100 51")
        val automatic = claimable.copy(halfmoveClock = 150)
        assertTrue(ChessDrawRules.canClaimFiftyMoveDraw(claimable))
        assertFalse(ChessDrawRules.isSeventyFiveMoveDraw(claimable))
        assertTrue(ChessDrawRules.isSeventyFiveMoveDraw(automatic))
    }

    @Test fun loneMinorPieceAgainstKingIsInsufficientMaterial() {
        val position = ChessPosition.fromFen("4k3/8/8/8/8/8/8/3BK3 w - - 0 1")
        assertTrue(ChessDrawRules.isInsufficientMaterial(position))
    }

    @Test fun oppositeColourBishopsAreNotAutomaticallyInsufficient() {
        val position = ChessPosition.fromFen("4k3/8/8/8/8/8/8/2B1KB2 w - - 0 1")
        assertFalse(ChessDrawRules.isInsufficientMaterial(position))
    }

    @Test fun fivefoldRepetitionIsAutomaticDraw() {
        var position = ChessPosition.initial()
        val history = mutableListOf(position)
        repeat(4) {
            listOf("g1f3", "g8f6", "f3g1", "f6g8").forEach { uci ->
                position = position.play(position.legalMoves().first { it.toUci() == uci })
                history += position
            }
        }
        assertTrue(ChessDrawRules.isFivefoldRepetition(history))
    }

    @Test fun fenRejectsInvalidEmptySquareDigitsAndMissingKings() {
        assertThrows(IllegalArgumentException::class.java) {
            ChessPosition.fromFen("9/8/8/8/8/8/8/4K2k w - - 0 1")
        }
        assertThrows(IllegalArgumentException::class.java) {
            ChessPosition.fromFen("8/8/8/8/8/8/8/4K3 w - - 0 1")
        }
    }

    @Test fun algebraicNotationCoversPawnMovesAndCheckmate() {
        val start = ChessPosition.initial()
        val e4 = start.legalMoves().first { it.toUci() == "e2e4" }
        assertEquals("e4", ChessNotation.toSan(start, e4))

        var position = start
        listOf("f2f3", "e7e5", "g2g4").forEach { uci ->
            position = position.play(position.legalMoves().first { it.toUci() == uci })
        }
        val mate = position.legalMoves().first { it.toUci() == "d8h4" }
        assertEquals("Qh4#", ChessNotation.toSan(position, mate))
    }

    @Test fun algebraicNotationIdentifiesCastling() {
        val position = ChessPosition.fromFen("r3k2r/8/8/8/8/8/8/R3K2R w KQkq - 0 1")
        val castle = position.legalMoves().first { it.toUci() == "e1g1" }
        assertEquals("O-O", ChessNotation.toSan(position, castle))
    }

    @Test fun pgnExporterNumbersMovesAndAddsResult() {
        assertEquals(
            "1. e4 e5 2. Nf3 Nc6 1-0",
            ChessNotation.toPgn(listOf("e4", "e5", "Nf3", "Nc6"), "1-0")
        )
    }

    @Test fun castlingNotationIncludesCheckSuffix() {
        val position = ChessPosition.fromFen("5k2/8/8/8/8/8/8/4K2R w K - 0 1")
        val castle = position.legalMoves().first { it.toUci() == "e1g1" }
        assertEquals("O-O+", ChessNotation.toSan(position, castle))
    }

    @Test fun offlineChessAiReturnsALegalMoveAcrossDifficultyLevels() {
        val position = ChessPosition.initial()
        listOf(1, 4).forEach { level ->
            val move = ChessAi.bestMove(position, level)
            assertNotNull(move)
            assertTrue(move in position.legalMoves())
        }
    }

    @Test fun offlineChessAiFindsImmediateCheckmate() {
        val position = ChessPosition.fromFen("7k/8/5KQ1/8/8/8/8/8 w - - 0 1")
        val move = ChessAi.bestMove(position, 4)
        assertNotNull(move)
        assertEquals("g6g7", move!!.toUci())
        assertTrue(ChessRules.isCheckmate(position.play(move)))
    }

}
