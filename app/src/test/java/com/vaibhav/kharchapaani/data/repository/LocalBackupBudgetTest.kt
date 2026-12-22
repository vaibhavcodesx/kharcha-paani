package com.vaibhav.kharchapaani.data.repository

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.vaibhav.kharchapaani.data.db.AppDatabase
import com.vaibhav.kharchapaani.data.db.entity.BudgetEntity
import com.vaibhav.kharchapaani.domain.BackupReadResult
import com.vaibhav.kharchapaani.domain.LocalBackup
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Budgets are phone-only, so the backup file is their only way to a new phone. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LocalBackupBudgetTest {
    private fun newDb() = Room.inMemoryDatabaseBuilder(
        ApplicationProvider.getApplicationContext(), AppDatabase::class.java,
    ).allowMainThreadQueries().build()

    private val source = newDb()
    private val target = newDb()

    @After fun close() {
        source.close()
        target.close()
    }

    @Test fun `budgets come back, and one already set on the phone is kept`() = runBlocking {
        source.budgetDao().put(BudgetEntity("Food", 4000.0, 10))
        source.budgetDao().put(BudgetEntity(BudgetEntity.TOTAL, 12000.0, 11))
        target.budgetDao().put(BudgetEntity("Food", 2500.0, 20))

        val exported = LocalBackupRepository(source).collect("test")
        val decoded = LocalBackup.decode(ApplicationProvider.getApplicationContext(), LocalBackup.encode(exported)) as BackupReadResult.Ok
        val report = LocalBackupRepository(target).restore(decoded.backup)

        assertEquals(
            listOf("Food" to 2500.0, BudgetEntity.TOTAL to 12000.0),
            target.budgetDao().getAllDirect().map { it.category to it.amount },
        )
        assertEquals(1, report.budgetsAdded)
        assertEquals(1, report.budgetsSkipped)
    }
}
