package com.phi.nance.domain.usecase

import com.phi.nance.domain.model.Breakdown
import com.phi.nance.domain.model.ComponentScore
import com.phi.nance.domain.model.FinancialHealth
import com.phi.nance.domain.model.Grade
import com.phi.nance.domain.model.HealthInsight
import com.phi.nance.domain.model.InsightType
import com.phi.nance.domain.model.RecurringBill
import com.phi.nance.domain.model.SavingsProjection
import com.phi.nance.domain.model.ProjectionPoint
import com.phi.nance.domain.model.Transaction
import com.phi.nance.domain.model.TransactionType
import com.phi.nance.domain.model.Category
import com.phi.nance.domain.usecase.CategorizeExpenseUseCase
import com.phi.nance.domain.repository.TransactionRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class CalculateFinancialHealthUseCase @Inject constructor(
    private val transactionRepository: TransactionRepository,
    private val getRecurringBills: GetActiveRecurringBillsUseCase,
    private val categorizeExpense: CategorizeExpenseUseCase
) {
    
    operator fun invoke(): Flow<FinancialHealth> = combine(
        transactionRepository.getAllTransactions(),
        getRecurringBills()
    ) { transactions, bills ->
        calculateHealth(transactions, bills)
    }
    
    private fun calculateHealth(transactions: List<Transaction>, bills: List<RecurringBill>): FinancialHealth {
        val now = System.currentTimeMillis()
        val cal = java.util.Calendar.getInstance()
        cal.timeInMillis = now
        cal.set(java.util.Calendar.DAY_OF_MONTH, 1)
        cal.set(java.util.Calendar.HOUR_OF_DAY, 0)
        cal.set(java.util.Calendar.MINUTE, 0)
        cal.set(java.util.Calendar.SECOND, 0)
        cal.set(java.util.Calendar.MILLISECOND, 0)
        val monthStart = cal.timeInMillis
        
        // Filter current month
        val thisMonthTxns = transactions.filter { it.timestamp >= monthStart }
        val expenses = thisMonthTxns.filter { it.type == TransactionType.EXPENSE }
        val income = thisMonthTxns.filter { it.type == TransactionType.INCOME }
        
        val totalIncome = income.sumOf { it.amount }
        val totalExpenses = expenses.sumOf { it.amount }
        val savings = totalIncome - totalExpenses
        
        // 1. Savings Rate (0-25 pts)
        val savingsRate = if (totalIncome > 0) (savings / totalIncome * 100) else 0.0
        val savingsRateScore = when {
            savingsRate >= 30 -> 25
            savingsRate >= 20 -> 20
            savingsRate >= 10 -> 15
            savingsRate >= 5 -> 10
            savingsRate > 0 -> 5
            else -> 0
        }
        
        // 2. Budget Adherence (0-25 pts)
        val budgetAdherenceScore = calculateBudgetAdherence(transactions, monthStart)
        
        // 3. Bill Payment History (0-20 pts)
        val billPaymentScore = calculateBillPaymentHistory(bills)
        
        // 4. Emergency Fund (0-15 pts) - based on savings vs monthly expenses
        val emergencyFundScore = calculateEmergencyFund(savings, totalExpenses)
        
        // 5. Debt-to-Income (0-15 pts) - based on loan/credit payments
        val debtToIncomeScore = calculateDebtToIncome(expenses, totalIncome)
        
        val breakdown = Breakdown(
            savingsRate = ComponentScore("Savings Rate", savingsRateScore, 25, "${savingsRate.toInt()}% of income saved"),
            budgetAdherence = ComponentScore("Budget Adherence", budgetAdherenceScore, 25, "Staying within budgets"),
            billPaymentHistory = ComponentScore("Bill Payments", billPaymentScore, 20, "On-time bill payments"),
            emergencyFund = ComponentScore("Emergency Fund", emergencyFundScore, 15, "Months of expenses covered"),
            debtToIncome = ComponentScore("Debt to Income", debtToIncomeScore, 15, "Healthy debt ratio")
        )
        
        val totalScore = breakdown.total
        val grade = Grade.fromScore(totalScore)
        
        val insights = generateInsights(breakdown, savingsRate, totalIncome, totalExpenses, bills)
        
        return FinancialHealth(
            score = totalScore,
            grade = grade,
            breakdown = breakdown,
            insights = insights
        )
    }
    
    private fun calculateBudgetAdherence(transactions: List<Transaction>, monthStart: Long): Int {
        // Simplified: check if expenses exceed any set caps
        // This would need preferences data - simplified for now
        val thisMonthExpenses = transactions
            .filter { it.timestamp >= monthStart && it.type == TransactionType.EXPENSE }
            .sumOf { it.amount }
        val thisMonthIncome = transactions
            .filter { it.timestamp >= monthStart && it.type == TransactionType.INCOME }
            .sumOf { it.amount }
        
        return if (thisMonthIncome > 0) {
            val expenseRatio = thisMonthExpenses / thisMonthIncome
            when {
                expenseRatio <= 0.5 -> 25
                expenseRatio <= 0.7 -> 20
                expenseRatio <= 0.85 -> 15
                expenseRatio <= 1.0 -> 10
                else -> 5
            }
        } else 0
    }
    
    private fun calculateBillPaymentHistory(bills: List<RecurringBill>): Int {
        if (bills.isEmpty()) return 15 // Neutral if no bills
        
        val overdue = bills.count { it.isOverdue() }
        val total = bills.size
        val onTimeRatio = 1.0 - (overdue.toDouble() / total)
        
        return when {
            onTimeRatio >= 1.0 -> 20
            onTimeRatio >= 0.8 -> 15
            onTimeRatio >= 0.6 -> 10
            onTimeRatio >= 0.4 -> 5
            else -> 0
        }
    }
    
    private fun calculateEmergencyFund(monthlySavings: Double, monthlyExpenses: Double): Int {
        if (monthlyExpenses <= 0) return 10
        
        // Estimate emergency fund as 3-6 months of expenses
        // We don't have actual savings balance, so estimate from monthly savings
        val estimatedMonthsCovered = if (monthlySavings > 0) {
            // Assume they've been saving for some time
            (monthlySavings * 6) / monthlyExpenses // Rough estimate
        } else 0.0
        
        return when {
            estimatedMonthsCovered >= 6 -> 15
            estimatedMonthsCovered >= 3 -> 12
            estimatedMonthsCovered >= 1 -> 8
            estimatedMonthsCovered > 0 -> 5
            else -> 0
        }
    }
    
    private fun calculateDebtToIncome(expenses: List<Transaction>, totalIncome: Double): Int {
        if (totalIncome <= 0) return 10
        
        val debtPayments = expenses
            .filter { Category.fromSlug(it.category) in listOf(
                Category.OTHER
            ) }
            .sumOf { it.amount }
        
        // Simplified - in reality would track loan/credit card payments
        val debtRatio = if (totalIncome > 0) debtPayments / totalIncome else 0.0
        
        return when {
            debtRatio <= 0.2 -> 15
            debtRatio <= 0.3 -> 12
            debtRatio <= 0.4 -> 8
            debtRatio <= 0.5 -> 5
            else -> 0
        }
    }
    
    private fun generateInsights(
        breakdown: Breakdown,
        savingsRate: Double,
        income: Double,
        expenses: Double,
        bills: List<RecurringBill>
    ): List<HealthInsight> {
        val insights = mutableListOf<HealthInsight>()
        
        // Savings rate insight
        if (savingsRate >= 20) {
            insights.add(HealthInsight(
                InsightType.POSITIVE,
                "Excellent savings rate!",
                "You're saving ${savingsRate.toInt()}% of your income. Keep it up!",
                false
            ))
        } else if (savingsRate < 10 && savingsRate > 0) {
            insights.add(HealthInsight(
                InsightType.WARNING,
                "Low savings rate",
                "You're only saving ${savingsRate.toInt()}% of income. Aim for 20%+",
                true,
                "Review expenses"
            ))
        } else if (savingsRate <= 0) {
            insights.add(HealthInsight(
                InsightType.CRITICAL,
                "Spending exceeds income",
                "You spent more than you earned this month",
                true,
                "Cut expenses"
            ))
        }
        
        // Bill insights
        val overdueBills = bills.filter { it.isOverdue() }
        if (overdueBills.isNotEmpty()) {
            insights.add(HealthInsight(
                InsightType.CRITICAL,
                "${overdueBills.size} overdue bill(s)",
                "Pay now to avoid late fees and credit impact",
                true,
                "View bills"
            ))
        }
        
        val upcomingBills = bills.filter { it.needsReminder() }
        if (upcomingBills.isNotEmpty()) {
            insights.add(HealthInsight(
                InsightType.WARNING,
                "${upcomingBills.size} bill(s) due soon",
                "Upcoming: ${upcomingBills.joinToString(", ") { it.name }}",
                true,
                "View bills"
            ))
        }
        
        // Budget insight
        if (breakdown.budgetAdherence.score < 15) {
            insights.add(HealthInsight(
                InsightType.WARNING,
                "Budget adherence needs work",
                "Expenses are high relative to income",
                true,
                "Set budgets"
            ))
        }
        
        return insights
    }
}

