package com.vaibhav.kharchapaani.data.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.vaibhav.kharchapaani.domain.AiUsage
import com.vaibhav.kharchapaani.domain.CategoryPrefs
import com.vaibhav.kharchapaani.domain.NotificationPrefs
import com.vaibhav.kharchapaani.domain.QuietHours
import com.vaibhav.kharchapaani.domain.UpiPayee
import com.vaibhav.kharchapaani.reminder.ReminderSettings
import kotlinx.serialization.json.Json
import kotlinx.coroutines.flow.first
import com.vaibhav.kharchapaani.domain.EverythingSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate

private val Context.appSettings: DataStore<Preferences> by preferencesDataStore(
    name = "app_settings",
    corruptionHandler = AppSettings.createCorruptionHandler(),
)

/** Preferences that stay on this phone and aren't part of the ledger. */
class AppSettings internal constructor(private val store: DataStore<Preferences>) {

    constructor(context: Context) : this(context.applicationContext.appSettings)

    /** Whether closing a sheet with unsaved input asks first (backlog item 2). On unless turned off. */
    val askBeforeDiscarding: Flow<Boolean> = store.data.map { it[ASK_BEFORE_DISCARDING] ?: true }

    /** The mic shows words as they're said (Android's recogniser) instead of sending audio to the AI. Off unless turned on. */
    val instantMic: Flow<Boolean> = store.data.map { it[INSTANT_MIC] ?: false }

    suspend fun setInstantMic(instant: Boolean) {
        store.edit { it[INSTANT_MIC] = instant }
    }

    /** The five-card introduction has been skipped or finished on this phone. */
    val tutorialSeen: Flow<Boolean> = store.data.map { it[TUTORIAL_SEEN] ?: false }

    suspend fun setTutorialSeen() {
        store.edit { it[TUTORIAL_SEEN] = true }
    }

    /** Whether the people in a split see this account's bill photos (docs/designs/bill-photo-sync.md). On by default. */
    val shareBillPhotos: Flow<Boolean> = store.data.map { it[SHARE_BILL_PHOTOS] ?: true }

    suspend fun setShareBillPhotos(share: Boolean) {
        store.edit { it[SHARE_BILL_PHOTOS] = share }
    }

    suspend fun setAskBeforeDiscarding(ask: Boolean) {
        store.edit { it[ASK_BEFORE_DISCARDING] = ask }
    }

    /** The daily "nothing logged today" reminder. Off unless the person turns it on, then 9 PM unless changed; see ReminderSettings. */
    val reminder: Flow<ReminderSettings> = store.data.map { prefs ->
        ReminderSettings(
            enabled = prefs[REMINDER_ENABLED] ?: false,
            minuteOfDay = ReminderSettings.clampMinute(prefs[REMINDER_MINUTE] ?: ReminderSettings.DEFAULT_MINUTE_OF_DAY),
        )
    }

    suspend fun setReminderEnabled(enabled: Boolean) {
        store.edit { it[REMINDER_ENABLED] = enabled }
    }

    suspend fun setReminderMinute(minuteOfDay: Int) {
        store.edit { it[REMINDER_MINUTE] = ReminderSettings.clampMinute(minuteOfDay) }
    }

    /**
     * How many times Android's notification dialog has been asked for, which tells "never asked"
     * from "refused for good" (see NotificationAccess). Before this count there was a single "asked"
     * flag, read here as one ask.
     */
    val notificationPermissionAsks: Flow<Int> = store.data.map { prefs ->
        prefs[NOTIFICATION_PERMISSION_ASKS] ?: if (prefs[NOTIFICATION_PERMISSION_ASKED] == true) 1 else 0
    }

    suspend fun recordNotificationPermissionAsk() {
        store.edit { prefs ->
            val asked = prefs[NOTIFICATION_PERMISSION_ASKS] ?: if (prefs[NOTIFICATION_PERMISSION_ASKED] == true) 1 else 0
            prefs[NOTIFICATION_PERMISSION_ASKS] = asked + 1
        }
    }

    /** How often the app has offered to turn notifications on by itself (at most twice, ever). */
    val notificationOffersShown: Flow<Int> = store.data.map { it[NOTIFICATION_OFFERS_SHOWN] ?: 0 }

    suspend fun recordNotificationOffer() {
        store.edit { it[NOTIFICATION_OFFERS_SHOWN] = (it[NOTIFICATION_OFFERS_SHOWN] ?: 0) + 1 }
    }

    /** The Notifications screen's choices. Read by the sync worker too, before it reminds. */
    val notificationPrefs: Flow<NotificationPrefs> = store.data.map { prefs ->
        NotificationPrefs(
            paymentsToConfirm = prefs[PAYMENTS_TO_CONFIRM] ?: true,
            quietHours = QuietHours(
                enabled = prefs[QUIET_HOURS_ENABLED] ?: true,
                startMinute = prefs[QUIET_HOURS_START] ?: QuietHours.DEFAULT_START,
                endMinute = prefs[QUIET_HOURS_END] ?: QuietHours.DEFAULT_END,
            ),
        )
    }

