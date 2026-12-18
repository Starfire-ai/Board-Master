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
        composeRule.onNodeWithText("CHESS").assertIsDisplayed()
        composeRule.onNodeWithText("CHECKERS").assertIsDisplayed()
        composeRule.onAllNodesWithText("GO").assertCountEquals(0)
    }

    @Test
    fun guestCanOpenOfflineChess() {
        composeRule.onNodeWithText("CHESS").performClick()
        composeRule.onNodeWithText("Play as Guest").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("WHITE").assertIsDisplayed()
        composeRule.onNodeWithText("BLACK").assertIsDisplayed()
    }

    @Test
    fun guestOnlineScreenRequiresAccount() {
        composeRule.onNodeWithText("CHESS").performClick()
        composeRule.onNodeWithText("Play as Guest").performClick()
        composeRule.onNodeWithText("‹  BACK").performClick()
        composeRule.onNodeWithText("Online").performClick()
        composeRule.onNodeWithText("Sign in required").assertIsDisplayed()
    }

    @Test
    fun learningQuizGivesImmediateFeedback() {
        composeRule.onNodeWithText("CHESS").performClick()
        composeRule.onNodeWithText("Play as Guest").performClick()
        composeRule.onNodeWithText("‹  BACK").performClick()
        composeRule.onNodeWithText("Learning Centre").performClick()
        composeRule.onNodeWithText("Which piece moves in an L-shape?").assertIsDisplayed()
        composeRule.onNodeWithText("Knight").performClick()
        composeRule.onNodeWithText("Check answer").performClick()
        composeRule.onNodeWithText("Correct.").assertIsDisplayed()
    }

    @Test
    fun settingsExposeWorkingPreferenceGroups() {
        composeRule.onNodeWithText("CHESS").performClick()
        composeRule.onNodeWithText("Play as Guest").performClick()
        composeRule.onNodeWithText("‹  BACK").performClick()
        composeRule.onNodeWithText("Settings").performClick()
        composeRule.onNodeWithText("High-contrast board").assertIsDisplayed()
        composeRule.onNodeWithText("Game sounds").assertIsDisplayed()
        composeRule.onNodeWithText("Larger pieces and controls").assertIsDisplayed()
    }

    @Test
    fun guestCanOpenOfflineCheckers() {
        composeRule.onNodeWithText("CHECKERS").performClick()
        composeRule.onNodeWithText("Play as Guest").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("WHITE").assertIsDisplayed()
        composeRule.onNodeWithText("BLACK").assertIsDisplayed()
    }
}
