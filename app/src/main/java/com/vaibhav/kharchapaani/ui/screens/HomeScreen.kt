package com.vaibhav.kharchapaani.ui.screens

import com.vaibhav.kharchapaani.ui.components.BudgetAlertRow
import com.vaibhav.kharchapaani.domain.BudgetLine
import com.vaibhav.kharchapaani.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.material3.ExperimentalMaterial3Api
import com.vaibhav.kharchapaani.ui.theme.CharcoalElevated
import com.vaibhav.kharchapaani.ui.theme.WarmAmberPrimary
import com.vaibhav.kharchapaani.ui.components.PaaniPullRefresh
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.FocusRequester
import android.graphics.Bitmap
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.vaibhav.kharchapaani.data.model.ActivityItem
import com.vaibhav.kharchapaani.data.model.FullTransaction
import com.vaibhav.kharchapaani.data.model.MonthlyAnalytics
import com.vaibhav.kharchapaani.domain.ActivityDay
import com.vaibhav.kharchapaani.domain.ActivityDays
import com.vaibhav.kharchapaani.domain.ActivityFeed
import com.vaibhav.kharchapaani.ui.components.KpButton
import com.vaibhav.kharchapaani.ui.components.KpButtonTier
import com.vaibhav.kharchapaani.ui.components.RowPosition
import com.vaibhav.kharchapaani.ui.components.SettlementItemCard
import com.vaibhav.kharchapaani.ui.components.TransactionItemCard
import com.vaibhav.kharchapaani.ui.format.Money
import com.vaibhav.kharchapaani.ui.home.BalanceHeader
import com.vaibhav.kharchapaani.ui.home.CaptureCard
import com.vaibhav.kharchapaani.ui.home.MonthStrip
import com.vaibhav.kharchapaani.ui.icons.KpIcons
import com.vaibhav.kharchapaani.ui.shell.dockClearance
import com.vaibhav.kharchapaani.domain.MerchantVisits
import com.vaibhav.kharchapaani.data.db.entity.PersonEntity
import java.time.YearMonth
import com.vaibhav.kharchapaani.ui.sync.SyncStatus
import com.vaibhav.kharchapaani.ui.sync.SyncUpdateNotice
import com.vaibhav.kharchapaani.ui.theme.CharcoalBg
import com.vaibhav.kharchapaani.ui.theme.CharcoalCard
import com.vaibhav.kharchapaani.ui.theme.KpShapes
import com.vaibhav.kharchapaani.ui.theme.MoneyText
import com.vaibhav.kharchapaani.ui.theme.MutedWarmGray
import com.vaibhav.kharchapaani.ui.theme.OffWhiteText
import com.vaibhav.kharchapaani.ui.theme.Spacing
import com.vaibhav.kharchapaani.ui.theme.SubMutedWarmGray
import java.time.LocalDate
import java.time.ZoneId

/**
 * A bill that was being split by items when the app was last closed (docs/designs/split-by-items.md):
 * friends may still be picking from its link, so it's offered back rather than quietly dropped.
 */
