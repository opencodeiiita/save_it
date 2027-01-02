package com.phi.nance.data.local

import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.sqlite.execSQL
import androidx.test.platform.app.InstrumentationRegistry
import com.phi.nance.data.local.entity.BudgetEntity
import com.phi.nance.domain.model.Budget
import com.phi.nance.domain.model.Category
import com.phi.nance.domain.model.Money
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.util.Calendar
import java.util.TimeZone

/**
 * Upgrades a real version 4 database (built from the exported `schemas/.../4.json`) and checks
 * nothing already in it is lost.
 */
@RunWith(RobolectricTestRunner::class)
class MigrationTest {

    private val dbName = "migration-test.db"
    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @get:Rule
    val helper = MigrationTestHelper(
        instrumentation = InstrumentationRegistry.getInstrumentation(),
        file = context.getDatabasePath(dbName),
        driver = AndroidSQLiteDriver(),
        databaseClass = AppDatabase::class
    )

    /** A version 4 database with one transaction, one account and one friend in it. */
    private fun createVersion4Database() {
        helper.createDatabase(4).use { db ->
            db.execSQL(
                "INSERT INTO transactions (id, amount, title, category, note, timestamp, type, recurrence, accountId) " +
                    "VALUES (1, 120.5, 'pizza', 'food', 'friday', 1765000000000, 'EXPENSE', 'MONTHLY', 2)"
            )
            db.execSQL("INSERT INTO accounts (id, name, colorIndex, initialBalance) VALUES (2, 'Wallet', 3, 500.0)")
            db.execSQL(
                "INSERT INTO friends (id, name, amountOwed, note, createdAt, settled) " +
                    "VALUES (3, 'Ravi', 250.0, 'lunch', 1765000000000, 0)"
            )
        }
    }

    /** Runs the app's migrations up to 5 and checks the result matches Room's version 5 schema. */
    private fun migrateToVersion5(): SQLiteConnection =
        helper.runMigrationsAndValidate(5, ALL_MIGRATIONS.toList())

    /** Creates a version 5 database with data in all existing tables including budgets. */
    private fun createVersion5Database() {
        helper.createDatabase(5).use { db ->
            db.execSQL(
                "INSERT INTO transactions (id, amount, title, category, note, timestamp, type, recurrence, accountId) " +
                    "VALUES (1, 120.5, 'pizza', 'food', 'friday', 1765000000000, 'EXPENSE', 'MONTHLY', 2)"
            )
            db.execSQL("INSERT INTO accounts (id, name, colorIndex, initialBalance) VALUES (2, 'Wallet', 3, 500.0)")
            db.execSQL(
                "INSERT INTO friends (id, name, amountOwed, note, createdAt, settled) " +
                    "VALUES (3, 'Ravi', 250.0, 'lunch', 1765000000000, 0)"
            )
            db.execSQL("INSERT INTO budgets (id, amountMinor, year, month, category) VALUES (4, 500000, 2026, 12, 'food')")
        }
    }

    /** Runs the app's migrations up to 6 and checks the result matches Room's version 6 schema. */
    private fun migrateToVersion6(): SQLiteConnection =
        helper.runMigrationsAndValidate(6, ALL_MIGRATIONS.toList())

    /** Creates a version 6 database with existing recurring and non-recurring transactions. */
    private fun createVersion6Database() {
        helper.createDatabase(6).use { db ->
            db.execSQL(
                "INSERT INTO transactions (id, amount, title, category, note, timestamp, type, recurrence, accountId) " +
                    "VALUES (1, 1200.0, 'Rent', 'bills', 'legacy monthly', 1767225600000, 'EXPENSE', 'MONTHLY', 2)"
            )
            db.execSQL(
                "INSERT INTO transactions (id, amount, title, category, note, timestamp, type, recurrence, accountId) " +
                    "VALUES (2, 50.0, 'Coffee', 'food', 'one-off', 1767312000000, 'EXPENSE', 'NONE', 2)"
            )
            db.execSQL(
                "INSERT INTO transactions (id, amount, title, category, note, timestamp, type, recurrence, accountId) " +
                    "VALUES (3, 300.0, 'Gym', 'health', 'legacy weekly', 1767225600000, 'EXPENSE', 'WEEKLY', 2)"
            )
            db.execSQL("INSERT INTO accounts (id, name, colorIndex, initialBalance) VALUES (2, 'Wallet', 3, 500.0)")
            db.execSQL(
                "INSERT INTO friends (id, name, amountOwed, note, createdAt, settled) " +
                    "VALUES (3, 'Ravi', 250.0, 'lunch', 1765000000000, 0)"
            )
            db.execSQL("INSERT INTO budgets (id, amountMinor, year, month, category) VALUES (4, 500000, 2026, 12, 'food')")
            db.execSQL(
                "INSERT INTO savings_goals (id, name, targetAmountMinor, createdAt, targetDate) " +
                    "VALUES (5, 'Laptop', 5000000, 1765000000000, NULL)"
            )
            db.execSQL(
                "INSERT INTO savings_contributions (id, goalId, amountMinor, timestamp, note) " +
                    "VALUES (6, 5, 500000, 1765000100000, 'Deposit')"
            )
        }
    }

