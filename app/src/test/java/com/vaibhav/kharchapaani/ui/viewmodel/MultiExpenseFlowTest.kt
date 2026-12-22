package com.vaibhav.kharchapaani.ui.viewmodel

import android.app.Application
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewModelScope
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.work.Configuration
import androidx.work.testing.SynchronousExecutor
import androidx.work.testing.WorkManagerTestInitHelper
import com.vaibhav.kharchapaani.data.db.AppDatabase
import com.vaibhav.kharchapaani.data.db.entity.PersonEntity
import com.vaibhav.kharchapaani.data.repository.GeminiRepository
import com.vaibhav.kharchapaani.data.settings.AppSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/**
 * One message with two expenses in it: the list opens on the phone's reading, the AI's reading
 * replaces it, and Save writes both. Real Room database and real MainViewModel throughout; only the
 * network is faked, and held back until the test lets it go.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MultiExpenseFlowTest {

    private val application = ApplicationProvider.getApplicationContext<Application>()
    private val userId = "11111111-2222-3333-4444-555555555555"
    private lateinit var db: AppDatabase
    private lateinit var viewModel: MainViewModel
    private val store = ViewModelStore()
    private val screen = CoroutineScope(Dispatchers.Unconfined + Job())
    private var mainInstalled = false

    private val aiMayAnswer = CountDownLatch(1)

    private val answer = """{"entries":[
        {"type":"expense","amount":500,"merchant":"Hotel","category":"Food","paymentMethod":"UPI","date":"","payer":"Aryan","splitWith":["Aryan","Meena"],"note":"Aryan paid 500"},
        {"type":"expense","amount":50,"merchant":"Hostel auto","category":"Travel","paymentMethod":"UPI","date":"","payer":"me","splitWith":["Aryan","Meena"],"note":"I paid 50"}
    ]}"""

    private val client = OkHttpClient.Builder().addInterceptor { chain ->
        aiMayAnswer.await(10, TimeUnit.SECONDS)
        val text = org.json.JSONObject.quote(answer)
        Response.Builder()
            .request(chain.request())
            .protocol(Protocol.HTTP_1_1)
            .code(200)
            .message("OK")
            .body("""{"candidates":[{"finishReason":"STOP","content":{"parts":[{"text":$text}]}}]}""".toResponseBody("application/json".toMediaType()))
            .build()
    }.build()

    private val gemini = GeminiRepository(
        client = client,
        endpoint = { model -> "https://example.invalid/v1beta/models/$model:generateContent" },
        accessToken = { "test-token" },
        configured = true,
    )

    private val said = "I went with Aryan and Meena to this restaurant. Aryan paid ₹500. " +
        "Then we went back to the hostel in an auto, and I paid ₹50"

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        mainInstalled = true
        WorkManagerTestInitHelper.initializeTestWorkManager(application, Configuration.Builder().setExecutor(SynchronousExecutor()).build())
        runBlocking { AppSettings(application).setAiNoticeAccepted(false) }
        db = Room.inMemoryDatabaseBuilder(application, AppDatabase::class.java).allowMainThreadQueries().build()
        runBlocking {
            db.personDao().insertPerson(PersonEntity(id = 1, name = "Aryan", avatarColor = "#70C1FF"))
            db.personDao().insertPerson(PersonEntity(id = 2, name = "Meena", avatarColor = "#70C1FF"))
        }
        viewModel = MainViewModel(application, db, userId, geminiRepo = gemini)
        store.put("main", viewModel)
        screen.launch { viewModel.people.collect {} }
        screen.launch { viewModel.groups.collect {} }
        screen.launch { viewModel.rawGroups.collect {} }
        runBlocking { until { viewModel.people.value.size == 2 } }
    }

    @After
    fun tearDown(): Unit = runBlocking {
        aiMayAnswer.countDown()
        screen.cancel()
        if (::viewModel.isInitialized) {
            val job = viewModel.viewModelScope.coroutineContext[Job]!!
            store.clear()
            withTimeout(10_000) { job.join() }
        }
        if (::db.isInitialized) db.close()
        if (mainInstalled) Dispatchers.resetMain()
    }

    private suspend fun until(condition: () -> Boolean) = withTimeout(10_000) { while (!condition()) delay(20) }

    private fun cards() = viewModel.batch.state.value!!.cards

    private fun read() {
        viewModel.parseInputText(said)
        viewModel.acceptAiNotice()
    }

    @Test
    fun `the list opens on the phone's reading, takes the AI's, and Save writes both`() = runBlocking {
        read()

        // Before the AI has answered: two cards already, and no single-entry sheet.
        assertFalse(viewModel.isConfirmSheetOpen.value)
        assertEquals(listOf("500", "50"), cards().map { it.amount })
        assertEquals(listOf(1L, -1L), cards().map { it.payerId })
        assertEquals(listOf(setOf(-1L, 1L, 2L), setOf(-1L, 1L, 2L)), cards().map { it.participantIds })

        aiMayAnswer.countDown()
        until { viewModel.batch.state.value?.improving == false }
        assertEquals(listOf("Hotel", "Hostel auto"), cards().map { it.title })

        viewModel.saveBatch()
        until { viewModel.batch.state.value == null }

        val rows = db.transactionDao().getAllTransactionsDirect().sortedByDescending { it.amount }
        assertEquals(listOf(500.0, 50.0), rows.map { it.amount })
        assertEquals(listOf(true, true), rows.map { it.isSplit })
        assertEquals(550.0, db.splitDao().getAllSplitSharesDirect().sumOf { it.shareAmount }, 0.001)
    }

    @Test
    fun `saving past a budget says so`() = runBlocking {
        db.budgetDao().put(com.vaibhav.kharchapaani.data.db.entity.BudgetEntity("Food", 150.0))
        read()
        aiMayAnswer.countDown()
        until { viewModel.batch.state.value?.improving == false }

        viewModel.saveBatch() // my share of the meal is a third of 500
        until { viewModel.statusMessage.value?.contains("budget") == true }

        // 166.66 or .67 is mine, depending on who gets the spare paisa.
        val said = viewModel.statusMessage.value!!
        assertTrue(said, said.startsWith("Food is over its budget by ₹16.6"))
    }

    @Test
    fun `a line in a friend's history opens that expense`() = runBlocking {
        read()
        aiMayAnswer.countDown()
        until { viewModel.batch.state.value?.improving == false }
        viewModel.saveBatch()
        until { viewModel.batch.state.value == null }
        val line = viewModel.getPersonLedgerFlow(1).first().first { it.title == "Hotel" }

        viewModel.openExpenseFromLedger(line.transactionId!!)
        until { viewModel.isConfirmSheetOpen.value }

        assertEquals("Hotel", viewModel.merchant.value)
    }

    @Test
    fun `a card they changed is not overwritten when the AI answers late`() = runBlocking {
        read()
        viewModel.batch.change(cards()[0].copy(amount = "520"))

        aiMayAnswer.countDown()
        until { viewModel.batch.state.value?.improving == false }

        assertEquals(listOf("520", "50"), cards().map { it.amount })
    }

    @Test
    fun `with words as you speak on, audio is not sent to the AI`() = runBlocking {
        read() // accepts the AI notice, so only the mic setting is left to stop it
        aiMayAnswer.countDown()
        viewModel.dismissBatch()
        until { viewModel.voiceToAiAllowed }

        viewModel.setInstantMic(true)
        until { viewModel.instantMic.value }

        assertFalse(viewModel.voiceToAiAllowed)
        viewModel.setInstantMic(false)
        until { viewModel.voiceToAiAllowed }
    }

    @Test
    fun `closing the list saves nothing and a late answer doesn't reopen it`() = runBlocking {
        read()
        viewModel.dismissBatch()
        aiMayAnswer.countDown()
        delay(250)

        assertNull(viewModel.batch.state.value)
        assertFalse(viewModel.isConfirmSheetOpen.value)
        assertEquals(0, db.transactionDao().getAllTransactionsDirect().size)
    }
}
