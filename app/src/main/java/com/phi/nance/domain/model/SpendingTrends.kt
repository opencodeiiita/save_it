package com.phi.nance.domain.model

import java.math.BigDecimal

/**
 * Aggregated income and expenses for a single calendar day.
 * All monetary values use minor-unit [Money] arithmetic.
 */
data class DailySpendingPoint(
    val year: Int,
    val month: Int,
    val dayOfMonth: Int,
    val dayStartMillis: Long,
    val income: Money,
    val expense: Money
) {
    val netSavings: Money get() = income - expense
}

/**
 * Aggregated income and expenses for a single calendar month.
 * All monetary values use minor-unit [Money] arithmetic.
 */
data class MonthlySpendingPoint(
    val year: Int,
    val month: Int,
    val monthStartMillis: Long,
    val income: Money,
    val expense: Money
) {
    val netSavings: Money get() = income - expense
}

/**
 * Comparison of a single monetary metric against the previous period.
 * [percentageChange] is rounded half-up to 2 decimal places, or `null` when [previous] is zero.
 */
data class MetricComparison(
    val current: Money,
    val previous: Money,
    val difference: Money,
    val percentageChange: BigDecimal?
)

/**
 * Period-over-period comparison for income, expenses, and net savings.
 * [netSavingsDifference] equals current net savings minus previous net savings.
 */
data class PeriodComparison(
    val income: MetricComparison,
    val expense: MetricComparison,
    val netSavingsDifference: Money
)

/**
 * Financial summary for a calendar period (month or year).
 *
 * [highestSpendingDay] is the earliest calendar day with the highest expense strictly greater
 * than [Money.ZERO], or `null` if no expenses occurred in the period.
 *
 * [averageDailySpending] is total expense divided by the total number of calendar days in the
 * period (including days with zero transactions), rounded half-up to the nearest minor unit.
 */
data class FinancialSummary(
    val totalIncome: Money,
    val totalExpense: Money,
    val netSavings: Money,
    val highestSpendingDay: DailySpendingPoint?,
    val averageDailySpending: Money
)

/**
 * Daily trends, summary, and previous-month comparison for a selected month.
 */
data class MonthlySpendingTrends(
    val year: Int,
    val month: Int,
    val dailyTrends: List<DailySpendingPoint>,
    val summary: FinancialSummary,
    val comparisonWithPreviousMonth: PeriodComparison
)

/**
 * Twelve monthly trends, full-year summary, and previous-year comparison for a selected year.
 */
data class YearlySpendingTrends(
    val year: Int,
    val monthlyTrends: List<MonthlySpendingPoint>,
    val summary: FinancialSummary,
    val comparisonWithPreviousYear: PeriodComparison
)
