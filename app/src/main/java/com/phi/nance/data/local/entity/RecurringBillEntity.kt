package com.phi.nance.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Entity(tableName = "recurring_bills")
@Serializable
data class RecurringBillEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val amount: Double,
    val category: String,
    val recurrence: String,
    val nextDueDate: Long,
    val dayOfMonth: Int,
    val accountId: Long,
    val isActive: Boolean = true,
    val reminderDaysBefore: Int = 3,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    fun toDomain(): com.phi.nance.domain.model.RecurringBill = com.phi.nance.domain.model.RecurringBill(
        id = id,
        name = name,
        amount = amount,
        category = com.phi.nance.domain.model.BillCategory.valueOf(category),
        recurrence = com.phi.nance.domain.model.Recurrence.valueOf(recurrence),
        nextDueDate = nextDueDate,
        dayOfMonth = dayOfMonth,
        accountId = accountId,
        isActive = isActive,
        reminderDaysBefore = reminderDaysBefore,
        notes = notes,
        createdAt = createdAt,
        updatedAt = updatedAt
    )
    
    companion object {
        fun fromDomain(bill: com.phi.nance.domain.model.RecurringBill): RecurringBillEntity = RecurringBillEntity(
            id = bill.id,
            name = bill.name,
            amount = bill.amount,
            category = bill.category.name,
            recurrence = bill.recurrence.name,
            nextDueDate = bill.nextDueDate,
            dayOfMonth = bill.dayOfMonth,
            accountId = bill.accountId,
            isActive = bill.isActive,
            reminderDaysBefore = bill.reminderDaysBefore,
            notes = bill.notes,
            createdAt = bill.createdAt,
            updatedAt = bill.updatedAt
        )
    }
}