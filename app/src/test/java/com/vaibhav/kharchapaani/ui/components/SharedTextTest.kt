package com.vaibhav.kharchapaani.ui.components

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.vaibhav.kharchapaani.data.repository.failureLogLine
import com.vaibhav.kharchapaani.ui.home.CaptureCard
import com.vaibhav.kharchapaani.ui.theme.SplitFlowTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp")
class SharedTextTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test fun `text from another app waits in the line until the person logs it`() {
        val parsed = mutableListOf<String>()
        var shared by mutableStateOf<String?>("Paid Rs 40 to Chai Point")
        compose.setContent {
            SplitFlowTheme {
                CaptureCard(isParsing = false, onParseText = { parsed += it }, onParseImage = {}, onParsePdf = { _, _ -> },
                    onOpenIou = {}, sharedText = shared, onSharedTextShown = { shared = null })
            }
        }
        compose.onNodeWithTag("quick_capture_input").assertTextContains("Paid Rs 40 to Chai Point")
        compose.runOnIdle { assertEquals(emptyList<String>(), parsed) }
        compose.onNodeWithTag("quick_parse_button").performClick()
        compose.runOnIdle { assertEquals(listOf("Paid Rs 40 to Chai Point"), parsed) }
    }

    @Test fun `a release build never logs what a reply said`() {
        assertEquals("Statement read failed: X", failureLogLine("Statement read failed: X", "no candidate: Rs 900 rent", debug = false))
        assertEquals("a - b", failureLogLine("a", "b", debug = true))
    }
}
