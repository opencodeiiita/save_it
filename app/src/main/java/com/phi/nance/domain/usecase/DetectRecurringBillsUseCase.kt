package com.phi.nance.domain.usecase

import com.phi.nance.domain.model.BillCategory
import com.phi.nance.domain.model.RecurringBill
import com.phi.nance.domain.model.Recurrence
import com.phi.nance.domain.model.Transaction
import com.phi.nance.domain.model.TransactionType
import com.phi.nance.domain.repository.TransactionRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class DetectRecurringBillsUseCase @Inject constructor(
    private val transactionRepository: TransactionRepository
) {
    
    operator fun invoke(): Flow<List<RecurringBill>> = transactionRepository.getAllTransactions()
        .map { transactions ->
            detectRecurringPatterns(transactions)
        }
    
    private fun detectRecurringPatterns(transactions: List<Transaction>): List<RecurringBill> {
        val expenses = transactions
            .filter { it.type == TransactionType.EXPENSE }
            .sortedBy { it.timestamp }
        
        if (expenses.size < 3) return emptyList()
        
        // Group by similar amount + title pattern
        val candidates = mutableMapOf<String, MutableList<Transaction>>()
        
        for (tx in expenses) {
            val key = generatePatternKey(tx)
            candidates.getOrPut(key) { mutableListOf() }.add(tx)
        }
        
        val detectedBills = mutableListOf<RecurringBill>()
        
        for ((_, txList) in candidates) {
            if (txList.size >= 3) {
                val bill = analyzeRecurrence(txList)
                if (bill != null) detectedBills.add(bill)
            }
        }
        
        return detectedBills.distinctBy { it.name.lowercase() + it.amount }
    }
    
    private fun generatePatternKey(tx: Transaction): String {
        // Round amount to nearest 10 for grouping similar amounts
        val roundedAmount = Math.round(tx.amount / 10.0) * 10
        // Use first word of title + category
        val firstWord = tx.title.split(" ").firstOrNull()?.lowercase() ?: "unknown"
        return "${firstWord}_${tx.category}_$roundedAmount"
    }
    
    private fun analyzeRecurrence(txList: List<Transaction>): RecurringBill? {
        if (txList.size < 3) return null
        
        val intervals = mutableListOf<Long>()
        var prevTime = txList.first().timestamp
        
        for (i in 1 until txList.size) {
            val currentTime = txList[i].timestamp
            intervals.add(currentTime - prevTime)
            prevTime = currentTime
        }
        
        // Check if intervals are consistent (monthly ~30 days ± 3 days)
        val avgInterval = intervals.average()
        val monthlyMillis = 30L * 24 * 60 * 60 * 1000
        val tolerance = 3L * 24 * 60 * 60 * 1000 // 3 days
        
        val isMonthly = intervals.all { it in (monthlyMillis - tolerance)..(monthlyMillis + tolerance) }
        val isWeekly = intervals.all { it in (7L * 24 * 60 * 60 * 1000 - tolerance)..(7L * 24 * 60 * 60 * 1000 + tolerance) }
        
        if (!isMonthly && !isWeekly) return null
        
        val recurrence = if (isWeekly) Recurrence.WEEKLY else Recurrence.MONTHLY
        val avgAmount = txList.map { it.amount }.average()
        val firstTx = txList.first()
        
        // Calculate next due date
        val cal = java.util.Calendar.getInstance()
        cal.timeInMillis = txList.last().timestamp
        val nextDueDate = recurrence.getNextDate(cal.timeInMillis)
        
        // Determine bill category from title
        val category = categorizeBill(firstTx.title)
        
        return RecurringBill(
            name = firstTx.title,
            amount = avgAmount,
            category = category,
            recurrence = recurrence,
            nextDueDate = nextDueDate,
            dayOfMonth = cal.get(java.util.Calendar.DAY_OF_MONTH),
            accountId = firstTx.accountId,
            isActive = true
        )
    }
    
    private fun categorizeBill(title: String): BillCategory {
        val lower = title.lowercase()
        return when {
            lower.contains("rent") -> BillCategory.RENT
            lower.contains("electric") || lower.contains("power") || lower.contains("light") -> BillCategory.UTILITIES
            lower.contains("water") -> BillCategory.UTILITIES
            lower.contains("gas") -> BillCategory.UTILITIES
            lower.contains("internet") || lower.contains("wifi") || lower.contains("broadband") -> BillCategory.INTERNET
            lower.contains("phone") || lower.contains("mobile") || lower.contains("recharge") -> BillCategory.PHONE
            lower.contains("netflix") || lower.contains("spotify") || lower.contains("prime") || 
            lower.contains("subscription") || lower.contains("hotstar") || lower.contains("sony") -> BillCategory.SUBSCRIPTION
            lower.contains("insurance") || lower.contains("lic") || lower.contains("policy") -> BillCategory.INSURANCE
            lower.contains("loan") || lower.contains("emi") -> BillCategory.LOAN
            lower.contains("credit") || lower.contains("card") -> BillCategory.CREDIT_CARD
            lower.contains("sip") || lower.contains("mutual") || lower.contains("invest") -> BillCategory.INVESTMENT
            lower.contains("saving") || lower.contains("fd") || lower.contains("rd") -> BillCategory.SAVINGS
            else -> BillCategory.OTHER
        }
    }
}