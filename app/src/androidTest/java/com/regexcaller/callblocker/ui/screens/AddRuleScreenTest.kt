package com.regexcaller.callblocker.ui.screens

import androidx.compose.ui.test.assertIsDisplayed
import com.regexcaller.callblocker.ui.components.SectionCard
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Rule
import org.junit.Test

class AddRuleScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun defaultModeShowsSimplePatternHelpers() {
        composeTestRule.setContent {
            SectionCard(title = "Match", supportingText = "Use * for any digits and ? for exactly one digit.") {}
            ExampleChips(isRegex = false, onExampleSelected = {})
        }

        composeTestRule.onNodeWithText("98765*").assertIsDisplayed()
        composeTestRule.onNodeWithText("*1234").assertIsDisplayed()
    }

    @Test
    fun regexModeShowsRegexExampleChip() {
        composeTestRule.setContent {
            ExampleChips(isRegex = true, onExampleSelected = {})
        }

        composeTestRule.onNodeWithText("^\\+91.*00$").assertIsDisplayed()
    }

    @Test
    fun actionSectionShowsFriendlyLabels() {
        composeTestRule.setContent {
            ActionSection(
                selectedAction = "BLOCK",
                onActionSelected = {}
            )
        }

        composeTestRule.onNodeWithText("Block").assertIsDisplayed()
        composeTestRule.onNodeWithText("Silence").assertIsDisplayed()
        composeTestRule.onNodeWithText("Allow").assertIsDisplayed()
    }

    @Test
    fun previewSectionShowsPreviewText() {
        composeTestRule.setContent {
            PreviewSection(
                pattern = "98765*",
                patternError = null,
                previewText = "Blocks calls from numbers starting with \"98765\".",
                isRegex = false,
                actionDescription = "Reject matching calls before they ring."
            )
        }

        composeTestRule.onNodeWithText("Blocks calls from numbers starting with \"98765\".").assertIsDisplayed()
    }

    @Test
    fun previewSectionShowsValidationError() {
        composeTestRule.setContent {
            PreviewSection(
                pattern = "[abc",
                patternError = "Invalid pattern",
                previewText = null,
                isRegex = true,
                actionDescription = "Reject matching calls before they ring."
            )
        }

        composeTestRule.onNodeWithText("Invalid pattern").assertIsDisplayed()
    }
}
