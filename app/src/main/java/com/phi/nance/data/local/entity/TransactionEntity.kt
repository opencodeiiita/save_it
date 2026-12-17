package com.phi.nance.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.phi.nance.domain.model.Recurrence
import com.phi.nance.domain.model.Transaction
import com.phi.nance.domain.model.TransactionType

@Entity(tableName = "transactions")
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val amount: Double,
    val title: String,
    val category: String,
    val note: String,
    val timestamp: Long,
    val type: String,
    val recurrence: String = "MONTHLY",
    val accountId: Long = 0
) {
    fun toDomain() = Transaction(
        id         = id,
        amount     = amount,
        title      = title,
        category   = category,
        note       = note,
        timestamp  = timestamp,
        type       = TransactionType.valueOf(type),
        recurrence = runCatching { Recurrence.valueOf(recurrence) }.getOrDefault(Recurrence.MONTHLY),
        accountId  = accountId
    )

    companion object {
        fun fromDomain(t: Transaction) = TransactionEntity(
            id         = t.id,
            amount     = t.amount,
            title      = t.title,
            category   = t.category,
            note       = t.note,
            timestamp  = t.timestamp,
            type       = t.type.name,
            recurrence = t.recurrence.name,
            accountId  = t.accountId
        )
    }
}