package com.vaibhav.kharchapaani.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.vaibhav.kharchapaani.data.model.CategorySummary
import com.vaibhav.kharchapaani.data.model.MonthlyAnalytics
import com.vaibhav.kharchapaani.domain.DaySpend
import com.vaibhav.kharchapaani.ui.format.Money
import com.vaibhav.kharchapaani.ui.screens.HomeScreen
import com.vaibhav.kharchapaani.ui.theme.SplitFlowTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import com.vaibhav.kharchapaani.ui.theme.MoneyText
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w411dp-h891dp")
class LargeMoneyTextTest {
    @get:Rule val compose = createComposeRule()

    private val width = mutableStateOf(320.dp)
    private val fontScale = mutableStateOf(2.0f)
    private val date = LocalDate.of(2026, 11, 19)
    private val spent = 9_876_543.00
    private val income = 1_234_567.89
    private val balance = 23_45_600.50
    private val dayAmount = 1_27_366.50

    @Test
    fun `Home displays every digit of its money figures from default to double text size`() {
        compose.mainClock.autoAdvance = false
        compose.setContent {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale.value)) {
                SplitFlowTheme {
                    Box(Modifier.width(width.value)) {
                        HomeScreen(
                            activity = emptyList(),
                            totalNetOwed = balance,
                            monthlyAnalytics = MonthlyAnalytics(spent, income, 0.0, emptyList(), "", 0),
                            isParsing = false,
                            searchQuery = "",
                            selectedFilter = "All",
                            onSearchChange = {},
                            onFilterChange = {},
                            onParseText = {},
                            onParseImage = {},
                            onParsePdf = { _, _ -> },
                            onEditTransaction = {},
                            onDeleteTransaction = {},
                            onRetractSettlement = {},
                            onOpenIouDialog = {},
                            onOpenSimplifyDebts = {},
                            accountAvatar = "V",
                            onOpenAccount = {},
                            today = date,
                            aiEnabled = false,
                        )
                    }
                }
            }
        }
        for (screen in listOf(320.dp, 411.dp)) {
            for (scale in listOf(2.0f, 1.3f, 1.0f)) {
                resize(screen, scale)
                for (amount in listOf(spent, income, balance)) {
                    val visibleAmount = Money.format(amount)
                    val textLayouts = SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult)
                    val amountText = hasText(visibleAmount) and textLayouts
                    if (compose.onAllNodes(amountText, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()) {
                        val layouts = mutableListOf<TextLayoutResult>()
                        compose.onNode(amountText, useUnmergedTree = true).assertIsDisplayed()
                            .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
                        assertEquals(visibleAmount, layouts.single().layoutInput.text.text)
                        assertFalse("$visibleAmount clipped at $screen and $scale", layouts.single().hasVisualOverflow)
                        continue
                    }
                    assertEquals("$visibleAmount clipped at $screen and $scale", "", clippedCharacters(visibleAmount))
                }
            }
        }
    }

    @Test
    fun `SpendCharts show the selected amount without cutting off digits`() {
        compose.mainClock.autoAdvance = false
        val category = CategorySummary("Food", dayAmount, 100f, 1)
        compose.setContent {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale.value)) {
                SplitFlowTheme {
                    Column(Modifier.width(width.value)) {
                        CategoryRing(listOf(category), dayAmount, selected = category.category, onSelect = {})
                        DailyFlowChart(listOf(DaySpend(date, dayAmount, true)), selectedDay = 0, onSelectDay = {})
                    }
                }
            }
        }
        for (screen in listOf(320.dp, 411.dp)) {
            for (scale in listOf(2.0f, 1.3f, 1.0f)) {
                resize(screen, scale)
                for (tag in listOf("category_ring", "flow_tooltip")) {
                    val figure = compose.onNode(
                        hasText(Money.format(dayAmount)) and hasAnyAncestor(hasTestTag(tag)),
                        useUnmergedTree = true,
                    )
                    val layouts = mutableListOf<TextLayoutResult>()
                    figure.assertIsDisplayed().performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
                    assertFalse("$tag amount clipped at $screen and $scale", layouts.single().hasVisualOverflow)
                }
                val dayLayouts = mutableListOf<TextLayoutResult>()
                compose.onNode(hasText(Money.compactDigits(dayAmount)), useUnmergedTree = true)
                    .assertIsDisplayed().performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(dayLayouts) }
                assertFalse("day-strip amount clipped at $screen and $scale", dayLayouts.single().hasVisualOverflow)
            }
        }
    }

    /** The check below has to be able to fail: a rolling number with no room must be reported. */
    @Test
    fun `a squeezed rolling number counts as clipped`() {
        compose.mainClock.autoAdvance = false
        compose.setContent {
            SplitFlowTheme {
                Box(Modifier.width(60.dp)) { AnimatedRollingNumber(targetValue = spent, style = MoneyText.hero, wholeRupees = true) }
            }
        }
        compose.mainClock.advanceTimeBy(900)
        assertNotEquals("", clippedCharacters(Money.format(spent)))
    }

    /**
     * The characters of a rolling number that don't fit their own box. `hasVisualOverflow` can't be
     * used for these: a lone character's layout result is as wide as the space it was offered.
     */
    private fun clippedCharacters(amount: String): String {
        val digits = compose.onAllNodes(
            hasAnyAncestor(hasContentDescription(amount)) and SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult),
            useUnmergedTree = true,
        ).assertCountEquals(amount.length)
        return amount.indices.filter { index ->
            val layouts = mutableListOf<TextLayoutResult>()
            digits[index].performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
            val text = layouts.single()
            assertEquals(amount[index].toString(), text.layoutInput.text.text)
            val node = digits[index].fetchSemanticsNode()
            val glyph = text.multiParagraph.getLineRight(0) - text.multiParagraph.getLineLeft(0)
            text.lineCount != 1 || glyph > text.size.width + 1 || text.multiParagraph.height > text.size.height + 1 ||
                node.boundsInRoot.width < node.size.width - 1
        }.map { amount[it] }.joinToString("")
    }

    private fun resize(screen: Dp, scale: Float) {
        compose.runOnUiThread {
            width.value = screen
            fontScale.value = scale
        }
        compose.mainClock.advanceTimeBy(900)
        compose.waitForIdle()
    }
}
