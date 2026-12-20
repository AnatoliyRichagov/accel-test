package com.example.acceltest.ui.main

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.example.acceltest.domain.model.SpeedInterval
import com.example.acceltest.ui.main.components.AddIntervalDialog
import com.example.acceltest.ui.main.components.AddIntervalDialogTags
import com.example.acceltest.ui.main.components.MainMenuButton
import com.example.acceltest.ui.main.components.MainMenuTags
import com.example.acceltest.ui.theme.AccelTestTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** Compose tests for the modal add-interval form, its input validation and the header menu. */
class MainScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun bothSpeedInputsAreShownAndTheIntervalIsAdded() {
        var addedInterval: SpeedInterval? = null
        composeTestRule.setContent {
            AccelTestTheme {
                AddIntervalDialog(
                    visible = true,
                    onDismiss = {},
                    onAdd = { addedInterval = it },
                )
            }
        }

        // The mode selector is gone; both inputs are always visible.
        composeTestRule.onNodeWithText("0 -> X").assertDoesNotExist()
        composeTestRule.onNodeWithText("X -> Y").assertDoesNotExist()
        composeTestRule.onNodeWithTag(AddIntervalDialogTags.START_SPEED).assertExists()
        composeTestRule.onNodeWithTag(AddIntervalDialogTags.TARGET_SPEED).assertExists()

        composeTestRule.onNodeWithTag(AddIntervalDialogTags.START_SPEED).performTextInput("0")
        composeTestRule.onNodeWithTag(AddIntervalDialogTags.TARGET_SPEED).performTextInput("120")
        composeTestRule.onNodeWithTag(AddIntervalDialogTags.ADD).performClick()

        composeTestRule.runOnIdle {
            assertNotNull(addedInterval)
            assertEquals(0.0, addedInterval!!.startSpeed, 0.0)
            assertEquals(120.0, addedInterval!!.targetSpeed, 0.0)
        }
    }

    @Test
    fun decimalSpeedsArePreserved() {
        var addedInterval: SpeedInterval? = null
        composeTestRule.setContent {
            AccelTestTheme {
                AddIntervalDialog(
                    visible = true,
                    onDismiss = {},
                    onAdd = { addedInterval = it },
                )
            }
        }

        composeTestRule.onNodeWithTag(AddIntervalDialogTags.START_SPEED).performTextInput("60.5")
        composeTestRule.onNodeWithTag(AddIntervalDialogTags.TARGET_SPEED).performTextInput("100.25")
        composeTestRule.onNodeWithTag(AddIntervalDialogTags.ADD).performClick()

        composeTestRule.runOnIdle {
            assertNotNull(addedInterval)
            assertEquals(60.5, addedInterval!!.startSpeed, 0.0)
            assertEquals(100.25, addedInterval!!.targetSpeed, 0.0)
        }
    }

    @Test
    fun blankStartShowsAValidationErrorAndDoesNotAdd() {
        var addedInterval: SpeedInterval? = null
        composeTestRule.setContent {
            AccelTestTheme {
                AddIntervalDialog(
                    visible = true,
                    onDismiss = {},
                    onAdd = { addedInterval = it },
                )
            }
        }

        composeTestRule.onNodeWithTag(AddIntervalDialogTags.ADD).performClick()

        composeTestRule.onNodeWithText("Enter a start speed").assertExists()
        composeTestRule.runOnIdle { assertEquals(null, addedInterval) }
    }

    @Test
    fun blankTargetShowsAValidationErrorAndDoesNotAdd() {
        var addedInterval: SpeedInterval? = null
        composeTestRule.setContent {
            AccelTestTheme {
                AddIntervalDialog(
                    visible = true,
                    onDismiss = {},
                    onAdd = { addedInterval = it },
                )
            }
        }

        composeTestRule.onNodeWithTag(AddIntervalDialogTags.START_SPEED).performTextInput("0")
        composeTestRule.onNodeWithTag(AddIntervalDialogTags.ADD).performClick()

        composeTestRule.onNodeWithText("Enter a target speed").assertExists()
        composeTestRule.runOnIdle { assertEquals(null, addedInterval) }
    }

    @Test
    fun theHeaderMenuOffersHistoryAndSettings() {
        var historyOpened = false
        var settingsOpened = false
        composeTestRule.setContent {
            AccelTestTheme {
                MainMenuButton(
                    onOpenHistory = { historyOpened = true },
                    onOpenSettings = { settingsOpened = true },
                )
            }
        }

        composeTestRule.onNodeWithTag(MainMenuTags.BUTTON).performClick()

        composeTestRule.onNodeWithTag(MainMenuTags.HISTORY).assertExists()
        composeTestRule.onNodeWithTag(MainMenuTags.SETTINGS).assertExists()

        composeTestRule.onNodeWithTag(MainMenuTags.SETTINGS).performClick()
        composeTestRule.runOnIdle {
            assertTrue(settingsOpened)
            assertFalse(historyOpened)
        }
    }

    @Test
    fun selectingHistoryInTheHeaderMenuOpensTheHistory() {
        var historyOpened = false
        composeTestRule.setContent {
            AccelTestTheme {
                MainMenuButton(
                    onOpenHistory = { historyOpened = true },
                    onOpenSettings = {},
                )
            }
        }

        composeTestRule.onNodeWithTag(MainMenuTags.BUTTON).performClick()
        composeTestRule.onNodeWithTag(MainMenuTags.HISTORY).performClick()

        composeTestRule.runOnIdle { assertTrue(historyOpened) }
    }
}