    suspend fun setPaymentsToConfirm(on: Boolean) {
        store.edit { it[PAYMENTS_TO_CONFIRM] = on }
    }

    suspend fun setQuietHours(quietHours: QuietHours) {
        store.edit {
            it[QUIET_HOURS_ENABLED] = quietHours.enabled
            it[QUIET_HOURS_START] = quietHours.startMinute.coerceIn(0, 24 * 60 - 1)
            it[QUIET_HOURS_END] = quietHours.endMinute.coerceIn(0, 24 * 60 - 1)
        }
    }

    /**
     * Whether the person has seen and accepted the notice that what they send for reading goes to
     * Google Gemini (plan T1.10, decision D2). Asked once, before the first thing is sent.
     */
    val aiNoticeAccepted: Flow<Boolean> = store.data.map { it[AI_NOTICE_ACCEPTED] ?: false }

    suspend fun setAiNoticeAccepted(accepted: Boolean) {
        store.edit { it[AI_NOTICE_ACCEPTED] = accepted }
    }

    /** This account's UPI ID and payee name (backlog item 9). Per account, since it's theirs to be paid on. */
    fun upiPayee(userId: String): Flow<UpiPayee?> = store.data.map { prefs ->
        val id = prefs[upiIdKey(userId)]
        val name = prefs[upiNameKey(userId)]
        if (id != null && name != null) UpiPayee(id, name) else null
    }

    suspend fun setUpiPayee(userId: String, payee: UpiPayee?) {
        store.edit { prefs ->
            if (payee == null) {
                prefs.remove(upiIdKey(userId))
                prefs.remove(upiNameKey(userId))
            } else {
                prefs[upiIdKey(userId)] = payee.upiId
                prefs[upiNameKey(userId)] = payee.name
            }
        }
    }

    /** Removes what's kept here for [userId] alone, after that account was deleted (plan T1.1). */
    suspend fun clearAccount(userId: String) {
        store.edit { prefs ->
            prefs.remove(upiIdKey(userId))
            prefs.remove(upiNameKey(userId))
            prefs.remove(categoryPrefsKey(userId))
        }
    }

    /** This account's categories and payment methods (backlog item 7). Per account, on this phone. */
    fun categoryPrefs(userId: String): Flow<CategoryPrefs> = store.data.map { prefs ->
        prefs[categoryPrefsKey(userId)]?.let { runCatching { json.decodeFromString(CategoryPrefs.serializer(), it) }.getOrNull() } ?: CategoryPrefs()
    }

    suspend fun updateCategoryPrefs(userId: String, change: (CategoryPrefs) -> CategoryPrefs) {
        store.edit { prefs ->
            val current = prefs[categoryPrefsKey(userId)]?.let { runCatching { json.decodeFromString(CategoryPrefs.serializer(), it) }.getOrNull() } ?: CategoryPrefs()
            prefs[categoryPrefsKey(userId)] = json.encodeToString(CategoryPrefs.serializer(), change(current))
        }
    }

    /** A consistent preference snapshot for the complete archive; credentials/consent are excluded. */
    suspend fun collectEverythingSettings(userId: String): EverythingSettings {
        val prefs = store.data.first()
        val categories = prefs[categoryPrefsKey(userId)]?.let {
            json.decodeFromString(CategoryPrefs.serializer(), it)
        } ?: CategoryPrefs()
        return EverythingSettings(
            customExpenseCategories = categories.customExpense,
            customIncomeCategories = categories.customIncome,
            hiddenCategories = categories.hiddenCategories.toList(),
            customPaymentMethods = categories.customPaymentMethods,
            hiddenPaymentMethods = categories.hiddenPaymentMethods.toList(),
            defaultCategory = categories.defaultCategory,
            defaultPaymentMethod = categories.defaultPaymentMethod,
            askBeforeDiscarding = prefs[ASK_BEFORE_DISCARDING] ?: true,
            reminderEnabled = prefs[REMINDER_ENABLED] ?: false,
            reminderMinute = prefs[REMINDER_MINUTE] ?: ReminderSettings.DEFAULT_MINUTE_OF_DAY,
            paymentsToConfirm = prefs[PAYMENTS_TO_CONFIRM] ?: true,
            quietHoursEnabled = prefs[QUIET_HOURS_ENABLED] ?: true,
            quietHoursStart = prefs[QUIET_HOURS_START] ?: QuietHours.DEFAULT_START,
            quietHoursEnd = prefs[QUIET_HOURS_END] ?: QuietHours.DEFAULT_END,
            upiId = prefs[upiIdKey(userId)],
            upiName = prefs[upiNameKey(userId)],
        )
    }

