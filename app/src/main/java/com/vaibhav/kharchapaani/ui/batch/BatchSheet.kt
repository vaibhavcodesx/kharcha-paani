package com.vaibhav.kharchapaani.ui.batch

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.vaibhav.kharchapaani.R
import com.vaibhav.kharchapaani.data.db.entity.GroupEntity
import com.vaibhav.kharchapaani.data.db.entity.PersonEntity
import com.vaibhav.kharchapaani.domain.BatchEntry
import com.vaibhav.kharchapaani.domain.BatchProblem
import com.vaibhav.kharchapaani.domain.EntryBatch
import com.vaibhav.kharchapaani.domain.TextLimits
import com.vaibhav.kharchapaani.ui.components.ChoiceChip
import com.vaibhav.kharchapaani.ui.components.DiscardGuard
import com.vaibhav.kharchapaani.ui.components.GlassActionBar
import com.vaibhav.kharchapaani.ui.components.KpModalSheet
import com.vaibhav.kharchapaani.ui.components.LargeAmountDialog
import com.vaibhav.kharchapaani.ui.components.SheetScaffold
import com.vaibhav.kharchapaani.ui.components.SheetTitle
import com.vaibhav.kharchapaani.ui.format.Money
import com.vaibhav.kharchapaani.ui.icons.KpIcons
import com.vaibhav.kharchapaani.ui.theme.CharcoalCard
import com.vaibhav.kharchapaani.ui.theme.DestructiveText
import com.vaibhav.kharchapaani.ui.theme.KpShapes
import com.vaibhav.kharchapaani.ui.theme.MoneyText
import com.vaibhav.kharchapaani.ui.theme.MutedWarmGray
import com.vaibhav.kharchapaani.ui.theme.OffWhiteText
import com.vaibhav.kharchapaani.ui.theme.Spacing
import com.vaibhav.kharchapaani.ui.theme.SubMutedWarmGray
import com.vaibhav.kharchapaani.ui.theme.WarmAmberPrimary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val ME = -1L

/** What the list can do; the view model's side of it. */
data class BatchActions(
    val onChange: (BatchEntry) -> Unit,
    val onRemove: (Int) -> Unit,
    val onAddFriend: (String) -> Unit,
    val onSave: () -> Unit,
    val onDismiss: () -> Unit,
    /** Save was tapped, before any large-amount check: the cards shown are the ones to keep. */
    val onSaveIntent: () -> Unit = {},
)

/** Everything a card is checked against and can be changed to. */
data class BatchChoices(
    val people: List<PersonEntity>,
    val groups: List<GroupEntity>,
    val members: Map<Long, Set<Long>>,
    val categoriesFor: (type: String) -> List<String>,
    val paymentMethods: List<String>,
)

@Composable
fun BatchSheet(state: BatchState?, choices: BatchChoices, actions: BatchActions, isSaving: Boolean) {
    if (state == null) return
    KpModalSheet(
        onDismiss = actions.onDismiss,
        discardGuard = DiscardGuard(
            title = stringResource(R.string.batch_discard_title),
            message = stringResource(R.string.batch_discard_message),
            hasUnsavedInput = { true },
        ),
    ) {
        BatchContent(state, choices, actions, isSaving)
    }
}

