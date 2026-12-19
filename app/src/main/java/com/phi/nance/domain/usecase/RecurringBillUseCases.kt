package com.phi.nance.domain.usecase

import com.phi.nance.domain.repository.RecurringBillRepository
import com.phi.nance.domain.model.RecurringBill
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class GetRecurringBillsUseCase @Inject constructor(
    private val repository: RecurringBillRepository
) {
    operator fun invoke(): Flow<List<RecurringBill>> = repository.getAll()
}

class GetActiveRecurringBillsUseCase @Inject constructor(
    private val repository: RecurringBillRepository
) {
    operator fun invoke(): Flow<List<RecurringBill>> = repository.getActive()
}

class GetUpcomingRecurringBillsUseCase @Inject constructor(
    private val repository: RecurringBillRepository
) {
    operator fun invoke(limit: Int = 10): Flow<List<RecurringBill>> = repository.getUpcoming(limit)
}

class AddRecurringBillUseCase @Inject constructor(
    private val repository: RecurringBillRepository
) {
    suspend operator fun invoke(bill: RecurringBill): Long = repository.insert(bill)
}

class UpdateRecurringBillUseCase @Inject constructor(
    private val repository: RecurringBillRepository
) {
    suspend operator fun invoke(bill: RecurringBill) = repository.update(bill)
}

class DeleteRecurringBillUseCase @Inject constructor(
    private val repository: RecurringBillRepository
) {
    suspend operator fun invoke(bill: RecurringBill) = repository.delete(bill)
}

class DeleteRecurringBillByIdUseCase @Inject constructor(
    private val repository: RecurringBillRepository
) {
    suspend operator fun invoke(id: Long) = repository.deleteById(id)
}

class MarkRecurringBillPaidUseCase @Inject constructor(
    private val repository: RecurringBillRepository
) {
    suspend operator fun invoke(billId: Long) = repository.markPaid(billId)
}