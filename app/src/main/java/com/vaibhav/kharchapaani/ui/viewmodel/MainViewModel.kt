package com.vaibhav.kharchapaani.ui.viewmodel

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ensureActive
import com.vaibhav.kharchapaani.data.db.entity.BudgetEntity
import com.vaibhav.kharchapaani.domain.BudgetLine
import com.vaibhav.kharchapaani.diagnostics.CrashReporting
import com.vaibhav.kharchapaani.ui.format.receiptNoticeResource
import com.vaibhav.kharchapaani.ui.format.quickAddNoticeResource
import com.vaibhav.kharchapaani.domain.isSavableAmount
import com.vaibhav.kharchapaani.domain.StatementReimports
import com.vaibhav.kharchapaani.domain.NotificationAccess
import com.vaibhav.kharchapaani.domain.NotificationMoment
import com.vaibhav.kharchapaani.domain.NotificationOffer
import com.vaibhav.kharchapaani.domain.NotificationPrefs
import com.vaibhav.kharchapaani.domain.QuietHours
import com.vaibhav.kharchapaani.domain.LocalHeuristicParser
import com.vaibhav.kharchapaani.domain.AiFailure
import com.vaibhav.kharchapaani.domain.CalendarDay
import com.vaibhav.kharchapaani.domain.AiAskResult
import com.vaibhav.kharchapaani.data.repository.ReceiptReadResult
import com.vaibhav.kharchapaani.data.repository.BillItemsReadResult
import com.vaibhav.kharchapaani.data.itemsplit.FileItemSplitStore
import com.vaibhav.kharchapaani.data.db.LedgerDatabases
import com.vaibhav.kharchapaani.data.sync.SupabaseBillSplitRemote
import com.vaibhav.kharchapaani.domain.Hues
import com.vaibhav.kharchapaani.domain.ItemSplitMath
import com.vaibhav.kharchapaani.domain.PersonColours
import com.vaibhav.kharchapaani.ui.itemsplit.ItemSplitController
import com.vaibhav.kharchapaani.ui.itemsplit.ItemSplitSeed
import com.vaibhav.kharchapaani.data.repository.ReceiptRepository
import com.vaibhav.kharchapaani.data.receipts.BillPhoto
import com.vaibhav.kharchapaani.data.receipts.ReceiptStore
import android.app.Application
import com.vaibhav.kharchapaani.R
import android.content.ClipData
import android.content.Context
import com.vaibhav.kharchapaani.ask.AskShare
import com.vaibhav.kharchapaani.domain.HisaabItemiser
import com.vaibhav.kharchapaani.domain.UpiLink
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import com.vaibhav.kharchapaani.ui.session.SessionClosingWork
import kotlinx.coroutines.cancel
import kotlinx.coroutines.joinAll
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.room.withTransaction
import com.vaibhav.kharchapaani.data.db.AppDatabase
import com.vaibhav.kharchapaani.data.db.entity.GroupEntity
import com.vaibhav.kharchapaani.data.db.entity.PersonEntity
import com.vaibhav.kharchapaani.data.db.entity.SplitShareEntity
import com.vaibhav.kharchapaani.data.db.entity.SubscriptionEntity
import com.vaibhav.kharchapaani.data.db.entity.TransactionEntity
import com.vaibhav.kharchapaani.data.model.ActivityItem
import com.vaibhav.kharchapaani.data.model.FullTransaction
import com.vaibhav.kharchapaani.data.model.HomeSnapshot
import com.vaibhav.kharchapaani.data.model.GroupWithDetails
import com.vaibhav.kharchapaani.data.model.MonthlyAnalytics
import com.vaibhav.kharchapaani.data.model.ParsedTransactionResult
import com.vaibhav.kharchapaani.data.model.PersonBalance
import com.vaibhav.kharchapaani.data.model.PersonLedgerItem
import com.vaibhav.kharchapaani.data.model.ShareInput
import com.vaibhav.kharchapaani.data.model.SimplifiedDebt
import com.vaibhav.kharchapaani.data.model.SplitMode
import com.vaibhav.kharchapaani.data.model.StatementParseResult
import com.vaibhav.kharchapaani.data.model.StatementTransactionItem
import com.vaibhav.kharchapaani.data.repository.ArchivedGroupException
import com.vaibhav.kharchapaani.data.repository.ExpenseWriteResult
import com.vaibhav.kharchapaani.data.repository.DuplicateFriendException
import com.vaibhav.kharchapaani.ui.components.splitProblem
import com.vaibhav.kharchapaani.data.repository.GeminiRepository
import com.vaibhav.kharchapaani.data.repository.LocalBackupRepository
import com.vaibhav.kharchapaani.data.repository.toBackup
import com.vaibhav.kharchapaani.data.repository.ParseChoices
import com.vaibhav.kharchapaani.data.repository.LedgerRepository
import com.vaibhav.kharchapaani.data.db.entity.SettlementStatus
import com.vaibhav.kharchapaani.data.repository.NotYoursToWithdrawException
import com.vaibhav.kharchapaani.data.settings.AiSettings
import com.vaibhav.kharchapaani.data.settings.GuestSession
import com.vaibhav.kharchapaani.data.repository.OfflineHistoryException
import com.vaibhav.kharchapaani.data.settings.AppSettings
import com.vaibhav.kharchapaani.data.sync.SyncScheduler
import com.vaibhav.kharchapaani.data.sync.TransactionSyncEngine
import com.vaibhav.kharchapaani.BuildConfig
import com.vaibhav.kharchapaani.data.auth.AuthRepository
import com.vaibhav.kharchapaani.data.remote.SupabaseClientProvider
import com.vaibhav.kharchapaani.domain.AI_DAILY_CAP
import com.vaibhav.kharchapaani.domain.AiContext
import com.vaibhav.kharchapaani.domain.AiPrompt
import com.vaibhav.kharchapaani.domain.AskBoard
import com.vaibhav.kharchapaani.domain.AskState
import com.vaibhav.kharchapaani.domain.EverythingBackup
import com.vaibhav.kharchapaani.domain.EverythingSettings
import com.vaibhav.kharchapaani.domain.GroupSort
import com.vaibhav.kharchapaani.data.repository.EverythingBackupRepository
import com.vaibhav.kharchapaani.data.repository.EverythingRestoreCoordinator
import com.vaibhav.kharchapaani.data.repository.EVERYTHING_RESTORE_MARKER
import com.vaibhav.kharchapaani.data.settings.LedgerMode
import com.vaibhav.kharchapaani.data.settings.GroupSortPreferences
import org.json.JSONObject
import java.nio.ByteBuffer
import java.security.MessageDigest
import android.util.AtomicFile
import java.io.ByteArrayOutputStream
import com.vaibhav.kharchapaani.domain.LocalBackup
import com.vaibhav.kharchapaani.domain.BackupSettings
import com.vaibhav.kharchapaani.domain.BackupReadResult
import com.vaibhav.kharchapaani.domain.DailySpend
import com.vaibhav.kharchapaani.domain.GroupInsights
import com.vaibhav.kharchapaani.ui.format.MonthNames
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import com.vaibhav.kharchapaani.domain.StatementPdf
import com.vaibhav.kharchapaani.domain.StatementReadFailure
import com.vaibhav.kharchapaani.domain.StatementReadResult
import com.vaibhav.kharchapaani.domain.ActivityFeed
import com.vaibhav.kharchapaani.domain.CsvFile
import com.vaibhav.kharchapaani.domain.DebtSimplifier
import com.vaibhav.kharchapaani.domain.ExportRange
import com.vaibhav.kharchapaani.domain.Categories
import com.vaibhav.kharchapaani.domain.LastEntryChoices
import com.vaibhav.kharchapaani.domain.CategoryPrefs
import com.vaibhav.kharchapaani.domain.EntryDraft
import com.vaibhav.kharchapaani.ui.batch.BatchController
import com.vaibhav.kharchapaani.domain.MultiExpenseParser
import com.vaibhav.kharchapaani.domain.EntryBatch
import com.vaibhav.kharchapaani.domain.BatchEntry
import com.vaibhav.kharchapaani.domain.UpiPayee
import com.vaibhav.kharchapaani.domain.MonthAnalytics
import com.vaibhav.kharchapaani.domain.SharedRecordGroups
import com.vaibhav.kharchapaani.domain.SplitRounding
import com.vaibhav.kharchapaani.domain.SplitTargets
import com.vaibhav.kharchapaani.ui.format.displayNotice
import com.vaibhav.kharchapaani.domain.FrequentPeople
import com.vaibhav.kharchapaani.domain.recentSplitGroup
import com.vaibhav.kharchapaani.ui.components.NewSubscription
import com.vaibhav.kharchapaani.ui.sync.SyncStatus
import com.vaibhav.kharchapaani.ui.format.Money
import com.vaibhav.kharchapaani.reminder.ReminderRule
import com.vaibhav.kharchapaani.reminder.ReminderScheduler
import com.vaibhav.kharchapaani.reminder.ReminderSettings
import com.vaibhav.kharchapaani.util.NotificationHelper
import com.vaibhav.kharchapaani.util.SharedFiles
import com.vaibhav.kharchapaani.widget.SplitFlowWidgetProvider
import java.io.File
import java.io.IOException
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Scoped to one signed-in account: [db] is that account's ledger file. A different account gets a
 * new instance (see AccountSessionHolder), so no state or Flow from one account outlives a switch.
 */
