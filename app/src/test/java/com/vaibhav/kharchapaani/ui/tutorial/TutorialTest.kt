package com.vaibhav.kharchapaani.ui.tutorial

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.vaibhav.kharchapaani.ui.theme.SplitFlowTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp")
class TutorialTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test fun `skip is on every card and the last one says Start`() {
        var done = 0
        compose.setContent { SplitFlowTheme { TutorialContent(onDone = { done++ }) } }
        repeat(4) { card ->
            compose.onNodeWithText("${card + 1} of 5").assertIsDisplayed()
            compose.onNodeWithTag("tutorial_skip").assertIsDisplayed()
            compose.onNodeWithText("Next").performClick()
            compose.waitForIdle()
        }
        compose.onNodeWithTag("tutorial_skip").assertIsDisplayed()
        compose.onNodeWithText("Start").performClick()
        compose.runOnIdle { assertEquals(1, done) }
    }

    @Test fun `skipping ends it at once`() {
        var done = 0
        compose.setContent { SplitFlowTheme { TutorialContent(onDone = { done++ }) } }
        compose.onNodeWithTag("tutorial_skip").performClick()
        compose.runOnIdle { assertEquals(1, done) }
    }
}
