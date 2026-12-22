package com.vaibhav.kharchapaani.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.vaibhav.kharchapaani.R
import com.vaibhav.kharchapaani.domain.BudgetLine
import com.vaibhav.kharchapaani.ui.format.Money
import com.vaibhav.kharchapaani.ui.icons.KpIcons
import com.vaibhav.kharchapaani.ui.theme.CharcoalCard
import com.vaibhav.kharchapaani.ui.theme.CharcoalElevated
import com.vaibhav.kharchapaani.ui.theme.DestructiveText
import com.vaibhav.kharchapaani.ui.theme.KpShapes
import com.vaibhav.kharchapaani.ui.theme.MutedWarmGray
import com.vaibhav.kharchapaani.ui.theme.Spacing
import com.vaibhav.kharchapaani.ui.theme.WarmAmberLight

@Composable
private fun BudgetLine.name(): String = if (isTotal) stringResource(R.string.budgets_total) else category

private fun BudgetLine.colour() = when (level) {
    BudgetLine.Level.Fine -> MutedWarmGray
    BudgetLine.Level.Close -> WarmAmberLight
    BudgetLine.Level.Over -> DestructiveText
}

/** "Close" or "Over by 300", each with its own icon: never colour alone. Nothing while there is room. */
@Composable
private fun BudgetWarning(line: BudgetLine) {
    if (line.level == BudgetLine.Level.Fine) return
    val over = line.level == BudgetLine.Level.Over
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        Icon(if (over) KpIcons.OverLimit else KpIcons.NearLimit, contentDescription = null, tint = line.colour(), modifier = Modifier.size(16.dp))
        Text(
            if (over) stringResource(R.string.budgets_over_by, Money.format(line.overBy)) else stringResource(R.string.budgets_close),
            style = MaterialTheme.typography.labelMedium,
            color = line.colour(),
        )
    }
}

/** Insights: every budget for the month, with how much of it has gone. */
@Composable
fun BudgetProgress(lines: List<BudgetLine>, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth()) {
        Text(
            stringResource(R.string.budgets_title),
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.semantics { heading() }.padding(bottom = Spacing.m),
        )
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.l)) {
            lines.forEach { line ->
                Column(Modifier.fillMaxWidth().testTag("budget_line_${line.category}").semantics(mergeDescendants = true) {}) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(line.name(), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                        Text(
                            stringResource(R.string.budgets_spent_of, Money.format(line.spent), Money.format(line.budget)),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                    Box(Modifier.padding(top = Spacing.xs).fillMaxWidth().height(6.dp).clip(KpShapes.small).background(CharcoalElevated)) {
                        Box(Modifier.fillMaxWidth(line.fraction).fillMaxHeight().background(line.colour()))
                    }
                    Box(Modifier.padding(top = Spacing.xs)) { BudgetWarning(line) }
                }
            }
        }
    }
}

/** Home: the one budget closest to its limit, shown only from 80 percent. */
@Composable
fun BudgetAlertRow(line: BudgetLine, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.m),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(KpShapes.medium)
            .background(CharcoalCard)
            .clickable(onClickLabel = stringResource(R.string.budgets_open_insights), onClick = onClick)
            .testTag("home_budget_alert")
            .padding(horizontal = Spacing.l, vertical = Spacing.s),
    ) {
        Text(line.name(), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        BudgetWarning(line)
    }
}
