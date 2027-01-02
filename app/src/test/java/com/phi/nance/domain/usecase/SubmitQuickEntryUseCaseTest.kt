package com.phi.nance.domain.usecase

import com.phi.nance.domain.model.Transaction
import com.phi.nance.domain.repository.TransactionRepository
import com.phi.nance.domain.usecase.SubmitQuickEntryUseCase.Result
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SubmitQuickEntryUseCaseTest {

    private val repository = FakeTransactionRepository()
    private val submit = SubmitQuickEntryUseCase(ParseQuickEntryUseCase(), AddTransactionUseCase(repository))

    @Test
    fun `a valid entry is saved to the chosen account`() = runBlocking<Unit> {
        val result = submit("120 coffee #food", accountId = 7)

        assertTrue(result is Result.Saved)
        val saved = repository.saved.single()
        assertEquals(7L, saved.accountId)
        assertEquals(120.0, saved.amount, 0.0)
    }

    @Test
    fun `an invalid entry is rejected without touching the database`() = runBlocking<Unit> {
        assertEquals(Result.Rejected(QuickEntryError.ZeroAmount), submit("0 coffee", accountId = 1))
        assertTrue(repository.saved.isEmpty())
    }

    @Test
    fun `rapid repeated submits while saving store the entry only once`() = runBlocking<Unit> {
        val insert = repository.holdNextInsert()
        val first = async { submit("120 coffee #food", accountId = 1) }
        yield() // the first submit is now waiting inside the insert
        assertTrue(submit.isSaving.value)

        repeat(5) {
            assertEquals(Result.AlreadySaving, submit("120 coffee #food", accountId = 1))
        }
        insert.complete(Unit)

        assertTrue(first.await() is Result.Saved)
        assertEquals(1, repository.saved.size)
        assertFalse(submit.isSaving.value)
    }

    @Test
    fun `the next entry can be saved once the previous one is done`() = runBlocking<Unit> {
        submit("120 coffee #food", accountId = 1)
        submit("120 coffee #food", accountId = 1)

        assertEquals(2, repository.saved.size)
    }

    @Test
    fun `a failed insert is reported and the next submit still works`() = runBlocking<Unit> {
        repository.failNextInsert = IllegalStateException("database is locked")

        assertEquals(Result.Rejected(QuickEntryError.SaveFailed), submit("120 coffee #food", accountId = 1))
        assertFalse(submit.isSaving.value)
        assertTrue(repository.saved.isEmpty())

        assertTrue(submit("120 coffee #food", accountId = 1) is Result.Saved)
        assertEquals(1, repository.saved.size)
    }

    @Test
    fun `a save cancelled halfway does not leave submits blocked`() = runBlocking<Unit> {
        repository.holdNextInsert()
        val job = launch { submit("120 coffee #food", accountId = 1) }
        yield()
        job.cancelAndJoin()

        assertFalse(submit.isSaving.value)
        assertTrue(repository.saved.isEmpty())
    }

    private class FakeTransactionRepository : TransactionRepository {
        val saved = mutableListOf<Transaction>()
        var failNextInsert: Exception? = null
        private var gate: CompletableDeferred<Unit>? = null

        /** Makes the next insert wait until the returned gate is completed. */
        fun holdNextInsert() = CompletableDeferred<Unit>().also { gate = it }

        override suspend fun addTransaction(transaction: Transaction): Long {
            gate?.also { gate = null }?.await()
            failNextInsert?.let { failNextInsert = null; throw it }
            saved += transaction
            return saved.size.toLong()
        }

        override fun getAllTransactions() = flowOf(saved.toList())
        override fun getTransactionsByDateRange(start: Long, end: Long) = flowOf(saved.toList())
        override suspend fun deleteTransaction(transaction: Transaction) { saved -= transaction }
        override suspend fun updateTransaction(transaction: Transaction) = Unit
        override suspend fun processRecurringTransactions() = Unit
    }
}
