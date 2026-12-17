package com.phi.nance.domain.usecase

import com.phi.nance.domain.model.Category
import com.phi.nance.domain.model.ExpenseCategory
import com.phi.nance.domain.model.ExpenseCategoryType
import com.phi.nance.domain.model.ExpenseClassificationDefaults
import com.phi.nance.domain.model.Transaction
import javax.inject.Inject

class CategorizeExpenseUseCase @Inject constructor() {
    
    operator fun invoke(transaction: Transaction): ExpenseCategory {
        val category = mapTransactionCategory(transaction.category)
        return ExpenseClassificationDefaults.classify(transaction.title, category)
    }
    
    operator fun invoke(title: String, category: ExpenseCategoryType): ExpenseCategory =
        ExpenseClassificationDefaults.classify(title, category)
    
    private fun mapTransactionCategory(categoryString: String): ExpenseCategoryType {
        val category = Category.fromSlug(categoryString)
        return when (category) {
            Category.FOOD -> ExpenseCategoryType.FOOD_DINING
            Category.TRANSPORT -> ExpenseCategoryType.TRANSPORT
            Category.SHOPPING -> ExpenseCategoryType.SHOPPING
            Category.ENTERTAINMENT -> ExpenseCategoryType.ENTERTAINMENT
            Category.HEALTH -> ExpenseCategoryType.HEALTHCARE
            Category.BILLS -> ExpenseCategoryType.UTILITIES
            Category.OTHER -> ExpenseCategoryType.OTHER
        }
    }
    
    // Batch categorize for lists
    fun categorizeAll(transactions: List<Transaction>): List<Pair<Transaction, ExpenseCategory>> =
        transactions.map { it to invoke(it) }
    
    fun getNonUsefulTotal(transactions: List<Transaction>): Double =
        transactions
            .filter { it.type == com.phi.nance.domain.model.TransactionType.EXPENSE }
            .filter { invoke(it).classification == com.phi.nance.domain.model.Classification.NON_USEFUL }
            .sumOf { it.amount }
    
    fun getUsefulTotal(transactions: List<Transaction>): Double =
        transactions
            .filter { it.type == com.phi.nance.domain.model.TransactionType.EXPENSE }
            .filter { invoke(it).classification == com.phi.nance.domain.model.Classification.USEFUL }
            .sumOf { it.amount }
}