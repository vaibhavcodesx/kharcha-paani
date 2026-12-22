package com.vaibhav.kharchapaani

import java.util.UUID
import java.io.File
import com.vaibhav.kharchapaani.ui.components.BillPhotoSource
import com.vaibhav.kharchapaani.ui.components.rememberCameraAccess
import androidx.core.content.FileProvider
import androidx.activity.result.PickVisualMediaRequest
import android.content.ActivityNotFoundException
import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.provider.Settings
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.vaibhav.kharchapaani.util.NotificationHelper
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.os.SystemClock
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import android.widget.Toast
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import com.vaibhav.kharchapaani.ui.components.ExportSheet
import com.vaibhav.kharchapaani.ui.components.SettlementAnswerSheet
import com.vaibhav.kharchapaani.ui.components.UpiSheet
import com.vaibhav.kharchapaani.domain.BudgetLine
import com.vaibhav.kharchapaani.ui.components.BudgetsSheet
import com.vaibhav.kharchapaani.ui.components.CategoriesSheet
import com.vaibhav.kharchapaani.ui.components.SubscriptionsSheet
import com.vaibhav.kharchapaani.domain.Categories
import com.vaibhav.kharchapaani.ui.shell.KpSnackbarHost
import com.vaibhav.kharchapaani.ui.shell.applySystemBars
import com.vaibhav.kharchapaani.ui.shell.snackbarClearance
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.testTag
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import com.vaibhav.kharchapaani.ui.shell.AppTab
import com.vaibhav.kharchapaani.ui.shell.KpDock
import com.vaibhav.kharchapaani.ui.shell.tabSwipe
import com.vaibhav.kharchapaani.ui.theme.KpMotion
import com.vaibhav.kharchapaani.ui.theme.LocalHazeState
import com.vaibhav.kharchapaani.ui.theme.LocalMyColour
import com.vaibhav.kharchapaani.ui.theme.MyColour
import com.vaibhav.kharchapaani.ui.components.hueColour
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.key
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.repeatOnLifecycle
import com.vaibhav.kharchapaani.ui.session.AccountSession
import com.vaibhav.kharchapaani.ui.session.CloudAuthOwner
import com.vaibhav.kharchapaani.ui.session.GuestDeletion
import com.vaibhav.kharchapaani.ui.session.LocalSignInState
import com.vaibhav.kharchapaani.data.settings.AppSettings
import com.vaibhav.kharchapaani.data.settings.LedgerMode
import com.vaibhav.kharchapaani.ui.tutorial.TutorialDialog
import com.vaibhav.kharchapaani.data.settings.PrivacyPrefs
import com.vaibhav.kharchapaani.ui.lock.AppLockGate
import com.vaibhav.kharchapaani.ui.lock.AppLockOffer
import com.vaibhav.kharchapaani.ui.lock.AppLockState
import com.vaibhav.kharchapaani.ui.lock.hasScreenLock
import com.vaibhav.kharchapaani.ui.session.AccountSessionHolder
import com.vaibhav.kharchapaani.ui.session.AccountSessionState
import com.vaibhav.kharchapaani.ui.session.LedgerOpenFailedScreen
import com.vaibhav.kharchapaani.data.auth.AuthState
import com.vaibhav.kharchapaani.data.sync.AppVersionGate
import com.vaibhav.kharchapaani.data.sync.SyncPassStatus
import com.vaibhav.kharchapaani.ui.auth.AccountSheet
import com.vaibhav.kharchapaani.ui.auth.DeleteAccountSheet
import com.vaibhav.kharchapaani.ui.auth.NotificationOfferSheet
import com.vaibhav.kharchapaani.ui.auth.NotificationsSheet
import com.vaibhav.kharchapaani.domain.NotificationAccess
import com.vaibhav.kharchapaani.domain.NotificationMoment
import com.vaibhav.kharchapaani.domain.NotificationOffer
import com.vaibhav.kharchapaani.reminder.ReminderSchedule
import com.vaibhav.kharchapaani.ui.auth.LicencesSheet
import com.vaibhav.kharchapaani.ui.auth.ProfileState
import com.vaibhav.kharchapaani.ui.auth.ColourChoice
import com.vaibhav.kharchapaani.domain.Hues
import com.vaibhav.kharchapaani.ui.auth.AuthUiState
import com.vaibhav.kharchapaani.ui.auth.AuthViewModel
import com.vaibhav.kharchapaani.ui.auth.SignInScreen
import com.vaibhav.kharchapaani.ui.components.AddFriendSheet
import com.vaibhav.kharchapaani.ui.batch.BatchActions
import com.vaibhav.kharchapaani.ui.batch.BatchChoices
import com.vaibhav.kharchapaani.ui.batch.BatchSheet
import com.vaibhav.kharchapaani.ui.components.ConfirmBottomSheet
import com.vaibhav.kharchapaani.ui.components.CreateGroupSheet
import com.vaibhav.kharchapaani.ui.components.GroupDetailSheet
import com.vaibhav.kharchapaani.data.remote.SupabaseClientProvider
import com.vaibhav.kharchapaani.data.sync.SupabaseLedgerChanges
import com.vaibhav.kharchapaani.data.sync.SyncDoorbell
import com.vaibhav.kharchapaani.ui.groups.JoinGroupSheet
import com.vaibhav.kharchapaani.ui.itemsplit.ItemSplitActions
import com.vaibhav.kharchapaani.ui.itemsplit.ItemSplitSheet
import com.vaibhav.kharchapaani.ui.itemsplit.TableCandidate
import com.vaibhav.kharchapaani.ui.groups.ShareSplitPrompt
import com.vaibhav.kharchapaani.domain.GroupBalances
import com.vaibhav.kharchapaani.ui.groups.SharedGroupPanel
import com.vaibhav.kharchapaani.ui.groups.SharedGroupsController
import com.vaibhav.kharchapaani.ui.groups.SharedGroupsViewModel
import com.vaibhav.kharchapaani.ui.friends.FriendQrSheet
import com.vaibhav.kharchapaani.ui.friends.FriendsController
import com.vaibhav.kharchapaani.ui.friends.FriendsState
import com.vaibhav.kharchapaani.ui.components.IouSheet
import com.vaibhav.kharchapaani.ui.components.AiNoticeSheet
import com.vaibhav.kharchapaani.ui.components.PersonLedgerSheet
import com.vaibhav.kharchapaani.ui.components.EverythingBackupDialog
import com.vaibhav.kharchapaani.ui.components.EverythingBackupExportDialog
import com.vaibhav.kharchapaani.ui.components.RestoreBackupDialog
import com.vaibhav.kharchapaani.ui.components.SettleUpSheet
import com.vaibhav.kharchapaani.ui.components.SimplifyDebtsSheet
import com.vaibhav.kharchapaani.ui.components.StatementImportDialog
import com.vaibhav.kharchapaani.ui.components.StatementParsingLoadingDialog
import com.vaibhav.kharchapaani.ui.screens.HomeScreen
import com.vaibhav.kharchapaani.ui.screens.InsightsScreen
import com.vaibhav.kharchapaani.ui.screens.SplitsScreen
import com.vaibhav.kharchapaani.ui.theme.CharcoalBg
import com.vaibhav.kharchapaani.ui.theme.SplitFlowTheme
import com.vaibhav.kharchapaani.ui.viewmodel.MainViewModel
import com.vaibhav.kharchapaani.ui.viewmodel.Submit
import com.vaibhav.kharchapaani.reviews.ReviewAfterSettlement

import com.vaibhav.kharchapaani.updates.FlexibleUpdates

class MainActivity : ComponentActivity() {

    private val cloudAuthOwner: CloudAuthOwner by viewModels()
    private val sessionHolder: AccountSessionHolder by viewModels()

    // Share/widget intents wait here until the signed-in account's ledger is open.
    private var queuedIntent by mutableStateOf<Intent?>(null)

    private val privacy by lazy { PrivacyPrefs(this) }
    private val appLock by lazy { AppLockState(enabled = { privacy.appLock }, now = SystemClock::elapsedRealtime) }

    override fun onStart() {
        super.onStart()
        appLock.onStart()
    }

    override fun onStop() {
        super.onStop()
        // A rotation stops and starts the activity; that isn't leaving the app.
        if (!isChangingConfigurations) appLock.onStop()
    }

    // Read by the launch screen's keep-on-screen check, which runs outside composition.
    @Volatile private var gateIsLoading = true

    override fun onCreate(savedInstanceState: Bundle?) {
        // The launch screen stays up while the stored session and ledger open (usually a few
        // milliseconds), never longer than #77's grace period, so a signed-in person goes from the
        // brand mark straight to Home without a blank frame or a flash of the sign-in screen.
        val launchedAt = SystemClock.uptimeMillis()
        installSplashScreen().setKeepOnScreenCondition {
            gateIsLoading && SystemClock.uptimeMillis() - launchedAt < SPLASH_MAX_MILLIS
        }
        super.onCreate(savedInstanceState)
        // Hide financial details in Recents while allowing screenshots people deliberately share.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            setRecentsScreenshotEnabled(false)
        }
        applySystemBars()

        // On recreation (e.g. rotation) the launch intent was already handled; re-handling it
        // would parse the same shared screenshot twice.
        if (savedInstanceState == null) queuedIntent = intent
        // Every channel exists from the first launch, so each can be turned off in system settings
        // before its first notification, and the Notifications screen can read their state.
        NotificationHelper.createChannels(this)