@Composable
private fun PendingItemSplit(place: String, onResume: () -> Unit, onDiscard: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .clip(KpShapes.large)
            .background(CharcoalCard)
            .padding(start = Spacing.l, end = Spacing.s, top = Spacing.s, bottom = Spacing.s)
            .testTag("pending_item_split"),
    ) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.item_split_pending_title), style = MaterialTheme.typography.bodyLarge, color = OffWhiteText)
            Text(
                text = if (place.isBlank()) stringResource(R.string.item_split_pending_body) else stringResource(R.string.item_split_pending_body_place, place),
                style = MaterialTheme.typography.bodySmall,
                color = MutedWarmGray,
            )
        }
        KpButton(label = stringResource(R.string.item_split_pending_discard), onClick = onDiscard, tier = KpButtonTier.Link, testTag = "pending_item_split_discard")
        KpButton(label = stringResource(R.string.item_split_pending_resume), onClick = onResume, tier = KpButtonTier.Ghost, testTag = "pending_item_split_resume")
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    people: List<PersonEntity> = emptyList(),
    activity: List<ActivityItem>,
    totalNetOwed: Double,
    monthlyAnalytics: MonthlyAnalytics,
    isParsing: Boolean,
    searchQuery: String,
    selectedFilter: String,
    onSearchChange: (String) -> Unit,
    onFilterChange: (String) -> Unit,
    onParseText: (String) -> Unit,
    onParseImage: (Bitmap) -> Unit,
    onParsePdf: (ByteArray, String) -> Unit,
    onEditTransaction: (FullTransaction) -> Unit,
    onDeleteTransaction: (Long) -> Unit,
    onRetractSettlement: (Long) -> Unit,
    onAnswerSettlement: (Long) -> Unit = {},
    onOpenIouDialog: () -> Unit,
    onOpenSimplifyDebts: () -> Unit,
    accountAvatar: String,
    onOpenAccount: () -> Unit,
    modifier: Modifier = Modifier,
    today: LocalDate = LocalDate.now(),
    /** Expenses with a bill photo, which get a small receipt icon. */
    billPhotoIds: Set<Long> = emptySet(),
    aiEnabled: Boolean = true,
    startVoiceCapture: Boolean = false,
    onVoiceCaptureStarted: () -> Unit = {},
    focusCapture: Boolean = false,
    onCaptureFocused: () -> Unit = {},
    sharedText: String? = null,
    onSharedTextShown: () -> Unit = {},
    onParseAudio: (ByteArray) -> Unit = {},
    friendNames: () -> List<String> = { emptyList() },
    voiceToAiAllowed: () -> Boolean = { false },
    syncStatus: SyncStatus = SyncStatus(),
    onShowMessage: (String) -> Unit = {},
    onAiOff: (com.vaibhav.kharchapaani.ui.viewmodel.AiFeature) -> Unit = {},
    guardAi: (com.vaibhav.kharchapaani.ui.viewmodel.AiFeature, () -> Unit) -> Unit = { _, go -> go() },
    onRequestSync: () -> Unit = {},
    localOnly: Boolean = false,
    /** The place of a bill split by items left unfinished ("" when it has none), or null. */
    pendingItemSplit: String? = null,
    onResumeItemSplit: () -> Unit = {},
    onDiscardItemSplit: () -> Unit = {},
    /** The budget closest to its limit, only from 80 percent. */
    budgetAlert: BudgetLine? = null,
    onOpenBudgetAlert: () -> Unit = {},
) {
    var showSearch by rememberSaveable { mutableStateOf(searchQuery.isNotEmpty()) }
    val days = remember(activity, today) { ActivityDays.group(activity, today, ZoneId.systemDefault()) }
    val visits = remember(activity, today) {
        MerchantVisits.thisMonth(activity, YearMonth.from(today), ZoneId.systemDefault())
    }

    PaaniPullRefresh(
        syncStatus = syncStatus,
        onRequestSync = onRequestSync,
        modifier = modifier
            .fillMaxSize()
            .background(CharcoalBg),
        tagPrefix = "home",
        localOnly = localOnly,
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().testTag("home_activity_list"),
            contentPadding = PaddingValues(start = Spacing.page, end = Spacing.page, top = Spacing.l, bottom = dockClearance()),
        ) {
        item(key = "balance") {
            BalanceHeader(
                monthlyExpense = monthlyAnalytics.totalExpense,
                dailyStreak = monthlyAnalytics.dailyStreak,
                accountAvatar = accountAvatar,
                onOpenAccount = onOpenAccount,
                syncStatus = syncStatus,
            )
        }
        if (!localOnly) {
            item(key = "sync_update") {
                SyncUpdateNotice(
                    modifier = Modifier.padding(top = Spacing.l),
                    onLinkUnavailable = onShowMessage,
                )
            }
        }
        item(key = "month") {
            MonthStrip(
                analytics = monthlyAnalytics,
                netBalance = totalNetOwed,
                onOpenSimplifyDebts = onOpenSimplifyDebts,
                modifier = Modifier.padding(top = Spacing.l),
            )
        }
        if (budgetAlert != null) {
            item(key = "budget_alert") {
                BudgetAlertRow(budgetAlert, onOpenBudgetAlert, Modifier.padding(top = Spacing.l))
            }
        }
        if (pendingItemSplit != null) {
            item(key = "item_split") {
                PendingItemSplit(
                    place = pendingItemSplit,
                    onResume = onResumeItemSplit,
                    onDiscard = onDiscardItemSplit,
                    modifier = Modifier.padding(top = Spacing.xl),
                )
            }
        }
        item(key = "capture") {
            CaptureCard(
                isParsing = isParsing,
                onParseText = onParseText,
                onParseImage = onParseImage,
                onParsePdf = onParsePdf,
                onOpenIou = onOpenIouDialog,
                startVoiceCapture = startVoiceCapture,
                aiEnabled = aiEnabled,
                focusCapture = focusCapture,
                onCaptureFocused = onCaptureFocused,
                sharedText = sharedText,
                onSharedTextShown = onSharedTextShown,
                onParseAudio = onParseAudio,
                friendNames = friendNames,
                voiceToAiAllowed = voiceToAiAllowed,
                onCaptureFailed = onShowMessage,
                onVoiceCaptureStarted = onVoiceCaptureStarted,
                onAiOff = onAiOff,
                guardAi = guardAi,
                modifier = Modifier.padding(top = Spacing.xl),
            )
        }
        item(key = "feed_header") {
            FeedHeader(
                showSearch = showSearch,
                onToggleSearch = {
                    if (showSearch) onSearchChange("")
                    showSearch = !showSearch
                },
                searchQuery = searchQuery,
                onSearchChange = onSearchChange,
                selectedFilter = selectedFilter,
                onFilterChange = onFilterChange,
                modifier = Modifier.padding(top = Spacing.xxl),
            )
        }

        if (days.isEmpty()) {
            item(key = "empty") {
                EmptyFeed(
                    searching = searchQuery.isNotBlank(),
                    filtered = selectedFilter != ActivityFeed.ALL,
                    modifier = Modifier.padding(top = Spacing.l),
                )
            }
        }
        days.forEach { day ->
            stickyHeader(key = "day_${day.date}") { DayHeader(day, today) }
            itemsIndexed(day.items, key = { _, item -> item.key }) { index, item ->
                val position = RowPosition.of(index, day.items.size)
                val rowModifier = Modifier
                    .animateItem()
                    .padding(top = if (index == 0) 0.dp else 2.dp)
                when (item) {
                    is ActivityItem.Transaction -> TransactionItemCard(
                        people = people,
                        visits = MerchantVisits.key(item.fullTransaction.transaction.merchant)
                            ?.let { visits[it] ?: 0 } ?: 0,
                        fullTx = item.fullTransaction,
                        isReadOnly = item.isReadOnly,
                        hasBillPhoto = item.fullTransaction.transaction.id in billPhotoIds,
                        onEdit = { onEditTransaction(item.fullTransaction) },
                        onDelete = { onDeleteTransaction(item.fullTransaction.transaction.id) },
                        position = position,
                        modifier = rowModifier,
                    )
                    is ActivityItem.Settlement -> SettlementItemCard(
                        item = item,
                        onRetract = { onRetractSettlement(item.settlement.id) },
                        onAnswer = { onAnswerSettlement(item.settlement.id) },
                        position = position,
                        modifier = rowModifier,
                    )
                }
            }
        }
    }
    }
}