    /** Runs the app's migrations up to 7 and checks the result matches Room's version 7 schema. */
    private fun migrateToVersion7(): SQLiteConnection =
        helper.runMigrationsAndValidate(7, ALL_MIGRATIONS.toList())

    @Test
    fun `4 to 5 keeps every existing row exactly as it was`() {
        createVersion4Database()

        migrateToVersion5().use { db ->
            db.prepare("SELECT id, amount, title, category, note, timestamp, type, recurrence, accountId FROM transactions").use { row ->
                assertTrue(row.step())
                assertEquals(1L, row.getLong(0))
                assertEquals(120.5, row.getDouble(1), 0.0)
                assertEquals("pizza", row.getText(2))
                assertEquals("food", row.getText(3))
                assertEquals("friday", row.getText(4))
                assertEquals(1765000000000L, row.getLong(5))
                assertEquals("EXPENSE", row.getText(6))
                assertEquals("MONTHLY", row.getText(7))
                assertEquals(2L, row.getLong(8))
                assertFalse(row.step())
            }
            db.prepare("SELECT id, name, colorIndex, initialBalance FROM accounts").use { row ->
                assertTrue(row.step())
                assertEquals(2L, row.getLong(0))
                assertEquals("Wallet", row.getText(1))
                assertEquals(3L, row.getLong(2))
                assertEquals(500.0, row.getDouble(3), 0.0)
                assertFalse(row.step())
            }
            db.prepare("SELECT id, name, amountOwed, note, createdAt, settled FROM friends").use { row ->
                assertTrue(row.step())
                assertEquals(3L, row.getLong(0))
                assertEquals("Ravi", row.getText(1))
                assertEquals(250.0, row.getDouble(2), 0.0)
                assertEquals("lunch", row.getText(3))
                assertEquals(1765000000000L, row.getLong(4))
                assertEquals(0L, row.getLong(5))
                assertFalse(row.step())
            }
            db.prepare("SELECT COUNT(*) FROM budgets").use { row ->
                assertTrue(row.step())
                assertEquals(0L, row.getLong(0))
            }
        }
    }

    @Test
    fun `after the upgrade the unique index blocks a second overall budget in the same month`() {
        createVersion4Database()

        migrateToVersion5().use { db ->
            db.execSQL("INSERT INTO budgets (amountMinor, year, month, category) VALUES (5000000, 2026, 12, '')")

            val duplicate = runCatching {
                db.execSQL("INSERT INTO budgets (amountMinor, year, month, category) VALUES (6000000, 2026, 12, '')")
            }
            assertTrue(duplicate.exceptionOrNull()?.message.orEmpty().contains("UNIQUE constraint failed"))

            // A different month, or the same month with a category, is still fine.
            db.execSQL("INSERT INTO budgets (amountMinor, year, month, category) VALUES (5000000, 2027, 12, '')")
            db.execSQL("INSERT INTO budgets (amountMinor, year, month, category) VALUES (100000, 2026, 12, 'food')")
            db.prepare("SELECT COUNT(*) FROM budgets").use { row ->
                assertTrue(row.step())
                assertEquals(3L, row.getLong(0))
            }
        }
    }

    @Test
    fun `the app's own database setup upgrades a version 4 database and keeps its data`() = runBlocking {
        createVersion4Database()

        // Same builder setup as DatabaseModule: real migrations, no destructive fallback.
        val appDb = Room.databaseBuilder(context, AppDatabase::class.java, dbName)
            .addMigrations(*ALL_MIGRATIONS)
            .build()

        try {
            assertNotNull(appDb.transactionDao().getById(1))
            assertEquals(listOf("Wallet"), appDb.accountDao().getAll().first().map { it.name })

            appDb.budgetDao().insert(
                BudgetEntity.fromDomain(Budget(amount = Money(500_000), year = 2026, month = 12, category = Category.FOOD))
            )
            assertEquals("food", appDb.budgetDao().observeForMonth(2026, 12).first().single().category)
        } finally {
            appDb.close()
        }
    }

