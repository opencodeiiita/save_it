package com.phi.nance.data.repository

import androidx.room.withTransaction
import com.phi.nance.data.local.AppDatabase
import com.phi.nance.data.local.dao.TransactionDao
import com.phi.nance.data.local.entity.TransactionEntity
import com.phi.nance.domain.model.Recurrence
import com.phi.nance.domain.model.Transaction
import com.phi.nance.domain.repository.TransactionRepository
import com.phi.nance.domain.usecase.CalculateRecurringDatesUseCase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.TimeZone

class TransactionRepositoryImpl(
    private val database: AppDatabase,
    private val dao: TransactionDao,
    private val calculateRecurringDates: CalculateRecurringDatesUseCase = CalculateRecurringDatesUseCase(),
    private val nowProvider: () -> Long = { System.currentTimeMillis() },
    private val timeZoneProvider: () -> TimeZone = { TimeZone.getDefault() }
) : TransactionRepository {

    override fun getAllTransactions(): Flow<List<Transaction>> =
        dao.getAllTransactions().map { list -> list.map { it.toDomain() } }

    override fun getTransactionsByDateRange(start: Long, end: Long): Flow<List<Transaction>> =
        dao.getTransactionsByDateRange(start, end).map { list -> list.map { it.toDomain() } }

    override suspend fun addTransaction(transaction: Transaction): Long {
        val anchorDate = if (transaction.recurrence != Recurrence.NONE) {
            calculateRecurringDates.toCalendarDayCutoff(transaction.timestamp, timeZoneProvider())
        } else {
            null
        }
        return dao.insert(
            TransactionEntity.fromDomain(
                transaction,
                lastProcessedDate = null,
                recurrenceAnchorDate = anchorDate
            )
        )
    }

    override suspend fun deleteTransaction(transaction: Transaction) =
        dao.delete(TransactionEntity.fromDomain(transaction))

    override suspend fun updateTransaction(transaction: Transaction) {
        database.withTransaction {
            val existing = dao.getById(transaction.id) ?: return@withTransaction
            val existingRecurrence = runCatching { Recurrence.valueOf(existing.recurrence) }
                .getOrDefault(Recurrence.NONE)
            val timeZone = timeZoneProvider()
            val dateChanged =
                calculateRecurringDates.toCalendarDayCutoff(existing.timestamp, timeZone) !=
                calculateRecurringDates.toCalendarDayCutoff(transaction.timestamp, timeZone)
            val scheduleChanged = existingRecurrence != transaction.recurrence || dateChanged
            val updatedLastProcessedDate = when {
                transaction.recurrence == Recurrence.NONE -> existing.lastProcessedDate
                scheduleChanged -> {
                    // Frequency or anchor date changed (including re-enabling recurrence): start
                    // the revised schedule after the edit date while never moving progress backwards.
                    val todayCutoff = calculateRecurringDates.toCalendarDayCutoff(
                        nowProvider(),
                        timeZone
                    )
                    maxOf(existing.lastProcessedDate ?: Long.MIN_VALUE, todayCutoff)
                }
                // Ordinary edits (amount, title, category, note, account) must preserve
                // scheduling progress so already-generated or deleted entries do not regenerate.
                else -> existing.lastProcessedDate
            }
            val updatedAnchorDate = when {
                transaction.recurrence == Recurrence.NONE ->
                    if (dateChanged) null else existing.recurrenceAnchorDate
                dateChanged ->
                    calculateRecurringDates.toCalendarDayCutoff(transaction.timestamp, timeZone)
                else -> existing.recurrenceAnchorDate
                    ?: calculateRecurringDates.toCalendarDayCutoff(transaction.timestamp, timeZone)
            }
            dao.update(
                TransactionEntity.fromDomain(
                    transaction,
                    lastProcessedDate = updatedLastProcessedDate,
                    recurrenceAnchorDate = updatedAnchorDate
                )
            )
        }
    }

    override suspend fun processRecurringTransactions() {
        // Run read, generation, and cutoff update inside one atomic Room transaction so a crash
        // rolls back cleanly and concurrent invocations serialize on committed progress.
        database.withTransaction {
            val now = nowProvider()
            val timeZone = timeZoneProvider()
            val todayCutoff = calculateRecurringDates.toCalendarDayCutoff(now, timeZone)
            val recurringOriginals = dao.getRecurringTransactions()

            for (original in recurringOriginals) {
                val recurrence = runCatching { Recurrence.valueOf(original.recurrence) }
                    .getOrDefault(Recurrence.NONE)
                if (recurrence == Recurrence.NONE) continue

                val dueDates = calculateRecurringDates(
                    originalTimestamp = original.timestamp,
                    recurrence = recurrence,
                    lastProcessedDate = original.lastProcessedDate,
                    asOfTimestamp = now,
                    timeZone = timeZone,
                    recurrenceAnchorDate = original.recurrenceAnchorDate
                )
                if (dueDates.isEmpty()) continue

                // Generated entries always reset recurrence to NONE and clear scheduling metadata
                // so only the original row owns the schedule and generated rows stay independent.
                val generated = dueDates.map { occurrenceTimestamp ->
                    TransactionEntity(
                        amount = original.amount,
                        title = original.title,
                        category = original.category,
                        note = original.note,
                        timestamp = occurrenceTimestamp,
                        type = original.type,
                        recurrence = Recurrence.NONE.name,
                        accountId = original.accountId,
                        lastProcessedDate = null,
                        recurrenceAnchorDate = null
                    )
                }
                dao.insertAll(generated)
                dao.updateLastProcessedDate(original.id, todayCutoff)
            }
        }
    }
}
