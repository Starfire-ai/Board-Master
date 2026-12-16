package com.boardmaster.app.draughts

import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DraughtsAiTest {
    @Test
    fun aiReturnsLegalOpeningMoveForAllSupportedVariants() {
        listOf(
            DraughtsVariants.ENGLISH,
            DraughtsVariants.INTERNATIONAL,
            DraughtsVariants.RUSSIAN
        ).forEach { rules ->
            val position = DraughtsPosition.initial(rules)
            val result = DraughtsAi.chooseMove(position, rules, 1)
            assertNotNull("No move for ${rules.id}", result)
            assertTrue(
                "AI returned an illegal move for ${rules.id}",
                DraughtsEngine.legalMoves(position, rules).contains(result!!.move)
            )
        }
    }
}
