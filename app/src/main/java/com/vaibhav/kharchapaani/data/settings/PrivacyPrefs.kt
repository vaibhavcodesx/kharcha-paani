package com.vaibhav.kharchapaani.data.settings

import android.content.Context

/**
 * App lock and hidden widget amounts. Plain SharedPreferences on purpose: the lock has to be known
 * before the first frame, or the ledger would flash on screen while a slower store loads. Stays on
 * this phone and is not part of a backup.
 */
class PrivacyPrefs(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("privacy", Context.MODE_PRIVATE)

    var appLock: Boolean
        get() = prefs.getBoolean(APP_LOCK, false)
        set(value) = prefs.edit().putBoolean(APP_LOCK, value).apply()

    /** The one-time "turn on app lock?" question has been answered. */
    var appLockOffered: Boolean
        get() = prefs.getBoolean(APP_LOCK_OFFERED, false)
        set(value) = prefs.edit().putBoolean(APP_LOCK_OFFERED, value).apply()

    var hideWidgetAmounts: Boolean
        get() = prefs.getBoolean(HIDE_WIDGET_AMOUNTS, false)
        set(value) = prefs.edit().putBoolean(HIDE_WIDGET_AMOUNTS, value).apply()

    private companion object {
        const val APP_LOCK = "app_lock"
        const val APP_LOCK_OFFERED = "app_lock_offered"
        const val HIDE_WIDGET_AMOUNTS = "hide_widget_amounts"
    }
}
