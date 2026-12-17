package com.phi.nance.domain.model

data class Transaction(
    val id: Long = 0,
    val amount: Double,
    val title: String,
    val category: String,
    val note: String = "",
    val timestamp: Long = System.currentTimeMillis(),
    val type: TransactionType = TransactionType.EXPENSE,
    val recurrence: Recurrence = Recurrence.MONTHLY,
    val accountId: Long = 0
)

enum class TransactionType { EXPENSE, INCOME }