@Composable
private fun FeedHeader(
    showSearch: Boolean,
    onToggleSearch: () -> Unit,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    selectedFilter: String,
    onFilterChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.home_activity),
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.weight(1f).semantics { heading() },
            )
            IconButton(onClick = onToggleSearch, modifier = Modifier.testTag("home_search_button")) {
                Icon(
                    imageVector = if (showSearch) KpIcons.Close else KpIcons.Search,
                    contentDescription = if (showSearch) stringResource(R.string.home_search_close) else stringResource(R.string.home_search_action),
                    tint = if (showSearch) WarmAmberPrimary else MutedWarmGray,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
        AnimatedVisibility(visible = showSearch, enter = fadeIn() + expandVertically(), exit = fadeOut() + shrinkVertically()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .padding(top = Spacing.s)
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(KpShapes.medium)
                    .background(CharcoalCard)
                    .padding(horizontal = Spacing.l),
            ) {
                Icon(KpIcons.Search, contentDescription = null, tint = SubMutedWarmGray, modifier = Modifier.size(18.dp))
                // The placeholder is drawn inside the field, in the same box. It used to sit in a
                // Column above the field, so it floated a line higher than the text you typed and
                // tapping it didn't focus anything.
                val focus = remember { FocusRequester() }
                val focusManager = LocalFocusManager.current
                LaunchedEffect(Unit) { focus.requestFocus() }
                BasicTextField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = OffWhiteText),
                    cursorBrush = SolidColor(WarmAmberPrimary),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    // Results filter as you type; the key just puts the keyboard away to show them.
                    keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = Spacing.m)
                        .focusRequester(focus)
                        .testTag("search_activity_input"),
                    decorationBox = { field ->
                        Box(contentAlignment = Alignment.CenterStart) {
                            if (searchQuery.isEmpty()) {
                                Text(
                                    stringResource(R.string.home_search_hint),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = SubMutedWarmGray,
                                    maxLines = 1,
                                    modifier = Modifier.testTag("search_activity_placeholder"),
                                )
                            }
                            field()
                        }
                    },
                )
            }
        }
        FilterRow(selected = selectedFilter, onSelect = onFilterChange, modifier = Modifier.padding(top = Spacing.m))
    }
}

