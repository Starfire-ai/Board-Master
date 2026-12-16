package com.boardmaster.app

import androidx.compose.ui.test.assertExists
import androidx.compose.ui.test.assertDoesNotExist
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MainActivitySmokeTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun openingScreenShowsOnlyTheTwoSupportedGames() {
        composeRule.onNodeWithText("SELECT YOUR GAME").assertExists()
        composeRule.onNodeWithText("CHESS").assertExists()
        composeRule.onNodeWithText("CHECKERS").assertExists()
        composeRule.onNodeWithText("GO").assertDoesNotExist()
    }

    @Test
    fun guestCanOpenOfflineChess() {
        composeRule.onNodeWithText("CHESS").performClick()
        composeRule.onNodeWithText("Play as Guest").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("WHITE").assertExists()
        composeRule.onNodeWithText("BLACK").assertExists()
    }

    @Test
    fun guestCanOpenOfflineCheckers() {
        composeRule.onNodeWithText("CHECKERS").performClick()
        composeRule.onNodeWithText("Play as Guest").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("WHITE").assertExists()
        composeRule.onNodeWithText("BLACK").assertExists()
    }
}
