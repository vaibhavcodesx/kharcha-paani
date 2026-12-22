package com.vaibhav.kharchapaani.ui.lock

import android.app.KeyguardManager
import android.content.Context
import androidx.activity.ComponentActivity
import androidx.compose.material3.Text
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import com.vaibhav.kharchapaani.ui.theme.SplitFlowTheme
import com.vaibhav.kharchapaani.widget.WidgetSummary
import com.vaibhav.kharchapaani.widget.WidgetSummary.Companion.masked
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp")
class AppLockTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private var time = 0L
    private var enabled = true
    private fun state() = AppLockState(enabled = { enabled }, now = { time })

    private fun setScreenLock(secure: Boolean) {
        val keyguard = compose.activity.getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
        shadowOf(keyguard).setIsDeviceSecure(secure)
    }

    @Test fun `it locks at launch and after a minute away, not after a quick trip out`() {
        val lock = state()
        assertTrue(lock.locked)
        lock.unlock()
        lock.onStop(); time += AppLockState.GRACE_MILLIS; lock.onStart()
        assertFalse(lock.locked)
        lock.onStop(); time += AppLockState.GRACE_MILLIS + 1; lock.onStart()
        assertTrue(lock.locked)
    }

    @Test fun `switched off it never locks`() {
        enabled = false
        val lock = state()
        lock.onStop(); time += 10 * AppLockState.GRACE_MILLIS; lock.onStart()
        assertFalse(lock.locked)
    }

    @Test fun `while locked the app is not on screen at all`() {
        setScreenLock(true)
        compose.setContent { SplitFlowTheme { AppLockGate(state()) { Text("balance 900") } } }
        compose.onNodeWithTag("lock_screen").assertIsDisplayed()
        compose.onNodeWithText("balance 900").assertDoesNotExist()
    }

    @Test fun `a phone whose screen lock was removed is let in`() {
        setScreenLock(false)
        compose.setContent { SplitFlowTheme { AppLockGate(state()) { Text("balance 900") } } }
        compose.onNodeWithText("balance 900").assertIsDisplayed()
    }

    @Test fun `a widget with hidden amounts carries no money`() {
        val context = compose.activity
        val hidden = WidgetSummary.of(context, 1234.0, 5000.0, 250.0, 40.0).masked(context)
        listOf(hidden.spent, hidden.income, hidden.today).forEach { assertEquals(WidgetSummary.HIDDEN, it) }
        assertFalse(hidden.balance.any(Char::isDigit))
    }
}
