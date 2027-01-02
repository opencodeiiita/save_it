package com.phi.nance.data.repository

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.phi.nance.data.local.AppDatabase
import com.phi.nance.domain.model.Recurrence
import com.phi.nance.domain.model.Transaction
import com.phi.nance.domain.model.TransactionType
import com.phi.nance.domain.usecase.CalculateRecurringDatesUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.util.Calendar
import java.util.TimeZone

/** Runs against a real in-memory Room database to verify atomic generation and persistence rules. */
@RunWith(RobolectricTestRunner::class)
class TransactionRepositoryImplTest {

    private lateinit var db: AppDatabase
    private lateinit var repository: TransactionRepositoryImpl

    private val utc = TimeZone.getTimeZone("UTC")
    private val calculator = CalculateRecurringDatesUseCase()
    private var currentTimeMillis = 0L

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            AppDatabase::class.java
        ).build()
        currentTimeMillis = millis(2027, 1, 22)
        repository = TransactionRepositoryImpl(
            database = db,
            dao = db.transactionDao(),
            calculateRecurringDates = calculator,
            nowProvider = { currentTimeMillis },
            timeZoneProvider = { utc }
        )
    }

    @After
    fun tearDown() = db.close()

    private fun millis(year: Int, month: Int, day: Int, hour: Int = 9): Long =
        Calendar.getInstance(utc).apply {
            clear()
            set(year, month - 1, day, hour, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

    private fun ymd(timestamp: Long): Triple<Int, Int, Int> =
        Calendar.getInstance(utc).run {
            timeInMillis = timestamp
            Triple(get(Calendar.YEAR), get(Calendar.MONTH) + 1, get(Calendar.DAY_OF_MONTH))
        }

    private fun rentTransaction(
        timestamp: Long = millis(2027, 1, 1),
        recurrence: Recurrence = Recurrence.WEEKLY,
        amount: Double = 1500.0,
        title: String = "Rent",
        category: String = "bills",
        note: String = "Apartment",
        type: TransactionType = TransactionType.EXPENSE,
        accountId: Long = 7L
    ) = Transaction(
        amount = amount,
        title = title,
        category = category,
        note = note,
        timestamp = timestamp,
        type = type,
        recurrence = recurrence,
        accountId = accountId
    )

    @Test
    fun `processing generates due entries copying all fields and resetting recurrence`() = runBlocking {
        val originalId = repository.addTransaction(rentTransaction())

        repository.processRecurringTransactions()

        val all = repository.getAllTransactions().first()
        assertEquals(4, all.size)

        val generated = all.filterNot { it.id == originalId }.sortedBy { it.timestamp }
        assertEquals(
            listOf(Triple(2027, 1, 8), Triple(2027, 1, 15), Triple(2027, 1, 22)),
            generated.map { ymd(it.timestamp) }
        )
        generated.forEach { tx ->
            assertEquals(1500.0, tx.amount, 0.0)
            assertEquals("Rent", tx.title)
            assertEquals("bills", tx.category)
            assertEquals("Apartment", tx.note)
            assertEquals(TransactionType.EXPENSE, tx.type)
            assertEquals(7L, tx.accountId)
            assertEquals(Recurrence.NONE, tx.recurrence)
            assertNull(db.transactionDao().getById(tx.id)!!.lastProcessedDate)
            assertNull(db.transactionDao().getById(tx.id)!!.recurrenceAnchorDate)
        }

        val originalEntity = db.transactionDao().getById(originalId)!!
        assertEquals("WEEKLY", originalEntity.recurrence)
        assertEquals(
            calculator.toCalendarDayCutoff(millis(2027, 1, 22), utc),
            originalEntity.lastProcessedDate
        )
        assertEquals(
            calculator.toCalendarDayCutoff(millis(2027, 1, 1), utc),
            originalEntity.recurrenceAnchorDate
        )
    }

    @Test
    fun `reopening on the same day creates zero duplicates`() = runBlocking {
        repository.addTransaction(rentTransaction())

        repository.processRecurringTransactions()
        repository.processRecurringTransactions()

        assertEquals(4, repository.getAllTransactions().first().size)
    }

    @Test
    fun `concurrent processing runs serialize and create zero duplicates`() = runBlocking {
        repository.addTransaction(rentTransaction())

        coroutineScope {
            val runs = List(5) {
                async(Dispatchers.IO) { repository.processRecurringTransactions() }
            }
            runs.awaitAll()
        }

        assertEquals(4, repository.getAllTransactions().first().size)
    }

    @Test
    fun `deleting a generated entry keeps it deleted across future runs`() = runBlocking {
        val originalId = repository.addTransaction(rentTransaction())
        repository.processRecurringTransactions()

        val jan15 = repository.getAllTransactions().first()
            .first { it.id != originalId && ymd(it.timestamp) == Triple(2027, 1, 15) }
        repository.deleteTransaction(jan15)

        repository.processRecurringTransactions()
        currentTimeMillis = millis(2027, 1, 29)
        repository.processRecurringTransactions()

        val dates = repository.getAllTransactions().first()
            .filterNot { it.id == originalId }
            .map { ymd(it.timestamp) }
            .sortedWith(compareBy({ it.first }, { it.second }, { it.third }))
        assertEquals(
            listOf(Triple(2027, 1, 8), Triple(2027, 1, 22), Triple(2027, 1, 29)),
            dates
        )
    }

    @Test
    fun `deleting the original stops future generation while keeping past entries`() = runBlocking {
        val originalId = repository.addTransaction(rentTransaction())
        repository.processRecurringTransactions()

        val original = repository.getAllTransactions().first().first { it.id == originalId }
        repository.deleteTransaction(original)

        currentTimeMillis = millis(2027, 2, 12)
        repository.processRecurringTransactions()

        val remaining = repository.getAllTransactions().first()
        assertEquals(3, remaining.size)
        assertTrue(remaining.all { it.recurrence == Recurrence.NONE })
    }

    @Test
    fun `editing original amount and category preserves progress and affects future entries only`() = runBlocking {
        val originalId = repository.addTransaction(rentTransaction(amount = 100.0, category = "bills"))
        currentTimeMillis = millis(2027, 1, 15)
        repository.processRecurringTransactions()

        val original = repository.getAllTransactions().first().first { it.id == originalId }
        repository.updateTransaction(original.copy(amount = 250.0, category = "home"))

        assertEquals(
            calculator.toCalendarDayCutoff(millis(2027, 1, 15), utc),
            db.transactionDao().getById(originalId)!!.lastProcessedDate
        )

        currentTimeMillis = millis(2027, 1, 22)
        repository.processRecurringTransactions()

        val generated = repository.getAllTransactions().first()
            .filterNot { it.id == originalId }
            .sortedBy { it.timestamp }
        assertEquals(3, generated.size)
        assertEquals(100.0, generated[0].amount, 0.0)
        assertEquals("bills", generated[0].category)
        assertEquals(100.0, generated[1].amount, 0.0)
        assertEquals("bills", generated[1].category)
        assertEquals(250.0, generated[2].amount, 0.0)
        assertEquals("home", generated[2].category)
    }

    @Test
    fun `changing recurrence to NONE stops future generation`() = runBlocking {
        val originalId = repository.addTransaction(rentTransaction())
        currentTimeMillis = millis(2027, 1, 15)
        repository.processRecurringTransactions()

        val original = repository.getAllTransactions().first().first { it.id == originalId }
        repository.updateTransaction(original.copy(recurrence = Recurrence.NONE))

        currentTimeMillis = millis(2027, 2, 15)
        repository.processRecurringTransactions()

        assertEquals(3, repository.getAllTransactions().first().size)
    }

    @Test
    fun `changing MONTHLY to WEEKLY follows revised schedule from edit date without backfill`() = runBlocking {
        val originalId = repository.addTransaction(
            rentTransaction(timestamp = millis(2027, 1, 10), recurrence = Recurrence.MONTHLY)
        )
        currentTimeMillis = millis(2027, 1, 25)
        repository.updateTransaction(
            repository.getAllTransactions().first().first { it.id == originalId }
                .copy(recurrence = Recurrence.WEEKLY)
        )

        // Immediately after switching on Jan 25, Jan 17 and Jan 24 must NOT be backfilled.
        repository.processRecurringTransactions()
        assertEquals(1, repository.getAllTransactions().first().size)

        // Next weekly occurrence after Jan 25 anchored to Jan 10 is Jan 31.
        currentTimeMillis = millis(2027, 1, 31)
        repository.processRecurringTransactions()
        val generated = repository.getAllTransactions().first().filterNot { it.id == originalId }
        assertEquals(listOf(Triple(2027, 1, 31)), generated.map { ymd(it.timestamp) })
    }

    @Test
    fun `editing only the original date advances cutoff so revised schedule does not backfill`() = runBlocking {
        val originalId = repository.addTransaction(
            rentTransaction(timestamp = millis(2027, 1, 10), recurrence = Recurrence.MONTHLY)
        )
        currentTimeMillis = millis(2027, 1, 10)
        repository.processRecurringTransactions()

        // Edit original date backwards to Dec 15 on Jan 25 while keeping MONTHLY.
        // Without advancing the cutoff, Dec 15 + 1 month (Jan 15) would backfill.
        currentTimeMillis = millis(2027, 1, 25)
        val dec15 = millis(2026, 12, 15)
        repository.updateTransaction(
            repository.getAllTransactions().first().first { it.id == originalId }
                .copy(timestamp = dec15)
        )
        assertEquals(
            calculator.toCalendarDayCutoff(millis(2027, 1, 25), utc),
            db.transactionDao().getById(originalId)!!.lastProcessedDate
        )
        assertEquals(
            calculator.toCalendarDayCutoff(dec15, utc),
            db.transactionDao().getById(originalId)!!.recurrenceAnchorDate
        )

        repository.processRecurringTransactions()
        assertEquals(1, repository.getAllTransactions().first().size)

        // Next future occurrence on the revised schedule is Feb 15.
        currentTimeMillis = millis(2027, 2, 15)
        repository.processRecurringTransactions()
        val generated = repository.getAllTransactions().first().filterNot { it.id == originalId }
        assertEquals(listOf(Triple(2027, 2, 15)), generated.map { ymd(it.timestamp) })
    }

    @Test
    fun `processing in Kolkata and reopening in Los Angeles does not replay Jan 8`() = runBlocking {
        val kolkata = TimeZone.getTimeZone("Asia/Kolkata")
        val losAngeles = TimeZone.getTimeZone("America/Los_Angeles")
        var activeZone = kolkata
        var activeNow = Calendar.getInstance(kolkata).apply {
            clear()
            set(2027, Calendar.JANUARY, 8, 12, 0, 0)
        }.timeInMillis
        val travelRepo = TransactionRepositoryImpl(
            database = db,
            dao = db.transactionDao(),
            calculateRecurringDates = calculator,
            nowProvider = { activeNow },
            timeZoneProvider = { activeZone }
        )

        val originalTimestamp = Calendar.getInstance(kolkata).apply {
            clear()
            set(2027, Calendar.JANUARY, 1, 15, 0, 0)
        }.timeInMillis
        travelRepo.addTransaction(rentTransaction(timestamp = originalTimestamp, recurrence = Recurrence.WEEKLY))
        travelRepo.processRecurringTransactions()
        assertEquals(2, travelRepo.getAllTransactions().first().size)

        activeZone = losAngeles
        activeNow = Calendar.getInstance(losAngeles).apply {
            clear()
            set(2027, Calendar.JANUARY, 8, 9, 0, 0)
        }.timeInMillis
        travelRepo.processRecurringTransactions()
        assertEquals(2, travelRepo.getAllTransactions().first().size)

        activeNow = Calendar.getInstance(losAngeles).apply {
            clear()
            set(2027, Calendar.JANUARY, 9, 9, 0, 0)
        }.timeInMillis
        travelRepo.processRecurringTransactions()
        assertEquals(2, travelRepo.getAllTransactions().first().size)
    }

    @Test
    fun `monthly Jan 31 anchor created in Los Angeles stays Jan 31 after moving to Kolkata`() = runBlocking {
        val losAngeles = TimeZone.getTimeZone("America/Los_Angeles")
        val kolkata = TimeZone.getTimeZone("Asia/Kolkata")
        var activeZone = losAngeles
        var activeNow = Calendar.getInstance(losAngeles).apply {
            clear()
            set(2027, Calendar.JANUARY, 31, 12, 0, 0)
        }.timeInMillis
        val travelRepo = TransactionRepositoryImpl(
            database = db,
            dao = db.transactionDao(),
            calculateRecurringDates = calculator,
            nowProvider = { activeNow },
            timeZoneProvider = { activeZone }
        )

        val originalId = travelRepo.addTransaction(
            rentTransaction(timestamp = activeNow, recurrence = Recurrence.MONTHLY)
        )
        assertEquals(
            calculator.toCalendarDayCutoff(activeNow, losAngeles),
            db.transactionDao().getById(originalId)!!.recurrenceAnchorDate
        )

        // Process through Feb 28 while still in Los Angeles.
        activeNow = Calendar.getInstance(losAngeles).apply {
            clear()
            set(2027, Calendar.FEBRUARY, 28, 12, 0, 0)
        }.timeInMillis
        travelRepo.processRecurringTransactions()
        assertEquals(2, travelRepo.getAllTransactions().first().size)

        // Switch device timezone to Kolkata; the same original timestamp is now Feb 1 01:30 IST,
        // but the stored UTC-midnight anchor must keep the schedule on the 31st.
        activeZone = kolkata
        activeNow = Calendar.getInstance(kolkata).apply {
            clear()
            set(2027, Calendar.MARCH, 1, 12, 0, 0)
        }.timeInMillis
        travelRepo.processRecurringTransactions()
        assertEquals(2, travelRepo.getAllTransactions().first().size)

        activeNow = Calendar.getInstance(kolkata).apply {
            clear()
            set(2027, Calendar.MARCH, 31, 12, 0, 0)
        }.timeInMillis
        travelRepo.processRecurringTransactions()

        val all = travelRepo.getAllTransactions().first()
        assertEquals(3, all.size)
        val marchEntry = all.filterNot { it.id == originalId }.maxByOrNull { it.timestamp }!!
        val marchCal = Calendar.getInstance(kolkata).apply { timeInMillis = marchEntry.timestamp }
        assertEquals(2027, marchCal.get(Calendar.YEAR))
        assertEquals(Calendar.MARCH, marchCal.get(Calendar.MONTH))
        assertEquals(31, marchCal.get(Calendar.DAY_OF_MONTH))
        assertNull(db.transactionDao().getById(marchEntry.id)!!.recurrenceAnchorDate)
        assertNull(db.transactionDao().getById(marchEntry.id)!!.lastProcessedDate)
    }

    @Test
    fun `enabling repeat sets anchor while ordinary and frequency edits preserve it`() = runBlocking {
        val originalId = repository.addTransaction(
            rentTransaction(timestamp = millis(2027, 1, 1), recurrence = Recurrence.NONE)
        )
        assertNull(db.transactionDao().getById(originalId)!!.recurrenceAnchorDate)

        // Enabling recurrence for the first time records the anchor date.
        val expectedAnchor = calculator.toCalendarDayCutoff(millis(2027, 1, 1), utc)
        repository.updateTransaction(
            repository.getAllTransactions().first().first { it.id == originalId }
                .copy(recurrence = Recurrence.WEEKLY)
        )
        assertEquals(expectedAnchor, db.transactionDao().getById(originalId)!!.recurrenceAnchorDate)

        // Ordinary edit preserves anchor.
        repository.updateTransaction(
            repository.getAllTransactions().first().first { it.id == originalId }
                .copy(amount = 2000.0)
        )
        assertEquals(expectedAnchor, db.transactionDao().getById(originalId)!!.recurrenceAnchorDate)

        // Frequency-only change preserves anchor.
        repository.updateTransaction(
            repository.getAllTransactions().first().first { it.id == originalId }
                .copy(recurrence = Recurrence.MONTHLY)
        )
        assertEquals(expectedAnchor, db.transactionDao().getById(originalId)!!.recurrenceAnchorDate)
    }

    @Test
    fun `re-enabling recurrence skips the disabled period`() = runBlocking {
        val originalId = repository.addTransaction(rentTransaction())
        currentTimeMillis = millis(2027, 1, 8)
        repository.processRecurringTransactions()

        // Disable on Jan 10.
        currentTimeMillis = millis(2027, 1, 10)
        repository.updateTransaction(
            repository.getAllTransactions().first().first { it.id == originalId }
                .copy(recurrence = Recurrence.NONE)
        )

        // Re-enable on Jan 25; Jan 15 and Jan 22 should be skipped.
        currentTimeMillis = millis(2027, 1, 25)
        repository.updateTransaction(
            repository.getAllTransactions().first().first { it.id == originalId }
                .copy(recurrence = Recurrence.WEEKLY)
        )
        repository.processRecurringTransactions()
        assertEquals(
            listOf(Triple(2027, 1, 8)),
            repository.getAllTransactions().first().filterNot { it.id == originalId }.map { ymd(it.timestamp) }
        )

        // Next weekly occurrence after Jan 25 is Jan 29.
        currentTimeMillis = millis(2027, 1, 29)
        repository.processRecurringTransactions()
        assertEquals(
            listOf(Triple(2027, 1, 8), Triple(2027, 1, 29)),
            repository.getAllTransactions().first()
                .filterNot { it.id == originalId }
                .sortedBy { it.timestamp }
                .map { ymd(it.timestamp) }
        )
    }

    @Test
    fun `failed processing rolls back generated rows and leaves cutoff unset`() = runBlocking {
        val originalId = repository.addTransaction(rentTransaction())
        val sqlDb = db.openHelper.writableDatabase
        sqlDb.execSQL(
            """
            CREATE TRIGGER fail_cutoff_update
            BEFORE UPDATE OF lastProcessedDate ON transactions
            BEGIN
                SELECT RAISE(ABORT, 'simulated failure');
            END
            """.trimIndent()
        )

        val attempt = runCatching { repository.processRecurringTransactions() }
        assertTrue(attempt.isFailure)
        assertEquals(1, repository.getAllTransactions().first().size)
        assertNull(db.transactionDao().getById(originalId)!!.lastProcessedDate)

        sqlDb.execSQL("DROP TRIGGER fail_cutoff_update")
        repository.processRecurringTransactions()

        assertEquals(4, repository.getAllTransactions().first().size)
        assertNotNull(db.transactionDao().getById(originalId)!!.lastProcessedDate)
    }

    @Test
    fun `multiple recurring originals process independently and emit flow updates`() = runBlocking {
        val flow = repository.getAllTransactions()
        val weeklyId = repository.addTransaction(
            rentTransaction(timestamp = millis(2027, 1, 1), recurrence = Recurrence.WEEKLY, title = "Gym")
        )
        val monthlyId = repository.addTransaction(
            rentTransaction(timestamp = millis(2026, 12, 15), recurrence = Recurrence.MONTHLY, title = "Internet")
        )
        assertEquals(2, flow.first().size)

        repository.processRecurringTransactions()

        val updated = withTimeout(5_000) { flow.first { it.size == 6 } }
        val gymDates = updated.filter { it.title == "Gym" && it.id != weeklyId }
            .sortedBy { it.timestamp }
            .map { ymd(it.timestamp) }
        val internetDates = updated.filter { it.title == "Internet" && it.id != monthlyId }
            .sortedBy { it.timestamp }
            .map { ymd(it.timestamp) }

        assertEquals(
            listOf(Triple(2027, 1, 8), Triple(2027, 1, 15), Triple(2027, 1, 22)),
            gymDates
        )
        assertEquals(listOf(Triple(2027, 1, 15)), internetDates)
    }
}
