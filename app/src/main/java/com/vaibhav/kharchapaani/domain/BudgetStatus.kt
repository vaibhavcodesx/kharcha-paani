package com.vaibhav.kharchapaani.domain

import com.vaibhav.kharchapaani.data.db.entity.BudgetEntity
import com.vaibhav.kharchapaani.data.model.MonthlyAnalytics

/** Where this month's spending stands against one budget (docs/designs/budgets.md). */
data class BudgetLine(val category: String, val spent: Double, val budget: Double) {
    enum class Level { Fine, Close, Over }

    /** Over only past the limit; spending exactly all of it is still Close. A budget of 0 is over at once. */
    val level: Level
        get() = when {
            roundPaisa(spent) > roundPaisa(budget) -> Level.Over
            budget > 0 && roundPaisa(spent) >= roundPaisa(budget * CLOSE_AT) -> Level.Close
            else -> Level.Fine
        }

    /** 0 to 1, for the bar. */
    val fraction: Float
        get() = if (budget > 0) (spent / budget).coerceIn(0.0, 1.0).toFloat() else if (spent > 0) 1f else 0f

    val percent: Int get() = if (budget > 0) (spent / budget * 100).toInt() else 0

    val overBy: Double get() = roundPaisa(spent - budget).coerceAtLeast(0.0)

    val isTotal: Boolean get() = category == BudgetEntity.TOTAL

    companion object {
        const val CLOSE_AT = 0.8

        /**
         * A line per budget, the closest to its limit first. Spending is [month]'s own category totals,
         * so a budget never disagrees with a chart. A budget for a category that is no longer in
         * [categories] (a deleted one) is left out.
         */
        fun lines(budgets: Map<String, Double>, month: MonthlyAnalytics, categories: List<String>): List<BudgetLine> {
            val spent = month.categorySummaries.associate { it.category to it.amount }
            return budgets.mapNotNull { (category, limit) ->
                when (category) {
                    BudgetEntity.TOTAL -> BudgetLine(category, month.totalExpense, limit)
                    in categories -> BudgetLine(category, spent[category] ?: 0.0, limit)
                    else -> null
                }
            }.sortedWith(compareByDescending<BudgetLine> { it.level }.thenByDescending { it.fraction })
        }

        /** The budget that spending has just moved up a level on, worst first and a category before the total. */
        fun crossed(before: List<BudgetLine>, after: List<BudgetLine>): BudgetLine? {
            val was = before.associate { it.category to it.level }
            return after.filter { line -> was[line.category]?.let { line.level > it } == true }
                .sortedWith(compareByDescending<BudgetLine> { it.level }.thenBy { it.isTotal })
                .firstOrNull()
        }
    }
}
