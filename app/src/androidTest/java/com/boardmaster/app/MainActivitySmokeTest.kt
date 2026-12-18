package com.boardmaster.app

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onAllNodesWithText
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
        composeRule.onNodeWithText("SELECT YOUR GAME").assertIsDisplayed()
        composeRule.onNodeWithText("CHESS").assertExists()
        composeRule.onNodeWithText("CHECKERS").assertExists()
        composeRule.onAllNodesWithText("GO").assertCountEquals(0)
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
    fun guestOnlineScreenRequiresAccount() {
        composeRule.onNodeWithText("CHESS").performClick()
        composeRule.onNodeWithText("Play as Guest").performClick()
        composeRule.onNodeWithText("‹  BACK").performClick()
        composeRule.onNodeWithText("Online").performClick()
        composeRule.onNodeWithText("Sign in required").assertExists()
    }

    @Test
    fun learningQuizGivesImmediateFeedback() {
        composeRule.onNodeWithText("CHESS").performClick()
        composeRule.onNodeWithText("Play as Guest").performClick()
        composeRule.onNodeWithText("‹  BACK").performClick()
        composeRule.onNodeWithText("Learning Centre").performClick()
        composeRule.onNodeWithText("Which piece moves in an L-shape?").assertExists()
        composeRule.onNodeWithText("Knight").performClick()
        composeRule.onNodeWithText("Check answer").performClick()
        composeRule.onNodeWithText("Correct.").assertExists()
    }

    @Test
    fun settingsExposeWorkingPreferenceGroups() {
        composeRule.onNodeWithText("CHESS").performClick()
        composeRule.onNodeWithText("Play as Guest").performClick()
        composeRule.onNodeWithText("‹  BACK").performClick()
        composeRule.onNodeWithText("Settings").performClick()
        composeRule.onNodeWithText("High-contrast board").assertExists()
        composeRule.onNodeWithText("Game sounds").assertExists()
        composeRule.onNodeWithText("Larger pieces and controls").assertExists()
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
