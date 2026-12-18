package com.boardmaster.app

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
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
        val question = composeRule.onNodeWithText("Which piece moves in an L-shape?")
        question.performScrollTo()
        question.assertIsDisplayed()
        val knight = composeRule.onNodeWithText("Knight")
        knight.performScrollTo()
        knight.performClick()
        val check = composeRule.onNodeWithText("Check answer")
        check.performScrollTo()
        check.performClick()
        val feedback = composeRule.onNodeWithText("Correct.")
        feedback.performScrollTo()
        feedback.assertIsDisplayed()
    }

    @Test
    fun settingsExposeWorkingPreferenceGroups() {
        composeRule.onNodeWithText("CHESS").performClick()
        composeRule.onNodeWithText("Play as Guest").performClick()
        composeRule.onNodeWithText("‹  BACK").performClick()
        composeRule.onNodeWithText("Settings").performClick()
        for (label in listOf("High-contrast board", "Game sounds", "Larger pieces and controls")) {
            val preference = composeRule.onNodeWithText(label)
            preference.performScrollTo()
            preference.assertIsDisplayed()
        }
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
