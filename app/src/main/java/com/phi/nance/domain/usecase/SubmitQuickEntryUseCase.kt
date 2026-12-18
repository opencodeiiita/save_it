package com.phi.nance.domain.usecase

import com.phi.nance.domain.model.Transaction
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Parses a quick-entry string and saves it, one entry at a time.
 *
 * A submit that arrives while the previous one is still being written is turned away,
 * so tapping send twice can't store the same transaction twice. A failed insert is
 * reported as [QuickEntryError.SaveFailed] instead of crashing.
 */
class SubmitQuickEntryUseCase(
    private val parseQuickEntry: ParseQuickEntryUseCase,
    private val addTransaction: AddTransactionUseCase
) {

    sealed interface Result {
        data class Saved(val transaction: Transaction) : Result
        data class Rejected(val error: QuickEntryError) : Result
        data object AlreadySaving : Result
    }

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    suspend operator fun invoke(input: String, accountId: Long): Result {
        val transaction = when (val parsed = parseQuickEntry(input)) {
            is ParseQuickEntryUseCase.Result.Failure -> return Result.Rejected(parsed.error)
            is ParseQuickEntryUseCase.Result.Success -> parsed.transaction.copy(accountId = accountId)
        }

        if (!_isSaving.compareAndSet(expect = false, update = true)) return Result.AlreadySaving
        return try {
            addTransaction(transaction)
            Result.Saved(transaction)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.Rejected(QuickEntryError.SaveFailed)
        } finally {
            _isSaving.value = false
        }
    }
}
