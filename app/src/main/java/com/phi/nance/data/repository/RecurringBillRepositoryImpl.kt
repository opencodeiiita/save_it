package com.phi.nance.data.repository

import com.phi.nance.data.local.dao.RecurringBillDao
import com.phi.nance.data.local.entity.RecurringBillEntity
import com.phi.nance.domain.model.RecurringBill
import com.phi.nance.domain.model.Recurrence
import com.phi.nance.domain.repository.RecurringBillRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class RecurringBillRepositoryImpl @Inject constructor(
    private val dao: RecurringBillDao
) : RecurringBillRepository {
    
    override suspend fun insert(bill: RecurringBill): Long {
        val entity = RecurringBillEntity.fromDomain(bill)
        return dao.insert(entity)
    }
    
    override suspend fun update(bill: RecurringBill) {
        val entity = RecurringBillEntity.fromDomain(bill)
        dao.update(entity)
    }
    
    override suspend fun delete(bill: RecurringBill) {
        val entity = RecurringBillEntity.fromDomain(bill)
        dao.delete(entity)
    }
    
    override suspend fun deleteById(id: Long) {
        dao.deleteById(id)
    }
    
    override fun getAll(): Flow<List<RecurringBill>> =
        dao.getAll().map { it.map { it.toDomain() } }
    
    override fun getActive(): Flow<List<RecurringBill>> =
        dao.getActive().map { it.map { it.toDomain() } }
    
    override fun getUpcoming(limit: Int): Flow<List<RecurringBill>> =
        dao.getUpcoming(System.currentTimeMillis(), limit).map { it.map { it.toDomain() } }
    
    override suspend fun getById(id: Long): RecurringBill? =
        dao.getById(id)?.toDomain()
    
    override suspend fun markPaid(billId: Long) {
        val bill = dao.getById(billId) ?: return
        val domainBill = bill.toDomain()
        val nextDueDate = Recurrence.Companion.getNextDate(domainBill.recurrence.name, domainBill.nextDueDate)
        dao.updateNextDueDate(billId, nextDueDate, System.currentTimeMillis())
    }
}