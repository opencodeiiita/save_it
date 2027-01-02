package com.phi.nance.domain.usecase

import com.phi.nance.domain.repository.TransactionRepository

/**
 * Generates any due weekly and monthly recurring transactions atomically via the repository.
 */
class ProcessRecurringTransactionsUseCase(
    private val repository: TransactionRepository
) {
    suspend operator fun invoke() {
        repository.processRecurringTransactions()
    }
}