/** The sheet's body without the sheet window, so it can be tested on its own. */
@Composable
fun BatchContent(state: BatchState, choices: BatchChoices, actions: BatchActions, isSaving: Boolean) {
    val problems = state.cards.associate { it.key to EntryBatch.problem(it, choices.people, choices.groups, choices.members) }
    val count = state.cards.size
    val total = state.cards.sumOf { Money.parseInput(it.amount) ?: 0.0 }
    val large = state.cards.mapNotNull { Money.parseInput(it.amount) }.filter { it > Money.LARGE_AMOUNT }.maxOrNull()
    var confirmingLarge by rememberSaveable { mutableStateOf(false) }

    SheetScaffold(
        actionBar = {
            GlassActionBar(
                label = pluralStringResource(R.plurals.batch_save, count, count),
                disabledLabel = stringResource(R.string.batch_fix_first),
                summary = Money.format(total),
                enabled = !state.addingFriend && problems.values.all { it == null },
                busy = isSaving,
                buttonTestTag = "batch_save",
                onClick = {
                    actions.onSaveIntent()
                    if (large != null) confirmingLarge = true else actions.onSave()
                },
            )
        },
    ) {
        SheetTitle(
            title = pluralStringResource(R.plurals.batch_title, count, count),
            supporting = state.notice ?: stringResource(R.string.batch_supporting),
        )
        if (state.improving) {
            Text(
                stringResource(R.string.batch_improving),
                style = MaterialTheme.typography.bodySmall,
                color = WarmAmberPrimary,
                modifier = Modifier.padding(bottom = Spacing.s).semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
            state.cards.forEach { card ->
                BatchCard(card, problems[card.key], choices, actions)
            }
        }
    }

    if (confirmingLarge && large != null) {
        LargeAmountDialog(
            amount = large,
            onConfirm = {
                confirmingLarge = false
                actions.onSave()
            },
            onDismiss = { confirmingLarge = false },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BatchCard(card: BatchEntry, problem: BatchProblem?, choices: BatchChoices, actions: BatchActions) {
    var open by rememberSaveable(card.key) { mutableStateOf(false) }
    val you = stringResource(R.string.batch_you)
    fun name(id: Long) = if (id == ME) you else choices.people.firstOrNull { it.id == id }?.name.orEmpty()
    val removeLabel = stringResource(R.string.batch_remove, card.title)
    val titleLabel = stringResource(R.string.batch_title_hint)
    val amountLabel = stringResource(R.string.controls_amount_rupees)

    Column(
        Modifier
            .fillMaxWidth()
            .clip(KpShapes.large)
            .background(CharcoalCard)
            .padding(start = Spacing.l, end = Spacing.s, top = Spacing.xs, bottom = Spacing.m)
            .testTag("batch_card_${card.key}"),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) {
                if (card.title.isEmpty()) Text(titleLabel, style = MaterialTheme.typography.bodyLarge, color = SubMutedWarmGray)
                BasicTextField(
                    value = card.title,
                    onValueChange = { actions.onChange(card.copy(title = TextLimits.merchant(it))) },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = OffWhiteText),
                    cursorBrush = SolidColor(WarmAmberPrimary),
                    modifier = Modifier.fillMaxWidth().semantics { contentDescription = titleLabel },
                )
            }
            Text("₹", style = MoneyText.small, modifier = Modifier.padding(horizontal = Spacing.xs))
            BasicTextField(
                value = card.amount,
                onValueChange = { input -> Money.acceptInput(input)?.let { actions.onChange(card.copy(amount = it)) } },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                textStyle = MoneyText.title.copy(textAlign = TextAlign.End),
                cursorBrush = SolidColor(WarmAmberPrimary),
                modifier = Modifier
                    .width(96.dp)
                    .semantics { contentDescription = amountLabel }
                    .testTag("batch_amount_${card.key}"),
            )
            IconButton(onClick = { actions.onRemove(card.key) }, modifier = Modifier.testTag("batch_remove_${card.key}")) {
                Icon(KpIcons.Close, contentDescription = removeLabel, tint = MutedWarmGray, modifier = Modifier.size(18.dp))
            }
        }

        // The card read back as a sentence; tapping it opens the choices.
        val paid = when (card.payerId) {
            null -> stringResource(R.string.batch_payer_unknown)
            ME -> stringResource(R.string.batch_you_paid)
            else -> stringResource(R.string.batch_name_paid, name(card.payerId))
        }
        val sharers = when {
            card.participantIds == setOf(ME) -> stringResource(R.string.batch_only_you)
            else -> stringResource(R.string.batch_shared_by, card.participantIds.joinToString(", ", transform = ::name))
        }
        val day = SimpleDateFormat("d MMM", Locale.getDefault()).format(Date(card.date))
        val summary = if (card.type == "income") {
            listOf(stringResource(R.string.entry_income_noun), card.category, day)
        } else {
            listOf(paid, sharers, card.category, card.paymentMethod, day)
        }.joinToString(" · ")
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clip(KpShapes.small)
                .clickable(role = Role.Button) { open = !open }
                .testTag("batch_change_${card.key}"),
        ) {
            Text(summary, style = MaterialTheme.typography.bodySmall, color = MutedWarmGray, modifier = Modifier.weight(1f).padding(vertical = Spacing.s))
            Text(
                stringResource(if (open) R.string.batch_done else R.string.batch_change),
                style = MaterialTheme.typography.labelLarge,
                color = WarmAmberPrimary,
                modifier = Modifier.padding(horizontal = Spacing.s),
            )
        }

        card.unknownNames.forEach { unknown ->
            TextButton(onClick = { actions.onAddFriend(unknown) }) {
                Text(stringResource(R.string.batch_add_friend, unknown), style = MaterialTheme.typography.labelLarge, color = WarmAmberPrimary)
            }
        }
        val warning = when (problem) {
            BatchProblem.Amount -> R.string.batch_problem_amount
            BatchProblem.Payer -> R.string.batch_problem_payer
            BatchProblem.People -> R.string.batch_problem_people
            BatchProblem.PayerNotInGroup -> R.string.batch_problem_payer_group
            BatchProblem.PersonNotInGroup -> R.string.batch_problem_person_group
            null -> null
        }
        if (warning != null) {
            Text(stringResource(warning), style = MaterialTheme.typography.bodySmall, color = DestructiveText)
        } else if (EntryBatch.staysOnThisPhone(card, choices.people, choices.groups)) {
            Text(stringResource(R.string.batch_stays), style = MaterialTheme.typography.bodySmall, color = SubMutedWarmGray)
        }

        if (open) {
            if (card.type != "income") {
                Choices(stringResource(R.string.batch_paid_by)) {
                    ChoiceChip(you, card.payerId == ME, { actions.onChange(card.copy(payerId = ME)) })
                    choices.people.forEach { person ->
                        ChoiceChip(person.name, card.payerId == person.id, { actions.onChange(card.copy(payerId = person.id)) })
                    }
                }
                Choices(stringResource(R.string.batch_shared)) {
                    (listOf(ME) + choices.people.map { it.id }).forEach { id ->
                        val picked = id in card.participantIds
                        ChoiceChip(
                            label = name(id),
                            selected = picked,
                            onClick = {
                                actions.onChange(card.copy(participantIds = if (picked) card.participantIds - id else card.participantIds + id))
                            },
                            role = Role.Checkbox,
                        )
                    }
                }
                if (choices.groups.isNotEmpty()) {
                    Choices(stringResource(R.string.batch_group)) {
                        ChoiceChip(stringResource(R.string.batch_no_group), card.groupId == null, { actions.onChange(card.copy(groupId = null)) })
                        choices.groups.forEach { group ->
                            ChoiceChip(group.name, card.groupId == group.id, { actions.onChange(card.copy(groupId = group.id)) })
                        }
                    }
                }
            }
            Choices(stringResource(R.string.batch_category)) {
                choices.categoriesFor(card.type).forEach { category ->
                    ChoiceChip(category, card.category == category, { actions.onChange(card.copy(category = category)) })
                }
            }
            Choices(stringResource(R.string.batch_payment)) {
                choices.paymentMethods.forEach { method ->
                    ChoiceChip(method, card.paymentMethod == method, { actions.onChange(card.copy(paymentMethod = method)) })
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Choices(label: String, chips: @Composable () -> Unit) {
    Column(Modifier.padding(top = Spacing.s)) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = SubMutedWarmGray)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) { chips() }
    }
}
