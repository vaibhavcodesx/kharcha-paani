package com.vaibhav.kharchapaani.data.db

import android.content.Context
import androidx.room.testing.MigrationTestHelper
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.UUID

/** v11 (budgets) adds one table. Additive: what's already on the phone is untouched. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Migration10To11Test {

    @get:Rule
    val helper = MigrationTestHelper(InstrumentationRegistry.getInstrumentation(), AppDatabase::class.java)

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val dbName = "migration-10-11-${UUID.randomUUID()}.db"

    @After
    fun tearDown() {
        context.deleteDatabase(dbName)
    }

    @Test
    fun `expenses stay as they were, and a budget can be saved`() {
        helper.createDatabase(dbName, 10).use { db ->
            db.execSQL(
                "INSERT INTO transactions (id, type, amount, category, merchant, paymentMethod, date, note, isSplit, groupId, createdAt, remoteId, updatedAt, syncState) " +
                    "VALUES (7, 'expense', 2340.0, 'Groceries', 'DMart', 'UPI', 1000, '', 0, NULL, 1000, 'r-7', 1000, 'PENDING')"
            )
        }

        helper.runMigrationsAndValidate(dbName, 11, true, MIGRATION_10_11).use { db ->
            db.query("SELECT merchant, amount FROM transactions WHERE id = 7").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals("DMart", c.getString(0))
                assertEquals(2340.0, c.getDouble(1), 0.001)
            }
            db.execSQL("INSERT INTO budgets (category, amount, updatedAt) VALUES ('Groceries', 4000.0, 1100)")
            db.query("SELECT amount FROM budgets WHERE category = 'Groceries'").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals(4000.0, c.getDouble(0), 0.001)
            }
        }
    }
}