@Composable
private fun FilterRow(selected: String, onSelect: (String) -> Unit, modifier: Modifier = Modifier) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .selectableGroup(),
    ) {
        listOf(ActivityFeed.ALL, ActivityFeed.EXPENSES, ActivityFeed.INCOME, ActivityFeed.SPLITS).forEach { filter ->
            val isSelected = filter == selected
            Text(
                text = stringResource(when (filter) {
                    ActivityFeed.EXPENSES -> R.string.home_filter_expenses
                    ActivityFeed.INCOME -> R.string.home_filter_income
                    ActivityFeed.SPLITS -> R.string.home_filter_splits
                    else -> R.string.home_filter_all
                }),
                style = MaterialTheme.typography.labelLarge,
                color = if (isSelected) OffWhiteText else MutedWarmGray,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(KpShapes.small)
                    .background(if (isSelected) CharcoalElevated else CharcoalBg)
                    .selectable(selected = isSelected, role = Role.RadioButton, onClick = { onSelect(filter) })
                    .padding(horizontal = Spacing.l, vertical = Spacing.s + Spacing.xxs)
                    .testTag("filter_chip_$filter"),
            )
        }
    }
}

/** Sticks to the top while its day scrolls by; solid, since rows pass underneath it. */
@Composable
private fun DayHeader(day: ActivityDay, today: LocalDate) {
    Row(
        verticalAlignment = Alignment.Bottom,
        modifier = Modifier
            .fillMaxWidth()
            .background(CharcoalBg)
            .padding(top = Spacing.xl, bottom = Spacing.s)
            .semantics(mergeDescendants = true) { heading() },
    ) {
        Text(when (day.date) {
            today -> stringResource(R.string.home_today)
            today.minusDays(1) -> stringResource(R.string.home_yesterday)
            else -> day.label
        }, style = MaterialTheme.typography.titleSmall, color = OffWhiteText, modifier = Modifier.weight(1f))
        if (day.spent > 0) {
            Text(stringResource(R.string.home_day_spent, Money.format(day.spent)), style = MoneyText.small)
        }
    }
}

@Composable
private fun EmptyFeed(searching: Boolean, filtered: Boolean, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(KpShapes.large)
            .background(CharcoalCard)
            .padding(Spacing.xl),
    ) {
        Text(
            text = when {
                searching -> stringResource(R.string.home_search_empty_title)
                filtered -> stringResource(R.string.home_filter_empty_title)
                else -> stringResource(R.string.home_empty_title)
            },
            style = MaterialTheme.typography.titleMedium,
        )
        Spacer(Modifier.height(Spacing.xs))
        Text(
            text = when {
                searching -> stringResource(R.string.home_search_empty_body)
                filtered -> stringResource(R.string.home_filter_empty_body)
                else -> stringResource(R.string.home_empty_body)
            },
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}
