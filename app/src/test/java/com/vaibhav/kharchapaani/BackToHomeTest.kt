package com.vaibhav.kharchapaani

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.work.Configuration
import androidx.work.testing.SynchronousExecutor
import androidx.work.testing.WorkManagerTestInitHelper
import com.vaibhav.kharchapaani.data.auth.AuthState
import com.vaibhav.kharchapaani.data.db.AppDatabase
import com.vaibhav.kharchapaani.ui.auth.AuthUiState
import com.vaibhav.kharchapaani.ui.groups.SharedGroupsViewModel
import com.vaibhav.kharchapaani.ui.shell.AppTab
import com.vaibhav.kharchapaani.ui.theme.SplitFlowTheme
import com.vaibhav.kharchapaani.ui.viewmodel.MainViewModel
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job

/** Back on Splits or Insights goes Home; it used to close the app from any tab. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BackToHomeTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val application = ApplicationProvider.getApplicationContext<Application>()
    private val userId = "11111111-2222-3333-4444-555555555555"
    private lateinit var db: AppDatabase
    private lateinit var viewModel: MainViewModel
    private lateinit var sharedGroups: SharedGroupsViewModel
    // Both ViewModels are owned here, as an Activity would own them, so they're stopped before Room
    // closes: an app-shell query still running after db.close() failed this test at random.
    private val store = ViewModelStore()

    @Before
    fun setUp() {
        WorkManagerTestInitHelper.initializeTestWorkManager(
            application,
            Configuration.Builder().setExecutor(SynchronousExecutor()).build(),
        )
        db = Room.inMemoryDatabaseBuilder(application, AppDatabase::class.java).allowMainThreadQueries().build()
        viewModel = MainViewModel(application, db, userId)
        store.put("main", viewModel)
        sharedGroups = SharedGroupsViewModel(application, db, userId)
        store.put("shared", sharedGroups)
        compose.setContent {
            SplitFlowTheme {
                SplitFlowApp(
                    viewModel = viewModel,
                    sharedGroups = sharedGroups.controller,
                    friends = sharedGroups.friends,
                    selfProfileId = userId,
                    authUiState = AuthUiState(authState = AuthState.SignedIn(userId = userId, email = "test@example.com", isRefreshPending = false)),
                    onRetryProfile = {},
                    onSaveProfile = { _, _ -> },
                    onSignOut = {},
                )
            }
        }
    }

    @After
    fun tearDown() {
        if (::viewModel.isInitialized || ::sharedGroups.isInitialized) {
            val jobs = listOfNotNull(
                if (::viewModel.isInitialized) viewModel.viewModelScope.coroutineContext[Job] else null,
                if (::sharedGroups.isInitialized) sharedGroups.viewModelScope.coroutineContext[Job] else null,
            )
            store.clear()
            // The ViewModel's jobs finish on the real main looper here: keep it turning, don't block it.
            val deadline = System.currentTimeMillis() + 10_000
            while (jobs.any { !it.isCompleted } && System.currentTimeMillis() < deadline) ShadowLooper.idleMainLooper()
            check(jobs.all { it.isCompleted }) { "the ViewModels' jobs didn't finish" }
        }
        if (::db.isInitialized) db.close()
    }

    private fun pressBack() {
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()
    }

    @Test
    fun `Back on Insights goes Home instead of leaving`() {
        compose.onNodeWithTag("tab_insights").performClick()
        compose.waitForIdle()
        assertEquals(AppTab.Insights.ordinal, viewModel.currentTab.value)

        pressBack()

        assertEquals(AppTab.Activity.ordinal, viewModel.currentTab.value)
        assertFalse("the app is still open", compose.activity.isFinishing)
    }

    @Test
    fun `Back on Home leaves, as it always did`() {
        pressBack()

        assertTrue(compose.activity.isFinishing)
    }
}