        setContent {
            SplitFlowTheme {
                // Read the durable choice before obtaining AuthViewModel: local cold starts never
                // initialize auth merely to discover that this phone uses its own ledger.
                var choice by remember { mutableStateOf(LedgerMode(this@MainActivity).choice) }
                val sessionState by sessionHolder.state.collectAsStateWithLifecycle()
                val localSignIn by cloudAuthOwner.localSignIn.collectAsStateWithLifecycle()
                val useLocal: () -> Unit = {
                    try {
                        LedgerMode(this@MainActivity).useLocal()
                        choice = LedgerMode.Choice.LOCAL
                    } catch (_: Exception) {
                        Toast.makeText(this@MainActivity, R.string.guest_choice_failed, Toast.LENGTH_LONG).show()
                    }
                }
                val scope = rememberCoroutineScope()
                // Delete this phone's ledger and go back to sign-in (UX-01). The session ends first so the file is closed.
                val deleteLocalLedger: () -> Unit = {
                    scope.launch {
                        try {
                            val mode = LedgerMode(this@MainActivity)
                            val guest = mode.guestOrNull()
                            sessionHolder.onAccountChanged(null)
                            sessionHolder.awaitSessionClosingWork()
                            if (guest != null) GuestDeletion.wipeLocal(this@MainActivity, guest)
                            mode.discardGuest()
                            choice = LedgerMode.Choice.CLOUD
                        } catch (e: CancellationException) {
                            throw e
                        } catch (_: Exception) {
                            Toast.makeText(this@MainActivity, R.string.guest_delete_failed, Toast.LENGTH_LONG).show()
                        }
                    }
                }
                LaunchedEffect(choice) {
                    if (choice == LedgerMode.Choice.LOCAL) {
                        // Remove cloud account ViewModels before closing their HTTP client. The
                        // holder awaits their scope cleanup before opening the other Room file.
                        val previous = (sessionHolder.state.value as? AccountSessionState.Ready)?.session
                        if (previous != null && !previous.isLocal) sessionHolder.onAccountChanged(null)
                        if (localSignIn == LocalSignInState.Idle || localSignIn == LocalSignInState.Failed) cloudAuthOwner.clearAndClose()
                        sessionHolder.onLocalMode()
                    }
                }
                LaunchedEffect(localSignIn) {
                    if (localSignIn == LocalSignInState.Succeeded) {
                        // Only a completed explicit picker, with a matching live session, gets here.
                        try {
                            LedgerMode(this@MainActivity).useCloud()
                            choice = LedgerMode.Choice.CLOUD
                        } catch (_: Exception) {
                            cloudAuthOwner.clearAndClose()
                            Toast.makeText(this@MainActivity, R.string.guest_choice_failed, Toast.LENGTH_LONG).show()
                        }
                        cloudAuthOwner.consumeLocalSignInResult()
                    }
                }
                // Locked: nothing below is composed, so the launch screen must not wait for it.
                if (appLock.locked) SideEffect { gateIsLoading = false }
                AppLockGate(appLock) {
                if (choice == LedgerMode.Choice.LOCAL) {
                    val session = (sessionState as? AccountSessionState.Ready)?.session?.takeIf { it.isLocal }
                    SideEffect { gateIsLoading = session == null && sessionState !is AccountSessionState.Failed }
                    when {
                        session != null -> AccountScopedApp(
                            session = session,
                            authUiState = AuthUiState(authState = AuthState.SignedOut,
                                isSigningIn = localSignIn == LocalSignInState.SigningIn),
                            queuedIntent = queuedIntent,
                            onIntentHandled = { queuedIntent = null },
                            onSignInFromLocal = { cloudAuthOwner.signInFromLocal(this@MainActivity) },
                            onDeleteLocalLedger = deleteLocalLedger,
                            localSignInFailed = localSignIn == LocalSignInState.Failed,
                            onLocalSignInFailureShown = cloudAuthOwner::consumeLocalSignInResult,
                        )
                        sessionState is AccountSessionState.Failed -> LocalLedgerFailure(
                            isSigningIn = localSignIn == LocalSignInState.SigningIn,
                            signInFailed = localSignIn == LocalSignInState.Failed,
                            onRetry = sessionHolder::retryOpening,
                            onSignIn = { cloudAuthOwner.signInFromLocal(this@MainActivity) },
                        )
                        else -> LoadingBrandMark()
                    }
                } else {
                    CloudAccountGate(sessionState, useLocal)
                }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        queuedIntent = intent
    }

    @Composable
    private fun CloudAccountGate(sessionState: AccountSessionState, onUseLocal: () -> Unit) {
        val authViewModel = remember(cloudAuthOwner) { cloudAuthOwner.authViewModel() }
        val authUiState by authViewModel.uiState.collectAsStateWithLifecycle()
        val authState = authUiState.authState
        LaunchedEffect(authState) {
            // A late auth/profile emission cannot replace a ledger after a Local tap.
            if (LedgerMode(this@MainActivity).choice == LedgerMode.Choice.CLOUD) {
                when (authState) {
                    AuthState.SignedOut -> sessionHolder.onAccountChanged(null)
                    is AuthState.SignedIn -> authState.userId?.let(sessionHolder::onAccountChanged)
                    AuthState.Initializing -> Unit
                }
            }
        }
        val session = (sessionState as? AccountSessionState.Ready)?.session
            ?.takeIf { !it.isLocal && it.userId == (authState as? AuthState.SignedIn)?.userId }
        val gate = when (authState) {
            AuthState.Initializing -> AuthGate.Loading
            AuthState.SignedOut -> AuthGate.SignIn
            is AuthState.SignedIn -> when {
                session != null -> AuthGate.App
                sessionState is AccountSessionState.Failed -> AuthGate.LedgerFailed
                else -> AuthGate.Loading
            }
        }
        SideEffect { gateIsLoading = gate == AuthGate.Loading }
        Crossfade(targetState = gate, label = "AuthGate") { target ->
            when (target) {
                AuthGate.Loading -> LoadingBrandMark()
                AuthGate.SignIn -> SignInScreen(
                    isSigningIn = authUiState.isSigningIn,
                    failure = authUiState.signInFailure,
                    onSignInWithGoogle = { authViewModel.signInWithGoogle(this@MainActivity) },
                    onDismissFailure = authViewModel::dismissSignInFailure,
                    onUseLocal = onUseLocal,
                )
                AuthGate.LedgerFailed -> LedgerOpenFailedScreen(
                    onRetry = sessionHolder::retryOpening,
                    onSignOut = { authViewModel.signOut(this@MainActivity) },
                )
                AuthGate.App -> if (session != null) AccountScopedApp(
                    session = session,
                    authUiState = authUiState,
                    queuedIntent = queuedIntent,
                    onIntentHandled = { queuedIntent = null },
                    authViewModel = authViewModel,
                    onUseLocal = onUseLocal,
                )
            }
        }
    }

    @Composable
    private fun AccountScopedApp(
        session: AccountSession,
        authUiState: AuthUiState,
        queuedIntent: Intent?,
        onIntentHandled: () -> Unit,
        authViewModel: AuthViewModel? = null,
        onSignInFromLocal: () -> Unit = {},
        onUseLocal: () -> Unit = {},
        onDeleteLocalLedger: () -> Unit = {},
        localSignInFailed: Boolean = false,
        onLocalSignInFailureShown: () -> Unit = {},
    ) {
        // key(): saveable UI state (open sheets, tabs) must not carry over to another account.
        key(session.isLocal, session.userId) {
            CompositionLocalProvider(LocalViewModelStoreOwner provides session) {
                val viewModel: MainViewModel = viewModel(
                    factory = MainViewModel.factory(application, session.database, session.userId, isLocal = session.isLocal),
                )
                val sharedGroups: SharedGroupsViewModel = viewModel(
                    factory = SharedGroupsViewModel.factory(application, session.database, session.userId, isLocal = session.isLocal),
                )
                session.register(viewModel)
                session.register(sharedGroups)
                // App start and every return to the foreground: push anything queued, pull the rest.
                LifecycleStartEffect(viewModel) {
                    if (!session.isLocal) viewModel.requestSync()
                    onStopOrDispose { }
                }
                // While in the foreground, changes other people or devices make ring for a sync.
                val lifecycle = LocalLifecycleOwner.current.lifecycle
                LaunchedEffect(session.isLocal, session.userId, lifecycle) {
                    if (session.isLocal) return@LaunchedEffect
                    val supabase = SupabaseClientProvider.get(application)
                    launch { AppVersionGate.refreshQuietly(application, supabase) }
                    val changes = SupabaseLedgerChanges(supabase, session.userId)
                    lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                        SyncDoorbell(changes = changes::changes, ring = viewModel::requestSync).run()
                    }
                }
                LaunchedEffect(localSignInFailed, viewModel) {
                    if (localSignInFailed) {
                        viewModel.showMessage(getString(R.string.guest_signin_failed))
                        onLocalSignInFailureShown()
                    }
                }
                LaunchedEffect(viewModel, queuedIntent) {
                    if (queuedIntent != null) {
                        routeIntent(queuedIntent, viewModel, sharedGroups.controller, sharedGroups.friends, session.userId)
                        onIntentHandled()
                    }
                }
                val syncErrorFlow = remember(session.database) {
                    session.database.syncDao().observeMeta(SyncPassStatus.LAST_SYNC_ERROR)
                }
                val lastSyncError by syncErrorFlow.collectAsStateWithLifecycle(initialValue = null)
                // Your own colour, everywhere the app draws "you" (design item 11). Provided around
                // the whole app: the screens, the sheets and the dock all read it.
                val myColour = authUiState.hue?.let { MyColour(hueColour(it), Hues.hex(it)) } ?: LocalMyColour.current
                CompositionLocalProvider(LocalMyColour provides myColour) {
                SplitFlowApp(
                    viewModel = viewModel,
                    sharedGroups = sharedGroups.controller,
                    friends = sharedGroups.friends,
                    selfProfileId = session.userId,
                    authUiState = authUiState,
                    onRetryProfile = { authViewModel?.retryProfileLoad() },
                    onSaveProfile = { name, emoji -> authViewModel?.saveProfile(name, emoji) },
                    onSignOut = { removeData -> authViewModel?.signOut(this@MainActivity, removeData) },
                    onSaveHue = { hue, automatic -> authViewModel?.saveHue(hue, automatic) },
                    onDeleteAccount = { keepName -> authViewModel?.deleteAccount(this@MainActivity, keepName) },
                    onDismissDeleteAccountError = { authViewModel?.dismissDeleteAccountError() },
                    isLocal = session.isLocal,
                    onSignInFromLocal = onSignInFromLocal,
                    onUseLocal = onUseLocal,
                    onDeleteLocalLedger = onDeleteLocalLedger,
                    lastSyncError = lastSyncError,
                )
                }
                // The introduction, once. Not over an invite link or something shared to the app.
                val openedPlainly = remember { queuedIntent == null || queuedIntent.action == Intent.ACTION_MAIN }
                val settings = remember { AppSettings(this@MainActivity) }
                val tutorialSeen by remember(settings) { settings.tutorialSeen }.collectAsStateWithLifecycle(initialValue = true)
                val tutorialScope = rememberCoroutineScope()
                if (openedPlainly && !tutorialSeen) TutorialDialog(onDone = { tutorialScope.launch { settings.setTutorialSeen() } })
                var offerLock by remember {
                    mutableStateOf(!session.isLocal && !privacy.appLock && !privacy.appLockOffered &&
                        hasScreenLock(this@MainActivity))
                }
                // One question at a time: the lock offer waits for the introduction to finish.
                if (offerLock && tutorialSeen) AppLockOffer(
                    onTurnOn = {
                        privacy.appLock = true
                        privacy.appLockOffered = true
                        offerLock = false
                    },
                    onNotNow = {
                        privacy.appLockOffered = true
                        offerLock = false
                    },
                )
            }
        }
    }

    private fun routeIntent(intent: Intent, viewModel: MainViewModel, sharedGroups: SharedGroupsController, friends: FriendsController, userId: String) {
        // What counts from where is decided in IncomingIntents; this only acts on it.
        when (val route = IncomingIntents.route(intent)) {
            is IncomingIntents.Route.Friend -> {
                viewModel.setTab(1)
                friends.open(route.code)
            }
            is IncomingIntents.Route.Join -> {
                viewModel.setTab(1)
                sharedGroups.openJoin(route.link)
            }
            // A screenshot shared from GPay, Paytm or the gallery.
            is IncomingIntents.Route.SharedImage -> viewModel.handleSharedImageUri(this, route.uri)
            // A bank or UPI statement.
            is IncomingIntents.Route.SharedPdf -> viewModel.handleSharedPdfUri(this, route.uri)
            // An SMS, a WhatsApp payment message.
            is IncomingIntents.Route.SharedText -> {
                viewModel.setTab(0)
                viewModel.offerSharedText(route.text)
            }
            // The bar looks like Home's "What did you spend on?" line, so that is where it lands, with
            // the keyboard up: type "chai 40" and go. (It used to open the empty New entry form.)
            IncomingIntents.Route.QuickAdd -> {
                viewModel.setTab(0)
                viewModel.requestCaptureFocus()
            }
            IncomingIntents.Route.VoiceLog -> {
                viewModel.setTab(0)
                viewModel.requestVoiceCapture()
            }
            is IncomingIntents.Route.AnswerSettlement -> {
                viewModel.setTab(1)
                // Another account's notification (or one from before notifications said whose they
                // were) names a settlement in a different ledger: open Splits, not that id here.
                if (route.userId == userId) route.settlementId?.let(viewModel::openSettlementAnswer)
            }
            IncomingIntents.Route.ViewSplits -> viewModel.setTab(1)
            null -> {
                if (intent.action == Intent.ACTION_SEND &&
                    (intent.type?.startsWith("image/") == true || intent.type == "application/pdf")) {
                    viewModel.showMessage(getString(R.string.shell_copy_file_failed))
                }
            }
        }
    }
}

private enum class AuthGate { Loading, SignIn, LedgerFailed, App }

/** The launch screen's longest hold, matching #77's grace period for a session still refreshing. */
private const val SPLASH_MAX_MILLIS = 1_500L

@Composable
private fun LocalLedgerFailure(isSigningIn: Boolean, signInFailed: Boolean, onRetry: () -> Unit, onSignIn: () -> Unit) {
    Box(Modifier.fillMaxSize().background(CharcoalBg), contentAlignment = Alignment.Center) {
        Column(Modifier.widthIn(max = 480.dp).padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(stringResource(R.string.guest_open_failed))
            if (signInFailed) Text(stringResource(R.string.guest_signin_failed))
            Button(onClick = onRetry) { Text(stringResource(R.string.guest_retry_open)) }
            TextButton(onClick = onSignIn, enabled = !isSigningIn) {
                Text(stringResource(if (isSigningIn) R.string.guest_signing_in else R.string.guest_sign_in))
            }
        }
    }
}

/**
 * The launch screen's brand mark, where the launch screen leaves it, for the rare open that takes
 * longer than the launch screen waits. 288dp is the launch screen's own icon box.
 */
@Composable
private fun LoadingBrandMark() {
    Box(Modifier.fillMaxSize().background(CharcoalBg).testTag("loading_brand_mark"), contentAlignment = Alignment.Center) {
        Image(painterResource(R.drawable.ic_launcher_foreground), contentDescription = stringResource(R.string.app_name), modifier = Modifier.size(288.dp))
    }
}

@Composable
fun SplitFlowApp(
    viewModel: MainViewModel,
    sharedGroups: SharedGroupsController,
    selfProfileId: String,
    authUiState: AuthUiState,
    onRetryProfile: () -> Unit,
    onSaveProfile: (name: String, emoji: String?) -> Unit,
    onSignOut: (removeData: Boolean) -> Unit,
    onSaveHue: (hue: Int, automatic: Boolean) -> Unit = { _, _ -> },
    onDeleteAccount: (keepName: Boolean) -> Unit = {},
    onDismissDeleteAccountError: () -> Unit = {},
    isLocal: Boolean = false,
    onSignInFromLocal: () -> Unit = {},
    onUseLocal: () -> Unit = {},
    onDeleteLocalLedger: () -> Unit = {},
    lastSyncError: String? = null,
    /** Friends by QR. Absent in tests that don't exercise it. */
    friends: FriendsController? = null,
) {
    var isAccountSheetOpen by rememberSaveable { mutableStateOf(false) }
    var isDeleteAccountOpen by rememberSaveable { mutableStateOf(false) }
    var isSignOutOpen by rememberSaveable { mutableStateOf(false) }
    val askBeforeDiscarding by viewModel.askBeforeDiscarding.collectAsStateWithLifecycle()
    val instantMic by viewModel.instantMic.collectAsStateWithLifecycle()
    val shareBillPhotos by viewModel.shareBillPhotos.collectAsStateWithLifecycle()
    val aiEnabled by viewModel.aiEnabled.collectAsStateWithLifecycle()
    val upiPayee by viewModel.upiPayee.collectAsStateWithLifecycle()
    val categoryPrefs by viewModel.categoryPrefs.collectAsStateWithLifecycle()
    val isCategoriesOpen by viewModel.isCategoriesOpen.collectAsStateWithLifecycle()
    val isSubscriptionsOpen by viewModel.isSubscriptionsOpen.collectAsStateWithLifecycle()
    val isUpiOpen by viewModel.isUpiOpen.collectAsStateWithLifecycle()
    val restorePreview by viewModel.restorePreview.collectAsStateWithLifecycle()
    val fullBackupBusy by viewModel.fullBackupBusy.collectAsStateWithLifecycle()
    val fullBackupPreview by viewModel.fullBackupPreview.collectAsStateWithLifecycle()
    val fullBackupReadError by viewModel.fullBackupReadError.collectAsStateWithLifecycle()
    val fullBackupRecoveryPending by viewModel.fullBackupRecoveryPending.collectAsStateWithLifecycle()
    val fullBackupTargetEmpty by viewModel.fullBackupTargetEmpty.collectAsStateWithLifecycle()
    val fullBackupExportOpen by viewModel.fullBackupExportOpen.collectAsStateWithLifecycle()
    val fullBackupModalOpen = fullBackupBusy || fullBackupPreview != null || fullBackupReadError || fullBackupExportOpen
    LaunchedEffect(fullBackupBusy) {
        if (fullBackupBusy) {
            isAccountSheetOpen = false
            isDeleteAccountOpen = false
        }
    }
    val currentTab by viewModel.currentTab.collectAsStateWithLifecycle()
    // Back from Splits or Insights goes Home first, rather than closing the app; Back on Home leaves.
    // Sheets and dialogs are their own windows and still take Back before this does.
    BackHandler(enabled = currentTab != AppTab.Activity.ordinal) { viewModel.setTab(AppTab.Activity.ordinal) }
    val billPhotoIds by viewModel.billPhotoIds.collectAsStateWithLifecycle()
    val pendingItemSplit by viewModel.pendingItemSplit.collectAsStateWithLifecycle()
    val rawTransactions by viewModel.rawTransactions.collectAsStateWithLifecycle()
    val homeSnapshot by viewModel.homeSnapshot.collectAsStateWithLifecycle()
    val personBalances by viewModel.personBalances.collectAsStateWithLifecycle()
    val people by viewModel.people.collectAsStateWithLifecycle()

    // One colour per person (design item 11). Groupmates' chosen colours are what mine keeps clear
    // of; everyone on this phone is what a new friend's colour keeps clear of.
    val groupmateHues = remember(people) { people.filter { it.profileId != null }.mapNotNull { it.hue } }
    val myHue = authUiState.hue
    val phoneColours = remember(people, myHue) { people.map { it.avatarColor } + listOfNotNull(myHue?.let(Hues::hex)) }
    LaunchedEffect(myHue) { viewModel.fitColoursAround(myHue) }
    val colourClash = remember(people, myHue) {
        myHue?.let { mine -> people.firstOrNull { it.profileId != null && it.hue != null && Hues.distance(it.hue, mine) < Hues.MIN_GAP }?.name }
    }
    // Someone who never chose gets one, picked clear of their groupmates, once their profile loads.
    val profileLoaded = authUiState.profile is ProfileState.Loaded
    LaunchedEffect(profileLoaded, myHue == null, groupmateHues) {
        if (profileLoaded && myHue == null) Hues.firstPick(selfProfileId, groupmateHues)?.let { onSaveHue(it, true) }
    }
    val groups by viewModel.groups.collectAsStateWithLifecycle()
    val rawGroups by viewModel.rawGroups.collectAsStateWithLifecycle()
    val isParsing by viewModel.isParsing.collectAsStateWithLifecycle()
    val voiceCaptureRequested by viewModel.voiceCaptureRequested.collectAsStateWithLifecycle()
    val captureFocusRequested by viewModel.captureFocusRequested.collectAsStateWithLifecycle()
    val sharedText by viewModel.sharedText.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedFilter by viewModel.selectedFilter.collectAsStateWithLifecycle()
    // Several expenses read from one message, waiting to be checked and saved.
    val batchState by viewModel.batch.state.collectAsStateWithLifecycle()

    // Dialogs & Modals
    val isConfirmSheetOpen by viewModel.isConfirmSheetOpen.collectAsStateWithLifecycle()
    val selectedPersonForLedger by viewModel.selectedPersonForLedger.collectAsStateWithLifecycle()
    val isSettleUpOpen by viewModel.isSettleUpOpen.collectAsStateWithLifecycle()
    val askedAt by viewModel.askedAt.collectAsStateWithLifecycle()
    val isIouOpen by viewModel.isIouOpen.collectAsStateWithLifecycle()
    val isSimplifyDebtsOpen by viewModel.isSimplifyDebtsOpen.collectAsStateWithLifecycle()
    val simplifiedDebts by viewModel.simplifiedDebts.collectAsStateWithLifecycle()
    val settlementsAwaitingMe by viewModel.settlementsAwaitingMe.collectAsStateWithLifecycle()
    val settlementsAwaitingThem by viewModel.settlementsAwaitingThem.collectAsStateWithLifecycle()
    val answeringSettlement by viewModel.answeringSettlement.collectAsStateWithLifecycle()
    val isAddFriendOpen by viewModel.isAddFriendOpen.collectAsStateWithLifecycle()

    // Group Modals
    val isCreateGroupOpen by viewModel.isCreateGroupOpen.collectAsStateWithLifecycle()
    val createGroupShared by viewModel.createGroupShared.collectAsStateWithLifecycle()
    val splitGroupPrompt by viewModel.splitGroupPrompt.collectAsStateWithLifecycle()
    val selectedGroupForDetail by viewModel.selectedGroupForDetail.collectAsStateWithLifecycle()

    // AI Summary
    val aiAsksLeft by viewModel.aiAsksLeft.collectAsStateWithLifecycle()
    val tripReview by viewModel.tripReview.collectAsStateWithLifecycle()

    // Statement Import State
    val isImportStatementOpen by viewModel.isImportStatementOpen.collectAsStateWithLifecycle()
    val isParsingStatement by viewModel.isParsingStatement.collectAsStateWithLifecycle()
    val statementParseResult by viewModel.statementParseResult.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()

    val sharedGroupsState by sharedGroups.state.collectAsStateWithLifecycle()
    val friendsState = friends?.state?.collectAsStateWithLifecycle()?.value ?: FriendsState()

    val context = LocalContext.current

    // Notifications (plan N1): the app offers by itself, with its own explanation first, right
    // after something a notification would follow up on, at most twice and never on a first launch
    // before the person has seen the app. After that only the Notifications screen asks.
    val reminder by viewModel.reminder.collectAsStateWithLifecycle()
    val notificationPermissionAsks by viewModel.notificationPermissionAsks.collectAsStateWithLifecycle()
    val notificationOffersShown by viewModel.notificationOffersShown.collectAsStateWithLifecycle()
    val notificationPrefs by viewModel.notificationPrefs.collectAsStateWithLifecycle()
    val notificationMoment by viewModel.notificationMoment.collectAsStateWithLifecycle()
    var isNotificationsOpen by rememberSaveable { mutableStateOf(false) }
    val permission = Manifest.permission.POST_NOTIFICATIONS
    fun readAccess() = NotificationAccess.of(
        sdk = Build.VERSION.SDK_INT,
        enabledForApp = NotificationHelper.canNotify(context),
        granted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED,
        timesAsked = notificationPermissionAsks,
        shouldShowRationale = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            (context as? Activity)?.shouldShowRequestPermissionRationale(permission) == true,
    )
    var notificationAccess by remember { mutableStateOf(readAccess()) }
    LaunchedEffect(notificationPermissionAsks) { notificationAccess = readAccess() }
    val notificationsAllowed = notificationAccess == NotificationAccess.Allowed
    LifecycleResumeEffect(Unit) {
        // Back from the system's notification settings, or the permission dialog.
        notificationAccess = readAccess()
        onPauseOrDispose { }
    }
    val askForNotifications = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        notificationAccess = readAccess()
    }
    val hasOwnEntry = rawTransactions.any { it.transaction.isOwnedByMe }
    LaunchedEffect(hasOwnEntry, reminder.enabled, notificationOffersShown) {
        // Only as the first offer: once one has been shown, this moment has had its turn.
        if (hasOwnEntry && reminder.enabled && notificationOffersShown == 0) {
            viewModel.reachNotificationMoment(NotificationMoment.FirstOwnEntry)
        }
    }
    LaunchedEffect(sharedGroupsState.justJoined) {
        if (sharedGroupsState.justJoined) {
            viewModel.reachNotificationMoment(NotificationMoment.JoinedGroup)
            sharedGroups.clearJustJoined()
        }
    }
    val allowNotifications: () -> Unit = {
        if (readAccess() == NotificationAccess.CanAsk) {
            viewModel.recordNotificationPermissionAsk()
            askForNotifications.launch(permission)
        } else {
            // Declined for good, or turned off in system settings: only the settings page can fix it.
            val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            } else {
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
            }
            // A phone without a settings screen for it: nothing more to offer from here.
            try {
                context.startActivity(intent)
            } catch (e: ActivityNotFoundException) {
                viewModel.showMessage(context.getString(R.string.shell_copy_notifications))
            }
        }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    val messageScope = rememberCoroutineScope()
    // Shown from a separate scope: clearing the message changes these keys, which would cancel a
    // snackbar shown from inside the effect the moment it appeared.
    LaunchedEffect(statusMessage) {
        statusMessage?.let {
            messageScope.launch { snackbarHostState.showSnackbar(it) }
            viewModel.clearStatusMessage()
        }
    }
    val undoPrompt by viewModel.undoPrompt.collectAsStateWithLifecycle()
    LaunchedEffect(undoPrompt) {
        val prompt = undoPrompt ?: return@LaunchedEffect
        viewModel.clearUndoPrompt()
        // A second delete replaces the first's snackbar, which commits the first.
        snackbarHostState.currentSnackbarData?.dismiss()
        messageScope.launch {
            var undone = false
            try {
                undone = snackbarHostState.showSnackbar(
                    message = prompt.message,
                    actionLabel = context.getString(R.string.shell_copy_undo),
                    duration = SnackbarDuration.Long,
                ) == SnackbarResult.ActionPerformed
            } finally {
                // Also when the snackbar is cut short (the screen goes away): the swipe meant delete.
                if (undone) viewModel.undoDelete(prompt.txId) else viewModel.commitDelete(prompt.txId)
            }
        }
    }
    LaunchedEffect(sharedGroupsState.message) {
        sharedGroupsState.message?.let {
            messageScope.launch { snackbarHostState.showSnackbar(it) }
            sharedGroups.clearMessage()
        }
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(viewModel, lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            viewModel.shareIntents.collect { intent ->
                try {
                    context.startActivity(intent)
                } catch (e: ActivityNotFoundException) {
                    Log.w("MainActivity", "No app available to handle share chooser", e)
                    viewModel.showMessage(context.getString(R.string.shell_copy_file_failed))
                }
            }
        }
    }
    val syncStatus by viewModel.syncStatus.collectAsStateWithLifecycle()

