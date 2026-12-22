package com.vaibhav.kharchapaani.ui.components

import androidx.compose.ui.platform.testTag
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.vaibhav.kharchapaani.R
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.ui.unit.dp
import com.vaibhav.kharchapaani.data.db.entity.PersonEntity
import com.vaibhav.kharchapaani.data.model.PersonLedgerItem
import com.vaibhav.kharchapaani.ui.format.Money
import com.vaibhav.kharchapaani.ui.icons.KpIcons
import com.vaibhav.kharchapaani.ui.theme.CharcoalCard
import com.vaibhav.kharchapaani.ui.theme.ChartreuseSecondary
import com.vaibhav.kharchapaani.ui.theme.KpShapes
import com.vaibhav.kharchapaani.ui.theme.MoneyText
import com.vaibhav.kharchapaani.ui.theme.MutedWarmGray
import com.vaibhav.kharchapaani.ui.theme.OffWhiteText
import com.vaibhav.kharchapaani.ui.theme.SubMutedWarmGray
import com.vaibhav.kharchapaani.ui.theme.Spacing
import com.vaibhav.kharchapaani.ui.theme.WarmAmberLight
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

@Composable
fun PersonLedgerSheet(
    person: PersonEntity?,
    ledgerItems: List<PersonLedgerItem>?,
    onSettleUp: (PersonEntity) -> Unit,
    onDismiss: () -> Unit,
    onOpenExpense: (transactionId: Long) -> Unit,
) {
    if (person == null) return
    KpModalSheet(onDismiss = onDismiss) { PersonLedgerContent(person, ledgerItems, onSettleUp, onOpenExpense = onOpenExpense) }
}

/** Everything between you and one friend: where it stands now, then every split and settlement. */
@Composable
fun PersonLedgerContent(
    person: PersonEntity,
    ledgerItems: List<PersonLedgerItem>?,
    onSettleUp: (PersonEntity) -> Unit,
    modifier: Modifier = Modifier,
    onOpenExpense: (transactionId: Long) -> Unit = {},
) {
    val dateFormat = remember { SimpleDateFormat("d MMM yyyy", Locale.getDefault()) }
    val net = ledgerItems?.sumOf { it.netChange } ?: 0.0

    LazySheetScaffold(
        modifier = modifier,
        actionBar = {
            GlassActionBar(
                label = if (abs(net) >= 0.005) stringResource(R.string.person_ledger_settle) else stringResource(R.string.person_ledger_payment),
                enabled = true,
                onClick = { onSettleUp(person) },
                summary = if (abs(net) >= 0.005) Money.format(abs(net)) else stringResource(R.string.person_ledger_settled),
                detail = when {
                    net >= 0.005 -> stringResource(R.string.person_ledger_owes, person.name)
                    net <= -0.005 -> stringResource(R.string.person_ledger_owe, person.name)
                    else -> null
                },
                buttonTestTag = "ledger_settle_up_button",
            )
        },
    ) {
        item(key = "header") {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = Spacing.xl)) {
                PersonAvatar(name = person.name, colorHex = person.avatarColor, size = 52.dp, emoji = person.avatarEmoji)
                Column(Modifier.weight(1f).padding(start = Spacing.m)) {
                    Text(person.name, style = MaterialTheme.typography.headlineMedium, modifier = Modifier.semantics { heading() })
                    Text(
                        text = when {
                            net >= 0.005 -> stringResource(R.string.person_ledger_owed_amount, Money.format(net))
                            net <= -0.005 -> stringResource(R.string.person_ledger_owe_amount, Money.format(abs(net)))
                            else -> stringResource(R.string.person_ledger_settled)
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (net >= 0.005) ChartreuseSecondary else MutedWarmGray,
                    )
                }
            }
        }

        if (ledgerItems != null) {
            item(key = "count") {
                Text(stringResource(R.string.person_ledger_count, ledgerItems.size), style = MaterialTheme.typography.titleSmall, color = OffWhiteText, modifier = Modifier.padding(bottom = Spacing.s).semantics { heading() })
            }

            if (ledgerItems.isEmpty()) {
                item(key = "empty") {
                    Text(stringResource(R.string.person_ledger_empty, person.name), style = MaterialTheme.typography.bodyMedium)
                }
            }

            itemsIndexed(ledgerItems, key = { _, item -> item.id }) { index, item ->
            val open = item.transactionId?.let { id -> Modifier.clickable { onOpenExpense(id) } } ?: Modifier
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .padding(top = if (index == 0) 0.dp else 2.dp)
                    .fillMaxWidth()
                    .heightIn(min = 64.dp)
                    .clip(RowPosition.of(index, ledgerItems.size).shape)
                    .background(CharcoalCard)
                    .then(open)
                    .testTag("ledger_line_${item.id}")
                    .semantics(mergeDescendants = true) {}
                    .padding(horizontal = Spacing.l, vertical = Spacing.m),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(40.dp).clip(KpShapes.small).background((if (item.isSettlement) ChartreuseSecondary else WarmAmberLight).copy(alpha = 0.14f)),
                ) {
                    Icon(
                        imageVector = if (item.isSettlement) KpIcons.Settle else KpIcons.Splits,
                        contentDescription = null,
                        tint = if (item.isSettlement) ChartreuseSecondary else WarmAmberLight,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Column(Modifier.weight(1f).padding(horizontal = Spacing.m)) {
                    Text(item.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(stringResource(R.string.person_ledger_detail, dateFormat.format(Date(item.date)), item.subtitle), style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                // A payment waiting for an answer, or turned down, doesn't move the balance, so its
                // change is nothing; "They paid you ₹0" read as if they'd paid nothing. Its own
                // amount instead, muted, beside the line that says why it doesn't count yet.
                val notCounted = item.isSettlement && abs(item.netChange) < 0.005 && item.amount >= 0.005
                Text(
                    text = if (notCounted) Money.format(item.amount) else Money.format(item.netChange, showPlus = true),
                    style = MoneyText.row,
                    color = when {
                        notCounted -> SubMutedWarmGray
                        item.netChange > 0 -> ChartreuseSecondary
                        else -> OffWhiteText
                    },
                )
            }
        }
        }
    }
}
