package com.phi.nance.domain.repository

import com.phi.nance.domain.model.RecurringBill
import kotlinx.coroutines.flow.Flow

interface RecurringBillRepository {
    suspend fun insert(bill: RecurringBill): Long
    suspend fun update(bill: RecurringBill)
    suspend fun delete(bill: RecurringBill)
    suspend fun deleteById(id: Long)
    fun getAll(): Flow<List<RecurringBill>>
    fun getActive(): Flow<List<RecurringBill>>
    fun getUpcoming(limit: Int): Flow<List<RecurringBill>>
    suspend fun getById(id: Long): RecurringBill?
    suspend fun markPaid(billId: Long)
}