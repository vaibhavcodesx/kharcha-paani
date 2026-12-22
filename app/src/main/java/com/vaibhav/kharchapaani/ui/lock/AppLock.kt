package com.vaibhav.kharchapaani.ui.lock

import android.app.Activity
import android.app.KeyguardManager
import android.content.Context
import android.hardware.biometrics.BiometricManager.Authenticators
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import com.vaibhav.kharchapaani.R
import com.vaibhav.kharchapaani.ui.theme.CharcoalBg
import com.vaibhav.kharchapaani.ui.theme.OffWhiteText
import com.vaibhav.kharchapaani.ui.theme.Spacing
import com.vaibhav.kharchapaani.ui.theme.WarmAmberPrimary

/**
 * Whether the app is locked right now. A short trip out (a system picker, the camera, a UPI app)
 * comes back without asking again.
 */
class AppLockState(private val enabled: () -> Boolean, private val now: () -> Long) {
    var locked by mutableStateOf(enabled())
        private set
    private var leftAt: Long? = null

    fun onStop() {
        if (!locked) leftAt = now()
    }

    fun onStart() {
        val left = leftAt ?: return
        leftAt = null
        if (enabled() && now() - left > GRACE_MILLIS) locked = true
    }

    fun unlock() {
        locked = false
        leftAt = null
    }

    companion object {
        const val GRACE_MILLIS = 60_000L
    }
}

/** A phone with no screen lock can't confirm anyone, so the app must never lock on it. */
fun hasScreenLock(context: Context): Boolean =
    context.getSystemService(KeyguardManager::class.java)?.isDeviceSecure == true

/** Returns a function that asks for the phone's fingerprint, face or PIN and calls [onSuccess]. */
@Composable
fun rememberDeviceAuth(onSuccess: () -> Unit): () -> Unit {
    val context = LocalContext.current
    val success by rememberUpdatedState(onSuccess)
    val title = stringResource(R.string.app_lock_prompt_title)
    val keyguardResult = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        if (it.resultCode == Activity.RESULT_OK) success()
    }
    return {
        if (!hasScreenLock(context)) {
            success()
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            BiometricPrompt.Builder(context)
                .setTitle(title)
                .setAllowedAuthenticators(Authenticators.BIOMETRIC_WEAK or Authenticators.DEVICE_CREDENTIAL)
                .build()
                .authenticate(CancellationSignal(), context.mainExecutor, object : BiometricPrompt.AuthenticationCallback() {
                    override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) = success()
                })
        } else {
            @Suppress("DEPRECATION")
            val intent = context.getSystemService(KeyguardManager::class.java)?.createConfirmDeviceCredentialIntent(title, null)
            if (intent != null) keyguardResult.launch(intent) else success()
        }
    }
}

/**
 * Shows [content] only when unlocked. The content leaves the screen entirely while locked, so no
 * open sheet or dialog can sit on top of the lock; its saved state comes back afterwards.
 */
@Composable
fun AppLockGate(state: AppLockState, content: @Composable () -> Unit) {
    val context = LocalContext.current
    val holder = rememberSaveableStateHolder()
    if (state.locked && hasScreenLock(context)) {
        val ask = rememberDeviceAuth(onSuccess = state::unlock)
        LaunchedEffect(Unit) { ask() }
        LockScreen(onUnlock = ask)
    } else {
        holder.SaveableStateProvider("app") { content() }
    }
}

@Composable
fun LockScreen(onUnlock: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().background(CharcoalBg).padding(Spacing.l).testTag("lock_screen"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            stringResource(R.string.app_lock_screen_title),
            style = MaterialTheme.typography.titleLarge,
            color = OffWhiteText,
            textAlign = TextAlign.Center,
        )
        TextButton(onClick = onUnlock, modifier = Modifier.testTag("lock_unlock")) {
            Text(stringResource(R.string.app_lock_unlock), color = WarmAmberPrimary)
        }
    }
}

/** Asked once, after the first sign-in, and only on a phone that has a screen lock. */
@Composable
fun AppLockOffer(onTurnOn: () -> Unit, onNotNow: () -> Unit) {
    val ask = rememberDeviceAuth(onSuccess = onTurnOn)
    AlertDialog(
        onDismissRequest = onNotNow,
        title = { Text(stringResource(R.string.app_lock_offer_title)) },
        text = { Text(stringResource(R.string.app_lock_offer_body)) },
        confirmButton = { TextButton(onClick = ask) { Text(stringResource(R.string.app_lock_offer_on)) } },
        dismissButton = { TextButton(onClick = onNotNow) { Text(stringResource(R.string.app_lock_offer_later)) } },
    )
}