    val hazeState = rememberHazeState()
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CharcoalBg)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(hazeState)
                .statusBarsPadding()
                // Sideways between tabs, only where nothing on screen wanted the drag (see TabSwipe).
                .tabSwipe(current = currentTab, count = AppTab.entries.size, onSelect = { viewModel.setTab(it) })
        ) {
            // On tablets and unfolded phones, full-width rows and figures are hard to read.
            AnimatedContent(
                modifier = Modifier.align(Alignment.TopCenter).widthIn(max = 640.dp),
                targetState = currentTab,
                transitionSpec = { KpMotion.tabTransition(forward = targetState > initialState) },
                label = "MainTabs"
            ) { targetTab ->
                when (targetTab) {
                    0 -> {
                        val home = homeSnapshot
                        val budgetLines by viewModel.budgetLines.collectAsStateWithLifecycle()
                        if (home == null) LoadingBrandMark() else HomeScreen(
                            budgetAlert = budgetLines.firstOrNull { it.level != BudgetLine.Level.Fine },
                            onOpenBudgetAlert = {
                                viewModel.setInsightsMonth(java.time.YearMonth.now())
                                viewModel.setTab(AppTab.Insights.ordinal)
                            },
                            activity = home.activity,
                            billPhotoIds = billPhotoIds,
                            people = home.people,
                            totalNetOwed = home.totalNetOwed,
                            monthlyAnalytics = home.monthlyAnalytics,
                            isParsing = isParsing,
                            searchQuery = searchQuery,
                            selectedFilter = selectedFilter,
                            onSearchChange = { viewModel.setSearchQuery(it) },
                            onFilterChange = { viewModel.setSelectedFilter(it) },
                            onParseText = { viewModel.parseInputText(it) },
                            onParseImage = { viewModel.parseReceiptImage(it) },
                            onParsePdf = { bytes, name -> viewModel.parseBankOrUpiStatement(bytes, name) },
                            onEditTransaction = { viewModel.openEditTransaction(it) },
                            onDeleteTransaction = { viewModel.deleteTransaction(it) },
                            onRetractSettlement = { viewModel.retractSettlement(it) },
                            onAnswerSettlement = { viewModel.openSettlementAnswer(it) },
                            onOpenIouDialog = { viewModel.openIouDialog() },
                            onOpenSimplifyDebts = { viewModel.openSimplifyDebts() },
                            accountAvatar = authUiState.accountAvatar,
                            startVoiceCapture = voiceCaptureRequested,
                            aiEnabled = viewModel.aiAvailable && aiEnabled,
                            focusCapture = captureFocusRequested,
                            onCaptureFocused = viewModel::onCaptureFocused,
                            sharedText = sharedText,
                            onSharedTextShown = viewModel::onSharedTextShown,
                            onParseAudio = viewModel::parseVoiceAudio,
                            friendNames = viewModel::friendNames,
                            voiceToAiAllowed = { viewModel.voiceToAiAllowed },
                            syncStatus = syncStatus,
                            onShowMessage = viewModel::showMessage,
                            onAiOff = viewModel::showAiOffNudge,
                            guardAi = viewModel::guardAiRead,
                            onVoiceCaptureStarted = viewModel::onVoiceCaptureStarted,
                            onOpenAccount = { if (!fullBackupModalOpen) isAccountSheetOpen = true },
                            onRequestSync = { viewModel.requestSync() }, localOnly = viewModel.isLocalLedger,
                            pendingItemSplit = pendingItemSplit,
                            onResumeItemSplit = { viewModel.resumeItemSplit(authUiState.displayName) },
                            onDiscardItemSplit = viewModel::discardPendingItemSplit,
                        )
                    }

                    1 -> SplitsScreen(
                        accountAvatar = authUiState.accountAvatar,
                        onOpenAccount = { if (!fullBackupModalOpen) isAccountSheetOpen = true },
                        syncStatus = syncStatus,
                        personBalances = personBalances,
                        groups = groups,
                        onOpenAddFriend = { viewModel.openAddFriend() },
                        onDeleteFriend = { viewModel.deleteFriend(it) },
                        onOpenCreateGroup = { viewModel.openCreateGroup() },
                        onJoinGroup = { sharedGroups.openJoin() },
                        onSelectGroup = { viewModel.selectGroupForDetail(it) },
                        onDeleteGroup = { viewModel.deleteGroup(it) },
                        onOpenSimplifyDebts = { viewModel.openSimplifyDebts() },
                        onOpenIouDialog = { viewModel.openIouDialog() },
                        onSettleUp = { viewModel.openSettleUp(it) },
                        onViewHistory = { viewModel.openPersonLedger(it) },
                        awaitingMe = settlementsAwaitingMe,
                        awaitingThem = settlementsAwaitingThem,
                        onAnswerSettlement = { viewModel.openSettlementAnswer(it) },
                        onWithdrawSettlement = { viewModel.retractSettlement(it) },
                        askedAt = askedAt,
                        onRequestSync = { viewModel.requestSync() }, localOnly = viewModel.isLocalLedger,
                    )

                    2 -> {
                        val insightsAnalytics by viewModel.insightsAnalytics.collectAsStateWithLifecycle()
                        val insightsMonth by viewModel.insightsMonth.collectAsStateWithLifecycle()
                        val earliestInsightsMonth by viewModel.earliestInsightsMonth.collectAsStateWithLifecycle()
                        val askBoard by viewModel.askBoard.collectAsStateWithLifecycle()
                        InsightsScreen(
                            budgets = viewModel.budgetLines.collectAsStateWithLifecycle().value,
                            accountAvatar = authUiState.accountAvatar,
                            onOpenAccount = { if (!fullBackupModalOpen) isAccountSheetOpen = true },
                            syncStatus = syncStatus,
                            analytics = insightsAnalytics,
                            transactions = rawTransactions,
                            people = people,
                            askBoard = askBoard,
                            onAsk = { viewModel.askInsights(it) },
                            aiAsksLeft = aiAsksLeft,
                            aiAvailable = viewModel.aiAvailable && aiEnabled,
                            onExport = { viewModel.openExport() },
                            onEditTransaction = { viewModel.openEditTransaction(it) },
                            month = insightsMonth,
                            earliestMonth = earliestInsightsMonth,
                            onMonthChange = { viewModel.setInsightsMonth(it) },
                        )
                    }
                }
            }
        }
        // Only the dock samples the content: sheets and dialogs are other windows (see LocalHazeState).
        CompositionLocalProvider(LocalHazeState provides hazeState) {
            com.vaibhav.kharchapaani.ui.components.MoneyConfirmationHaptics(viewModel.moneyConfirmations)
            ReviewAfterSettlement(
                moments = viewModel.reviewMoments,
                enabled = !fullBackupBusy && !fullBackupExportOpen && fullBackupPreview == null && !fullBackupReadError &&
                    !isConfirmSheetOpen && batchState == null && !isSettleUpOpen && !isIouOpen && !isImportStatementOpen &&
                    !isParsingStatement && !isParsing && !isCreateGroupOpen && !isAddFriendOpen &&
                    !isAccountSheetOpen && !isDeleteAccountOpen && !authUiState.isDeletingAccount &&
                    answeringSettlement == null && splitGroupPrompt == null && snackbarHostState.currentSnackbarData == null,
            )
            FlexibleUpdates(
                enabled = !fullBackupBusy && !fullBackupExportOpen && fullBackupPreview == null && !fullBackupReadError &&
                    !isConfirmSheetOpen && batchState == null && !isSettleUpOpen && !isIouOpen && !isImportStatementOpen &&
                    !isParsingStatement && !isParsing && !isCreateGroupOpen && !isAddFriendOpen &&
                    !isAccountSheetOpen && !isDeleteAccountOpen && !authUiState.isDeletingAccount &&
                    answeringSettlement == null && splitGroupPrompt == null &&
                    snackbarHostState.currentSnackbarData == null,
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = snackbarClearance()),
            )
            KpSnackbarHost(
                state = snackbarHostState,
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = snackbarClearance()),
            )
            KpDock(
                currentTab = AppTab.entries[currentTab],
                onSelectTab = { viewModel.setTab(it.ordinal) },
                onAdd = { viewModel.openManualAdd("expense") },
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
    }

    // OpenDocument rather than GetContent: it returns a URI that survives the process being
    // rebuilt, and a backup is exactly the thing someone picks from Drive or Files rather than
    // from a gallery.
    val pickBackup = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            isAccountSheetOpen = false
            viewModel.importLocalBackup(context, uri)
        }
    }
    RestoreBackupDialog(backup = restorePreview, onRestore = viewModel::confirmRestore, onDismiss = viewModel::dismissRestore)
    val createEverythingBackup = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri == null) viewModel.dismissEverythingExport()
        else viewModel.exportEverything(context, uri)
    }

    var isLicencesOpen by rememberSaveable { mutableStateOf(false) }
    if (isAccountSheetOpen) {
        AccountSheet(
            colour = ColourChoice(taken = groupmateHues, clashWith = colourClash),
            onSaveHue = { onSaveHue(it, false) },
            state = authUiState,
            syncStatus = syncStatus,
            lastSyncError = lastSyncError,
            askBeforeDiscarding = askBeforeDiscarding,
            aiEnabled = aiEnabled,
            onAiEnabledChange = viewModel::setAiEnabled,
            isLocal = isLocal,
            onSignInFromLocal = { if (!fullBackupModalOpen) onSignInFromLocal() },
            onUseLocal = { if (!fullBackupModalOpen) onUseLocal() },
            onDeleteLocalLedger = { if (!fullBackupModalOpen) onDeleteLocalLedger() },
            upiId = upiPayee?.upiId,
            onOpenUpi = {
                isAccountSheetOpen = false
                viewModel.openUpi()
            },
            onOpenCategories = {
                isAccountSheetOpen = false
                viewModel.openCategories()
            },
            onOpenBudgets = {
                isAccountSheetOpen = false
                viewModel.openBudgets()
            },
            onOpenSubscriptions = {
                isAccountSheetOpen = false
                viewModel.openSubscriptions()
            },
            onSaveProfile = onSaveProfile,
            onAskBeforeDiscardingChange = viewModel::setAskBeforeDiscarding,
            instantMic = instantMic,
            onInstantMicChange = viewModel::setInstantMic,
            shareBillPhotos = shareBillPhotos,
            onShareBillPhotosChange = viewModel::setShareBillPhotos,
            onOpenExport = {
                isAccountSheetOpen = false
                viewModel.openExport()
            },
            onBackUp = {
                if (!fullBackupBusy && !authUiState.isSigningIn && !authUiState.isDeletingAccount) {
                    isAccountSheetOpen = false
                    viewModel.openEverythingExport()
                }
            },
            onRestore = {
                if (!fullBackupBusy && !authUiState.isSigningIn && !authUiState.isDeletingAccount) {
                    try {
                        pickBackup.launch(arrayOf("application/json", "text/plain", "*/*"))
                    } catch (_: ActivityNotFoundException) {
                        viewModel.showMessage(context.getString(R.string.full_backup_ui_picker_unavailable))
                    } catch (_: SecurityException) {
                        viewModel.showMessage(context.getString(R.string.full_backup_ui_picker_unavailable))
                    }
                }
            },
            onRetryFailedSync = viewModel::retryFailedSync,
            onRetryProfile = onRetryProfile,
            onSignOut = {
                if (!fullBackupModalOpen) {
                    isAccountSheetOpen = false
                    isSignOutOpen = true
                }
            },
            onDeleteAccount = {
                if (!fullBackupModalOpen) {
                    isAccountSheetOpen = false
                    isDeleteAccountOpen = true
                }
            },
            onDismiss = { isAccountSheetOpen = false },
            reminder = reminder,
            notificationsAllowed = notificationsAllowed,
            onOpenNotifications = {
                isAccountSheetOpen = false
                isNotificationsOpen = true
            },
            onOpenLicences = {
                isAccountSheetOpen = false
                isLicencesOpen = true
            },
            onNoApp = viewModel::showMessage,
        )
    }
    LicencesSheet(isOpen = isLicencesOpen, onDismiss = { isLicencesOpen = false })

    NotificationsSheet(
        isOpen = isNotificationsOpen,
        access = notificationAccess,
        prefs = notificationPrefs,
        reminder = reminder,
        onTurnOn = allowNotifications,
        onPaymentsToConfirmChange = viewModel::setPaymentsToConfirm,
        onQuietHoursChange = viewModel::setQuietHours,
        onReminderEnabledChange = viewModel::setReminderEnabled,
        onReminderTimeChange = viewModel::setReminderTime,
        onDismiss = { isNotificationsOpen = false },
    )

    // The app's own offer, at most twice and only while Android would still ask (N1).
    val offerMoment = notificationMoment
    if (offerMoment != null) {
        if (NotificationOffer.shouldOffer(notificationAccess, notificationOffersShown)) {
            NotificationOfferSheet(
                moment = offerMoment,
                reminderTime = ReminderSchedule.label(reminder.minuteOfDay, android.text.format.DateFormat.is24HourFormat(context)),
                onTurnOn = {
                    viewModel.notificationOfferShown()
                    allowNotifications()
                },
                onNotNow = viewModel::notificationOfferShown,
            )
        } else {
            LaunchedEffect(offerMoment) { viewModel.clearNotificationMoment() }
        }
    }

    com.vaibhav.kharchapaani.ui.auth.SignOutDialog(
        isOpen = isSignOutOpen,
        unsyncedChanges = syncStatus.unsyncedChanges,
        onSignOut = { removeData ->
            isSignOutOpen = false
            onSignOut(removeData)
        },
        onDismiss = { isSignOutOpen = false },
    )

    DeleteAccountSheet(
        isOpen = isDeleteAccountOpen,
        unsyncedChanges = syncStatus.unsyncedChanges,
        isDeleting = authUiState.isDeletingAccount,
        error = authUiState.deleteAccountError,
        onSyncNow = viewModel::requestSync,
        onDelete = { if (!fullBackupModalOpen) onDeleteAccount(it) },
        onDismiss = {
            isDeleteAccountOpen = false
            onDismissDeleteAccountError()
        },
    )

    SettlementAnswerSheet(
        item = answeringSettlement,
        onConfirm = { viewModel.answerSettlement(confirm = true) },
        onReject = { note -> viewModel.answerSettlement(confirm = false, note = note) },
        onDismiss = { viewModel.dismissSettlementAnswer() },
    )

    // Confirm & Edit Bottom Sheet
    // Bill photos: the system camera writes into cache/camera through the FileProvider, and the
    // photo picker hands back a picture. Only the Camera action requires permission.
    var cameraFile by rememberSaveable { mutableStateOf<String?>(null) }
    val takeBillPhoto = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { taken ->
        val file = cameraFile?.let(::File) ?: return@rememberLauncherForActivityResult
        cameraFile = null
        if (taken) viewModel.attachBillPhoto(context, Uri.fromFile(file)) { file.delete() } else file.delete()
    }
    val pickBillPhoto = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) viewModel.attachBillPhoto(context, uri)
    }
    val launchBillCamera = rememberCameraAccess(
        onGranted = {
            val file = File(File(context.cacheDir, "camera").apply { mkdirs() }, "${UUID.randomUUID()}.jpg")
            cameraFile = file.path
            try {
                takeBillPhoto.launch(FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file))
            } catch (e: ActivityNotFoundException) {
                cameraFile = null
                viewModel.showMessage(context.getString(R.string.shell_copy_camera_missing))
            }
        },
        onDenied = { viewModel.showMessage(context.getString(R.string.bill_photo_camera_denied)) },
    )
    val addBillPhoto: (BillPhotoSource) -> Unit = { source ->
        when (source) {
            BillPhotoSource.Camera -> launchBillCamera()
            BillPhotoSource.Gallery -> {
                try {
                    pickBillPhoto.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                } catch (e: ActivityNotFoundException) {
                    viewModel.showMessage(context.getString(R.string.shell_copy_file_failed))
                }
            }
        }
    }

    val batchGroups by viewModel.groups.collectAsStateWithLifecycle()
    val batchActions = remember(viewModel) {
        BatchActions(
            onChange = viewModel.batch::change,
            onRemove = { viewModel.batch.remove(it) },
            onAddFriend = viewModel::addBatchFriend,
            onSave = viewModel::saveBatch,
            onDismiss = viewModel::dismissBatch,
            onSaveIntent = viewModel.batch::hold,
        )
    }
    BatchSheet(
        state = batchState,
        choices = BatchChoices(
            people = people,
            groups = rawGroups.filterNot { it.isShared && it.isArchived },
            members = batchGroups.associate { details -> details.group.id to details.members.map { it.id }.toSet() },
            categoriesFor = { Categories.categoriesFor(it, categoryPrefs) },
            paymentMethods = Categories.paymentMethods(categoryPrefs),
        ),
        actions = batchActions,
        isSaving = Submit.SaveEntry in viewModel.submitting.collectAsStateWithLifecycle().value,
    )

    val itemSplitState by viewModel.itemSplit.state.collectAsStateWithLifecycle()
    if (isConfirmSheetOpen || itemSplitState.isOpen) {
        val shares by viewModel.shares.collectAsStateWithLifecycle()
        if (isConfirmSheetOpen) {
            val editingTxId by viewModel.editingTransactionId.collectAsStateWithLifecycle()
            val editingAddedBy by viewModel.editingAddedBy.collectAsStateWithLifecycle()
            val txType by viewModel.type.collectAsStateWithLifecycle()
            val txAmount by viewModel.amount.collectAsStateWithLifecycle()
            val txMerchant by viewModel.merchant.collectAsStateWithLifecycle()
            val txCategory by viewModel.category.collectAsStateWithLifecycle()
            val txPaymentMethod by viewModel.paymentMethod.collectAsStateWithLifecycle()
            val txNote by viewModel.note.collectAsStateWithLifecycle()
            val txDate by viewModel.date.collectAsStateWithLifecycle()
            val txGroupId by viewModel.groupId.collectAsStateWithLifecycle()
            val isSplit by viewModel.isSplit.collectAsStateWithLifecycle()
            val splitMode by viewModel.splitMode.collectAsStateWithLifecycle()
            val paidByPersonId by viewModel.paidByPersonId.collectAsStateWithLifecycle()
            val splitLocked by viewModel.splitLocked.collectAsStateWithLifecycle()
            val parseNotice by viewModel.parseNotice.collectAsStateWithLifecycle()
            val billPhoto by viewModel.billPhoto.collectAsStateWithLifecycle()
            val submitting by viewModel.submitting.collectAsStateWithLifecycle()
            val isImprovingWithAi by viewModel.isImprovingWithAi.collectAsStateWithLifecycle()
            val updatedByAi by viewModel.updatedByAi.collectAsStateWithLifecycle()
            ConfirmBottomSheet(
                isOpen = isConfirmSheetOpen,
                isParsing = isParsing,
                notice = parseNotice,
                type = txType,
                amount = txAmount,
                merchant = txMerchant,
                category = txCategory,
                paymentMethod = txPaymentMethod,
                note = txNote,
                date = txDate,
                groupId = txGroupId,
                // Archived shared groups are read-only (decision 4), so they can't be picked for new expenses.
                availableGroups = rawGroups.filterNot { it.isShared && it.isArchived },
                isSplit = isSplit,
                splitMode = splitMode,
                paidByPersonId = paidByPersonId,
                shares = shares,
                isEditing = editingTxId != null,
                addedBy = editingAddedBy,
                splitLocked = splitLocked,
                onTypeChange = { viewModel.updateType(it) },
                onAmountChange = { viewModel.updateAmount(it) },
                onMerchantChange = { viewModel.updateMerchant(it) },
                onCategoryChange = { viewModel.updateCategory(it) },
                onPaymentMethodChange = { viewModel.updatePaymentMethod(it) },
                onNoteChange = { viewModel.updateNote(it) },
                onDateChange = { viewModel.updateDate(it) },
                onGroupIdChange = { viewModel.updateGroupId(it) },
                onIsSplitChange = { viewModel.setIsSplit(it) },
                onSplitModeChange = { viewModel.setSplitMode(it) },
                onPaidByPersonIdChange = { viewModel.setPaidByPersonId(it) },
                onTogglePersonShare = { viewModel.togglePersonShare(it) },
                onExactAmountChange = { id, amt -> viewModel.updateExactShareAmount(id, amt) },
                onPercentageChange = { id, pct -> viewModel.updateSharePercentage(id, pct) },
                onOpenAddFriend = { viewModel.openAddFriend() },
                onSave = { viewModel.saveCurrentTransaction() },
                onDismiss = { viewModel.dismissConfirmSheet() },
                hasUnsavedInput = { askBeforeDiscarding && viewModel.hasUnsavedEntry() },
                categories = Categories.categoriesFor(txType, categoryPrefs),
                paymentMethods = Categories.paymentMethods(categoryPrefs),
                billPhoto = billPhoto,
                onAddBillPhoto = addBillPhoto,
                onRemoveBillPhoto = viewModel::removeBillPhoto,
                onLoadBillPhoto = viewModel::loadCloudBillPhoto,
                isSaving = Submit.SaveEntry in submitting,
                isImprovingWithAi = isImprovingWithAi,
                updatedByAi = updatedByAi,
                onSaveIntent = viewModel::holdDraftForSave,
                // Not on a groupmate's expense: its split is theirs to change.
                onSplitByItems = if (editingAddedBy == null) ({ viewModel.openItemSplit(authUiState.displayName) }) else null,
                // Your own expense can be deleted from its edit sheet; the Undo line follows (UX-06).
                onDelete = editingTxId?.takeIf { editingAddedBy == null }?.let { id ->
                    {
                        viewModel.dismissConfirmSheet()
                        viewModel.deleteTransaction(id)
                    }
                },
            )
        }

        if (itemSplitState.isOpen) {
            // Split by items, over the entry it belongs to (docs/designs/split-by-items.md).
            val itemSplitActions = remember(viewModel) {
                ItemSplitActions(
                    onDismiss = viewModel.itemSplit::close,
                    onSetActive = viewModel.itemSplit::setActive,
                    onAddPerson = viewModel.itemSplit::addPerson,
                    onRemovePerson = viewModel.itemSplit::removePerson,
                    onToggle = viewModel.itemSplit::toggle,
                    onSetWeight = viewModel.itemSplit::setWeight,
                    onSaveItem = viewModel.itemSplit::saveItem,
                    onRemoveItem = viewModel.itemSplit::removeItem,
                    onReadItems = viewModel.itemSplit::readItems,
                    onShare = viewModel.itemSplit::share,
                    onStopSharing = viewModel.itemSplit::stopSharing,
                    onSendLink = viewModel::sendItemSplitLink,
                    onUse = viewModel::useItemSplit,
                    onCancelRead = viewModel.itemSplit::cancelRead,
                )
            }
            ItemSplitSheet(
                state = itemSplitState,
                // Whoever could be in this entry's split: a shared group's members and guests, or everyone.
                candidates = shares.filter { it.personId != -1L }.map { TableCandidate(it.personId, it.personName) },
                actions = itemSplitActions,
            )
        }
    }

    val isExportOpen by viewModel.isExportOpen.collectAsStateWithLifecycle()
    if (isExportOpen) {
        val insightsMonth by viewModel.insightsMonth.collectAsStateWithLifecycle()
        val earliestInsightsMonth by viewModel.earliestInsightsMonth.collectAsStateWithLifecycle()
        ExportSheet(
            isOpen = isExportOpen,
            transactions = rawTransactions,
            initialMonth = insightsMonth,
            earliestMonth = earliestInsightsMonth,
            onExport = { viewModel.exportCsv(it) },
            onDismiss = { viewModel.closeExport() },
        )
    }

    // Settle up
    if (isSettleUpOpen) {
        val settleUpPerson by viewModel.settleUpPerson.collectAsStateWithLifecycle()
        val settleUpHisaab by viewModel.settleUpHisaab.collectAsStateWithLifecycle()
        val currentPersonBalance = settleUpPerson?.let { p ->
            personBalances.find { it.person.id == p.id }
        }
        SettleUpSheet(
            isOpen = isSettleUpOpen,
            person = settleUpPerson,
            suggestedAmount = currentPersonBalance?.netBalance ?: 0.0,
            groupOptions = remember(settleUpPerson, people, groups) {
                viewModel.groupOptionsFor(listOfNotNull(settleUpPerson?.id))
            },
            onCreateGroup = { viewModel.openCreateSharedGroup() },
            onConfirm = { fromId, toId, amt, note, groupId ->
                viewModel.recordSettlementPayment(fromId, toId, amt, note, groupId)
            },
            onDismiss = { viewModel.dismissSettleUp() },
            upiPayee = upiPayee,
            hisaab = settleUpHisaab,
            onAsk = { amount, message -> settleUpPerson?.let { viewModel.askToPay(it, amount, message) } },
        )
    }

    if (isSubscriptionsOpen) {
        val subscriptions by viewModel.subscriptions.collectAsStateWithLifecycle()
        SubscriptionsSheet(
            isOpen = isSubscriptionsOpen,
            subscriptions = subscriptions,
            prefs = categoryPrefs,
            onAdd = { new, chargeFromStart -> viewModel.addSubscription(new, chargeFromStart) },
            onCancel = { viewModel.cancelSubscription(it) },
            onDelete = { viewModel.deleteSubscription(it) },
            onDismiss = { viewModel.closeSubscriptions() },
        )
    }

    if (viewModel.isBudgetsOpen.collectAsStateWithLifecycle().value) {
        BudgetsSheet(
            isOpen = true,
            categories = Categories.expenseCategories(categoryPrefs),
            budgets = viewModel.budgets.collectAsStateWithLifecycle().value,
            lastMonth = viewModel.lastMonthSpend.collectAsStateWithLifecycle().value,
            onSet = viewModel::setBudget,
            onDismiss = viewModel::closeBudgets,
        )
    }

    CategoriesSheet(
        isOpen = isCategoriesOpen,
        prefs = categoryPrefs,
        onChange = { viewModel.updateCategoryPrefs(it) },
        onDismiss = { viewModel.closeCategories() },
    )

    UpiSheet(
        isOpen = isUpiOpen,
        saved = upiPayee,
        defaultName = authUiState.displayName.orEmpty(),
        onSave = { viewModel.saveUpi(it) },
        onRemove = { viewModel.saveUpi(null) },
        onDismiss = { viewModel.closeUpi() },
    )

    // IOU
    IouSheet(
        isOpen = isIouOpen,
        people = people,
        groupOptionsFor = remember(people, groups) { { personId -> viewModel.groupOptionsFor(listOf(personId)) } },
        onCreateGroup = { viewModel.openCreateSharedGroup() },
        onConfirm = { fromId, toId, amt, note, groupId ->
            viewModel.recordIou(fromId, toId, amt, note, groupId)
        },
        onDismiss = { viewModel.dismissIouDialog() },
        upiPayee = upiPayee,
    )

    // Simplify Debts Dialog
    SimplifyDebtsSheet(
        isOpen = isSimplifyDebtsOpen,
        simplifiedDebts = simplifiedDebts,
        onDismiss = { viewModel.dismissSimplifyDebts() },
        onSettle = { personId ->
            people.firstOrNull { it.id == personId }?.let { person ->
                viewModel.dismissSimplifyDebts()
                viewModel.openSettleUp(person)
            }
        },
    )

    // New group
    CreateGroupSheet(
        isOpen = isCreateGroupOpen,
        allPeople = people,
        initialShared = createGroupShared,
        onSaveGroup = { name, desc, emoji, color, memberIds, shared ->
            viewModel.createNewGroup(name, desc, emoji, color, memberIds, shared)
        },
        onDismiss = { viewModel.dismissCreateGroup() }
    )

    // Edit a local group (UX-19)
    val editingGroup by viewModel.editingGroup.collectAsStateWithLifecycle()
    CreateGroupSheet(
        isOpen = editingGroup != null,
        allPeople = people,
        editing = editingGroup,
        onSaveGroup = { name, desc, emoji, _, memberIds, _ ->
            viewModel.saveEditedGroup(name, desc, emoji, memberIds)
        },
        onDismiss = { viewModel.dismissEditGroup() },
    )

    // Group Detail Sheet
    GroupDetailSheet(
        groupDetails = selectedGroupForDetail,
        people = people,
        onAddExpense = { groupId ->
            viewModel.openManualAddForGroup(groupId)
        },
        onEditTransaction = { viewModel.openEditTransaction(it) },
        onSettleUpWith = { personId ->
            people.firstOrNull { it.id == personId }?.let { person ->
                viewModel.dismissGroupDetail()
                viewModel.openSettleUp(person)
            }
        },
        onExportGroup = { groupId -> viewModel.exportGroupCsv(groupId) },
        onAskTripReview = { groupId -> viewModel.askTripReview(groupId) },
        onEditGroup = { groupId -> viewModel.openEditGroup(groupId) },
        tripReview = tripReview,
        aiAsksLeft = aiAsksLeft,
        aiAvailable = viewModel.aiAvailable && aiEnabled,
        onDismiss = {
            sharedGroups.dismissInvite()
            viewModel.dismissGroupDetail()
        },
        sharedGroupPanel = { details ->
            val group = details.group
            LaunchedEffect(group.id, group.isArchived, group.syncState, group.createdByProfileId) {
                sharedGroups.checkMemberRemoval(group)
            }
            val allowMemberRemoval = sharedGroupsState.removableGroupId == group.id
            val outstandingMembers = remember(allowMemberRemoval, details.transactions, details.settlements) {
                if (allowMemberRemoval) GroupBalances.netPositions(details.transactions, details.settlements).keys
                else emptySet()
            }
            // Me is person id -1 in every ledger. What I am owed or owe here, shown before leaving.
            val myBalance = remember(details.transactions, details.settlements) {
                GroupBalances.netPositions(details.transactions, details.settlements)[-1L] ?: 0.0
            }
            SharedGroupPanel(
                group = group,
                members = details.members,
                isCreator = group.createdByProfileId == selfProfileId,
                invite = sharedGroupsState.invite?.takeIf { it.groupId == group.id },
                isLeaving = sharedGroupsState.leavingGroupId == group.id,
                unsyncedChanges = details.unsyncedChanges,
                onSyncNow = { viewModel.requestSync() },
                onCreateInvite = { sharedGroups.createInvite(group) },
                onShareInvite = { link -> shareInviteLink(context, group.name, link) },
                onRevokeInvite = { sharedGroups.revokeInvite() },
                onResetInvite = { sharedGroups.resetInvite(group) },
                addableFriends = friendsState.friends.filter { friend -> details.members.none { it.profileId == friend.profileId } },
                onLoadFriends = { friends?.refresh() },
                onAddFriendToGroup = friends?.let { c -> { c.addToGroup(group.remoteId, it) } },
                friendsMessage = friendsState.message.takeIf { !friendsState.isOpen },
                onSetArchived = { sharedGroups.setArchived(group, it) },
                onLeave = { sharedGroups.leaveGroup(group) { viewModel.dismissGroupDetail() } },
                onRemoveMember = if (allowMemberRemoval) ({ profileId -> sharedGroups.removeMember(group, profileId) }) else null,
                isRemovingMember = sharedGroupsState.isRemovingMember,
                outstandingMembers = outstandingMembers,
                myBalance = myBalance,
            )
        },
    )

    ShareSplitPrompt(
        options = splitGroupPrompt,
        onShareIn = viewModel::shareSplitInGroup,
        onCreateGroup = viewModel::createGroupFromSplitPrompt,
        onKeepLocal = viewModel::saveSplitOnThisPhone,
        onDismiss = viewModel::dismissSplitGroupPrompt,
    )

    JoinGroupSheet(
        state = sharedGroupsState.join,
        onInputChange = sharedGroups::onJoinInputChange,
        onJoin = sharedGroups::confirmJoin,
        onDismiss = sharedGroups::dismissJoin,
        onInviteQrScanned = sharedGroups::onInviteQrScanned,
    )

    // Person Ledger Sheet
    if (selectedPersonForLedger != null) {
        val person = selectedPersonForLedger!!
        val ledgerFlow = remember(person.id, viewModel) { viewModel.getPersonLedgerFlow(person.id) }
        val ledgerItems by ledgerFlow.collectAsStateWithLifecycle(initialValue = null)
        PersonLedgerSheet(
            person = person,
            ledgerItems = ledgerItems,
            onSettleUp = {
                viewModel.closePersonLedger()
                viewModel.openSettleUp(it)
            },
            onDismiss = { viewModel.closePersonLedger() },
            onOpenExpense = viewModel::openExpenseFromLedger,
        )
    }

    // Add friend
    AddFriendSheet(
        isOpen = isAddFriendOpen,
        onAdd = { name, colorHex ->
            viewModel.addNewFriend(name, colorHex)
        },
        onDismiss = { viewModel.dismissAddFriend() },
        takenColours = phoneColours,
        onUseQr = friends?.let {
            {
                viewModel.dismissAddFriend()
                it.open()
            }
        },
    )

    if (friends != null) {
        FriendQrSheet(
            state = friendsState,
            onScanned = friends::onScanned,
            onConfirmPending = friends::confirmPending,
            onShare = { link -> shareFriendLink(context, link) },
            onRemove = friends::remove,
            onDismiss = friends::dismiss,
        )
    }

    // Once, before the first thing goes to Gemini (plan T1.10).
    val isAiNoticeOpen by viewModel.isAiNoticeOpen.collectAsStateWithLifecycle()
    if (isAiNoticeOpen) AiNoticeSheet(onGotIt = viewModel::acceptAiNotice, onTypeMyself = viewModel::declineAiNotice)
    val aiOffNudge by viewModel.aiOffNudge.collectAsStateWithLifecycle()
    aiOffNudge?.let { feature ->
        com.vaibhav.kharchapaani.ui.components.AiOffNudgeSheet(
            feature = feature,
            onTurnOn = viewModel::turnOnAiFromNudge,
            onKeepOff = viewModel::keepAiOffFromNudge,
        )
    }

    // Bank & UPI Statement Parsing Loading Overlay
    if (isParsingStatement) {
        StatementParsingLoadingDialog(
            onCancel = { viewModel.dismissStatementImportDialog() }
        )
    }

    // Bank & UPI Statement Import Dialog
    if (statementParseResult != null) {
        StatementImportDialog(
            parseResult = statementParseResult!!,
            onConfirmImport = { items ->
                viewModel.confirmImportStatementTransactions(items)
            },
            onDismiss = {
                viewModel.dismissStatementImportDialog()
            },
            prefs = categoryPrefs,
        )
    }
    // Last windows in the shell: recovery and file operations block every underlying sheet.
    EverythingBackupDialog(
        backup = fullBackupPreview,
        isLocal = isLocal,
        isEmptyLedger = fullBackupTargetEmpty,
        isWorking = fullBackupBusy && !fullBackupExportOpen,
        hasReadError = fullBackupReadError,
        recoveryPending = fullBackupRecoveryPending,
        onDiscard = viewModel::discardEverythingRestore,
        onRestore = viewModel::confirmEverythingRestore,
        onDismiss = viewModel::dismissEverythingRestore,
    )
    EverythingBackupExportDialog(
        visible = fullBackupExportOpen,
        isWorking = fullBackupBusy,
        onExport = {
            if (!fullBackupBusy) {
                try {
                    createEverythingBackup.launch("kharcha-paani-everything-${java.time.LocalDate.now()}.json")
                } catch (_: ActivityNotFoundException) {
                    viewModel.dismissEverythingExport()
                    viewModel.showMessage(context.getString(R.string.full_backup_ui_picker_unavailable))
                } catch (_: SecurityException) {
                    viewModel.dismissEverythingExport()
                    viewModel.showMessage(context.getString(R.string.full_backup_ui_picker_unavailable))
                }
            }
        },
        onDismiss = viewModel::dismissEverythingExport,
    )
}

internal fun shareInviteLink(context: Context, groupName: String, link: String) =
    shareText(context, context.getString(R.string.shell_copy_invite, groupName, link))

private fun shareFriendLink(context: Context, link: String) =
    shareText(context, context.getString(R.string.friend_qr_share_text, link))

private fun shareText(context: Context, text: String) {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    // The system chooser is nearly always there, but not on every stripped-down ROM.
    try {
        context.startActivity(Intent.createChooser(send, context.getString(R.string.shell_copy_share_invite)))
    } catch (e: ActivityNotFoundException) {
        Log.w("MainActivity", "No app to share the invite with", e)
    }
}