class MainViewModel(
    application: Application,
    private val db: AppDatabase,
    private val userId: String,
    // Gemini goes through the gemini-proxy Edge Function with this account's session token.
    // Tests pass one whose client answers without a network.
    private val geminiRepo: GeminiRepository = GeminiRepository(
        accessToken = { SupabaseClientProvider.get(application).auth.currentSessionOrNull()?.accessToken },
        aiAllowed = { AiSettings(application).enabledNow },
    ),
    private val isLocal: Boolean = false,
    // Asks the server, without spending anything, whether a read of this kind would be allowed right now.
    // null means the answer could not be had (offline, an error): the caller carries on and lets the
    // real call decide.
    private val aiReadAllowed: suspend (String) -> Boolean? = { feature ->
        runCatching {
            SupabaseClientProvider.get(application).postgrest
                .rpc("ai_available", buildJsonObject { put("p_feature", feature) }).data.trim() == "true"
        }.getOrNull()
    },
) : AndroidViewModel(application), SessionClosingWork {

    private val recoveryJournal = if (isLocal) File(application.filesDir, "backup-recovery/local-$userId.json") else null
    private fun hasRecoveryJournal(): Boolean = recoveryJournal?.let { it.exists() || File(it.path + ".bak").exists() } == true
    private var backupStartupJob: Job? = null
    private val _fullBackupRecoveryPending = MutableStateFlow(hasRecoveryJournal())
    val fullBackupRecoveryPending: StateFlow<Boolean> = _fullBackupRecoveryPending.asStateFlow()
    private var recoveryBlocked: Boolean
        get() = _fullBackupRecoveryPending.value
        set(value) { _fullBackupRecoveryPending.value = value }
    private val _fullBackupBusy = MutableStateFlow(recoveryBlocked)
    val fullBackupBusy: StateFlow<Boolean> = _fullBackupBusy.asStateFlow()
    private val _fullBackupPreview = MutableStateFlow<EverythingBackup?>(null)
    val fullBackupPreview: StateFlow<EverythingBackup?> = _fullBackupPreview.asStateFlow()
    private val _fullBackupReadError = MutableStateFlow(false)
    val fullBackupReadError: StateFlow<Boolean> = _fullBackupReadError.asStateFlow()
    private val _fullBackupTargetEmpty = MutableStateFlow(false)
    val fullBackupTargetEmpty: StateFlow<Boolean> = _fullBackupTargetEmpty.asStateFlow()
    private val _fullBackupExportOpen = MutableStateFlow(false)
    val fullBackupExportOpen: StateFlow<Boolean> = _fullBackupExportOpen.asStateFlow()

    private val _moneyConfirmations = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val moneyConfirmations = _moneyConfirmations.asSharedFlow()

    private val _reviewMoments = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val reviewMoments = _reviewMoments.asSharedFlow()

    private val _shareIntents = Channel<Intent>(Channel.BUFFERED)
    val shareIntents = _shareIntents.receiveAsFlow()

    private val settingsId = if (isLocal) GuestSession(userId).settingsId else userId
    private val ledgerRepo = LedgerRepository(db, onLocalTransactionChange = ::requestSync, selfProfileId = if (isLocal) null else userId, localMode = isLocal)

    private val submissions = Submissions(viewModelScope, getApplication<Application>(), onFailure = { _statusMessage.value = it })

    /**
     * A user action that writes or sends something, with the safety net (plan T1.8): anything it
     * didn't handle (a full disk, a ledger closed by signing out, a bug) is told to the person and
     * reported instead of taking the app down. Cancellation passes through.
     */
    private fun launchAction(block: suspend CoroutineScope.() -> Unit): Job = viewModelScope.launch {
        if (fullBackupBlocksActions()) return@launch
        try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (e: OfflineHistoryException) {
            _statusMessage.value = uiText(R.string.local_mode_history_read_only)
        } catch (e: Exception) {
            CrashReporting.recordProblem("A user action failed", e)
            _statusMessage.value = Submissions.failureMessage(e, getApplication<Application>())
        }
    }
    /** Actions still writing, so their sheet can show its button as busy (see [Submissions]). */
    val submitting: StateFlow<Set<Submit>> = submissions.inFlight

    private val authRepo by lazy { AuthRepository(
        supabase = SupabaseClientProvider.get(application),
        googleWebClientId = BuildConfig.GOOGLE_WEB_CLIENT_ID,
    ) }

    val syncStatus: StateFlow<SyncStatus> = if (isLocal) MutableStateFlow(SyncStatus()) else combine(
        db.syncDao().observeUnsyncedChangeCount(),
        db.syncDao().observeFailedCount(),
        db.syncDao().observeMeta(TransactionSyncEngine.LAST_SYNCED_AT),
        SyncScheduler.observeIsSyncing(application, userId),
    ) { unsynced, failed, lastSyncedAt, isSyncing ->
        SyncStatus(unsynced, failed, lastSyncedAt?.toLongOrNull(), isSyncing)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SyncStatus())

    /** True for the no-account ledger, where nothing ever syncs. */
    val isLocalLedger: Boolean get() = isLocal

    fun requestSync() {
        if (isLocal) return
        SyncScheduler.requestSync(getApplication(), userId)
    }

    fun retryFailedSync() {
        if (isLocal) return
        launchAction {
            db.withTransaction {
                db.syncDao().requeueFailedTransactions()
                db.syncDao().requeueFailedGroups()
                db.syncDao().requeueFailedSettlements()
            }
            requestSync()
        }
    }

    private val settings = AppSettings(application)
    private val aiSettings = AiSettings(application)
    private val aiChoiceMutex = kotlinx.coroutines.sync.Mutex()
    private var requestedAiChoice: Boolean? = null
    private var aiChoiceVersion = 0L
    private val _aiEnabled = MutableStateFlow(aiSettings.enabledNow)
    val aiEnabled: StateFlow<Boolean> = _aiEnabled.asStateFlow()
    private fun canUseAi(): Boolean = !isLocal && _aiEnabled.value && aiSettings.enabledNow



    val askBeforeDiscarding: StateFlow<Boolean> = settings.askBeforeDiscarding
        .stateIn(viewModelScope, SharingStarted.Eagerly, true)

    val instantMic: StateFlow<Boolean> = settings.instantMic
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    fun setInstantMic(instant: Boolean) {
        if (fullBackupBlocksActions()) return
        viewModelScope.launch { settings.setInstantMic(instant) }
    }

    fun setAskBeforeDiscarding(ask: Boolean) {
        if (fullBackupBlocksActions()) return
        viewModelScope.launch { settings.setAskBeforeDiscarding(ask) }
    }

    /** Whether the people in a split see this account's bill photos (docs/designs/bill-photo-sync.md). */
    val shareBillPhotos: StateFlow<Boolean> = settings.shareBillPhotos
        .stateIn(viewModelScope, SharingStarted.Eagerly, true)

    fun setShareBillPhotos(share: Boolean) {
        viewModelScope.launch {
            settings.setShareBillPhotos(share)
            // The next sync sets or clears the paths that let the split see them.
            requestSync()
        }
    }

    val categoryPrefs: StateFlow<CategoryPrefs> = settings.categoryPrefs(settingsId)
        .stateIn(viewModelScope, SharingStarted.Eagerly, CategoryPrefs())

    fun updateCategoryPrefs(change: (CategoryPrefs) -> CategoryPrefs) {
        if (fullBackupBlocksActions()) return
        viewModelScope.launch {
            settings.updateCategoryPrefs(settingsId) { current ->
                val updated = change(current)
                val newCategory = updated.defaultCategory != current.defaultCategory
                val newMethod = updated.defaultPaymentMethod != current.defaultPaymentMethod
                updated.copy(
                    lastExpenseChoices = updated.lastExpenseChoices?.let {
                        it.copy(
                            category = it.category.takeUnless { newCategory },
                            paymentMethod = it.paymentMethod.takeUnless { newMethod },
                        )
                    },
                    lastIncomeChoices = updated.lastIncomeChoices?.let {
                        it.copy(paymentMethod = it.paymentMethod.takeUnless { newMethod })
                    },
                )
            }
        }
    }

    /** The daily "nothing logged today" reminder (off unless turned on, then 9 PM unless changed). See DailyReminderWorker. */
    val reminder: StateFlow<ReminderSettings> = settings.reminder
        .stateIn(viewModelScope, SharingStarted.Eagerly, ReminderSettings())

    /** Times Android's notification dialog was asked for. Until read, as if asked out (never ask early). */
    val notificationPermissionAsks: StateFlow<Int> = settings.notificationPermissionAsks
        .stateIn(viewModelScope, SharingStarted.Eagerly, NotificationAccess.MAX_SYSTEM_ASKS)

    /** Times the app offered by itself; until read, as if used up, so nothing is offered early. */
    val notificationOffersShown: StateFlow<Int> = settings.notificationOffersShown
        .stateIn(viewModelScope, SharingStarted.Eagerly, NotificationOffer.MAX_OFFERS)

    val notificationPrefs: StateFlow<NotificationPrefs> = settings.notificationPrefs
        .stateIn(viewModelScope, SharingStarted.Eagerly, NotificationPrefs())

    private val _notificationMoment = MutableStateFlow<NotificationMoment?>(null)
    /**
     * Set right after something a notification would follow up on (a group joined or created, a
     * payment recorded that waits for the other person, the first own entry). The shell offers to
     * turn notifications on there, if Android would still ask; see [NotificationOffer].
     */
    val notificationMoment: StateFlow<NotificationMoment?> = _notificationMoment.asStateFlow()

    fun reachNotificationMoment(moment: NotificationMoment) {
        if (_notificationMoment.value == null) _notificationMoment.value = moment
    }

    /** The offer was shown (whatever the answer): it counts against the two. */
    fun notificationOfferShown() {
        _notificationMoment.value = null
        viewModelScope.launch { settings.recordNotificationOffer() }
    }

    fun clearNotificationMoment() {
        _notificationMoment.value = null
    }

    fun setPaymentsToConfirm(on: Boolean) {
        if (fullBackupBlocksActions()) return
        viewModelScope.launch { settings.setPaymentsToConfirm(on) }
    }

    fun setQuietHours(quietHours: QuietHours) {
        if (fullBackupBlocksActions()) return
        viewModelScope.launch { settings.setQuietHours(quietHours) }
    }

    fun setReminderEnabled(enabled: Boolean) {
        if (fullBackupBlocksActions()) return
        viewModelScope.launch {
            settings.setReminderEnabled(enabled)
            ReminderScheduler.apply(getApplication(), settings.reminder.first(), replace = true)
        }
    }

    fun setReminderTime(minuteOfDay: Int) {
        if (fullBackupBlocksActions()) return
        viewModelScope.launch {
            settings.setReminderMinute(minuteOfDay)
            ReminderScheduler.apply(getApplication(), settings.reminder.first(), replace = true)
        }
    }

    fun recordNotificationPermissionAsk() {
        viewModelScope.launch { settings.recordNotificationPermissionAsk() }
    }

    init {
        // Books the reminder if nothing is booked yet (first run, or after it was switched back on
        // elsewhere); KEEP leaves an existing booking alone, so opening the app never moves it.
        // A reminder still in the shade after something has been logged today would be wrong.
        viewModelScope.launch {
            ledgerRepo.allTransactions.collect { transactions ->
                val zone = ZoneId.systemDefault()
                if (!ReminderRule.nothingLoggedToday(transactions, LocalDate.now(zone), zone)) {
                    NotificationHelper.clearDailyReminder(getApplication())
                }
            }
        }
    }

    val subscriptions: StateFlow<List<SubscriptionEntity>> = ledgerRepo.subscriptions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _isSubscriptionsOpen = MutableStateFlow(false)
    val isSubscriptionsOpen: StateFlow<Boolean> = _isSubscriptionsOpen.asStateFlow()

    fun openSubscriptions() {
        _isSubscriptionsOpen.value = true
    }

    fun closeSubscriptions() {
        _isSubscriptionsOpen.value = false
    }

    fun addSubscription(new: NewSubscription, chargeFromStart: Boolean) {
        submissions.launch(Submit.AddSubscription) {
            if (fullBackupBlocksActions()) return@launch
            ledgerRepo.saveSubscription(
                SubscriptionEntity(
                    name = new.name,
                    amount = new.amount,
                    category = new.category,
                    paymentMethod = new.paymentMethod,
                    cycle = new.cycle.name,
                    startDate = CalendarDay.toMillis(new.start),
                ),
                chargeFromStart = chargeFromStart,
            )
            val added = ledgerRepo.runDueSubscriptions()
            _statusMessage.value = when {
                added == 1 -> uiText(R.string.action_notice_subscription_first, new.name)
                added > 1 -> uiText(R.string.action_notice_subscription_many, new.name, added)
                else -> uiText(R.string.action_notice_subscription_next, new.name)
            }
            SplitFlowWidgetProvider.notifyWidgetUpdate(getApplication())
        }
    }

    fun cancelSubscription(id: Long) {
        launchAction {
            ledgerRepo.cancelSubscription(id)
            _statusMessage.value = uiText(R.string.action_notice_cancelled)
        }
    }

    fun deleteSubscription(id: Long) {
        launchAction { ledgerRepo.deleteSubscription(id) }
    }

    private val _isCategoriesOpen = MutableStateFlow(false)
    val isCategoriesOpen: StateFlow<Boolean> = _isCategoriesOpen.asStateFlow()

    private val _isBudgetsOpen = MutableStateFlow(false)
    val isBudgetsOpen: StateFlow<Boolean> = _isBudgetsOpen.asStateFlow()

    fun openBudgets() {
        _isBudgetsOpen.value = true
    }

    fun closeBudgets() {
        _isBudgetsOpen.value = false
    }

    fun openCategories() {
        _isCategoriesOpen.value = true
    }

    fun closeCategories() {
        _isCategoriesOpen.value = false
    }

    private fun parseChoices() = ParseChoices.of(categoryPrefs.value)

    val upiPayee: StateFlow<UpiPayee?> = settings.upiPayee(settingsId)
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val _isUpiOpen = MutableStateFlow(false)
    val isUpiOpen: StateFlow<Boolean> = _isUpiOpen.asStateFlow()

    fun openUpi() {
        _isUpiOpen.value = true
    }

    fun closeUpi() {
        _isUpiOpen.value = false
    }

    fun saveUpi(payee: UpiPayee?) {
        if (fullBackupBlocksActions()) return
        launchAction {
            settings.setUpiPayee(settingsId, payee)
            _isUpiOpen.value = false
            // Kept on this phone *and* published to the profile. Local-only was the original
            // decision, and it meant the one person who needed the ID — the groupmate about to pay
            // — was the only one who could not see it. Only groupmates can read it
            // (profiles_select_self_or_groupmate); it is not public.
            if (isLocal) {
                _statusMessage.value = uiText(R.string.local_mode_upi_saved)
                return@launchAction
            }
            val published = runCatching { authRepo.updateUpiId(userId, payee?.upiId) }.isSuccess
            _statusMessage.value = when {
                payee == null && published -> uiText(R.string.action_notice_upi_removed)
                payee == null -> uiText(R.string.action_notice_upi_remove_later)
                published -> uiText(R.string.action_notice_upi_saved)
                else -> uiText(R.string.action_notice_upi_save_later)
            }
        }
    }

    /**
     * Runs once the whole view model is built.
     *
     * Deliberately at the bottom of the class, not the top: Kotlin runs initialisers and `init`
     * blocks in declaration order, so an `init` above `settings` gets a null `settings` and takes
     * the app down on launch. It did, once.
     */

    /** Sends this account's UPI ID up if the profile doesn't have it yet (first run after update). */
    private fun publishUpiIfMissing() {
        if (isLocal) return
        viewModelScope.launch {
            val mine = settings.upiPayee(settingsId).first() ?: return@launch
            runCatching {
                val profile = authRepo.fetchProfile(userId)
                if (profile?.upiId != mine.upiId) authRepo.updateUpiId(userId, mine.upiId)
            }
        }
    }

    // Navigation Tab (0: Home/Activity, 1: Splits & Groups, 2: Analytics)
    private val _currentTab = MutableStateFlow(0)
    val currentTab: StateFlow<Int> = _currentTab.asStateFlow()

    // Search and Filters
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedFilter = MutableStateFlow("All")
    val selectedFilter: StateFlow<String> = _selectedFilter.asStateFlow()

    val people: StateFlow<List<PersonEntity>> = ledgerRepo.allPeople
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val personBalances: StateFlow<List<PersonBalance>> = ledgerRepo.personBalances
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val groups: StateFlow<List<GroupWithDetails>> = ledgerRepo.groupsWithDetails
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val rawGroups: StateFlow<List<GroupEntity>> = ledgerRepo.allGroups
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val rawTransactions: StateFlow<List<FullTransaction>> = ledgerRepo.fullTransactions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /** Category to amount; null until the database has answered. */
    val budgets: StateFlow<Map<String, Double>?> by lazy {
        ledgerRepo.budgets.map { rows -> rows.associate { it.category to it.amount } }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
    }

    val lastMonthSpend: StateFlow<Map<String, Double>> by lazy {
        ledgerRepo.lastMonthAnalytics.map { month -> month.categorySummaries.associate { it.category to it.amount } }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())
    }

    fun setBudget(category: String, amount: Double?) {
        if (fullBackupBlocksActions()) return
        viewModelScope.launch { ledgerRepo.setBudget(category, amount) }
    }

    /** This month against each budget, the closest to its limit first. */
    val budgetLines: StateFlow<List<BudgetLine>> by lazy {
        combine(ledgerRepo.budgets, ledgerRepo.monthlyAnalytics, categoryPrefs) { rows, month, prefs ->
            budgetLinesOf(rows, month, prefs)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    }

    private fun budgetLinesOf(rows: List<BudgetEntity>, month: MonthlyAnalytics, prefs: CategoryPrefs) =
        BudgetLine.lines(rows.associate { it.category to it.amount }, month, Categories.defaultExpense + prefs.customExpense)

    /** Read fresh from the database, to compare before and after a save. Empty when no budget is set. */
    private suspend fun budgetSnapshot(): List<BudgetLine> {
        val rows = ledgerRepo.budgetsNow()
        return if (rows.isEmpty()) emptyList() else budgetLinesOf(rows, ledgerRepo.monthlyAnalytics.first(), categoryPrefs.value)
    }

    /** One quiet message when a save takes a budget past 80 percent, or past the limit. */
    private suspend fun warnIfBudgetCrossed(before: List<BudgetLine>) {
        if (before.isEmpty()) return
        val line = BudgetLine.crossed(before, budgetSnapshot()) ?: return
        _statusMessage.value = when {
            line.level == BudgetLine.Level.Over && line.isTotal -> uiText(R.string.budgets_total_over_message, Money.format(line.overBy))
            line.level == BudgetLine.Level.Over -> uiText(R.string.budgets_over_message, line.category, Money.format(line.overBy))
            line.isTotal -> uiText(R.string.budgets_total_close_message, line.percent)
            else -> uiText(R.string.budgets_close_message, line.category, line.percent)
        }
    }

    val monthlyAnalytics: StateFlow<MonthlyAnalytics> = ledgerRepo.monthlyAnalytics
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            MonthlyAnalytics(0.0, 0.0, 0.0, emptyList(), "None", 0, "Food", 0.0)
        )

    // Outlives the screen so a delete still waiting on its Undo is committed when the app closes.
    private val deleteScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val pendingDeletes = PendingDeletes(deleteScope, ::commitTransactionDelete)

    private val _undoPrompt = MutableStateFlow<UndoPrompt?>(null)
    /** A delete that just happened and can still be undone, for the snackbar. */
    val undoPrompt: StateFlow<UndoPrompt?> = _undoPrompt.asStateFlow()

    private val _insightsMonth = MutableStateFlow(YearMonth.now())
    /** The month Insights shows; this month until another is picked. */
    val insightsMonth: StateFlow<YearMonth> = _insightsMonth.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val insightsAnalytics: StateFlow<MonthlyAnalytics> = _insightsMonth
        .flatMapLatest { ledgerRepo.monthlyAnalyticsFor(it) }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            MonthlyAnalytics(0.0, 0.0, 0.0, emptyList(), "None", 0, "Food", 0.0)
        )

    /** The first month with anything logged, as far back as the month picker goes. */
    val earliestInsightsMonth: StateFlow<YearMonth> = ledgerRepo.allTransactions
        .map { MonthAnalytics.earliestMonth(it, LocalDate.now(), ZoneId.systemDefault()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), YearMonth.now())

    fun setInsightsMonth(month: YearMonth) {
        val picked = month.coerceAtMost(YearMonth.now())
        if (picked == _insightsMonth.value) return
        _insightsMonth.value = picked
        // A review of one month doesn't belong under another, and that goes for all three at once.
        askJob?.cancel()
        _askBoard.value = _askBoard.value.cleared()
    }

    /** Cold sources retain the difference between an empty ledger and one not read yet. */
    @OptIn(FlowPreview::class)
    private val activityFeedSource = combine(
        combine(ledgerRepo.fullTransactions, pendingDeletes.ids) { transactions, hidden ->
            if (hidden.isEmpty()) transactions else transactions.filterNot { it.transaction.id in hidden }
        },
        ledgerRepo.allSettlements,
        combine(ledgerRepo.allPeople, ledgerRepo.allGroups) { people, groups -> people to groups },
        searchQuery.debounce { if (it.isEmpty()) 0L else SEARCH_DEBOUNCE_MS },
        selectedFilter
    ) { transactions, settlements, (people, groups), query, filter ->
        ActivityFeed.build(getApplication<Application>(), transactions, settlements, people, groups, query, filter)
    }.flowOn(Dispatchers.Default)

    /** Recent Activity: transactions plus settlements and IOUs, filtered and searched together. */
    val activityFeed: StateFlow<List<ActivityItem>> = activityFeedSource
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Do not combine the public StateFlows here: their initial empty/zero values are placeholders.
    // Even a genuine empty Home waits for every actual Room-backed source's first emission.
    val homeSnapshot: StateFlow<HomeSnapshot?> = combine(
        activityFeedSource, ledgerRepo.allPeople, ledgerRepo.personBalances, ledgerRepo.monthlyAnalytics,
    ) { activity, people, balances, analytics ->
        HomeSnapshot(activity, people, balances.sumOf { it.netBalance }, analytics)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    fun retractSettlement(settlementId: Long) {
        launchAction {
            try {
                ledgerRepo.deleteSettlement(settlementId)
            } catch (e: ArchivedGroupException) {
                _statusMessage.value = archivedMessage(e)
                return@launchAction
            } catch (e: NotYoursToWithdrawException) {
                // Theirs to withdraw; mine to answer (design item 10).
                openSettlementAnswer(settlementId)
                return@launchAction
            }
            SplitFlowWidgetProvider.notifyWidgetUpdate(getApplication())
        }
    }

    /** Once my own colour is known (or changes), friends on this phone move off it. */
    fun fitColoursAround(myHue: Int?) {
        if (fullBackupBlocksActions()) return
        if (myHue == null) return
        viewModelScope.launch { ledgerRepo.repairPersonColours(myHue) }
    }

    // ---- Settlement confirmation (design item 10) ----

    /** Settlements between members, as feed items, for the ones waiting on my answer. */
    private val settlementItems: StateFlow<List<ActivityItem.Settlement>> = combine(
        ledgerRepo.allSettlements, people, rawGroups,
    ) { settlements, people, groups ->
        val names = people.associate { it.id to it.name }
        val groupNames = groups.associate { it.id to it.name }
        settlements.filter { it.groupId != null }.map { settlement ->
            ActivityItem.Settlement(
                settlement,
                fromName = if (settlement.fromPersonId == -1L) getApplication<Application>().getString(R.string.activity_description_you) else names[settlement.fromPersonId] ?: getApplication<Application>().getString(R.string.activity_description_someone),
                toName = if (settlement.toPersonId == -1L) getApplication<Application>().getString(R.string.activity_description_you) else names[settlement.toPersonId] ?: getApplication<Application>().getString(R.string.activity_description_someone),
                groupName = settlement.groupId?.let(groupNames::get),
                recordedByName = settlement.recordedByPersonId?.let { id -> if (id == -1L) getApplication<Application>().getString(R.string.activity_description_you) else names[id] },
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /** What groupmates say changed hands with me, waiting for me to confirm or dispute. */
    val settlementsAwaitingMe: StateFlow<List<ActivityItem.Settlement>> = settlementItems
        .map { items -> items.filter { it.awaitsMyAnswer }.sortedBy { it.settlement.createdAt } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /** Mine, still waiting for the other person: shown so I know, with how long it's waited. */
    val settlementsAwaitingThem: StateFlow<List<ActivityItem.Settlement>> = settlementItems
        .map { items -> items.filter { it.recordedByMe && it.settlement.status == SettlementStatus.PENDING }.sortedBy { it.settlement.createdAt } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _answeringSettlementId = MutableStateFlow<Long?>(null)
    val answeringSettlement: StateFlow<ActivityItem.Settlement?> = combine(_answeringSettlementId, settlementItems) { id, items ->
        id?.let { wanted -> items.firstOrNull { it.settlement.id == wanted && it.awaitsMyAnswer } }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    fun openSettlementAnswer(settlementId: Long) {
        _answeringSettlementId.value = settlementId
    }

    fun dismissSettlementAnswer() {
        _answeringSettlementId.value = null
    }

    fun answerSettlement(confirm: Boolean, note: String = "") {
        val id = _answeringSettlementId.value ?: return
        _answeringSettlementId.value = null
        launchAction {
            val before = db.groupSyncDao().settlementById(id)
            try {
                ledgerRepo.respondToSettlement(id, confirm, note)
            } catch (e: ArchivedGroupException) {
                _statusMessage.value = archivedMessage(e)
                return@launchAction
            }
            NotificationHelper.clearSettlementReminder(getApplication(), id)
            _statusMessage.value = if (confirm) uiText(R.string.action_notice_confirmed) else uiText(R.string.action_notice_rejected)
            if (confirm && before?.status == SettlementStatus.PENDING) reviewAfterConfirmedSettlement(id)
            SplitFlowWidgetProvider.notifyWidgetUpdate(getApplication())
        }
    }

    // Overall Net Balance with friends
    val totalNetOwed: StateFlow<Double> = personBalances.combine(MutableStateFlow(Unit)) { balances, _ ->
        balances.sumOf { it.netBalance }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    // Capture & Confirm Bottom Sheet State
    private val _isConfirmSheetOpen = MutableStateFlow(false)
    val isConfirmSheetOpen: StateFlow<Boolean> = _isConfirmSheetOpen.asStateFlow()

    private val _isParsing = MutableStateFlow(false)
    val isParsing: StateFlow<Boolean> = _isParsing.asStateFlow()

    /** The several-expenses sheet. Declared before anything that can stop a reading. */
    val batch = BatchController()

    // Sheet-first quick add (docs/designs/sheet-first-quick-add.md): a typed or said line opens the
    // sheet at once on the phone's own guess, and the AI's reading, when it comes, fills in only what
    // the person hasn't touched since.
    private val _isImprovingWithAi = MutableStateFlow(false)
    /** True while the open sheet shows the phone's guess and the AI's reading of the line is on its way. */
    val isImprovingWithAi: StateFlow<Boolean> = _isImprovingWithAi.asStateFlow()
    private var improveJob: Job? = null
    private var receiptJob: Job? = null
    private val touchedWhileImproving = mutableSetOf<EntryField>()

    private val _updatedByAi = MutableStateFlow(false)
    /** The AI's reading landed and changed something on the open sheet; the sheet says so briefly. */
    val updatedByAi: StateFlow<Boolean> = _updatedByAi.asStateFlow()

    /** The AI's reading isn't wanted any more: the sheet closed, saved, or now holds another entry. */
    private fun stopImprovingWithAi() {
        receiptJob?.cancel()
        receiptJob = null
        _isParsing.value = false
        improveJob?.cancel()
        improveJob = null
        _isImprovingWithAi.value = false
        _updatedByAi.value = false
        batch.stopImproving()
    }

    /**
     * Save was tapped: the draft on the sheet is the one to keep, even when a "That's ₹15,00,000.
     * Right?" check comes before the save itself. Called at the tap, so a reading that lands behind
     * that dialog can't change what it asked about.
     */
    fun holdDraftForSave() = stopImprovingWithAi()

    /** The person changed [field] themselves, so the AI's reading leaves it alone. */
    private fun touched(field: EntryField) {
        if (_isImprovingWithAi.value) touchedWhileImproving += field
    }

    // Set by the widget's Speak button; Home starts listening once, then clears it.
    private val _voiceCaptureRequested = MutableStateFlow(false)
    val voiceCaptureRequested: StateFlow<Boolean> = _voiceCaptureRequested.asStateFlow()

    fun requestVoiceCapture() {
        if (!canUseAi()) {
            if (isLocal) _statusMessage.value = uiText(R.string.local_mode_ai_requires_account)
            else nudgeAiOff(AiFeature.Voice, retry = ::requestVoiceCapture)
            return
        }
        _voiceCaptureRequested.value = true
    }

    fun onVoiceCaptureStarted() {
        _voiceCaptureRequested.value = false
    }

    /**
     * Runs [proceed] unless the owner has paused AI for this kind, in which case it says so at once.
     * Called when the mic, Bill photo or Statement button is tapped, so a pause is shown before
     * anything is recorded, photographed or picked, not after. A person's own daily cap is not
     * checked here; it still shows when the read is refused. If the server cannot be asked quickly,
     * [proceed] runs and the real call decides.
     */
    fun guardAiRead(feature: AiFeature, proceed: () -> Unit) {
        val key = when (feature) {
            AiFeature.Voice, AiFeature.QuickAdd -> "quick_add"
            AiFeature.Bill -> "bill"
            AiFeature.Statement -> "statement"
            else -> null
        }
        if (key == null || isLocal || !aiAvailable || !canUseAi()) {
            proceed()
            return
        }
        viewModelScope.launch {
            val allowed = withTimeoutOrNull(AI_CHECK_MS) { aiReadAllowed(key) } ?: true
            if (allowed) {
                proceed()
            } else {
                _statusMessage.value = uiText(R.string.ai_paused_now)
            }
        }
    }

    /**
     * Whether spoken audio may be sent to Gemini: there is an AI in this build and the person has
     * accepted its notice. Before that, voice goes through the phone's own recogniser only, and
     * nothing leaves the phone until the typed words reach the usual notice.
     */
    val voiceToAiAllowed: Boolean get() = aiAvailable && aiNoticeAccepted.value && !instantMic.value

    /** Friends' names, for the speech recogniser to listen for. */
    fun friendNames(): List<String> = people.value.map { it.name }

    /**
     * A spoken line, recorded in the app, sent to Gemini as audio, and the entry that comes back
     * opened on the sheet in one step. When it can't be made out nothing opens: a message says why,
     * and the person can say it again or type it.
     */
    fun parseVoiceAudio(wav: ByteArray) {
        if (!aiAvailable || !canUseAi()) return
        stopImprovingWithAi()
        resetBillPhoto()
        viewModelScope.launch {
            _isParsing.value = true
            try {
                val outcome = geminiRepo.parseAudio(wav, friendNames(), parseChoices())
                val failure = outcome.failure
                if (failure != null) {
                    val app = getApplication<Application>()
                    showMessage(
                        app.getString(
                            when (failure) {
                                AiFailure.Offline, AiFailure.Timeout -> R.string.voice_failed_offline
                                else -> R.string.voice_failed
                            },
                        ),
                    )
                    return@launch
                }
                if (outcome.entries.size > 1) {
                    openBatch(outcome.entries, getApplication<Application>().getString(R.string.batch_check_each))
                    return@launch
                }
                val splitNotice = applyParsedResult(outcome.result, outcome.result.note)
                if (_paymentMethod.value.isBlank()) _paymentMethod.value = defaultPaymentMethod()
                // What was heard, so a wrong amount is easy to see where it came from.
                _parseNotice.value = listOfNotNull(
                    outcome.result.note.takeIf { it.isNotBlank() }?.let { getApplication<Application>().getString(R.string.voice_heard, it) },
                    splitNotice,
                ).joinToString(" ").ifEmpty { null }
                _isConfirmSheetOpen.value = true
            } finally {
                _isParsing.value = false
            }
        }
    }

    // Set by the widget's quick-add bar: Home puts the cursor in the capture line (keyboard up),
    // reports it, and this clears.
    private val _captureFocusRequested = MutableStateFlow(false)
    val captureFocusRequested: StateFlow<Boolean> = _captureFocusRequested.asStateFlow()

    fun requestCaptureFocus() {
        _captureFocusRequested.value = true
    }

    fun onCaptureFocused() {
        _captureFocusRequested.value = false
    }

    // Any app can share text to us, so it waits in the capture line for the person to send it.
    private val _sharedText = MutableStateFlow<String?>(null)
    val sharedText: StateFlow<String?> = _sharedText.asStateFlow()

    fun offerSharedText(text: String) {
        _sharedText.value = text.trim().take(MAX_SHARED_TEXT).ifEmpty { null }
    }

    fun onSharedTextShown() {
        _sharedText.value = null
    }

    private val _editingTransactionId = MutableStateFlow<Long?>(null)
    val editingTransactionId: StateFlow<Long?> = _editingTransactionId.asStateFlow()

    /** Who added the expense being edited, when it's a groupmate's that this account paid for. */
    val editingAddedBy: StateFlow<String?> = combine(_editingTransactionId, rawTransactions, people) { id, transactions, people ->
        val tx = id?.let { editing -> transactions.firstOrNull { it.transaction.id == editing } }?.transaction
        tx?.takeUnless { it.isOwnedByMe }?.let { mine -> people.firstOrNull { it.profileId == mine.ownerProfileId }?.name ?: uiText(R.string.action_notice_groupmate) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val _type = MutableStateFlow("expense")
    val type: StateFlow<String> = _type.asStateFlow()

    private val _amount = MutableStateFlow("")
    val amount: StateFlow<String> = _amount.asStateFlow()

    private val _merchant = MutableStateFlow("")
    val merchant: StateFlow<String> = _merchant.asStateFlow()

    private val _category = MutableStateFlow("Food")
    val category: StateFlow<String> = _category.asStateFlow()

    private val _paymentMethod = MutableStateFlow(Categories.DEFAULT_PAYMENT_METHOD)
    val paymentMethod: StateFlow<String> = _paymentMethod.asStateFlow()

    private val _note = MutableStateFlow("")
    val note: StateFlow<String> = _note.asStateFlow()

    private val _date = MutableStateFlow(System.currentTimeMillis())
    val date: StateFlow<Long> = _date.asStateFlow()

    private var groupChoiceIsExplicit = false
    private val _groupId = MutableStateFlow<Long?>(null)
    val groupId: StateFlow<Long?> = _groupId.asStateFlow()

    private val _isSplit = MutableStateFlow(false)
    val isSplit: StateFlow<Boolean> = _isSplit.asStateFlow()

    private val _splitMode = MutableStateFlow(SplitMode.EQUAL)
    val splitMode: StateFlow<SplitMode> = _splitMode.asStateFlow()

    private val _paidByPersonId = MutableStateFlow(-1L) // -1 is Me
    val paidByPersonId: StateFlow<Long> = _paidByPersonId.asStateFlow()

    private val _shares = MutableStateFlow<List<ShareInput>>(emptyList())
    val shares: StateFlow<List<ShareInput>> = _shares.asStateFlow()

    // Dialogs & Modals
    private val _selectedPersonForLedger = MutableStateFlow<PersonEntity?>(null)
    val selectedPersonForLedger: StateFlow<PersonEntity?> = _selectedPersonForLedger.asStateFlow()

    private val _isSettleUpOpen = MutableStateFlow(false)
    val isSettleUpOpen: StateFlow<Boolean> = _isSettleUpOpen.asStateFlow()
    private val _settleUpPerson = MutableStateFlow<PersonEntity?>(null)
    val settleUpPerson: StateFlow<PersonEntity?> = _settleUpPerson.asStateFlow()

    /** What the friend on the settle sheet owes you, line by line, for asking them to pay (ask-to-pay). */
    @OptIn(ExperimentalCoroutinesApi::class)
    val settleUpHisaab: StateFlow<HisaabItemiser.Hisaab?> = _settleUpPerson
        .flatMapLatest { person -> person?.let { p -> ledgerRepo.getLedgerForPerson(p.id, getApplication<Application>()).map { HisaabItemiser.itemise(it) } } ?: flowOf(null) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    /** Friends you've asked to pay you back and who still owe you: person id to when you last asked. */
    val askedAt: StateFlow<Map<Long, Long>> = ledgerRepo.currentAsks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    private val _isIouOpen = MutableStateFlow(false)
    val isIouOpen: StateFlow<Boolean> = _isIouOpen.asStateFlow()

    private val _isSimplifyDebtsOpen = MutableStateFlow(false)
    val isSimplifyDebtsOpen: StateFlow<Boolean> = _isSimplifyDebtsOpen.asStateFlow()

    private val _simplifiedDebts = MutableStateFlow<List<SimplifiedDebt>>(emptyList())
    val simplifiedDebts: StateFlow<List<SimplifiedDebt>> = _simplifiedDebts.asStateFlow()

    private val _isAddFriendOpen = MutableStateFlow(false)
    val isAddFriendOpen: StateFlow<Boolean> = _isAddFriendOpen.asStateFlow()

    // Group Modals
    private val _isCreateGroupOpen = MutableStateFlow(false)
    val isCreateGroupOpen: StateFlow<Boolean> = _isCreateGroupOpen.asStateFlow()

    private val _selectedGroupIdForDetail = MutableStateFlow<Long?>(null)
    // Follows live data: a sync can add members or rename, archive or remove the open group.
    val selectedGroupForDetail: StateFlow<GroupWithDetails?> = combine(_selectedGroupIdForDetail, groups) { id, all ->
        id?.let { selected -> all.firstOrNull { it.group.id == selected } }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    /** Shown at the top of the quick-add sheet, e.g. when a bill couldn't be read. */
    private val _parseNotice = MutableStateFlow<String?>(null)
    val parseNotice: StateFlow<String?> = _parseNotice.asStateFlow()

    // Bill photos (docs/designs/bill-photos.md): kept on this phone, in this account's folder.
    private val receipts = ReceiptRepository(db, if (isLocal) ReceiptStore.forLocal(application, GuestSession(userId)) else ReceiptStore.forAccount(application, userId))

    private val _billPhoto = MutableStateFlow<BillPhoto>(BillPhoto.None)
    /** The add sheet's bill photo; the ledger only changes when the expense saves. */
    val billPhoto: StateFlow<BillPhoto> = _billPhoto.asStateFlow()

    /** Whether the expense being edited had a photo when its sheet opened, so Save knows to remove it. */
    private var hadBillPhotoOnOpen = false
    private var billPhotoJob: Job? = null

    /** Expenses with a bill photo, for the feed's icon. */
    val billPhotoIds: StateFlow<Set<Long>> = receipts.transactionIds
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())


    /** A picture from the camera or the gallery for the bill photo row; [onRead] runs once it's read. */
    fun attachBillPhoto(context: Context, uri: Uri, onRead: () -> Unit = {}) {
        keepBillPhoto {
            SharedFiles.decodeImage(context.applicationContext, uri, ReceiptStore.MAX_SIDE).also { onRead() }
        }
    }

    fun removeBillPhoto() {
        billPhotoJob?.cancel()
        (_billPhoto.value as? BillPhoto.Kept)?.staged?.let(receipts.store::discard)
        _billPhoto.value = BillPhoto.None
    }

    /** Decodes and writes a new photo; until it's written the row shows it's working. */
    private fun keepBillPhoto(decode: suspend () -> Bitmap?) {
        billPhotoJob?.cancel()
        val previous = _billPhoto.value.takeIf { it != BillPhoto.Processing } ?: BillPhoto.None
        _billPhoto.value = BillPhoto.Processing
        billPhotoJob = viewModelScope.launch {
            val staged = decode()?.let { receipts.store.stage(it) }
            if (staged == null) {
                // The photo that was there stays; this one couldn't be read or written.
                _billPhoto.value = previous
                _statusMessage.value = uiText(R.string.action_notice_photo_failed)
                return@launch
            }
            (previous as? BillPhoto.Kept)?.staged?.let(receipts.store::discard)
            _billPhoto.value = BillPhoto.Kept(staged.file, staged)
        }
    }

    /** A fresh sheet: drop a photo picked and never saved, and a split by items that went with it. */
    private fun resetBillPhoto() {
        dropItemSplit()
        billPhotoJob?.cancel()
        billPhotoJob = null
        (_billPhoto.value as? BillPhoto.Kept)?.staged?.let(receipts.store::discard)
        _billPhoto.value = BillPhoto.None
        hadBillPhotoOnOpen = false
    }

    private fun loadBillPhoto(transactionId: Long) {
        // Not billPhotoJob: picking a new photo mustn't cancel learning that there was an old one.
        viewModelScope.launch {
            val (receipt, file) = receipts.photoOf(transactionId) ?: return@launch
            if (_editingTransactionId.value != transactionId || !_isConfirmSheetOpen.value) return@launch
            hadBillPhotoOnOpen = true
            if (_billPhoto.value == BillPhoto.None) {
                _billPhoto.value = when {
                    file.exists() -> BillPhoto.Kept(file, staged = null)
                    // Shared by someone in the split, or this account's backup on a new phone.
                    receipt.remotePath != null -> BillPhoto.InCloud()
                    else -> BillPhoto.Missing
                }
            }
        }
    }

    private val receiptRemote by lazy {
        com.vaibhav.kharchapaani.data.receipts.SupabaseReceiptRemote(
            com.vaibhav.kharchapaani.data.remote.SupabaseClientProvider.get(getApplication()),
        )
    }

    /** "Load" on a bill photo that's only in the cloud: fetch it, once, and show it. */
    fun loadCloudBillPhoto() {
        val transactionId = _editingTransactionId.value ?: return
        if (_billPhoto.value !is BillPhoto.InCloud) return
        _billPhoto.value = BillPhoto.InCloud(loading = true)
        viewModelScope.launch {
            val receipt = receipts.photoOf(transactionId)?.first
            val file = receipt?.let { receipts.download(it, receiptRemote) }
            if (_editingTransactionId.value != transactionId || _billPhoto.value !is BillPhoto.InCloud) return@launch
            if (file != null) {
                _billPhoto.value = BillPhoto.Kept(file, staged = null)
            } else {
                _billPhoto.value = BillPhoto.InCloud()
                _statusMessage.value = uiText(R.string.bill_photo_cloud_failed)
            }
        }
    }

    /** After the expense saved: keep, replace or remove its photo to match the sheet. */
    private suspend fun settleBillPhoto(transactionId: Long) {
        when (val photo = _billPhoto.value) {
            is BillPhoto.Kept -> photo.staged?.let { staged ->
                if (!receipts.attach(transactionId, staged)) _statusMessage.value = uiText(R.string.action_notice_photo_not_kept)
            }
            BillPhoto.None -> if (hadBillPhotoOnOpen) receipts.remove(transactionId)
            BillPhoto.Missing, BillPhoto.Processing, is BillPhoto.InCloud -> Unit
        }
        _billPhoto.value = BillPhoto.None
        hadBillPhotoOnOpen = false
    }

    fun showMessage(text: String) {
        _statusMessage.value = text
    }


    // Statement Import State
    private val _isImportStatementOpen = MutableStateFlow(false)
    val isImportStatementOpen: StateFlow<Boolean> = _isImportStatementOpen.asStateFlow()

    private val _isParsingStatement = MutableStateFlow(false)
    val isParsingStatement: StateFlow<Boolean> = _isParsingStatement.asStateFlow()

    private val _statementParseResult = MutableStateFlow<StatementParseResult?>(null)
    val statementParseResult: StateFlow<StatementParseResult?> = _statementParseResult.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    // Split a bill by items (docs/designs/split-by-items.md). Declared after _statusMessage, which
    // it reports to. The split belongs to the entry on the sheet: saving or dropping the entry
    // ends it, and "Use this split" writes each person's amount into the entry's own split.
    val itemSplit = ItemSplitController(
        scope = viewModelScope,
        remote = if (isLocal) null else SupabaseBillSplitRemote(SupabaseClientProvider.get(application)),
        store = FileItemSplitStore.forLedger(
            application,
            if (isLocal) LedgerDatabases.localDatabaseName(GuestSession(userId)) else LedgerDatabases.databaseName(userId),
        ),
        showMessage = { _statusMessage.value = it },
        resolveText = { id, args -> application.getString(id, *args) },
        failureText = { application.getString(it.receiptNoticeResource) },
    )

    /** True while the split in [itemSplit] is the open entry's own, not one left from before. */
    private val itemSplitAttached = MutableStateFlow(false)

    /**
     * The place of a split by items that was in progress when the app was last closed, so Home can
     * offer it back; "" when it has no place; null when there's nothing to come back to.
     */
    val pendingItemSplit: StateFlow<String?> = combine(itemSplit.state, itemSplitAttached) { split, attached ->
        split.draft?.takeIf { !attached }?.title
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    /** "Split by items" on the entry sheet. [hostName] is what friends see on the page: a first name. */
    fun openItemSplit(hostName: String?) {
        if (_type.value == "income" || _splitLocked.value || fullBackupBlocksActions()) return
        // A split left from an entry that's gone isn't this one's.
        if (!itemSplitAttached.value) itemSplit.discard()
        itemSplitAttached.value = true
        val photo = (_billPhoto.value as? BillPhoto.Kept)?.file
        // The bill was already read once to fill the sheet, so its notice has been answered.
        val read: (suspend () -> BillItemsReadResult)? = if (photo != null && canUseAi() && aiAvailable && aiNoticeAccepted.value) {
            {
                val bitmap = withContext(Dispatchers.IO) { android.graphics.BitmapFactory.decodeFile(photo.path) }
                if (bitmap == null) BillItemsReadResult.Failed(AiFailure.Unreadable) else geminiRepo.readBillItems(bitmap)
            }
        } else null
        itemSplit.open(
            ItemSplitSeed(
                hostName = hostName?.trim()?.substringBefore(' ')?.take(ItemSplitController.MAX_NAME)?.takeIf { it.isNotEmpty() }
                    ?: uiText(R.string.item_split_host_fallback),
                title = _merchant.value.trim(),
                totalPaise = ItemSplitMath.paise(Money.parseInput(_amount.value) ?: 0.0),
                friends = _shares.value.filter { it.isSelected && it.personId != -1L }.map { it.personId to it.personName },
            ),
            read,
        )
    }

    /** Home's "carry on" for a split that outlived the app being closed: its entry, then its sheet. */
    fun resumeItemSplit(hostName: String?) {
        val draft = itemSplit.state.value.draft ?: return
        if (fullBackupBlocksActions()) return
        openManualAdd("expense")
        itemSplitAttached.value = true
        if (draft.billTotalPaise > 0) _amount.value = Money.input(ItemSplitMath.rupees(draft.billTotalPaise))
        _merchant.value = draft.title
        openItemSplit(hostName)
    }

    /** Home's "discard" for the same. */
    fun discardPendingItemSplit() {
        itemSplit.discard()
        itemSplitAttached.value = false
    }

    /** The entry is gone (saved, or closed without saving): so is its split, and its link. */
    private fun dropItemSplit() {
        if (!itemSplitAttached.value) return
        itemSplitAttached.value = false
        itemSplit.discard()
    }

    /** Sends the split's link through whatever the person picks: WhatsApp, mostly. */
    fun sendItemSplitLink(link: String) {
        val title = itemSplit.state.value.draft?.title.orEmpty()
        val message = if (title.isBlank()) uiText(R.string.item_split_share_message_plain, link) else uiText(R.string.item_split_share_message, title, link)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, message)
        }
        _shareIntents.trySend(Intent.createChooser(send, uiText(R.string.item_split_share_send)))
    }

    /**
     * "Use this split": everyone's amount goes into the entry as a split by amount, adding up to
     * the bill to the paisa. Whatever nobody picked is shared between everyone at the table. A
     * name with no friend behind it (someone who joined from the link) becomes a friend.
     */
    fun useItemSplit() {
        val draft = itemSplit.state.value.draft ?: return
        if (fullBackupBlocksActions() || draft.items.isEmpty()) return
        launchAction {
            val amounts = ItemSplitMath.finalAmounts(draft.split)
            val owed = LinkedHashMap<Long, Long>()
            val added = mutableListOf<ShareInput>()
            for (person in draft.people) {
                val paise = amounts[person.id] ?: 0L
                if (paise <= 0L) continue
                val known = person.ledgerId
                val ledgerName = person.ledgerName ?: person.name
                val ledgerId = when {
                    person.isHost -> -1L
                    known != null && _shares.value.any { it.personId == known } -> known
                    else -> _shares.value.firstOrNull { it.personId != -1L && it.personName.equals(ledgerName, ignoreCase = true) }?.personId
                        ?: people.value.firstOrNull { it.name.equals(ledgerName, ignoreCase = true) }?.id
                        ?: newFriendFor(ledgerName).also { id ->
                            added += ShareInput(personId = id, personName = ledgerName, isGuest = isSharedGroup(_groupId.value))
                        }
                }
                owed[ledgerId] = (owed[ledgerId] ?: 0L) + paise
            }

            // Theirs now: an AI reading still on its way must not change the split or the amount.
            touched(EntryField.Amount)
            touched(EntryField.Split)
            _amount.value = Money.input(ItemSplitMath.rupees(draft.totalPaise))
            if (_merchant.value.isBlank() && draft.title.isNotBlank()) _merchant.value = draft.title
            _shares.value = (_shares.value + added.filter { new -> _shares.value.none { it.personId == new.personId } }).map { share ->
                val paise = owed[share.personId]
                if (paise != null) share.copy(isSelected = true, amount = ItemSplitMath.rupees(paise), percentage = 0.0)
                else share.copy(isSelected = false, amount = 0.0, percentage = 0.0)
            }
            _splitMode.value = SplitMode.EXACT
            _isSplit.value = owed.keys.any { it != -1L }
            itemSplit.close()

            // Someone who can't be in this group's split (a member of another group): their part is
            // left unassigned, which the sheet shows and Save waits for, rather than guessed at.
            val leftOut = owed.keys.filter { id -> _shares.value.none { it.personId == id } }
                .mapNotNull { id -> people.value.firstOrNull { it.id == id }?.name }
            _statusMessage.value = if (leftOut.isEmpty()) uiText(R.string.item_split_used) else uiText(R.string.item_split_left_out, leftOut.joinToString())
            if (added.isNotEmpty()) SplitFlowWidgetProvider.notifyWidgetUpdate(getApplication())
        }
    }

    /** A friend for a name from the table, in a colour clear of everyone already on this phone. */
    private suspend fun newFriendFor(name: String): Long {
        val taken = people.value.mapNotNull { Hues.slotOf(it.avatarColor) }
        val colour = Hues.firstFreeSlot(name, taken)?.hex ?: PersonColours.stable(name)
        return try {
            ledgerRepo.addPerson(name, colour)
        } catch (e: DuplicateFriendException) {
            // Added between the look-up and now (a sync, a second tap): that friend is the one.
            db.groupSyncDao().localPersonByName(name)?.id ?: throw e
        }
    }

    fun setTab(tab: Int) {
        _currentTab.value = tab
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setSelectedFilter(filter: String) {
        _selectedFilter.value = filter
    }

    // Start with the last choices for this type, then the configured defaults.
    private fun defaultCategory(type: String): String = Categories.defaultCategory(type, categoryPrefs.value)

    private fun defaultPaymentMethod(): String = Categories.defaultPaymentMethod(categoryPrefs.value, _type.value)

    fun openManualAdd(defaultType: String = "expense") {
        if (fullBackupBlocksActions()) return
        stopImprovingWithAi()
        resetBillPhoto()
        _parseNotice.value = null
        _editingTransactionId.value = null
        lockedShares = null
        _splitLocked.value = false
        _type.value = defaultType
        _amount.value = ""
        _merchant.value = ""
        _category.value = defaultCategory(defaultType)
        _paymentMethod.value = defaultPaymentMethod()
        _note.value = ""
        _date.value = System.currentTimeMillis()
        groupChoiceIsExplicit = false
        _groupId.value = null
        _isSplit.value = false
        _splitMode.value = SplitMode.EQUAL
        _paidByPersonId.value = -1L
        initSharesForCurrentPeople()
        _isConfirmSheetOpen.value = true
    }

    fun openManualAddForGroup(targetGroupId: Long) {
        if (fullBackupBlocksActions()) return
        if (blockLocalSharedHistory(targetGroupId)) return
        stopImprovingWithAi()
        resetBillPhoto()
        // A notice left from an earlier bill that couldn't be read doesn't belong on a fresh entry.
        _parseNotice.value = null
        _editingTransactionId.value = null
        lockedShares = null
        _splitLocked.value = false
        _type.value = "expense"
        _amount.value = ""
        _merchant.value = ""
        _category.value = defaultCategory("expense")
        _paymentMethod.value = defaultPaymentMethod()
        _note.value = ""
        _date.value = System.currentTimeMillis()
        groupChoiceIsExplicit = true
        _groupId.value = targetGroupId
        _isSplit.value = true
        _splitMode.value = SplitMode.EQUAL
        _paidByPersonId.value = -1L

        _shares.value = sharesForGroup(targetGroupId)
        recalculateShares()
        _isConfirmSheetOpen.value = true
    }

    /**
     * A group's split: you, then everyone who can take part. [only] narrows it to the people a quick
     * add named ("petrol 500 Goa trip with Rohan"); otherwise the group's members are ticked.
     */
    private fun sharesForGroup(groupId: Long, only: Set<Long> = emptySet()): List<ShareInput> {
        val memberIds = groups.value.find { it.group.id == groupId }?.members?.map { it.id }?.toSet().orEmpty()
        val ticked = only.ifEmpty { memberIds }
        return listOf(ShareInput(personId = -1L, personName = "You", isSelected = true)) +
            candidatesFor(groupId).map { person ->
                ShareInput(personId = person.id, personName = person.name, isSelected = person.id in ticked, isGuest = isGuestIn(groupId, person))
            }
    }

    /** A line in a friend's history: opens that expense, and closes the history once it is open. */
    fun openExpenseFromLedger(transactionId: Long) {
        viewModelScope.launch {
            val expense = ledgerRepo.fullTransactions.first().firstOrNull { it.transaction.id == transactionId } ?: return@launch
            openEditTransaction(expense)
            if (_isConfirmSheetOpen.value) closePersonLedger()
        }
    }

    fun openEditTransaction(fullTx: FullTransaction) {
        if (fullBackupBlocksActions()) return
        val tx = fullTx.transaction
        if (blockLocalSharedHistory(tx.groupId)) return
        lockedShares = null
        _splitLocked.value = false
        // Whoever added a group expense or paid for it can edit it (item 11).
        if (!fullTx.canEdit) {
            val owner = people.value.firstOrNull { it.profileId == tx.ownerProfileId }?.name ?: uiText(R.string.action_notice_unknown_owner)
            val payer = fullTx.split?.paidByPersonId?.let { id -> people.value.firstOrNull { it.id == id }?.name }
            _statusMessage.value = if (payer != null && payer != owner) {
                uiText(R.string.action_notice_edit_payer, owner, payer)
            } else {
                uiText(R.string.action_notice_edit_owner, owner)
            }
            return
        }
        rawGroups.value.firstOrNull { it.id == tx.groupId && it.isShared && it.isArchived }?.let { group ->
            _statusMessage.value = archivedMessage(ArchivedGroupException(group.name))
            return
        }
        stopImprovingWithAi()
        _editingTransactionId.value = tx.id
        resetBillPhoto()
        _type.value = tx.type
        _amount.value = if (tx.amount % 1.0 == 0.0) tx.amount.toLong().toString() else tx.amount.toString()
        _merchant.value = tx.merchant
        _category.value = tx.category
        _paymentMethod.value = tx.paymentMethod
        _note.value = tx.note
        _date.value = tx.date
        groupChoiceIsExplicit = true
        _groupId.value = tx.groupId
        _isSplit.value = tx.isSplit

        if (fullTx.split != null) {
            _paidByPersonId.value = fullTx.split.paidByPersonId
            _splitMode.value = when (fullTx.split.splitType) {
                "exact" -> SplitMode.EXACT
                "percentage" -> SplitMode.PERCENTAGE
                else -> SplitMode.EQUAL
            }

            // Guests I host come back as the friends they are; someone else's guests can't be
            // changed here, so their split is kept exactly as it is (see lockedShares).
            val currentPeople = candidatesFor(tx.groupId, includeGuests = tx.isOwnedByMe)
            val existingShareMap = fullTx.shares.filterNot { it.isGuest && it.guestPersonId == null }
                .associateBy { if (it.isGuest) it.guestPersonId!! else it.personId }
            lockedShares = fullTx.shares.takeIf { shares -> !tx.isOwnedByMe && shares.any { it.isGuest } }
            _splitLocked.value = lockedShares != null

            val shareInputs = mutableListOf<ShareInput>()
            val myShare = existingShareMap[-1L]
            shareInputs.add(
                ShareInput(
                    personId = -1L,
                    personName = "You",
                    amount = myShare?.shareAmount ?: 0.0,
                    percentage = myShare?.percentage ?: 0.0,
                    isSelected = myShare != null
                )
            )

            currentPeople.forEach { person ->
                val pShare = existingShareMap[person.id]
                shareInputs.add(
                    ShareInput(
                        personId = person.id,
                        personName = person.name,
                        amount = pShare?.shareAmount ?: 0.0,
                        percentage = pShare?.percentage ?: 0.0,
                        isSelected = pShare != null,
                        isGuest = isGuestIn(tx.groupId, person),
                    )
                )
            }
            _shares.value = shareInputs
        } else {
            _paidByPersonId.value = -1L
            _splitMode.value = SplitMode.EQUAL
            initSharesForCurrentPeople()
        }

        editBaseline = currentDraft()
        _isConfirmSheetOpen.value = true
        // After the sheet is open: the load gives up on a sheet that has closed, and started any
        // earlier it could see this one as not open yet.
        loadBillPhoto(tx.id)
    }

    // The expense as it was when its edit opened, to tell whether closing the sheet loses changes.
    private var editBaseline: EntryDraft? = null

    private fun currentDraft() = EntryDraft(
        type = _type.value,
        amount = _amount.value,
        merchant = _merchant.value,
        category = _category.value,
        paymentMethod = _paymentMethod.value,
        note = _note.value,
        date = _date.value,
        groupId = _groupId.value,
        isSplit = _isSplit.value,
        splitMode = _splitMode.value,
        paidByPersonId = _paidByPersonId.value,
        shares = _shares.value,
    )

    /** Whether closing the quick-add sheet now would lose what's in it. */
    fun hasUnsavedEntry(): Boolean =
        EntryDraft.isUnsaved(currentDraft(), original = editBaseline.takeIf { _editingTransactionId.value != null }) ||
            billPhotoChanged()

    /** A new photo waiting, or the expense's photo removed: closing the sheet would lose it. */
    private fun billPhotoChanged(): Boolean = when (val photo = _billPhoto.value) {
        is BillPhoto.Kept -> photo.staged != null
        BillPhoto.Processing -> true
        BillPhoto.None -> hadBillPhotoOnOpen
        BillPhoto.Missing, is BillPhoto.InCloud -> false
    }

    fun parseInputText(rawText: String) {
        if (fullBackupBlocksActions()) return
        if (rawText.isBlank()) return
        withAiNotice(AiFeature.QuickAdd, insteadOfAi = { fillInOnPhone(rawText) }) { readTextWithAi(rawText) }
    }

    /** "Type it myself" on a quick add: the phone's own guess, and the sheet to check it in. */
    private fun fillInOnPhone(rawText: String) {
        val parts = MultiExpenseParser.parse(rawText, friendNames())
        if (parts.size > 1) {
            stopImprovingWithAi()
            openBatch(parts, getApplication<Application>().getString(R.string.ai_display_local_filled))
            return
        }
        val splitNotice = openOnPhoneGuess(rawText)
        _parseNotice.value = listOfNotNull(getApplication<Application>().getString(R.string.ai_display_local_filled), splitNotice).joinToString(" ")
    }

    /**
     * Opens the sheet straight away on the phone's own reading of the line. Returns what to tell them
     * about the split when a name didn't find its friend, or null.
     */
    private fun openOnPhoneGuess(rawText: String): String? {
        stopImprovingWithAi()
        resetBillPhoto()
        val guess = LocalHeuristicParser.parse(rawText, people.value.map { it.name })
        val payer = MultiExpenseParser.parse(rawText, people.value.map { it.name }).singleOrNull()?.payer
        val splitNotice = applyParsedResult(guess.copy(payer = payer), rawText)
        if (_paymentMethod.value.isBlank()) _paymentMethod.value = defaultPaymentMethod()
        _parseNotice.value = null
        _isConfirmSheetOpen.value = true
        return splitNotice
    }

    private fun readTextWithAi(rawText: String) {
        val parts = MultiExpenseParser.parse(rawText, friendNames())
        if (parts.size > 1) {
            readSeveralWithAi(rawText, parts)
            return
        }
        // The sheet doesn't wait for the AI: on a captive portal or 2G that was a spinner for up to
        // 40 s (REL M5). The phone's guess is there to check, and to save, from the first moment.
        val onPhoneSplitNotice = openOnPhoneGuess(rawText)
        // No AI in this build: the phone's guess is the answer, with nothing to apologise for.
        if (!aiAvailable) {
            _parseNotice.value = onPhoneSplitNotice
            return
        }
        touchedWhileImproving.clear()
        _isImprovingWithAi.value = true
        val job = viewModelScope.launch(start = CoroutineStart.LAZY) {
            try {
                val outcome = geminiRepo.parseText(rawText, people.value.map { it.name }, parseChoices())
                // One amount to the phone, several expenses to the AI ("do sau ... aur sau"): the list
                // takes over, unless they've started on the sheet.
                val several = outcome.failure == null && outcome.entries.size > 1
                if (several && touchedWhileImproving.isEmpty() && !itemSplitAttached.value && _isConfirmSheetOpen.value) {
                    _isConfirmSheetOpen.value = false
                    _parseNotice.value = null
                    openBatch(outcome.entries, getApplication<Application>().getString(R.string.batch_check_each))
                    return@launch
                }
                val splitNotice = when {
                    outcome.failure == null -> improveWith(outcome.result, rawText)
                    // The AI couldn't read it: the guess on the sheet stands, and so does what it said.
                    EntryField.Split in touchedWhileImproving -> null
                    else -> onPhoneSplitNotice
                }
                // Why it's a guess, when it is: offline, out of quota and a refused key each say so.
                // Then any name in the line that didn't find its friend.
                _parseNotice.value = listOfNotNull(outcome.failure?.let { getApplication<Application>().getString(it.quickAddNoticeResource) }, splitNotice)
                    .joinToString(" ").ifEmpty { null }
            } finally {
                // Whatever happened, the sheet never stays stuck on "Improving…". A newer line has its
                // own job, and its own flag.
                if (improveJob === coroutineContext[Job]) {
                    improveJob = null
                    _isImprovingWithAi.value = false
                }
            }
        }
        improveJob = job
        job.start()
    }

    /** Several expenses on the phone's reading at once, with the AI's to replace it if untouched. */
    private fun readSeveralWithAi(rawText: String, parts: List<ParsedTransactionResult>) {
        stopImprovingWithAi()
        openBatch(parts, notice = null, improving = aiAvailable)
        if (!aiAvailable) return
        val job = viewModelScope.launch(start = CoroutineStart.LAZY) {
            try {
                val outcome = geminiRepo.parseText(rawText, friendNames(), parseChoices())
                val failure = outcome.failure
                when {
                    failure != null -> batch.stopImproving(getApplication<Application>().getString(failure.quickAddNoticeResource))
                    outcome.entries.size > 1 -> batch.improve(batchCards(outcome.entries))
                    // The AI says it was one expense after all.
                    batch.state.value?.edited == false -> {
                        batch.close()
                        val splitNotice = applyParsedResult(outcome.result, rawText)
                        if (_paymentMethod.value.isBlank()) _paymentMethod.value = defaultPaymentMethod()
                        _parseNotice.value = splitNotice
                        _isConfirmSheetOpen.value = true
                    }
                }
            } finally {
                if (improveJob === coroutineContext[Job]) {
                    improveJob = null
                    batch.stopImproving()
                }
            }
        }
        improveJob = job
        job.start()
    }

    private fun groupMembers(): Map<Long, Set<Long>> =
        groups.value.associate { details -> details.group.id to details.members.map { it.id }.toSet() }

    private fun batchCards(read: List<ParsedTransactionResult>): List<BatchEntry> {
        val choices = parseChoices()
        return EntryBatch.cards(
            read, people.value, rawGroups.value, groupMembers(),
            categoryFor = choices::categoryFor,
            paymentFor = { raw ->
                if (raw.isBlank()) Categories.defaultPaymentMethod(categoryPrefs.value, "expense") else choices.paymentFor(raw)
            },
        )
    }

    private fun openBatch(read: List<ParsedTransactionResult>, notice: String?, improving: Boolean = false) {
        resetBillPhoto()
        _isConfirmSheetOpen.value = false
        batch.open(batchCards(read), notice, improving)
    }

    fun dismissBatch() {
        stopImprovingWithAi()
        batch.close()
    }

    /** A name on a card that isn't a friend yet: add them, and put them where the card named them. */
    fun addBatchFriend(name: String) {
        if (fullBackupBlocksActions() || name.isBlank()) return
        stopImprovingWithAi()
        batch.addingFriend(true)
        submissions.launch(Submit.AddFriend) {
            try {
                val id = newFriendFor(name)
                db.personDao().getPersonById(id)?.let { batch.friendAdded(name, it, rawGroups.value) }
                SplitFlowWidgetProvider.notifyWidgetUpdate(getApplication())
            } finally {
                batch.addingFriend(false)
            }
        }
    }

    /** Saves every card, or none. */
    fun saveBatch() {
        if (fullBackupBlocksActions()) return
        val state = batch.state.value ?: return
        val known = people.value
        val allGroups = rawGroups.value
        val members = groupMembers()
        if (state.addingFriend || state.cards.any { EntryBatch.problem(it, known, allGroups, members) != null }) return
        if (state.cards.any { blockLocalSharedHistory(it.groupId) }) return
        stopImprovingWithAi()
        batch.hold()
        val rows = state.cards.map { EntryBatch.toSave(it, known, allGroups) }
        submissions.launch(Submit.SaveEntry) {
            if (fullBackupBlocksActions()) return@launch
            var budgetsBefore = emptyList<BudgetLine>()
            try {
                withContext(Dispatchers.IO) {
                    budgetsBefore = budgetSnapshot()
                    ledgerRepo.saveEntries(rows)
                }
            } catch (e: ArchivedGroupException) {
                _statusMessage.value = archivedMessage(e)
                return@launch
            }
            batch.close()
            rows.lastOrNull()?.let { rememberEntryChoices(it.transaction) }
            _moneyConfirmations.tryEmit(Unit)
            SplitFlowWidgetProvider.notifyWidgetUpdate(getApplication())
            warnIfBudgetCrossed(budgetsBefore)
        }
    }

    /**
     * The AI's reading, laid over the phone's guess the sheet opened on, for only what the person
     * hasn't touched since. Returns what to tell them about the split, as [applyParsedResult] does.
     */
    private fun improveWith(parsed: ParsedTransactionResult, rawText: String): String? {
        val touched = touchedWhileImproving
        val choices = parseChoices()
        val before = currentDraft()
        // A category belongs to its type (Salary isn't a spend), so the two move together.
        if (EntryField.Type !in touched && EntryField.Category !in touched) {
            _type.value = parsed.type
            _category.value = choices.categoryFor(parsed.type, parsed.category)
        }
        if (EntryField.Amount !in touched && isSavableAmount(parsed.amount)) _amount.value = Money.input(parsed.amount)
        if (EntryField.Merchant !in touched && parsed.merchant.isNotBlank()) _merchant.value = parsed.merchant
        if (EntryField.Payment !in touched) {
            // No method said: this account's own default, not "Other".
            _paymentMethod.value = if (parsed.paymentMethod.isBlank()) defaultPaymentMethod() else choices.paymentFor(parsed.paymentMethod)
        }
        if (EntryField.Note !in touched) _note.value = parsed.note
        // No day in the line comes back as the AI's own "now", moments after the phone's: the same
        // time, not a change worth saying "Updated by AI" over.
        if (EntryField.Date !in touched && abs(parsed.date - _date.value) >= SAME_MOMENT_MS) _date.value = parsed.date
        val splitNotice = if (EntryField.Split in touched) {
            // Their split stays as they set it, sized to the amount now on the sheet.
            recalculateShares()
            null
        } else {
            applySplitTarget(parsed, rawText)
        }
        // Fields changing under someone's eyes with no word would feel like a glitch; when the AI
        // agreed with the phone, there's nothing to say.
        _updatedByAi.value = currentDraft() != before
        return splitNotice
    }

    fun parseReceiptImage(bitmap: Bitmap) {
        if (fullBackupBlocksActions()) return
        withAiNotice(AiFeature.Bill, insteadOfAi = {
            // Typed by hand, with the bill still kept beside it.
            openManualAdd()
            keepBillPhoto { bitmap }
        }) { readReceiptWithAi(bitmap) }
    }

    private fun readReceiptWithAi(bitmap: Bitmap) {
        stopImprovingWithAi()
        // The picture that was read is kept with the expense by default; one tap on the row drops it.
        resetBillPhoto()
        keepBillPhoto { bitmap }
        _isParsing.value = true
        _isConfirmSheetOpen.value = true
        val job = viewModelScope.launch(start = CoroutineStart.LAZY) {
            try {
                when (val read = geminiRepo.readReceipt(bitmap, parseChoices())) {
                    is ReceiptReadResult.Read -> {
                        applyParsedResult(read.entry)
                        _parseNotice.value = when {
                            read.missingAmount -> getApplication<Application>().getString(R.string.ai_display_receipt_missing_total)
                            _billPhoto.value != BillPhoto.None -> getApplication<Application>().getString(R.string.ai_display_receipt_photo_kept)
                            else -> null
                        }
                    }
                    is ReceiptReadResult.Failed -> {
                        applyParsedResult(ParsedTransactionResult(type = "expense", amount = 0.0, merchant = "", category = "Other", paymentMethod = "Other", note = "", readFailed = true))
                        // "Try a clearer photo" was the answer to being offline too.
                        _parseNotice.value = getApplication<Application>().getString(read.reason.receiptNoticeResource)
                    }
                }
            } finally {
                if (receiptJob === coroutineContext[Job]) {
                    receiptJob = null
                    _isParsing.value = false
                }
            }
        }
        receiptJob = job
        job.start()
    }

    /** A picture shared into the app: read off the main thread and at a size the phone can hold. */
    fun handleSharedImageUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            val bitmap = SharedFiles.decodeImage(context.applicationContext, uri)
            if (bitmap != null) parseReceiptImage(bitmap) else _statusMessage.value = uiText(R.string.action_notice_image_failed)
        }
    }

    /** The statement being read, so Cancel (or Back on the reading dialog) can stop it. */
    private var statementJob: Job? = null

    fun parseBankOrUpiStatement(pdfBytes: ByteArray, fileName: String = "statement.pdf") {
        if (fullBackupBlocksActions()) return
        withAiNotice(AiFeature.Statement, insteadOfAi = {
            _statusMessage.value = uiText(R.string.action_notice_statement_manual)
        }) { readStatementWithAi(pdfBytes, fileName) }
    }

    private fun readStatementWithAi(pdfBytes: ByteArray, fileName: String) {
        statementJob?.cancel()
        statementJob = viewModelScope.launch {
            _isParsingStatement.value = true
            _isImportStatementOpen.value = true
            val result = try {
                geminiRepo.readStatementPdf(pdfBytes, fileName, parseChoices())
            } finally {
                _isParsingStatement.value = false
            }
            when (result) {
                is StatementReadResult.Success -> {
                    val ledger = db.transactionDao().getAllTransactionsDirect()
                    val alreadyLabel = uiText(R.string.statement_warning_already_in_ledger)
                    _statementParseResult.value = withContext(Dispatchers.Default) {
                        StatementReimports.review(result.statement, ledger, alreadyLabel)
                    }
                }
                is StatementReadResult.Failed -> {
                    _isImportStatementOpen.value = false
                    _statusMessage.value = statementFailureMessage(result.reason)
                }
            }
        }
    }

    /**
     * One message per reason. The old single line ("check your connection") was wrong for most of
     * them and left the person with nothing to act on.
     */
    private fun statementFailureMessage(reason: StatementReadFailure): String = when (reason) {
        StatementReadFailure.NoKey -> uiText(R.string.action_notice_statement_nokey)
        StatementReadFailure.NotAPdf -> uiText(R.string.action_notice_statement_notapdf)
        StatementReadFailure.PasswordProtected -> uiText(R.string.action_notice_statement_passwordprotected)
        StatementReadFailure.TooLarge -> uiText(R.string.action_notice_statement_toolarge)
        StatementReadFailure.Timeout -> uiText(R.string.action_notice_statement_timeout)
        StatementReadFailure.Offline -> uiText(R.string.action_notice_statement_offline)
        StatementReadFailure.Rejected -> uiText(R.string.action_notice_statement_rejected)
        StatementReadFailure.RateLimited -> uiText(R.string.action_notice_statement_ratelimited)
        StatementReadFailure.DailyLimit -> uiText(R.string.action_notice_statement_dailylimit)
        StatementReadFailure.KeyRefused -> uiText(R.string.action_notice_statement_keyrefused)
        StatementReadFailure.Blocked -> uiText(R.string.action_notice_statement_blocked)
        StatementReadFailure.Truncated -> uiText(R.string.action_notice_statement_truncated)
        StatementReadFailure.NothingFound -> uiText(R.string.action_notice_statement_nothingfound)
        StatementReadFailure.Unreadable -> uiText(R.string.action_notice_statement_unreadable)
    }

    /** A PDF shared into the app, read only up to the size a statement can be. */
    fun handleSharedPdfUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            when (val read = SharedFiles.readBytes(context.applicationContext, uri, StatementPdf.MAX_BYTES)) {
                is SharedFiles.Read.Bytes -> parseBankOrUpiStatement(read.bytes, "statement.pdf")
                SharedFiles.Read.TooLarge -> _statusMessage.value = statementFailureMessage(StatementReadFailure.TooLarge)
                SharedFiles.Read.Unreadable -> _statusMessage.value = uiText(R.string.action_notice_pdf_failed)
            }
        }
    }

    /**
     * Closes the statement import, and stops a reading still under way: its answer is dropped
     * rather than opening the list later. Back on the reading dialog used to do nothing for the
     * minutes a long statement takes.
     */
    fun dismissStatementImportDialog() {
        statementJob?.cancel()
        statementJob = null
        _isParsingStatement.value = false
        _isImportStatementOpen.value = false
        _statementParseResult.value = null
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun confirmImportStatementTransactions(items: List<StatementTransactionItem>) {
        if (items.isEmpty()) {
            dismissStatementImportDialog()
            return
        }

        submissions.launch(Submit.ImportStatement) {
            if (fullBackupBlocksActions()) return@launch
            // A row the statement reader got wrong (no amount, or more than the server stores) is
            // left out rather than refusing the whole import.
            val entities = items.filter { isSavableAmount(it.amount) }.map { item ->
                TransactionEntity(
                    id = 0,
                    type = item.type,
                    amount = item.amount,
                    category = item.category,
                    merchant = item.merchant,
                    paymentMethod = item.paymentMethod,
                    date = item.date,
                    note = item.note,
                    isSplit = false
                )
            }

            ledgerRepo.batchInsertTransactions(entities)
            if (entities.isNotEmpty()) _moneyConfirmations.tryEmit(Unit)
            dismissStatementImportDialog()
            _statusMessage.value = uiQuantity(R.plurals.action_notice_statement_added, entities.size, entities.size)
            SplitFlowWidgetProvider.notifyWidgetUpdate(getApplication())
        }
    }

    /**
     * Fills the sheet from a parsed line. [rawText] is what the person typed or said, where a group
     * name is looked for ("petrol 500 Goa trip"). Returns what to tell them about the split when a
     * name in the line didn't find its friend, or null.
     */
    private fun applyParsedResult(parsed: ParsedTransactionResult, rawText: String? = null): String? {
        _editingTransactionId.value = null
        lockedShares = null
        _splitLocked.value = false
        _type.value = parsed.type
        // Money.input, not Double.toString, which writes ₹1,00,00,000 as "1.0E7".
        _amount.value = if (isSavableAmount(parsed.amount)) Money.input(parsed.amount) else ""
        _merchant.value = parsed.merchant
        // Whatever the parser said, as one of this account's choices (the offline parser and older
        // prompts don't know custom categories).
        val choices = parseChoices()
        _category.value = choices.categoryFor(parsed.type, parsed.category)
        _paymentMethod.value = choices.paymentFor(parsed.paymentMethod)
        _note.value = parsed.note
        _date.value = parsed.date
        return applySplitTarget(parsed, rawText)
    }

    /**
     * The split a parsed line names: a group, friends, or just me, with an equal split paid by me.
     * Returns what to tell them when a name in the line didn't find its friend, or null.
     */
    private fun applySplitTarget(parsed: ParsedTransactionResult, rawText: String?): String? {
        val target = SplitTargets.resolve(rawText.orEmpty(), parsed.splitWithPersonNames, people.value, rawGroups.value)
        val groupId = target.groupId
        groupChoiceIsExplicit = groupId != null
        _groupId.value = groupId
        _shares.value = if (groupId != null) {
            sharesForGroup(groupId, only = target.personIds)
        } else {
            listOf(ShareInput(personId = -1L, personName = "You", isSelected = true)) +
                candidatesFor(null).map { ShareInput(personId = it.id, personName = it.name, isSelected = it.id in target.personIds) }
        }
        _isSplit.value = _shares.value.any { it.personId != -1L && it.isSelected }
        _splitMode.value = SplitMode.EQUAL
        _paidByPersonId.value = -1L
        val payerUnclear = applyPayer(parsed)
        recalculateShares()

        // Named, found, but not someone who can be in this group's split (a member elsewhere).
        val leftOut = target.personIds.filter { id -> _shares.value.none { it.personId == id } }
            .mapNotNull { id -> people.value.firstOrNull { it.id == id }?.name }
        val groupName = groupId?.let { id -> rawGroups.value.firstOrNull { it.id == id }?.name }
        val payerNotice = if (payerUnclear) getApplication<Application>().getString(R.string.batch_check_payer) else null
        return listOfNotNull(target.displayNotice(getApplication(), leftOut, groupName), payerNotice).joinToString(" ").ifEmpty { null }
    }

    /**
     * "Aryan paid 500": Aryan is the payer, and it's a split even when only I share it (I owe it).
     * True when the line says someone else paid but not who, or names someone who can't be.
     */
    private fun applyPayer(parsed: ParsedTransactionResult): Boolean {
        val name = parsed.payer ?: return false
        if (parsed.type == "income") return false
        val id = if (name.isEmpty()) null else SplitTargets.resolve("", listOf(name), people.value, emptyList()).personIds.singleOrNull()
        if (id == null || _shares.value.none { it.personId == id && !it.isGuest }) return true
        // A friend who paid for a bill being shared is part of it.
        if (_shares.value.any { it.personId != -1L && it.isSelected }) {
            _shares.value = _shares.value.map { if (it.personId == id) it.copy(isSelected = true) else it }
        }
        _paidByPersonId.value = id
        _isSplit.value = true
        return false
    }

    private fun initSharesForCurrentPeople() {
        val currentPeople = candidatesFor(_groupId.value)
        val shareInputs = mutableListOf<ShareInput>()
        shareInputs.add(ShareInput(personId = -1L, personName = "You", isSelected = true))
        currentPeople.forEach { person ->
            shareInputs.add(ShareInput(personId = person.id, personName = person.name, isSelected = false, isGuest = isGuestIn(_groupId.value, person)))
        }
        _shares.value = shareInputs
    }

    fun updateAmount(newAmount: String) {
        if (fullBackupBlocksActions()) return
        if (newAmount != _amount.value) touched(EntryField.Amount)
        _amount.value = newAmount
        recalculateShares()
    }

    fun updateMerchant(newMerchant: String) {
        if (fullBackupBlocksActions()) return
        if (newMerchant != _merchant.value) touched(EntryField.Merchant)
        _merchant.value = newMerchant
    }

    fun updateCategory(newCat: String) {
        if (fullBackupBlocksActions()) return
        touched(EntryField.Category)
        _category.value = newCat
    }

    fun updatePaymentMethod(newMethod: String) {
        if (fullBackupBlocksActions()) return
        touched(EntryField.Payment)
        _paymentMethod.value = newMethod
    }

    fun updateNote(newNote: String) {
        if (fullBackupBlocksActions()) return
        if (newNote != _note.value) touched(EntryField.Note)
        _note.value = newNote
    }

    fun updateType(newType: String) {
        if (fullBackupBlocksActions() || _type.value == newType) return
        touched(EntryField.Type)
        _type.value = newType
        if (_editingTransactionId.value == null) {
            _category.value = defaultCategory(newType)
            _paymentMethod.value = defaultPaymentMethod()
            return
        }
        val prefs = categoryPrefs.value
        val isIncomeCategory = Categories.isIncomeCategory(_category.value, prefs)
        if (newType == "income" && !isIncomeCategory) {
            _category.value = Categories.incomeCategories(prefs).first()
        } else if (newType == "expense" && isIncomeCategory) {
            // Back to spending: the chosen default, not whatever happens to be first in the list.
            _category.value = defaultCategory("expense")
        }
    }

    fun updateDate(newDate: Long) {
        if (fullBackupBlocksActions()) return
        touched(EntryField.Date)
        _date.value = newDate
    }

    fun updateGroupId(newGroupId: Long?) {
        if (fullBackupBlocksActions()) return
        touched(EntryField.Split)
        groupChoiceIsExplicit = true
        changeGroupId(newGroupId)
    }

    private fun changeGroupId(newGroupId: Long?) {
        val wasShared = isSharedGroup(_groupId.value)
        _groupId.value = newGroupId
        if (wasShared || isSharedGroup(newGroupId)) {
            // Participants of a shared group are its members, and only them.
            val selected = _shares.value.filter { it.isSelected }.map { it.personId }.toSet()
            _shares.value = listOf(ShareInput(personId = -1L, personName = "You", isSelected = -1L in selected)) +
                candidatesFor(newGroupId).map { ShareInput(personId = it.id, personName = it.name, isSelected = it.id in selected, isGuest = isGuestIn(newGroupId, it)) }
            if (_paidByPersonId.value != -1L && _shares.value.none { it.personId == _paidByPersonId.value }) {
                _paidByPersonId.value = -1L
            }
            recalculateShares()
        }
    }

    private fun isSharedGroup(groupId: Long?): Boolean =
        groupId != null && rawGroups.value.firstOrNull { it.id == groupId }?.isShared == true

    /**
     * Who can take part in a split: a shared group's members, since everyone in a synced split must
     * be a member (decision 1); otherwise everyone, as before.
     */
    private fun candidatesFor(groupId: Long?, includeGuests: Boolean = true): List<PersonEntity> {
        if (!isSharedGroup(groupId)) return FrequentPeople.sortByFrequency(people.value, rawTransactions.value)
        val memberIds = groups.value.firstOrNull { it.group.id == groupId }?.members?.map { it.id }?.toSet().orEmpty()
        // Friends who aren't on the app can come along as my guests (design item 9), after the members.
        val guests = if (includeGuests) people.value.filter { it.profileId == null && it.id !in memberIds } else emptyList()
        val members = people.value.filter { it.id in memberIds }
        return FrequentPeople.sortByFrequency(members, rawTransactions.value) +
            FrequentPeople.sortByFrequency(guests, rawTransactions.value)
    }

    /** A friend with no account, in a shared group's expense: my guest. */
    private fun isGuestIn(groupId: Long?, person: PersonEntity): Boolean = isSharedGroup(groupId) && person.profileId == null

    /** Someone else's expense with guests in it: its shares as they are, sent back unchanged. */
    private var lockedShares: List<SplitShareEntity>? = null
    private val _splitLocked = MutableStateFlow(false)
    /** True while editing a groupmate's expense that has their guests in it: only they change the split. */
    val splitLocked: StateFlow<Boolean> = _splitLocked.asStateFlow()

    fun setIsSplit(split: Boolean) {
        if (fullBackupBlocksActions()) return
        touched(EntryField.Split)
        _isSplit.value = split
        if (split) {
            val current = _shares.value.toMutableList()
            if (current.none { it.personId != -1L && it.isSelected }) {
                val firstFriend = current.firstOrNull { it.personId != -1L }
                if (firstFriend != null) {
                    val idx = current.indexOf(firstFriend)
                    current[idx] = firstFriend.copy(isSelected = true)
                    _shares.value = current
                }
            }
            recalculateShares()
        }
    }

    fun setSplitMode(mode: SplitMode) {
        if (fullBackupBlocksActions()) return
        touched(EntryField.Split)
        _splitMode.value = mode
        recalculateShares()
    }

    fun setPaidByPersonId(id: Long) {
        if (fullBackupBlocksActions()) return
        touched(EntryField.Split)
        _paidByPersonId.value = id
        // In a shared group the leftover paisa follow the payer.
        if (isSharedGroup(_groupId.value)) recalculateShares()
    }

    fun togglePersonShare(personId: Long) {
        if (fullBackupBlocksActions()) return
        touched(EntryField.Split)
        val current = _shares.value.toMutableList()
        val index = current.indexOfFirst { it.personId == personId }
        if (index != -1) {
            val item = current[index]
            current[index] = item.copy(isSelected = !item.isSelected)
            _shares.value = current
            suggestRecentGroup()
            recalculateShares()
        }
    }

    private fun suggestRecentGroup() {
        if (groupChoiceIsExplicit || _editingTransactionId.value != null ||
            !_isSplit.value || _type.value != "expense") return
        val selected = _shares.value.filter { it.isSelected }
        val friend = selected.filter { it.personId != -1L }.singleOrNull()
            ?.let { share -> people.value.firstOrNull { it.id == share.personId } }
        val suggested = if (selected.any { it.personId == -1L } && friend != null) {
            recentSplitGroup(groups.value, friend)
        } else null
        if (suggested != _groupId.value) changeGroupId(suggested)
    }

    fun updateExactShareAmount(personId: Long, exactAmount: Double) {
        if (fullBackupBlocksActions()) return
        touched(EntryField.Split)
        val current = _shares.value.toMutableList()
        val index = current.indexOfFirst { it.personId == personId }
        if (index != -1) {
            val item = current[index]
            current[index] = item.copy(amount = exactAmount)
            _shares.value = current
        }
    }

    fun updateSharePercentage(personId: Long, pct: Double) {
        if (fullBackupBlocksActions()) return
        touched(EntryField.Split)
        val total = Money.parseInput(_amount.value) ?: 0.0
        val current = _shares.value.toMutableList()
        val index = current.indexOfFirst { it.personId == personId }
        if (index != -1) {
            val item = current[index]
            current[index] = item.copy(
                percentage = pct,
                amount = (total * (pct / 100.0) * 100).roundToInt() / 100.0
            )
            _shares.value = current
        }
    }

    private fun recalculateShares() {
        val total = Money.parseInput(_amount.value) ?: 0.0
        val current = _shares.value.toMutableList()
        val selected = current.filter { it.isSelected }

        if (selected.isEmpty()) return

        if (_splitMode.value == SplitMode.EQUAL && total > 0) {
            // Paisa-exact, leftover on the payer (decision 6): a shared group's shares always sync, and
            // anyone else's add up too (₹500 over three is 166.66, 166.66 and the payer's 166.68).
            val rounded = SplitRounding.equal(total, selected.map { it.personId }, _paidByPersonId.value)
            _shares.value = current.map { item ->
                rounded[item.personId]?.let { item.copy(amount = it, percentage = 100.0 / selected.size) }
                    ?: item.copy(amount = 0.0, percentage = 0.0)
            }
            return
        }

        when (_splitMode.value) {
            SplitMode.EQUAL -> {
                val perPerson = if (selected.isNotEmpty()) (total / selected.size * 100).roundToInt() / 100.0 else 0.0
                _shares.value = current.map { item ->
                    if (item.isSelected) {
                        item.copy(amount = perPerson, percentage = (100.0 / selected.size))
                    } else {
                        item.copy(amount = 0.0, percentage = 0.0)
                    }
                }
            }
            SplitMode.EXACT -> {
                _shares.value = current.map { item ->
                    if (item.isSelected && item.amount == 0.0) {
                        item.copy(amount = (total / selected.size * 100).roundToInt() / 100.0)
                    } else item
                }
            }
            SplitMode.PERCENTAGE -> {
                val equalPct = (100.0 / selected.size * 10).roundToInt() / 10.0
                _shares.value = current.map { item ->
                    if (item.isSelected) {
                        val pct = if (item.percentage > 0) item.percentage else equalPct
                        item.copy(
                            percentage = pct,
                            amount = (total * (pct / 100.0) * 100).roundToInt() / 100.0
                        )
                    } else item.copy(amount = 0.0, percentage = 0.0)
                }
            }
        }
    }

    fun dismissConfirmSheet() {
        stopImprovingWithAi()
        _isConfirmSheetOpen.value = false
        _parseNotice.value = null
        resetBillPhoto()
    }

    private val _splitGroupPrompt = MutableStateFlow<SharedRecordGroups.Options?>(null)
    /** Non-null while asking where a split with groupmates should go (see [ShareSplitPrompt]). */
    val splitGroupPrompt: StateFlow<SharedRecordGroups.Options?> = _splitGroupPrompt.asStateFlow()

    /** Where a settlement, IOU or split with these people could sync. */
    fun groupOptionsFor(personIds: Collection<Long>): SharedRecordGroups.Options =
        SharedRecordGroups.optionsFor(personIds, people.value, groups.value)

    fun shareSplitInGroup(groupId: Long) {
        _splitGroupPrompt.value = null
        updateGroupId(groupId)
        saveCurrentTransaction(askForGroup = false)
    }

    fun saveSplitOnThisPhone() {
        _splitGroupPrompt.value = null
        saveCurrentTransaction(askForGroup = false)
    }

    fun dismissSplitGroupPrompt() {
        _splitGroupPrompt.value = null
    }

    fun createGroupFromSplitPrompt() {
        _splitGroupPrompt.value = null
        openCreateSharedGroup()
    }

    fun saveCurrentTransaction(askForGroup: Boolean = true) {
        if (fullBackupBlocksActions()) return
        if (blockLocalSharedHistory(_groupId.value)) return
        val total = Money.parseInput(_amount.value) ?: 0.0
        if (total <= 0) return
        // Saved as it is on the sheet: an AI reading arriving now must not change who paid or the
        // split under a save that's already writing.
        stopImprovingWithAi()
        // Income has no split: the sheet hides the editor, but the toggle stayed on, and the hidden
        // shares were saved as friends owing me (correctness audit, 2026-10-24).
        val splitting = _isSplit.value && _type.value != "income"
        // The sheet disables Save and says why; this keeps any other caller from saving it anyway.
        if (splitting) splitProblem(getApplication<Application>(), _amount.value, _splitMode.value, _shares.value)?.let {
            _statusMessage.value = it
            return
        }

        // A split with groupmates outside a shared group never reaches them (decision 1): ask first.
        if (askForGroup && splitting && !isSharedGroup(_groupId.value)) {
            val participants = _shares.value.filter { it.isSelected }.map { it.personId } + _paidByPersonId.value
            // A split can bring friends who aren't on the app along as my guests (design item 9).
            val options = SharedRecordGroups.optionsFor(participants, people.value, groups.value, splitPayerId = _paidByPersonId.value)
            if (options.involvesGroupmates) {
                _splitGroupPrompt.value = options
                return
            }
        }

        val merchantName = _merchant.value.ifBlank {
            if (_type.value == "income") "Income" else _category.value
        }

        // Trimmed to what the server accepts (T2.2): AI and statements fill these without typing.
        val tx = TransactionEntity(
            id = _editingTransactionId.value ?: 0,
            type = _type.value,
            amount = total,
            category = com.vaibhav.kharchapaani.domain.TextLimits.category(_category.value),
            merchant = com.vaibhav.kharchapaani.domain.TextLimits.merchant(merchantName),
            paymentMethod = com.vaibhav.kharchapaani.domain.TextLimits.paymentMethod(_paymentMethod.value),
            date = _date.value,
            note = com.vaibhav.kharchapaani.domain.TextLimits.note(_note.value),
            groupId = _groupId.value,
            isSplit = splitting
        )

        val selectedShares = _shares.value.filter { it.isSelected && it.amount > 0 }
        // Percentages like 33.3 x 3 leave the amounts short (10 paisa on ₹100, ₹1 on ₹1000), so the
        // amounts are taken proportionally to the percentages instead. Every split, not only a shared
        // group's: since 1.3 a split with friends who aren't on the app syncs too, and the server
        // refuses shares that don't add up, so that one stayed FAILED and never left the phone
        // (correctness audit, 2026-10-24). Owed by nobody, the gap was wrong locally as well.
        val sharedPercentageAmounts = if (
            splitting && _splitMode.value == SplitMode.PERCENTAGE &&
            selectedShares.isNotEmpty() && selectedShares.sumOf { it.percentage } > 0
        ) {
            SplitRounding.byWeights(total, selectedShares.associate { it.personId to it.percentage }, _paidByPersonId.value)
        } else null
        val locked = lockedShares
        if (locked != null && abs(total - locked.sumOf { it.shareAmount }) >= 0.005) {
            _statusMessage.value = uiText(R.string.action_notice_guest_edit)
            return
        }
        val splitShareEntities = when {
            // Someone else's guests: the server only accepts them back exactly as they were.
            locked != null -> locked.map { it.copy(id = 0, splitId = 0) }
            splitting -> selectedShares.map {
                val amount = sharedPercentageAmounts?.get(it.personId) ?: it.amount
                if (it.isGuest) {
                    // Stored under me, the host, so every group balance counts it as mine to cover.
                    SplitShareEntity(splitId = 0, personId = -1L, shareAmount = amount, percentage = it.percentage, guestName = it.personName, guestPersonId = it.personId)
                } else {
                    SplitShareEntity(splitId = 0, personId = it.personId, shareAmount = amount, percentage = it.percentage)
                }
            }
            else -> emptyList()
        }

        submissions.launch(Submit.SaveEntry) {
            if (fullBackupBlocksActions()) return@launch
            // A photo still being written goes with the expense rather than being dropped.
            billPhotoJob?.join()
            val editingId = tx.id.takeIf { it != 0L }
            var budgetsBefore = emptyList<BudgetLine>()
            val payer = _paidByPersonId.value
            val splitType = _splitMode.value.name.lowercase(Locale.getDefault())
            val savedId = try {
                if (editingId != null) {
                    // Read and write in one background step: hopping back to the screen's thread
                    // between them would hold up the save.
                    val result = withContext(Dispatchers.IO) {
                        budgetsBefore = budgetSnapshot()
                        ledgerRepo.updateTransactionWithSplits(tx = tx, paidByPersonId = payer, shares = splitShareEntities, splitType = splitType)
                    }
                    if (result != ExpenseWriteResult.Applied) {
                        showExpenseWriteRefusal(result)
                        return@launch
                    }
                    editingId
                } else {
                    withContext(Dispatchers.IO) {
                        budgetsBefore = budgetSnapshot()
                        ledgerRepo.saveTransactionWithSplits(tx = tx, paidByPersonId = payer, shares = splitShareEntities, splitType = splitType)
                    }
                }
            } catch (e: ArchivedGroupException) {
                _statusMessage.value = archivedMessage(e)
                return@launch
            }
            if (editingId == null) rememberEntryChoices(tx)
            settleBillPhoto(savedId)
            // Saved: the split by items has done its job, and its link comes down.
            dropItemSplit()
            _isConfirmSheetOpen.value = false
            _moneyConfirmations.tryEmit(Unit)
            SplitFlowWidgetProvider.notifyWidgetUpdate(getApplication())
            warnIfBudgetCrossed(budgetsBefore)
        }
    }

    private suspend fun rememberEntryChoices(tx: TransactionEntity) {
        val saved = LastEntryChoices(tx.category, tx.paymentMethod)
        try {
            settings.updateCategoryPrefs(settingsId) { current ->
                if (tx.type == "income") current.copy(lastIncomeChoices = saved)
                else current.copy(lastExpenseChoices = saved)
            }
            // The next Add can open as soon as this sheet closes.
            categoryPrefs.first { it.lastChoicesFor(tx.type) == saved }
        } catch (_: IOException) {
            Log.w("MainViewModel", "Couldn't remember the last choices for a saved entry")
        }
    }

    private fun aiUnavailableText() = uiText(if (isLocal) R.string.local_mode_ai_requires_account else R.string.ai_choice_off_notice)

    private fun blockLocalSharedHistory(groupId: Long?): Boolean {
        if (!isLocal || !isSharedGroup(groupId)) return false
        _statusMessage.value = uiText(R.string.local_mode_history_read_only)
        return true
    }

    private fun archivedMessage(e: ArchivedGroupException) =
        uiText(R.string.action_notice_archived, e.groupName)

    private fun showExpenseWriteRefusal(result: ExpenseWriteResult) {
        val message = when (result) {
            ExpenseWriteResult.Applied -> return
            ExpenseWriteResult.Missing -> R.string.action_notice_expense_missing
            ExpenseWriteResult.NotAllowed -> R.string.action_notice_expense_read_only
            ExpenseWriteResult.PayerEditRestricted -> R.string.action_notice_expense_payer_restricted
        }
        launchAction { _statusMessage.value = uiText(message) }
    }

    /** Takes the row away now; the ledger delete waits for the Undo snackbar to go. */
    fun deleteTransaction(txId: Long) {
        if (fullBackupBlocksActions()) return
        val tx = rawTransactions.value.firstOrNull { it.transaction.id == txId }?.transaction
        if (blockLocalSharedHistory(tx?.groupId)) return
        pendingDeletes.hide(txId)
        _undoPrompt.value = UndoPrompt(
            txId = txId,
            message = tx?.let { uiText(R.string.action_notice_deleted, it.merchant.ifBlank { it.category }) } ?: uiText(R.string.action_notice_expense_deleted),
        )
    }

    fun clearUndoPrompt() {
        _undoPrompt.value = null
    }

    fun undoDelete(txId: Long) = pendingDeletes.undo(txId)

    fun commitDelete(txId: Long) = pendingDeletes.commit(txId)

    private suspend fun commitTransactionDelete(txId: Long) {
        var cloudCopies = emptyList<String>()
        val photos = try {
            // Read first: the rows go with the expense (cascade), and with them the file names.
            cloudCopies = receipts.remotePathsOf(txId)
            val fileNames = receipts.fileNamesOf(txId)
            val result = ledgerRepo.deleteTransaction(txId)
            if (result != ExpenseWriteResult.Applied) {
                showExpenseWriteRefusal(result)
                return
            }
            fileNames
        } catch (e: ArchivedGroupException) {
            _statusMessage.value = archivedMessage(e)
            return
        } catch (e: OfflineHistoryException) {
            _statusMessage.value = uiText(R.string.local_mode_history_read_only)
            return
        } catch (e: IllegalStateException) {
            // Signing out while the Undo bar was up: onCleared commits this after the account's
            // database is closed, and the uncaught error took the app down (correctness audit,
            // 2026-10-24). The expense stays; it can be deleted again after signing back in.
            Log.w("MainViewModel", "Delete not committed: the ledger was closed", e)
            return
        }
        receipts.deleteFiles(photos)
        receipts.forgetRemote(cloudCopies)
        // Keep the row hidden until the feed has caught up, so it doesn't blink back in between.
        withTimeoutOrNull(2_000) { ledgerRepo.fullTransactions.first { list -> list.none { it.transaction.id == txId } } }
        SplitFlowWidgetProvider.notifyWidgetUpdate(getApplication())
    }

    override fun onCleared() {
        pendingDeletes.commitAll()
        super.onCleared()
    }

    /** The Undo deletion scope outlives viewModelScope, but never this ledger's open lifetime. */
    override suspend fun awaitSessionClosingWork() {
        pendingDeletes.commitAll()
        deleteScope.coroutineContext[Job]?.children?.toList()?.joinAll()
        deleteScope.cancel()
    }

    // Groups Management
    private val _createGroupShared = MutableStateFlow(false)
    /** Whether the create-group dialog opens with "Share with others" already on. */
    val createGroupShared: StateFlow<Boolean> = _createGroupShared.asStateFlow()

    fun openCreateGroup() {
        if (fullBackupBlocksActions()) return
        _createGroupShared.value = false
        _isCreateGroupOpen.value = true
    }

    /** From a settlement, IOU or split that needs a shared group with someone. */
    fun openCreateSharedGroup() {
        if (fullBackupBlocksActions()) return
        if (isLocal) { _statusMessage.value = uiText(R.string.local_mode_shared_requires_account); return }
        _isSettleUpOpen.value = false
        _isIouOpen.value = false
        _createGroupShared.value = true
        _isCreateGroupOpen.value = true
    }

    fun dismissCreateGroup() {
        _isCreateGroupOpen.value = false
    }

    private val _editingGroupId = MutableStateFlow<Long?>(null)

    /** The local group whose Edit sheet is open, kept live. Shared groups are never edited here (UX-19). */
    val editingGroup: StateFlow<GroupWithDetails?> = combine(_editingGroupId, groups) { id, all ->
        id?.let { editing -> all.firstOrNull { it.group.id == editing && !it.group.isShared } }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    fun openEditGroup(groupId: Long) {
        if (fullBackupBlocksActions()) return
        _editingGroupId.value = groupId
    }

    fun dismissEditGroup() {
        _editingGroupId.value = null
    }

    /** Renames a local group, changes its icon or about line, and sets its members. History and balances stay. */
    fun saveEditedGroup(name: String, description: String, emoji: String, memberPersonIds: List<Long>) {
        if (fullBackupBlocksActions()) return
        if (name.isBlank()) return
        submissions.launch(Submit.EditGroup) {
            if (fullBackupBlocksActions()) return@launch
            val current = editingGroup.value ?: return@launch
            ledgerRepo.updateGroup(
                current.group.copy(
                    name = name.trim().take(120),
                    description = description.trim().take(500),
                    emoji = emoji,
                    updatedAt = System.currentTimeMillis(),
                ),
                memberPersonIds,
            )
            dismissEditGroup()
            _statusMessage.value = uiText(R.string.action_notice_group_saved, name.trim())
        }
    }

    fun createNewGroup(
        name: String,
        description: String,
        emoji: String,
        colorHex: String,
        memberPersonIds: List<Long>,
        shared: Boolean = false,
    ) {
        if (fullBackupBlocksActions()) return
        if (isLocal && shared) { _statusMessage.value = uiText(R.string.local_mode_shared_requires_account); return }
        submissions.launch(Submit.CreateGroup) {
            if (fullBackupBlocksActions()) return@launch
            if (shared) {
                ledgerRepo.createSharedGroup(name, description, emoji, colorHex)
            } else {
                ledgerRepo.createGroup(name, description, emoji, colorHex, memberPersonIds)
            }
            dismissCreateGroup()
            if (shared) reachNotificationMoment(NotificationMoment.CreatedGroup)
            _statusMessage.value = if (shared) {
                uiText(R.string.action_notice_created_shared, name)
            } else {
                uiText(R.string.action_notice_created_local, name)
            }
            SplitFlowWidgetProvider.notifyWidgetUpdate(getApplication())
        }
    }

    fun selectGroupForDetail(group: GroupWithDetails) {
        _selectedGroupIdForDetail.value = group.group.id
    }

    fun dismissGroupDetail() {
        _selectedGroupIdForDetail.value = null
    }

    fun deleteGroup(groupId: Long) {
        if (blockLocalSharedHistory(groupId)) return
        if (isSharedGroup(groupId)) {
            _statusMessage.value = uiText(R.string.action_notice_shared_delete)
            return
        }
        launchAction {
            ledgerRepo.deleteGroup(groupId)
            dismissGroupDetail()
            SplitFlowWidgetProvider.notifyWidgetUpdate(getApplication())
        }
    }

    // Person & Ledger operations
    fun openPersonLedger(person: PersonEntity) {
        _selectedPersonForLedger.value = person
    }

    fun closePersonLedger() {
        _selectedPersonForLedger.value = null
    }

    fun openSettleUp(person: PersonEntity) {
        _settleUpPerson.value = person
        _isSettleUpOpen.value = true
    }

    fun dismissSettleUp() {
        _isSettleUpOpen.value = false
        _settleUpPerson.value = null
    }

    /**
     * Emits a one-shot share chooser intent with [message] and payment code for [amount].
     * The ask is logged only if an app is picked (ask/AskSentReceiver).
     */
    fun askToPay(person: PersonEntity, amount: Double, message: String) {
        launchAction {
            val app = getApplication<Application>()
            val qr = upiPayee.value?.let { payee ->
                withContext(Dispatchers.IO) {
                    AskShare.writeQr(app, person.id, UpiLink.build(payee.upiId, payee.name, amount, note = "Kharcha Paani hisaab"))
                }
            }
            val firstName = person.name.trim().substringBefore(' ').ifEmpty { person.name }
            val chooser = AskShare.chooser(app, AskShare.sendIntent(app, message, qr), person.id, amount, userId, uiText(R.string.action_notice_ask_chooser, firstName))
            _shareIntents.send(chooser)
        }
    }

    fun recordSettlementPayment(fromPersonId: Long, toPersonId: Long, amount: Double, note: String, groupId: Long? = null) {
        if (fullBackupBlocksActions()) return
        submissions.launch(Submit.RecordSettlement) {
            if (fullBackupBlocksActions()) return@launch
            val settlementId = try {
                ledgerRepo.recordSettlement(
                    fromPersonId = fromPersonId,
                    toPersonId = toPersonId,
                    amount = amount,
                    note = note,
                    groupId = groupId,
                    isIou = false
                )
            } catch (e: ArchivedGroupException) {
                _statusMessage.value = archivedMessage(e)
                return@launch
            }
            dismissSettleUp()
            _moneyConfirmations.tryEmit(Unit)
            // In a shared group it waits for the other person's answer, and theirs for mine.
            if (isSharedGroup(groupId)) reachNotificationMoment(NotificationMoment.RecordedPayment)
            reviewAfterConfirmedSettlement(settlementId)
            SplitFlowWidgetProvider.notifyWidgetUpdate(getApplication())
        }
    }

    private suspend fun reviewAfterConfirmedSettlement(id: Long) {
        val saved = db.groupSyncDao().settlementById(id) ?: return
        if (saved.isConfirmed && !saved.isIou && (saved.fromPersonId == -1L || saved.toPersonId == -1L)) {
            _reviewMoments.tryEmit(Unit)
        }
    }

    fun openIouDialog() {
        _isIouOpen.value = true
    }

    fun dismissIouDialog() {
        _isIouOpen.value = false
    }

    fun recordIou(fromPersonId: Long, toPersonId: Long, amount: Double, note: String, groupId: Long? = null) {
        if (fullBackupBlocksActions()) return
        submissions.launch(Submit.RecordIou) {
            if (fullBackupBlocksActions()) return@launch
            try {
                ledgerRepo.recordSettlement(
                    fromPersonId = fromPersonId,
                    toPersonId = toPersonId,
                    amount = amount,
                    note = note,
                    groupId = groupId,
                    isIou = true
                )
            } catch (e: ArchivedGroupException) {
                _statusMessage.value = archivedMessage(e)
                return@launch
            }
            dismissIouDialog()
            SplitFlowWidgetProvider.notifyWidgetUpdate(getApplication())
        }
    }

    fun openSimplifyDebts() {
        val currentBalances = personBalances.value.associate { it.person.id to it.netBalance }
        val groupMembers = groups.value.map { details -> details.members.map { it.id }.toSet() }
        val simplified = DebtSimplifier.simplify(people.value, currentBalances, groupMembers,
            myName = getApplication<Application>().getString(R.string.group_people_you),
            friendName = getApplication<Application>().getString(R.string.group_description_friend))
        _simplifiedDebts.value = simplified
        _isSimplifyDebtsOpen.value = true
    }

    fun dismissSimplifyDebts() {
        _isSimplifyDebtsOpen.value = false
    }

    fun openAddFriend() {
        _isAddFriendOpen.value = true
    }

    fun dismissAddFriend() {
        _isAddFriendOpen.value = false
    }

    fun addNewFriend(name: String, colorHex: String) {
        if (fullBackupBlocksActions()) return
        if (name.isBlank()) return
        submissions.launch(Submit.AddFriend) {
            if (fullBackupBlocksActions()) return@launch
            val newId = try {
                ledgerRepo.addPerson(name, colorHex)
            } catch (e: DuplicateFriendException) {
                // The sheet stays open so the name can be told apart ("Rahul K").
                _statusMessage.value = uiText(R.string.action_notice_duplicate, e.existingName)
                return@launch
            }
            if (_isConfirmSheetOpen.value) {
                // Their own change to the split, so the AI's reading of the line leaves it alone.
                touched(EntryField.Split)
                val current = _shares.value.toMutableList()
                current.add(ShareInput(personId = newId, personName = name.trim(), isSelected = true))
                _shares.value = current
                recalculateShares()
            }
            dismissAddFriend()
            SplitFlowWidgetProvider.notifyWidgetUpdate(getApplication())
        }
    }

    fun deleteFriend(personId: Long) {
        if (fullBackupBlocksActions()) return
        launchAction {
            ledgerRepo.deletePerson(personId)
            if (_selectedPersonForLedger.value?.id == personId) {
                _selectedPersonForLedger.value = null
            }
            SplitFlowWidgetProvider.notifyWidgetUpdate(getApplication())
        }
    }

    /**
     * Each Insights question's own result, and which one is on screen.
     *
     * One shared answer and one shared `failed` flag used to stand in for all three, so a failure
     * in any of them read as a failure of all of them. See [AskBoard].
     */
    private val _askBoard = MutableStateFlow(AskBoard())
    val askBoard: StateFlow<AskBoard> = _askBoard.asStateFlow()

    /** How many answers are left today (backlog item 16, cap of [AI_DAILY_CAP]). */
    val aiAsksLeft: StateFlow<Int> = settings.aiUsage
        .map { it.remaining(LocalDate.now()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AI_DAILY_CAP)

    /** Whether asking is possible at all: no key in the build means the section isn't shown. */
    val aiAvailable: Boolean = !isLocal && geminiRepo.hasApiKey()

    // The one-time notice before anything goes to Gemini (plan T1.10, decision D2).
    private val aiNoticeAccepted: StateFlow<Boolean> = settings.aiNoticeAccepted
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)
    private val _isAiNoticeOpen = MutableStateFlow(false)
    val isAiNoticeOpen: StateFlow<Boolean> = _isAiNoticeOpen.asStateFlow()
    private var afterAiNotice: (() -> Unit)? = null
    private var insteadOfAi: (() -> Unit)? = null

    /**
     * Runs [withAi] if what it sends to Gemini is covered: the notice accepted, or no key in this
     * build (then nothing leaves the phone). Otherwise shows the notice first; "Type it myself" runs
     * [insteadOfAi], which never sends anything.
     */
    private fun withAiNotice(feature: AiFeature, insteadOfAi: () -> Unit, withAi: () -> Unit) {
        if (!canUseAi()) {
            if (isLocal || feature == AiFeature.QuickAdd) {
                // Quick add works without AI, so it never waits on a sheet; and without an account
                // there is no AI to turn on, so a nudge would only be a dead end.
                insteadOfAi()
                _statusMessage.value = aiUnavailableText()
                return
            }
            nudgeAiOff(feature, retry = { withAiNotice(feature, insteadOfAi, withAi) }, instead = insteadOfAi)
            return
        }
        if (!aiAvailable || aiNoticeAccepted.value) {
            if (aiAvailable) _statusMessage.value = uiText(R.string.ai_choice_using_gemini)
            return withAi()
        }
        afterAiNotice = withAi
        this.insteadOfAi = insteadOfAi
        _isAiNoticeOpen.value = true
    }

    fun acceptAiNotice() {
        val next = afterAiNotice
        val manual = insteadOfAi
        closeAiNotice()
        if (!canUseAi()) {
            manual?.invoke()
            _statusMessage.value = aiUnavailableText()
            return
        }
        if (next == null) return
        viewModelScope.launch { settings.setAiNoticeAccepted(true) }
        _statusMessage.value = uiText(R.string.ai_choice_using_gemini)
        next.invoke()
    }

    /**
     * "Type it myself": this entry is made on the phone, and AI is switched off so the sheet does
     * not come back on every entry (UX-02, owner answer D-02). The quiet "AI is off" line under quick
     * add offers to turn it on again.
     */
    fun declineAiNotice() {
        val instead = insteadOfAi
        closeAiNotice()
        setAiEnabled(false)
        instead?.invoke()
    }

    private fun closeAiNotice() {
        _isAiNoticeOpen.value = false
        afterAiNotice = null
        insteadOfAi = null
    }

    private val _aiOffNudge = MutableStateFlow<AiFeature?>(null)

    /** The AI feature someone just reached for while AI was off, or null. Drives [AiOffNudgeSheet]. */
    val aiOffNudge: StateFlow<AiFeature?> = _aiOffNudge.asStateFlow()
    private var nudgeRetry: (() -> Unit)? = null
    private var nudgeInstead: (() -> Unit)? = null

    /**
     * AI is off and someone tapped something that needs it. Rather than a line that's gone in four
     * seconds, a sheet says what this feature would send and offers to turn AI on and carry on.
     * [retry] runs again once AI is on (through the consent notice if it hasn't been accepted);
     * [instead] is the feature's own way without AI, if it has one.
     */
    private fun nudgeAiOff(feature: AiFeature, retry: (() -> Unit)?, instead: (() -> Unit)? = null) {
        nudgeRetry = retry
        nudgeInstead = instead
        _aiOffNudge.value = feature
    }

    /**
     * From the screen: the "AI is off" line under quick add ([AiFeature.General], nothing pending),
     * or the mic ([AiFeature.Voice], which starts listening once AI is on).
     */
    fun showAiOffNudge(feature: AiFeature = AiFeature.General) {
        // Without an account there's no AI to turn on: say so rather than offer it.
        if (isLocal) {
            _statusMessage.value = aiUnavailableText()
            return
        }
        if (canUseAi()) return
        nudgeAiOff(feature, retry = if (feature == AiFeature.Voice) ::requestVoiceCapture else null)
    }

    fun turnOnAiFromNudge() {
        val retry = nudgeRetry
        closeAiOffNudge()
        setAiEnabled(true)
        if (retry == null) return
        viewModelScope.launch {
            // Settings' switch waits until the choice is saved; carry on only once it has.
            val on = withTimeoutOrNull(AI_ON_WAIT_MS) { _aiEnabled.first { it } } != null
            if (on && canUseAi()) retry()
        }
    }

    fun keepAiOffFromNudge() {
        val instead = nudgeInstead
        closeAiOffNudge()
        instead?.invoke()
    }

    private fun closeAiOffNudge() {
        _aiOffNudge.value = null
        nudgeRetry = null
        nudgeInstead = null
    }

    private var askJob: Job? = null

    /**
     * Shows one of Insights' questions, asking it only if it hasn't been answered yet.
     *
     * Tapping back to a chip that already has an answer just shows it again: instant, and it
     * doesn't spend another of the day's asks on a question that has already been answered for
     * this month. Tapping one that failed retries it. Starting a new request cancels one already
     * running — no queue, because a queued answer lands under a chip nobody is looking at.
     */
    fun askInsights(prompt: AiPrompt) {
        if (!canUseAi()) {
            if (isLocal) _statusMessage.value = aiUnavailableText()
            else nudgeAiOff(AiFeature.Insights, retry = { askInsights(prompt) })
            return
        }
        // Picking an answer already in hand sends nothing, so it needs no notice.
        if (!_askBoard.value.needsAsking(prompt)) return askInsightsNow(prompt)
        withAiNotice(AiFeature.Insights, insteadOfAi = {}) { askInsightsNow(prompt) }
    }

    private fun askInsightsNow(prompt: AiPrompt) {
        if (!_askBoard.value.needsAsking(prompt)) {
            _askBoard.value = _askBoard.value.select(prompt)
            return
        }
        askJob?.cancel()
        askJob = viewModelScope.launch {
            val month = _insightsMonth.value
            if (!settings.aiUsage.first().canAsk(LocalDate.now())) {
                _askBoard.value = _askBoard.value.select(prompt)
                return@launch
            }
            _askBoard.value = _askBoard.value.asking(prompt)

            val zone = ZoneId.systemDefault()
            val today = LocalDate.now()
            val analytics = insightsAnalytics.value
            val transactions = rawTransactions.value
            val data = when (prompt) {
                AiPrompt.MonthInReview -> AiContext.monthInReview(
                    analytics = analytics,
                    days = DailySpend.of(transactions, month, today, zone),
                    month = month,
                )
                AiPrompt.Overspending -> trailingComparison(month, transactions, today, zone)
                AiPrompt.WhatToChange -> AiContext.whatToChange(
                    comparison = trailingComparison(month, transactions, today, zone),
                    subscriptions = subscriptions.value,
                    transactions = transactions,
                    month = month,
                    zone = zone,
                )
                // Not offered on Insights; it needs a group (owner decision, 2026-09-19).
                AiPrompt.TripReview -> ""
            }

            val result = geminiRepo.askForAnswer(prompt, MonthNames.possessive(month, today), data)
            // A request that never reached Google doesn't spend one of the day's asks.
            if (result.spendsAnAsk()) settings.recordAiAsk(today)
            // Dropped if another month was picked while it was being written: that month's board
            // was already cleared, and this answer is about the previous one.
            if (month != _insightsMonth.value) return@launch
            _askBoard.value = when (result) {
                is AiAskResult.Answer -> _askBoard.value.answered(prompt, result.text)
                is AiAskResult.Failed -> _askBoard.value.failed(prompt, result.reason)
            }
        }
    }

    /** This month's categories against each of the previous three, for the two history prompts. */
    private suspend fun trailingComparison(
        month: YearMonth,
        transactions: List<FullTransaction>,
        today: LocalDate,
        zone: ZoneId,
    ): String {
        val earliest = earliestInsightsMonth.value
        val previous = AiContext.trailingMonths(month, earliest).associateWith { past ->
            ledgerRepo.monthlyAnalyticsFor(past).first().categorySummaries
        }
        return AiContext.trailingComparison(insightsAnalytics.value.categorySummaries, previous, month, today = today)
    }

    /** The trip read for the open group sheet. Its own state, not the Insights board's. */
    private val _tripReview = MutableStateFlow<AskState>(AskState.Idle)
    val tripReview: StateFlow<AskState> = _tripReview.asStateFlow()

    /**
     * Its own job, separate from [askJob]: a trip read and an Insights answer are about different
     * things on different screens, and opening a group shouldn't cancel an answer being written.
     */
    private var tripJob: Job? = null

    /** Clears a trip read so the next group opened doesn't show the last one's. */
    fun clearTripReview() {
        tripJob?.cancel()
        _tripReview.value = AskState.Idle
    }

    /** Reads one group, start to finish. Group sheet only — it is about a group. */
    fun askTripReview(groupId: Long) {
        withAiNotice(AiFeature.TripReview, insteadOfAi = {}) { askTripReviewNow(groupId) }
    }

    private fun askTripReviewNow(groupId: Long) {
        tripJob?.cancel()
        tripJob = viewModelScope.launch {
            // Nothing to read yet, so nothing to say: leaving the state alone keeps the button
            // where it is rather than flashing an error at someone who tapped a live button.
            val details = groups.value.firstOrNull { it.group.id == groupId } ?: return@launch
            if (!settings.aiUsage.first().canAsk(LocalDate.now())) {
                _tripReview.value = AskState.Failed()
                return@launch
            }
            _tripReview.value = AskState.Asking

            val zone = ZoneId.systemDefault()
            val data = AiContext.tripReview(
                details = details,
                shares = GroupInsights.memberShares(details.transactions, details.members),
                debts = GroupInsights.owesWhom(details.transactions, details.settlements, details.members),
                categories = GroupInsights.categoryTotals(details.transactions),
                settlements = details.settlements,
                members = details.members,
                zone = zone,
            )
            val result = geminiRepo.askForAnswer(AiPrompt.TripReview, "this group's", data)
            if (result.spendsAnAsk()) settings.recordAiAsk(LocalDate.now())
            _tripReview.value = when (result) {
                is AiAskResult.Answer -> AskState.Answered(result.text)
                is AiAskResult.Failed -> AskState.Failed(result.reason)
            }
        }
    }

    /** The switch takes effect immediately; enabling waits until the preference is durable. */
    fun setAiEnabled(enabled: Boolean) {
        if (fullBackupBlocksActions()) return
        requestedAiChoice = enabled
        val version = ++aiChoiceVersion
        if (!enabled) applyAiChoice(false)
        launchAction {
            aiChoiceMutex.withLock {
                aiSettings.setEnabled(enabled)
                if (version == aiChoiceVersion) {
                    requestedAiChoice = null
                    applyAiChoice(enabled)
                }
            }
        }
    }

    private fun applyAiChoice(enabled: Boolean) {
        // An old preference emission cannot undo a newer Off tap while its write is pending.
        val allowed = enabled && requestedAiChoice != false
        _aiEnabled.value = allowed
        geminiRepo.setAiEnabled(allowed && !isLocal)
        if (!allowed) {
            stopImprovingWithAi()
            statementJob?.cancel()
            statementJob = null
            _isParsingStatement.value = false
            _isImportStatementOpen.value = false
            askJob?.cancel()
            tripJob?.cancel()
            _askBoard.value = _askBoard.value.cleared()
            _tripReview.value = AskState.Idle
            _voiceCaptureRequested.value = false
            closeAiNotice()
        }
    }

    // After every job/state declaration: no constructor initializer can see an uninitialized flow.
    init {
        geminiRepo.setAiEnabled(aiSettings.enabledNow && !isLocal)
        viewModelScope.launch { aiSettings.enabled.collect(::applyAiChoice) }
    }

    private val _isExportOpen = MutableStateFlow(false)
    val isExportOpen: StateFlow<Boolean> = _isExportOpen.asStateFlow()

    fun openExport() {
        _isExportOpen.value = true
    }

    fun closeExport() {
        _isExportOpen.value = false
    }

    /**
     * Shares the range as a .csv file. It used to go as the share's text, which apps like WhatsApp and
     * Gmail cut off after a screenful, so a whole ledger arrived as its last 10-20 rows.
     */
    /** One group's whole history as a spreadsheet, from its own screen. */
    fun exportGroupCsv(groupId: Long) {
        exportCsv(ExportRange.Everything, groupId)
    }

    fun exportCsv(range: ExportRange, groupId: Long? = null) {
        launchAction {
            val csv = ledgerRepo.exportCsv(range, groupId = groupId)
            if (csv.rows == 0) {
                _statusMessage.value = if (groupId != null) uiText(R.string.action_notice_export_empty_group) else uiText(R.string.action_notice_export_empty_range)
                return@launchAction
            }
            val uri = writeExport(csv)
            val send = Intent(Intent.ACTION_SEND).apply {
                type = "text/csv"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, csv.fileName)
                clipData = ClipData.newRawUri(csv.fileName, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            _isExportOpen.value = false
            val chooser = Intent.createChooser(send, uiQuantity(R.plurals.action_notice_export, csv.rows, csv.rows))
            _shareIntents.send(chooser)
        }
    }

    private val backupRepo = LocalBackupRepository(db)

    /**
     * Writes the local-only half of the ledger to a JSON file and hands it to the share sheet.
     *
     * Insurance, not routine: a normal app update keeps all of this. It is uninstalling, a new
     * phone, or a change of signing key that loses it. See [LocalBackup].
     */
    fun exportLocalBackup() {
        launchAction {
            // Settings are read here and handed in: the repository owns the database, not
            // DataStore, and the first version of this simply forgot to pass them — which is
            // exactly why every export came back with empty category lists.
            val backup = backupRepo.collect(
                appVersion = BuildConfig.VERSION_NAME,
                settings = settings.categoryPrefs(settingsId).first()
                    .toBackup(askBeforeDiscarding = settings.askBeforeDiscarding.first()),
            )
            if (backup.isEmpty) {
                _statusMessage.value = uiText(R.string.action_notice_backup_empty)
                return@launchAction
            }
            val fileName = LocalBackup.fileName(backup.exportedAt)
            val uri = writeToCache(fileName, LocalBackup.encode(backup))
            val send = Intent(Intent.ACTION_SEND).apply {
                type = "application/json"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, fileName)
                clipData = ClipData.newRawUri(fileName, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(send, uiText(R.string.action_notice_backup_chooser, backup.summary(getApplication<Application>())))
            _shareIntents.send(chooser)
        }
    }

    private val _restorePreview = MutableStateFlow<LocalBackup?>(null)
    /** A backup that read and checked out, waiting for the person to confirm the restore. */
    val restorePreview: StateFlow<LocalBackup?> = _restorePreview.asStateFlow()

    /**
     * Reads a backup file the person picked and, if it checks out, asks before restoring it.
     *
     * Read off the main thread and no further than [BACKUP_MAX_BYTES]: the file is whatever someone
     * picked, and readText() on a huge one froze or crashed the app. It used to be applied the moment
     * it was picked, with no way to see what it held (security audit, 2026-10-24).
     */
    fun importLocalBackup(context: Context, uri: Uri) {
        if (_fullBackupBusy.value) return
        if (recoveryBlocked) {
            _statusMessage.value = uiText(R.string.fullbackup_vm_recovery_pending)
            return
        }
        _fullBackupBusy.value = true
        _fullBackupReadError.value = false
        val app = context.applicationContext
        viewModelScope.launch {
            try {
                val bytes = when (val read = SharedFiles.readBytes(app, uri, EverythingBackup.MAX_JSON_BYTES)) {
                    is SharedFiles.Read.Bytes -> read.bytes
                    SharedFiles.Read.TooLarge -> throw IllegalArgumentException("Backup exceeds the input limit")
                    SharedFiles.Read.Unreadable -> throw IllegalArgumentException("Backup could not be read")
                }
                val text = withContext(Dispatchers.Default) {
                    Charsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(bytes)).toString()
                }
                val format = withContext(Dispatchers.Default) { runCatching { JSONObject(text).optString("format") }.getOrNull() }
                if (format == "kharcha-paani-everything") {
                    val backup = withContext(Dispatchers.Default) { EverythingBackup.decode(text) }
                    _restorePreview.value = null
                    _fullBackupPreview.value = backup
                    _fullBackupTargetEmpty.value = fullTargetAvailable(backup)
                } else {
                    require(bytes.size <= BACKUP_MAX_BYTES) { "Legacy backup exceeds the input limit" }
                    _fullBackupPreview.value = null
                    when (val result = withContext(Dispatchers.Default) { LocalBackup.decode(getApplication<Application>(), text) }) {
                        BackupReadResult.Unreadable -> {
                            _fullBackupReadError.value = true
                            _statusMessage.value = uiText(R.string.action_notice_backup_invalid)
                        }
                        is BackupReadResult.TooNew -> {
                            _fullBackupReadError.value = true
                            _statusMessage.value = uiText(R.string.action_notice_backup_newer)
                        }
                        is BackupReadResult.Invalid -> {
                            _fullBackupReadError.value = true
                            _statusMessage.value = uiText(R.string.action_notice_backup_problem, result.problem)
                        }
                        is BackupReadResult.Ok -> _restorePreview.value = result.backup
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                _fullBackupReadError.value = true
                _fullBackupPreview.value = null
                _restorePreview.value = null
                _statusMessage.value = uiText(R.string.fullbackup_vm_read_failed)
            } finally {
                _fullBackupBusy.value = false
            }
        }
    }

    /** Puts back whatever in the previewed backup is missing here. */
    fun confirmRestore() {
        if (fullBackupBlocksActions()) return
        val backup = _restorePreview.value ?: return
        _restorePreview.value = null
        launchAction {
            val report = backupRepo.restore(backup)
            restoreSettings(backup.settings)
            _statusMessage.value = report.copy(settingsRestored = !backup.settings.isEmpty).message(getApplication<Application>())
        }
    }

    fun dismissRestore() {
        _restorePreview.value = null
    }

    private val everythingRepository by lazy {
        EverythingBackupRepository(db, if (isLocal) ReceiptStore.forLocal(getApplication(), GuestSession(userId))
            else ReceiptStore.forAccount(getApplication(), userId))
    }
    private val everythingCoordinator by lazy {
        EverythingRestoreCoordinator(db, everythingRepository, requireNotNull(recoveryJournal), ::applyEverythingSettings)
    }

    private fun fullBackupBlocksActions(): Boolean {
        if (!_fullBackupBusy.value && !recoveryBlocked) return false
        _statusMessage.value = uiText(if (recoveryBlocked) R.string.fullbackup_vm_recovery_pending else R.string.fullbackup_vm_busy)
        return true
    }

    private fun requireCurrentLocalSession() {
        require(isLocal && LedgerMode(getApplication()).guestOrNull()?.id == userId) { "Complete restore requires the current local session" }
    }

    fun openEverythingExport() {
        if (fullBackupBlocksActions()) return
        _fullBackupExportOpen.value = true
    }

    fun dismissEverythingExport() {
        if (!_fullBackupBusy.value) _fullBackupExportOpen.value = false
    }

    fun exportEverything(context: Context, uri: Uri) {
        if (fullBackupBlocksActions()) return
        // A swiped-away entry stays in Room until its Undo window ends; don't archive it.
        if (restoreDeleteWorkPending()) {
            _statusMessage.value = uiText(R.string.fullbackup_vm_delete_wait_export)
            return
        }
        _fullBackupBusy.value = true
        _fullBackupExportOpen.value = true
        val app = context.applicationContext
        viewModelScope.launch {
            try {
                backupStartupJob?.join()
                val saved = settings.collectEverythingSettings(settingsId).copy(
                    aiEnabled = aiSettings.enabledNow, groupSort = GroupSortPreferences(app).read().name,
                )
                val collected = everythingRepository.collectReport(BuildConfig.VERSION_NAME, saved)
                withContext(Dispatchers.IO) {
                    val encoded = EverythingBackup.encode(collected.archive)
                    val output = requireNotNull(app.contentResolver.openOutputStream(uri, "wt")) { "Could not open export destination" }
                    output.bufferedWriter(Charsets.UTF_8).use { it.write(encoded) }
                }
                _fullBackupExportOpen.value = false
                _statusMessage.value = if (collected.missingPhotos == 0) {
                    uiText(R.string.fullbackup_vm_exported)
                } else {
                    uiQuantity(R.plurals.fullbackup_vm_exported_missing_photos, collected.missingPhotos, collected.missingPhotos)
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                _statusMessage.value = uiText(R.string.fullbackup_vm_operation_failed)
            } finally {
                _fullBackupExportOpen.value = false
                _fullBackupBusy.value = false
            }
        }
    }

    fun dismissEverythingRestore() {
        if (_fullBackupBusy.value || recoveryBlocked) return
        _fullBackupPreview.value = null
        _fullBackupReadError.value = false
        _fullBackupTargetEmpty.value = false
    }

    /** Called only after the discard confirmation; an unreadable preview must also be escapable. */
    fun discardEverythingRestore() {
        if (_fullBackupBusy.value || !recoveryBlocked) return
        _fullBackupBusy.value = true
        viewModelScope.launch {
            try {
                backupStartupJob?.join()
                requireCurrentLocalSession()
                everythingCoordinator.discard(isLocal = true)
                recoveryBlocked = false
                _fullBackupPreview.value = null
                _fullBackupReadError.value = false
                _fullBackupTargetEmpty.value = false
                _statusMessage.value = uiText(R.string.fullbackup_vm_discarded)
                runBackupMaintenance(replaceReminder = false)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                recoveryBlocked = hasRecoveryJournal()
                _statusMessage.value = uiText(if (recoveryBlocked) R.string.fullbackup_vm_recovery_pending else R.string.fullbackup_vm_operation_failed)
            } finally {
                _fullBackupBusy.value = false
            }
        }
    }

    private fun restoreDeleteWorkPending(): Boolean =
        pendingDeletes.ids.value.isNotEmpty() ||
            deleteScope.coroutineContext[Job]?.children?.any { !it.isCompleted } == true

    fun confirmEverythingRestore() {
        val backup = _fullBackupPreview.value ?: return
        if (_fullBackupBusy.value) return
        if (restoreDeleteWorkPending()) {
            _statusMessage.value = uiText(R.string.fullbackup_vm_delete_wait)
            // Preserve preview and availability; an empty target stays retryable after cleanup.
            return
        }
        _fullBackupBusy.value = true
        _fullBackupReadError.value = false
        viewModelScope.launch {
            try {
                backupStartupJob?.join()
                if (restoreDeleteWorkPending()) {
                    _fullBackupTargetEmpty.value = fullTargetAvailable(backup)
                    _statusMessage.value = uiText(R.string.fullbackup_vm_delete_wait)
                    return@launch
                }
                requireCurrentLocalSession()
                require(fullTargetAvailable(backup)) { "Restore needs an empty local ledger" }
                recoveryBlocked = true
                everythingCoordinator.restore(backup, isLocal = true)
                recoveryBlocked = false
                _fullBackupPreview.value = null
                _fullBackupTargetEmpty.value = false
                _statusMessage.value = uiText(R.string.fullbackup_vm_restored)
                runBackupMaintenance(replaceReminder = true)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                recoveryBlocked = hasRecoveryJournal()
                _fullBackupTargetEmpty.value = runCatching { fullTargetAvailable(backup) }.getOrDefault(false)
                _statusMessage.value = uiText(if (recoveryBlocked) R.string.fullbackup_vm_recovery_pending else R.string.fullbackup_vm_operation_failed)
            } finally {
                _fullBackupBusy.value = false
            }
        }
    }

    private suspend fun applyEverythingSettings(saved: EverythingSettings) {
        requireCurrentLocalSession()
        settings.restoreEverythingSettings(settingsId, saved)
        requireCurrentLocalSession()
        aiSettings.setEnabled(saved.aiEnabled && aiSettings.enabledNow)
        requireCurrentLocalSession()
        saved.groupSort?.let { name -> GroupSort.entries.firstOrNull { it.name == name } }?.let {
            GroupSortPreferences(getApplication()).writeDurably(it)
        }
    }

    private suspend fun fullTargetAvailable(backup: EverythingBackup): Boolean = withContext(Dispatchers.IO) {
        if (!isLocal || LedgerMode(getApplication()).guestOrNull()?.id != userId) return@withContext false
        val tables = listOf("people", "groups", "group_members", "transactions", "splits", "split_shares",
            "settlements", "subscriptions", "payment_asks", "receipts", "budgets", "sync_meta", "pending_remote_deletes")
        val empty = db.withTransaction {
            tables.all { table -> db.openHelper.writableDatabase.query("SELECT EXISTS(SELECT 1 FROM `$table` LIMIT 1)").use {
                check(it.moveToFirst()); it.getInt(0) == 0
            } }
        }
        if (!hasRecoveryJournal()) return@withContext empty
        val hash = fullArchiveHash(backup)
        val journalHash = runCatching { fullArchiveHash(readRecoveryPreview()) }.getOrNull()
        if (journalHash != hash) return@withContext false
        empty || db.syncDao().meta(EVERYTHING_RESTORE_MARKER) == hash
    }

    private fun fullArchiveHash(backup: EverythingBackup): String =
        MessageDigest.getInstance("SHA-256").digest(EverythingBackup.encode(backup).toByteArray(Charsets.UTF_8))
            .joinToString("") { (it.toInt() and 0xff).toString(16).padStart(2, '0') }

    private suspend fun readRecoveryPreview(): EverythingBackup = withContext(Dispatchers.IO) {
        val bytes = AtomicFile(requireNotNull(recoveryJournal)).openRead().use { input ->
            val output = ByteArrayOutputStream()
            val buffer = ByteArray(8192)
            var size = 0L
            while (true) {
                val count = input.read(buffer)
                if (count == -1) break
                size += count
                require(size <= EverythingBackup.MAX_JSON_BYTES) { "Restore journal is too large" }
                output.write(buffer, 0, count)
            }
            output.toByteArray()
        }
        EverythingBackup.decode(Charsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(bytes)).toString())
    }

    /** Ledger and reminder maintenance also runs when startup recovery fails. */
    private suspend fun runBackupMaintenance(replaceReminder: Boolean) {
        if (ledgerRepo.runDueSubscriptions() > 0) SplitFlowWidgetProvider.notifyWidgetUpdate(getApplication())
        ledgerRepo.repairPersonColours()
        // A pending restore may have staged photos whose Room rows have not committed yet.
        if (!recoveryBlocked) runCatching { receipts.sweepOrphans() }.onFailure { Log.w("MainViewModel", "Bill photo sweep failed", it) }
        publishUpiIfMissing()
        ReminderScheduler.apply(getApplication(), settings.reminder.first(), replace = replaceReminder)
    }

    // Last: all state above is initialized before recovery can run, including on Unconfined Main.
    // Attempt recovery first, then maintain the ledger even if the journal cannot be resumed.
    init {
        val startupRecovery = recoveryBlocked
        backupStartupJob = viewModelScope.launch {
            try {
                if (hasRecoveryJournal()) {
                    requireCurrentLocalSession()
                    _fullBackupPreview.value = readRecoveryPreview()
                    everythingCoordinator.resume(isLocal = true)
                    recoveryBlocked = false
                    _fullBackupPreview.value = null
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                recoveryBlocked = hasRecoveryJournal()
                _fullBackupReadError.value = recoveryBlocked && _fullBackupPreview.value == null
                _fullBackupPreview.value?.let { preview ->
                    _fullBackupTargetEmpty.value = runCatching { fullTargetAvailable(preview) }.getOrDefault(false)
                }
                _statusMessage.value = uiText(if (recoveryBlocked) R.string.fullbackup_vm_recovery_pending else R.string.fullbackup_vm_operation_failed)
            } finally {
                try {
                    // Cancellation still stops this session; a recovery failure does not.
                    kotlinx.coroutines.currentCoroutineContext().ensureActive()
                    runBackupMaintenance(replaceReminder = false)
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (failure: Exception) {
                    Log.w("MainViewModel", "Backup maintenance failed", failure)
                } finally {
                    if (startupRecovery) _fullBackupBusy.value = false
                }
            }
        }
    }

    /** Category and payment-method choices live in DataStore, so they restore separately. */
    private suspend fun restoreSettings(saved: BackupSettings) {
        if (saved.isEmpty) return
        settings.updateCategoryPrefs(settingsId) { current ->
            current.copy(
                customExpense = (current.customExpense + saved.customCategories).distinct(),
                customIncome = (current.customIncome + saved.customIncomeCategories).distinct(),
                hiddenCategories = current.hiddenCategories + saved.hiddenCategories,
                customPaymentMethods = (current.customPaymentMethods + saved.customPaymentMethods).distinct(),
                hiddenPaymentMethods = current.hiddenPaymentMethods + saved.hiddenPaymentMethods,
            )
        }
        saved.askBeforeDiscarding?.let { settings.setAskBeforeDiscarding(it) }
    }

    private suspend fun writeToCache(fileName: String, content: String): Uri = withContext(Dispatchers.IO) {
        val app = getApplication<Application>()
        val dir = File(app.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, fileName).apply { writeText(content, Charsets.UTF_8) }
        FileProvider.getUriForFile(app, "${app.packageName}.fileprovider", file)
    }

    private suspend fun writeExport(csv: CsvFile): Uri = withContext(Dispatchers.IO) {
        val app = getApplication<Application>()
        // One export at a time in the cache: the last one is replaced, not piled up.
        val dir = File(app.cacheDir, "exports").apply {
            mkdirs()
            listFiles()?.forEach { it.delete() }
        }
        val file = File(dir, csv.fileName).apply { writeText(csv.content, Charsets.UTF_8) }
        FileProvider.getUriForFile(app, "${app.packageName}.fileprovider", file)
    }

    fun getPersonLedgerFlow(personId: Long): kotlinx.coroutines.flow.Flow<List<PersonLedgerItem>> {
        return ledgerRepo.getLedgerForPerson(personId, getApplication<Application>())
    }

    private fun uiText(@androidx.annotation.StringRes id: Int, vararg args: Any): String =
        getApplication<Application>().getString(id, *args)

    private fun uiQuantity(@androidx.annotation.PluralsRes id: Int, count: Int, vararg args: Any): String =
        getApplication<Application>().resources.getQuantityString(id, count, *args)

    companion object {
        /** A year of a busy ledger is well under 1 MB of JSON; this is generous and still bounded. */
        const val BACKUP_MAX_BYTES = 16 * 1024 * 1024

        /** Far more than any payment SMS; stops another app filling the capture line with a novel. */
        private const val MAX_SHARED_TEXT = 2_000

        /** How long "Turn on AI" waits for the choice to be saved before giving up quietly. */
        const val AI_ON_WAIT_MS = 3_000L
        const val AI_CHECK_MS = 1_500L

        /** Debounce window for search input so rapid keystrokes don't re-build the feed synchronously. */
        const val SEARCH_DEBOUNCE_MS = 150L

        fun factory(application: Application, db: AppDatabase, userId: String, isLocal: Boolean = false): ViewModelProvider.Factory =
            viewModelFactory { initializer { MainViewModel(application, db, userId, isLocal = isLocal) } }
    }
}

/** Two readings' times this close are the same moment ("now" on the phone, "now" from the AI). */
private const val SAME_MOMENT_MS = 60_000L


/** A part of the quick-add sheet the person can change; see [MainViewModel.isImprovingWithAi]. */
private enum class EntryField { Type, Amount, Merchant, Category, Payment, Note, Date, Split }

/** Offline and no-key failures never reached Google, so they don't count against the daily cap. */
private fun AiAskResult.spendsAnAsk(): Boolean =
    this !is AiAskResult.Failed || reason !in setOf(AiFailure.NoKey, AiFailure.Offline)

/** Something that sends to Gemini, named so an AI-off nudge can say what it would send. */
enum class AiFeature { General, QuickAdd, Bill, Statement, Voice, Insights, TripReview }