    @Test
    fun `5 to 6 keeps all existing data and adds savings tables`() {
        createVersion5Database()

        migrateToVersion6().use { db ->
            db.prepare("SELECT id, amount, title FROM transactions").use { row ->
                assertTrue(row.step())
                assertEquals(1L, row.getLong(0))
                assertEquals(120.5, row.getDouble(1), 0.0)
                assertEquals("pizza", row.getText(2))
                assertFalse(row.step())
            }
            db.prepare("SELECT id, name, initialBalance FROM accounts").use { row ->
                assertTrue(row.step())
                assertEquals(2L, row.getLong(0))
                assertEquals("Wallet", row.getText(1))
                assertEquals(500.0, row.getDouble(2), 0.0)
                assertFalse(row.step())
            }
            db.prepare("SELECT id, name, amountOwed FROM friends").use { row ->
                assertTrue(row.step())
                assertEquals(3L, row.getLong(0))
                assertEquals("Ravi", row.getText(1))
                assertEquals(250.0, row.getDouble(2), 0.0)
                assertFalse(row.step())
            }
            db.prepare("SELECT id, amountMinor, year, month, category FROM budgets").use { row ->
                assertTrue(row.step())
                assertEquals(4L, row.getLong(0))
                assertEquals(500000L, row.getLong(1))
                assertEquals(2026L, row.getLong(2))
                assertEquals(12L, row.getLong(3))
                assertEquals("food", row.getText(4))
                assertFalse(row.step())
            }
            db.prepare("SELECT COUNT(*) FROM savings_goals").use { row ->
                assertTrue(row.step())
                assertEquals(0L, row.getLong(0))
            }
            db.prepare("SELECT COUNT(*) FROM savings_contributions").use { row ->
                assertTrue(row.step())
                assertEquals(0L, row.getLong(0))
            }
        }
    }

    @Test
    fun `4 to 6 upgrades sequentially and enforces foreign key cascade on savings tables`() = runBlocking {
        createVersion4Database()

        val appDb = Room.databaseBuilder(context, AppDatabase::class.java, dbName)
            .addMigrations(*ALL_MIGRATIONS)
            .build()

        try {
            assertNotNull(appDb.transactionDao().getById(1))
            val goalId = appDb.savingsGoalDao().insertGoal(
                com.phi.nance.data.local.entity.SavingsGoalEntity(
                    name = "Laptop",
                    targetAmountMinor = 5_000_000,
                    createdAt = 1765000000000L
                )
            )
            appDb.savingsGoalDao().insertContribution(
                com.phi.nance.data.local.entity.SavingsContributionEntity(
                    goalId = goalId,
                    amountMinor = 500_000,
                    timestamp = 1765000100000L,
                    note = "First deposit"
                )
            )
            assertEquals(1, appDb.savingsGoalDao().observeContributionsForGoal(goalId).first().size)
            appDb.savingsGoalDao().deleteGoalById(goalId)
            assertEquals(0, appDb.savingsGoalDao().observeAllContributions().first().size)
        } finally {
            appDb.close()
        }
    }

    @Test
    fun `6 to 7 keeps all existing data and sets lastProcessedDate only on recurring rows`() {
        createVersion6Database()
        val calculator = com.phi.nance.domain.usecase.CalculateRecurringDatesUseCase()
        val beforeCutoff = calculator.toCalendarDayCutoff(System.currentTimeMillis())
        val expectedLegacyAnchor = calculator.toCalendarDayCutoff(1767225600000L)

        migrateToVersion7().use { db ->
            val afterCutoff = calculator.toCalendarDayCutoff(System.currentTimeMillis())
            db.prepare(
                "SELECT id, amount, title, recurrence, lastProcessedDate, recurrenceAnchorDate " +
                    "FROM transactions ORDER BY id"
            ).use { row ->
                assertTrue(row.step())
                assertEquals(1L, row.getLong(0))
                assertEquals(1200.0, row.getDouble(1), 0.0)
                assertEquals("Rent", row.getText(2))
                assertEquals("MONTHLY", row.getText(3))
                assertFalse(row.isNull(4))
                val monthlyCutoff = row.getLong(4)
                assertTrue(monthlyCutoff == beforeCutoff || monthlyCutoff == afterCutoff)
                assertFalse(row.isNull(5))
                assertEquals(expectedLegacyAnchor, row.getLong(5))

                assertTrue(row.step())
                assertEquals(2L, row.getLong(0))
                assertEquals(50.0, row.getDouble(1), 0.0)
                assertEquals("Coffee", row.getText(2))
                assertEquals("NONE", row.getText(3))
                assertTrue(row.isNull(4))
                assertTrue(row.isNull(5))

                assertTrue(row.step())
                assertEquals(3L, row.getLong(0))
                assertEquals(300.0, row.getDouble(1), 0.0)
                assertEquals("Gym", row.getText(2))
                assertEquals("WEEKLY", row.getText(3))
                assertFalse(row.isNull(4))
                val weeklyCutoff = row.getLong(4)
                assertTrue(weeklyCutoff == beforeCutoff || weeklyCutoff == afterCutoff)
                assertFalse(row.isNull(5))
                assertEquals(expectedLegacyAnchor, row.getLong(5))
                assertFalse(row.step())
            }
            db.prepare("SELECT id, name FROM accounts").use { row ->
                assertTrue(row.step())
                assertEquals(2L, row.getLong(0))
                assertEquals("Wallet", row.getText(1))
                assertFalse(row.step())
            }
            db.prepare("SELECT id, name FROM friends").use { row ->
                assertTrue(row.step())
                assertEquals(3L, row.getLong(0))
                assertEquals("Ravi", row.getText(1))
                assertFalse(row.step())
            }
            db.prepare("SELECT id, category FROM budgets").use { row ->
                assertTrue(row.step())
                assertEquals(4L, row.getLong(0))
                assertEquals("food", row.getText(1))
                assertFalse(row.step())
            }
            db.prepare("SELECT id, name FROM savings_goals").use { row ->
                assertTrue(row.step())
                assertEquals(5L, row.getLong(0))
                assertEquals("Laptop", row.getText(1))
                assertFalse(row.step())
            }
            db.prepare("SELECT id, amountMinor FROM savings_contributions").use { row ->
                assertTrue(row.step())
                assertEquals(6L, row.getLong(0))
                assertEquals(500000L, row.getLong(1))
                assertFalse(row.step())
            }
        }
    }

