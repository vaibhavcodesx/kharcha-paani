package com.vaibhav.kharchapaani.data.repository

import android.app.Application
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.vaibhav.kharchapaani.data.db.AppDatabase
import com.vaibhav.kharchapaani.data.db.entity.PersonEntity
import com.vaibhav.kharchapaani.domain.BatchEntry
import com.vaibhav.kharchapaani.domain.BatchProblem
import com.vaibhav.kharchapaani.domain.EntryBatch
import com.vaibhav.kharchapaani.domain.MultiExpenseParser
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** From one spoken message to the balances it leaves behind, on a real database. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SaveSeveralEntriesTest {

    private val db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Application>(), AppDatabase::class.java)
        .allowMainThreadQueries()
        .build()
    private var changes = 0
    private val repository = LedgerRepository(db, onLocalTransactionChange = { changes++ })

    private val aryan = PersonEntity(id = 1, name = "Aryan", avatarColor = "#70C1FF")
    private val meena = PersonEntity(id = 2, name = "Meena", avatarColor = "#70C1FF")
    private val people = listOf(aryan, meena)

    @After
    fun close() = db.close()

    private fun cards(text: String): List<BatchEntry> = EntryBatch.cards(
        MultiExpenseParser.parse(text, people.map { it.name }),
        people, groups = emptyList(), members = emptyMap(),
        categoryFor = { _, raw -> raw }, paymentFor = { it.ifBlank { "Cash" } },
    )

    @Test
    fun `the owner's example leaves the right balances`() = runBlocking {
        people.forEach { db.personDao().insertPerson(it) }
        val cards = cards(
            "I went with Aryan and Meena to this restaurant. Aryan paid ₹500. " +
                "Then we went back to the hostel in an auto, and I paid ₹60",
        )
        cards.forEach { assertNull(EntryBatch.problem(it, people, emptyList(), emptyMap())) }

        repository.saveEntries(cards.map { EntryBatch.toSave(it, people, emptyList()) })

        val balances = repository.personBalances.first().associate { it.person.name to it.netBalance }
        // Aryan paid 500 for three (my 166.66 is owed to him) and owes me 20 of the auto.
        assertEquals(-146.66, balances.getValue("Aryan"), 0.001)
        // Meena owes me 20 of the auto; her dinner share is between her and Aryan.
        assertEquals(20.0, balances.getValue("Meena"), 0.001)
        assertEquals("one change notice for the whole message", 1, changes)
        assertEquals(2, db.transactionDao().getAllTransactionsDirect().size)
    }

    @Test
    fun `a friend who paid for me alone is a split I owe`() = runBlocking {
        people.forEach { db.personDao().insertPerson(it) }
        val card = cards("Aryan ne ₹250 ki dawai kharidi").single()

        repository.saveEntries(listOf(EntryBatch.toSave(card, people, emptyList())))

        assertEquals(-250.0, repository.personBalances.first().single { it.person.id == 1L }.netBalance, 0.001)
    }

    @Test
    fun `a card with no payer or amount says so`() {
        val card = cards("chai 40").single()

        assertEquals(BatchProblem.Payer, EntryBatch.problem(card.copy(payerId = null), people, emptyList(), emptyMap()))
        assertEquals(BatchProblem.Amount, EntryBatch.problem(card.copy(amount = ""), people, emptyList(), emptyMap()))
        assertEquals(BatchProblem.People, EntryBatch.problem(card.copy(participantIds = emptySet()), people, emptyList(), emptyMap()))
    }

    @Test
    fun `an unknown name is reported, not guessed`() {
        val card = cards("dinner 900 split with Rohit").single()

        assertEquals(listOf("Rohit"), card.unknownNames)
    }
}
