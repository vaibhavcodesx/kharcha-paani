package com.vaibhav.kharchapaani.ui.batch

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.vaibhav.kharchapaani.data.db.entity.PersonEntity
import com.vaibhav.kharchapaani.domain.BatchEntry
import com.vaibhav.kharchapaani.ui.theme.SplitFlowTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The several-expenses sheet: each card says who paid and who shares, and Save waits for every one. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp")
class BatchContentTest {

    @get:Rule
    val compose = createComposeRule()

    private val aryan = PersonEntity(id = 1, name = "Aryan", avatarColor = "#70C1FF")

    private fun card(key: Int, title: String, amount: String, payerId: Long?) = BatchEntry(
        key = key, type = "expense", title = title, amount = amount, category = "Food",
        paymentMethod = "UPI", date = 0L, note = title, payerId = payerId,
        participantIds = setOf(-1L, 1L), groupId = null,
    )

    private var state by mutableStateOf(BatchState(emptyList()))
    private var saved = 0

    private fun show(vararg cards: BatchEntry) {
        state = BatchState(cards.toList())
        compose.setContent {
            SplitFlowTheme {
                BatchContent(
                    state = state,
                    choices = BatchChoices(listOf(aryan), emptyList(), emptyMap(), { listOf("Food", "Travel") }, listOf("UPI", "Cash")),
                    actions = BatchActions(
                        onChange = { changed -> state = state.copy(cards = state.cards.map { if (it.key == changed.key) changed else it }) },
                        onRemove = { key -> state = state.copy(cards = state.cards.filterNot { it.key == key }) },
                        onAddFriend = {},
                        onSave = { saved++ },
                        onDismiss = {},
                    ),
                    isSaving = false,
                )
            }
        }
    }

    @Test
    fun `each card reads back who paid and who shares, and Save counts them`() {
        show(card(0, "Restaurant", "500", 1L), card(1, "Auto", "50", -1L))

        compose.onNodeWithText("Aryan paid · shared: You, Aryan", substring = true).assertExists()
        compose.onNodeWithText("You paid · shared: You, Aryan", substring = true).assertExists()
        compose.onNodeWithText("Save all 2").assertExists()
        compose.onNodeWithTag("batch_save").assertIsEnabled().performClick()
        assertEquals(1, saved)
    }

    @Test
    fun `Save waits until the unclear payer is chosen`() {
        show(card(0, "Restaurant", "500", null))

        compose.onNodeWithText("Choose who paid.").assertExists()
        compose.onNodeWithTag("batch_save").assertIsNotEnabled()

        compose.onNodeWithTag("batch_change_0").performClick()
        // The first "You" chip is under "Paid by".
        compose.onAllNodes(hasText("You"))[0].performScrollTo().performClick()

        compose.onNodeWithTag("batch_save").assertIsEnabled()
        assertEquals(-1L, state.cards.single().payerId)
    }

    @Test
    fun `a card can be taken off the list`() {
        show(card(0, "Restaurant", "500", 1L), card(1, "Auto", "50", -1L))

        compose.onNodeWithTag("batch_remove_0").performClick()

        compose.onNodeWithTag("batch_card_0").assertDoesNotExist()
        compose.onNodeWithText("Save 1 expense").assertExists()
    }
}
