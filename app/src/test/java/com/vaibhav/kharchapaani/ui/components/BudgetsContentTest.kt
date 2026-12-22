package com.vaibhav.kharchapaani.ui.components

import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import com.vaibhav.kharchapaani.data.db.entity.BudgetEntity
import com.vaibhav.kharchapaani.ui.theme.SplitFlowTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp")
class BudgetsContentTest {

    @get:Rule
    val compose = createComposeRule()

    private val sets = mutableListOf<Pair<String, Double?>>()

    private fun show(budgets: Map<String, Double>) = compose.setContent {
        SplitFlowTheme {
            BudgetsContent(
                categories = listOf("Food", "Travel"),
                budgets = budgets,
                lastMonth = mapOf("Food" to 3100.0),
                onSet = { category, amount -> sets += category to amount },
            )
        }
    }

    @Test fun `typing an amount sets that category, and clearing it removes the budget`() {
        show(emptyMap())
        compose.onNodeWithTag("budget_Food").performScrollTo().performTextInput("4000")
        assertEquals("Food" to 4000.0, sets.last())

        compose.onNodeWithTag("budget_Food").performTextClearance()
        assertEquals("Food" to null, sets.last())
    }

    @Test fun `a saved budget is shown, and letters are refused`() {
        show(mapOf(BudgetEntity.TOTAL to 12000.0))
        compose.onNodeWithTag("budget_${BudgetEntity.TOTAL}").assertTextContains("12000")

        compose.onNodeWithTag("budget_Travel").performScrollTo().performTextInput("abc")
        assertEquals(emptyList<Pair<String, Double?>>(), sets)
    }
}