    /** One atomic DataStore write; repeatable after an interrupted full restore. No consent fields. */
    suspend fun restoreEverythingSettings(userId: String, saved: EverythingSettings) {
        require(saved.reminderMinute in 0..1439 && saved.quietHoursStart in 0..1439 && saved.quietHoursEnd in 0..1439)
        val categories = CategoryPrefs(
            customExpense = saved.customExpenseCategories,
            customIncome = saved.customIncomeCategories,
            hiddenCategories = saved.hiddenCategories.toSet(),
            customPaymentMethods = saved.customPaymentMethods,
            hiddenPaymentMethods = saved.hiddenPaymentMethods.toSet(),
            defaultCategory = saved.defaultCategory,
            defaultPaymentMethod = saved.defaultPaymentMethod,
        )
        store.edit { prefs ->
            prefs[categoryPrefsKey(userId)] = json.encodeToString(CategoryPrefs.serializer(), categories)
            prefs[ASK_BEFORE_DISCARDING] = saved.askBeforeDiscarding
            prefs[REMINDER_ENABLED] = saved.reminderEnabled
            prefs[REMINDER_MINUTE] = saved.reminderMinute
            prefs[PAYMENTS_TO_CONFIRM] = saved.paymentsToConfirm
            prefs[QUIET_HOURS_ENABLED] = saved.quietHoursEnabled
            prefs[QUIET_HOURS_START] = saved.quietHoursStart
            prefs[QUIET_HOURS_END] = saved.quietHoursEnd
            if (saved.upiId == null || saved.upiName == null) {
                prefs.remove(upiIdKey(userId)); prefs.remove(upiNameKey(userId))
            } else {
                prefs[upiIdKey(userId)] = saved.upiId
                prefs[upiNameKey(userId)] = saved.upiName
            }
        }
    }

    /**
     * How many AI answers have been generated today (backlog item 16).
     *
     * A backstop against a loop or a stuck retry rather than a budget — the key is on a free tier
     * for this volume. Stored as the day plus a count, so it resets by itself when the date moves
     * on and needs no scheduled clean-up.
     */
    val aiUsage: Flow<AiUsage> = store.data.map { prefs ->
        val day = prefs[AI_USAGE_DAY]?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
        if (day == null) AiUsage.none else AiUsage(day, prefs[AI_USAGE_COUNT] ?: 0)
    }

    /** Records one answer against [today], rolling the count over if the day has changed. */
    suspend fun recordAiAsk(today: LocalDate) {
        store.edit { prefs ->
            val day = prefs[AI_USAGE_DAY]?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
            val next = (if (day == null) AiUsage.none else AiUsage(day, prefs[AI_USAGE_COUNT] ?: 0)).afterAsking(today)
            prefs[AI_USAGE_DAY] = next.day.toString()
            prefs[AI_USAGE_COUNT] = next.used
        }
    }

    companion object {
        fun createCorruptionHandler(): ReplaceFileCorruptionHandler<Preferences> =
            ReplaceFileCorruptionHandler { emptyPreferences() }

        private val json = Json { ignoreUnknownKeys = true }
        val AI_USAGE_DAY = stringPreferencesKey("ai_usage_day")
        val AI_USAGE_COUNT = intPreferencesKey("ai_usage_count")
        fun categoryPrefsKey(userId: String) = stringPreferencesKey("category_prefs_$userId")
        val TUTORIAL_SEEN = booleanPreferencesKey("tutorial_seen")
        val ASK_BEFORE_DISCARDING = booleanPreferencesKey("ask_before_discarding")
        val SHARE_BILL_PHOTOS = booleanPreferencesKey("share_bill_photos")
        val INSTANT_MIC = booleanPreferencesKey("instant_mic")
        // "_groq": 1.7 added Groq for typed lines, so everyone who accepted the Gemini-only notice
        // sees the new one once before anything reaches Groq. The old key is left unread.
        val AI_NOTICE_ACCEPTED = booleanPreferencesKey("ai_notice_accepted_sarvam")
        val REMINDER_ENABLED = booleanPreferencesKey("reminder_enabled")
        val REMINDER_MINUTE = intPreferencesKey("reminder_minute_of_day")
        /** The old single flag; read only to carry it over into [NOTIFICATION_PERMISSION_ASKS]. */
        val NOTIFICATION_PERMISSION_ASKED = booleanPreferencesKey("notification_permission_asked")
        val NOTIFICATION_PERMISSION_ASKS = intPreferencesKey("notification_permission_asks")
        val NOTIFICATION_OFFERS_SHOWN = intPreferencesKey("notification_offers_shown")
        val PAYMENTS_TO_CONFIRM = booleanPreferencesKey("notify_payments_to_confirm")
        val QUIET_HOURS_ENABLED = booleanPreferencesKey("quiet_hours_enabled")
        val QUIET_HOURS_START = intPreferencesKey("quiet_hours_start_minute")
        val QUIET_HOURS_END = intPreferencesKey("quiet_hours_end_minute")
        fun upiIdKey(userId: String) = stringPreferencesKey("upi_id_$userId")
        fun upiNameKey(userId: String) = stringPreferencesKey("upi_name_$userId")
    }
}
