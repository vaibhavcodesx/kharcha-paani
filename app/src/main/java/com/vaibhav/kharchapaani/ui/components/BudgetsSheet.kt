package com.vaibhav.kharchapaani.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.vaibhav.kharchapaani.R
import com.vaibhav.kharchapaani.data.db.entity.BudgetEntity
import com.vaibhav.kharchapaani.ui.format.Money
import com.vaibhav.kharchapaani.ui.theme.Spacing

/**
 * One monthly amount per spending category (docs/designs/budgets.md). An empty field means no budget.
 * [budgets] is null until the database has answered, so a field never starts empty over a saved amount.
 */
@Composable
fun BudgetsSheet(
    isOpen: Boolean,
    categories: List<String>,
    budgets: Map<String, Double>?,
    lastMonth: Map<String, Double>,
    onSet: (String, Double?) -> Unit,
    onDismiss: () -> Unit,
) {
    if (!isOpen) return
    KpModalSheet(onDismiss = onDismiss) { BudgetsContent(categories, budgets, lastMonth, onSet) }
}

@Composable
fun BudgetsContent(
    categories: List<String>,
    budgets: Map<String, Double>?,
    lastMonth: Map<String, Double>,
    onSet: (String, Double?) -> Unit,
    modifier: Modifier = Modifier,
) {
    SheetScaffold(modifier = modifier) {
        SheetTitle(
            title = stringResource(R.string.budgets_title),
            supporting = stringResource(R.string.budgets_supporting),
        )
        if (budgets == null) return@SheetScaffold
        BudgetRow(
            label = stringResource(R.string.budgets_total),
            category = BudgetEntity.TOTAL,
            saved = budgets[BudgetEntity.TOTAL],
            lastMonth = lastMonth.values.sum(),
            position = RowPosition.Single,
            onSet = onSet,
        )
        Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.padding(top = Spacing.l)) {
            categories.forEachIndexed { index, category ->
                BudgetRow(
                    label = category,
                    category = category,
                    saved = budgets[category],
                    lastMonth = lastMonth[category] ?: 0.0,
                    position = when {
                        categories.size == 1 -> RowPosition.Single
                        index == 0 -> RowPosition.First
                        index == categories.lastIndex -> RowPosition.Last
                        else -> RowPosition.Middle
                    },
                    onSet = onSet,
                )
            }
        }
    }
}

@Composable
private fun BudgetRow(
    label: String,
    category: String,
    saved: Double?,
    lastMonth: Double,
    position: RowPosition,
    onSet: (String, Double?) -> Unit,
) {
    var text by rememberSaveable(category) { mutableStateOf(saved?.let(Money::editable).orEmpty()) }
    SheetRow(label = label, position = position) {
        SheetTextInput(
            value = text,
            onValueChange = { typed ->
                Money.acceptInput(typed)?.let {
                    text = it
                    onSet(category, Money.parseInput(it))
                }
            },
            placeholder = if (lastMonth > 0) {
                stringResource(R.string.budgets_last_month, Money.digits(lastMonth))
            } else {
                stringResource(R.string.budgets_none)
            },
            keyboardType = KeyboardType.Decimal,
            fieldTestTag = "budget_$category",
            prefix = "₹",
        )
    }
}