    @Test
    fun `6 to 7 skips historical entries and generates only future occurrences`() = runBlocking {
        // Use the default timezone to match SQLite's `'localtime'` cutoff in MIGRATION_6_7.
        val localZone = TimeZone.getDefault()
        val now = System.currentTimeMillis()
        val nowCal = Calendar.getInstance(localZone).apply { timeInMillis = now }
        val oneYearAgo = Calendar.getInstance(localZone).apply {
            clear()
            set(nowCal.get(Calendar.YEAR) - 1, nowCal.get(Calendar.MONTH), 1, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        helper.createDatabase(6).use { db ->
            db.execSQL(
                "INSERT INTO transactions (id, amount, title, category, note, timestamp, type, recurrence, accountId) " +
                    "VALUES (1, 1200.0, 'Rent', 'bills', 'legacy', $oneYearAgo, 'EXPENSE', 'MONTHLY', 1)"
            )
        }

        val appDb = Room.databaseBuilder(context, AppDatabase::class.java, dbName)
            .addMigrations(*ALL_MIGRATIONS)
            .build()
        try {
            val migrated = appDb.transactionDao().getById(1)!!
            val calculator = com.phi.nance.domain.usecase.CalculateRecurringDatesUseCase()
            assertNotNull(migrated.lastProcessedDate)
            assertEquals(
                calculator.toCalendarDayCutoff(oneYearAgo, localZone),
                migrated.recurrenceAnchorDate
            )

            var clock = now
            val repo = com.phi.nance.data.repository.TransactionRepositoryImpl(
                database = appDb,
                dao = appDb.transactionDao(),
                nowProvider = { clock },
                timeZoneProvider = { localZone }
            )

            // On upgrade day itself, none of the previous year's monthly occurrences should backfill.
            repo.processRecurringTransactions()
            assertEquals(1, appDb.transactionDao().getAllTransactions().first().size)

            // Next month on the 1st generates exactly one future occurrence.
            val nextMonthFirst = Calendar.getInstance(localZone).apply {
                clear()
                set(nowCal.get(Calendar.YEAR), nowCal.get(Calendar.MONTH), 1, 12, 0, 0)
                add(Calendar.MONTH, 1)
            }.timeInMillis
            clock = nextMonthFirst
            repo.processRecurringTransactions()

            assertEquals(2, appDb.transactionDao().getAllTransactions().first().size)
        } finally {
            appDb.close()
        }
    }

    @Test
    fun `4 to 7 upgrades sequentially and preserves legacy rows`() = runBlocking {
        createVersion4Database()

        val appDb = Room.databaseBuilder(context, AppDatabase::class.java, dbName)
            .addMigrations(*ALL_MIGRATIONS)
            .build()

        try {
            val tx = appDb.transactionDao().getById(1)
            assertNotNull(tx)
            assertEquals("MONTHLY", tx!!.recurrence)
            assertNotNull(tx.lastProcessedDate)
            assertEquals(listOf("Wallet"), appDb.accountDao().getAll().first().map { it.name })
        } finally {
            appDb.close()
        }
    }
}
