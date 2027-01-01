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
    val recurrence: String = "NONE",
    val accountId: Long = 0,
    /**
     * Stores the calendar date (epoch millis) through which occurrences have been processed
     * for this recurring original. Persisting progress here instead of scanning generated rows
     * ensures deleted occurrences stay deleted and never regenerate.
     */
    val lastProcessedDate: Long? = null,
    /**
     * Stores the user's chosen schedule date as UTC midnight (same encoding as [lastProcessedDate])
     * so device timezone changes cannot shift the recurrence anchor. Generated entries keep null.
     */
    val recurrenceAnchorDate: Long? = null
) {
    fun toDomain() = Transaction(
        id         = id,
        amount     = amount,
        title      = title,
        category   = category,
        note       = note,
        timestamp  = timestamp,
        type       = TransactionType.valueOf(type),
        recurrence = runCatching { Recurrence.valueOf(recurrence) }.getOrDefault(Recurrence.NONE),
        accountId  = accountId
    )

    companion object {
        fun fromDomain(
            t: Transaction,
            lastProcessedDate: Long? = null,
            recurrenceAnchorDate: Long? = null
        ) = TransactionEntity(
            id                   = t.id,
            amount               = t.amount,
            title                = t.title,
            category             = t.category,
            note                 = t.note,
            timestamp            = t.timestamp,
            type                 = t.type.name,
            recurrence           = t.recurrence.name,
            accountId            = t.accountId,
            lastProcessedDate    = lastProcessedDate,
            recurrenceAnchorDate = recurrenceAnchorDate
        )
    }
}
