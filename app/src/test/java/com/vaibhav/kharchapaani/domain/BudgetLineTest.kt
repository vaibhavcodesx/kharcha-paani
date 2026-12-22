package com.vaibhav.kharchapaani.domain

import com.vaibhav.kharchapaani.data.db.entity.BudgetEntity
import com.vaibhav.kharchapaani.data.model.CategorySummary
import com.vaibhav.kharchapaani.data.model.MonthlyAnalytics
import com.vaibhav.kharchapaani.domain.BudgetLine.Level
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BudgetLineTest {
    private fun line(spent: Double, budget: Double = 1000.0, category: String = "Food") = BudgetLine(category, spent, budget)

    private fun month(total: Double, vararg categories: Pair<String, Double>) = MonthlyAnalytics(
        totalExpense = total, totalIncome = 0.0, netCashflow = -total,
        categorySummaries = categories.map { CategorySummary(it.first, it.second, 0f, 1) },
        topMerchant = "", dailyStreak = 0, topCategory = "Food", topCategoryAmount = 0.0,
    )

    @Test fun `close from 80 percent, over only past the limit`() {
        assertEquals(Level.Fine, line(799.99).level)
        assertEquals(Level.Close, line(800.0).level)
        assertEquals(Level.Close, line(1000.0).level)
        assertEquals(Level.Over, line(1000.01).level)
        assertEquals(300.0, line(1300.0).overBy, 0.001)
    }

    @Test fun `a budget of zero is over at the first rupee and fine before it`() {
        assertEquals(Level.Fine, line(0.0, budget = 0.0).level)
        assertEquals(Level.Over, line(1.0, budget = 0.0).level)
    }

    @Test fun `the total uses the whole month and a deleted category is left out`() {
        val lines = BudgetLine.lines(
            mapOf("Food" to 1000.0, "Old hobby" to 10.0, BudgetEntity.TOTAL to 5000.0),
            month(1500.0, "Food" to 900.0, "Old hobby" to 600.0),
            listOf("Food", "Travel"),
        )
        assertEquals(listOf("Food" to 900.0, BudgetEntity.TOTAL to 1500.0), lines.map { it.category to it.spent })
    }

    @Test fun `a message only when a level is newly reached, a category before the total`() {
        val total = BudgetEntity.TOTAL
        assertEquals("Food", BudgetLine.crossed(listOf(line(700.0), line(700.0, category = total)), listOf(line(850.0), line(850.0, category = total)))?.category)
        assertNull(BudgetLine.crossed(listOf(line(850.0)), listOf(line(900.0))))
        assertEquals(Level.Over, BudgetLine.crossed(listOf(line(850.0)), listOf(line(1100.0)))?.level)
        assertNull(BudgetLine.crossed(listOf(line(1100.0)), listOf(line(900.0))))
    }
}