class CalculateSavingsProjectionUseCase @Inject constructor(
    private val transactionRepository: TransactionRepository,
    private val categorizeExpense: CategorizeExpenseUseCase
) {
    operator fun invoke(): Flow<SavingsProjection> = transactionRepository.getAllTransactions()
        .map { transactions ->
            calculateProjection(transactions)
        }
    
    private fun calculateProjection(transactions: List<Transaction>): SavingsProjection {
        val now = System.currentTimeMillis()
        val cal = java.util.Calendar.getInstance()
        cal.timeInMillis = now
        cal.set(java.util.Calendar.DAY_OF_MONTH, 1)
        cal.set(java.util.Calendar.HOUR_OF_DAY, 0)
        cal.set(java.util.Calendar.MINUTE, 0)
        cal.set(java.util.Calendar.SECOND, 0)
        cal.set(java.util.Calendar.MILLISECOND, 0)
        val monthStart = cal.timeInMillis
        
        val thisMonthTxns = transactions.filter { it.timestamp >= monthStart }
        val expenses = thisMonthTxns.filter { it.type == TransactionType.EXPENSE }
        val income = thisMonthTxns.filter { it.type == TransactionType.INCOME }
        
        val totalIncome = income.sumOf { it.amount }
        val totalExpenses = expenses.sumOf { it.amount }
        val currentSavings = totalIncome - totalExpenses
        
        // Categorize expenses
        val categorized = categorizeExpense.categorizeAll(expenses)
        val nonUsefulTotal = categorized
            .filter { it.second.classification == com.phi.nance.domain.model.Classification.NON_USEFUL }
            .sumOf { it.first.amount }
        
        val usefulTotal = categorized
            .filter { it.second.classification == com.phi.nance.domain.model.Classification.USEFUL }
            .sumOf { it.first.amount }
        
        val projections = listOf(5, 10, 15, 20, 25).map { percent ->
            val reduction = nonUsefulTotal * percent / 100
            val newMonthlySavings = currentSavings + reduction
            val annualIncrease = reduction * 12
            ProjectionPoint(
                reductionPercent = percent,
                monthlySavingsIncrease = reduction,
                annualSavingsIncrease = annualIncrease,
                newMonthlySavings = newMonthlySavings,
                description = "Reduce non-essential spend by $percent%"
            )
        }
        
        return SavingsProjection(
            currentMonthlySavings = currentSavings,
            currentNonUsefulSpend = nonUsefulTotal,
            projections = projections
        )
    }
}