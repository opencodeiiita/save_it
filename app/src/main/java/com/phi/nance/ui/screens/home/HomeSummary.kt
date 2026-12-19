package com.phi.nance.ui.screens.home

import com.phi.nance.domain.model.Account
import com.phi.nance.domain.model.Transaction
import com.phi.nance.domain.model.TransactionType
import com.phi.nance.domain.model.sumOfAmounts
import com.phi.nance.domain.model.totalAmount
import com.phi.nance.ui.util.formatAmount
import java.util.Calendar
import java.util.Currency
import java.util.Locale
import kotlin.math.abs

/* Calculations behind the dashboard. No Compose or Android here, so they can be unit tested. */

enum class SpendingPeriod(val label: String, val phrase: String) {
    TODAY("Today", "today"),
    MONTH("Month", "this month"),
    YEAR("Year", "this year")
}

data class PeriodTotals(val spent: Double, val income: Double) {
    val net: Double get() = listOf(income, -spent).sumOfAmounts { it }
}

enum class BudgetLevel { ON_TRACK, CLOSE, OVER }

/** Progress against the spending limit of one period. Limits cover all accounts together. */
data class BudgetProgress(val spent: Double, val limit: Double) {
    val fraction: Double get() = spent / limit
    val remaining: Double get() = listOf(limit, -spent).sumOfAmounts { it }
    val level: BudgetLevel
        get() = when {
            spent > limit               -> BudgetLevel.OVER
            fraction >= CLOSE_THRESHOLD -> BudgetLevel.CLOSE
            else                        -> BudgetLevel.ON_TRACK
        }

    private companion object {
        const val CLOSE_THRESHOLD = 0.8
    }
}

data class DaySpending(val dayStart: Long, val amount: Double)

fun HomeUiState.totalsFor(period: SpendingPeriod): PeriodTotals = when (period) {
    SpendingPeriod.TODAY -> PeriodTotals(dailyExpenses, dailyIncome)
    SpendingPeriod.MONTH -> PeriodTotals(monthlyExpenses, monthlyIncome)
    SpendingPeriod.YEAR  -> PeriodTotals(yearlyExpenses, yearlyIncome)
}

/** Null when the user has not set a limit for [period]. */
fun HomeUiState.budgetFor(period: SpendingPeriod): BudgetProgress? {
    val (spent, limit) = when (period) {
        SpendingPeriod.TODAY -> globalDailyExpenses to preferences.dailyCap
        SpendingPeriod.MONTH -> globalMonthlyExpenses to preferences.monthlyCap
        SpendingPeriod.YEAR  -> globalYearlyExpenses to preferences.yearlyCap
    }
    return if (limit > 0.0) BudgetProgress(spent, limit) else null
}

/**
 * Opening balance plus income minus expenses. [selectedAccountId] 0 means all accounts;
 * [transactions] must already be filtered to that selection.
 */
fun balanceOf(
    accounts: List<Account>,
    selectedAccountId: Long,
    transactions: List<Transaction>
): Double {
    val opening = accounts
        .filter { selectedAccountId == 0L || it.id == selectedAccountId }
        .map { it.initialBalance }
    return (opening + transactions.map { it.signedAmount }).sumOfAmounts { it }
}

val Transaction.signedAmount: Double
    get() = if (type == TransactionType.INCOME) amount else -amount

/** Spending per day for the seven days ending at [now], oldest first. Empty days are zero. */
fun lastSevenDays(transactions: List<Transaction>, now: Long): List<DaySpending> {
    val perDay = transactions
        .filter { it.type == TransactionType.EXPENSE }
        .groupBy { startOfDay(it.timestamp) }
        .mapValues { (_, list) -> list.totalAmount() }

    return (6 downTo 0).map { daysAgo ->
        val day = Calendar.getInstance().apply {
            timeInMillis = startOfDay(now)
            add(Calendar.DAY_OF_YEAR, -daysAgo)
        }.timeInMillis
        DaySpending(day, perDay[day] ?: 0.0)
    }
}

/** Days left in the current month, counting today. */
fun daysLeftInMonth(now: Long): Int = Calendar.getInstance().run {
    timeInMillis = now
    getActualMaximum(Calendar.DAY_OF_MONTH) - get(Calendar.DAY_OF_MONTH) + 1
}

private fun startOfDay(timestamp: Long): Long = Calendar.getInstance().apply {
    timeInMillis = timestamp
    set(Calendar.HOUR_OF_DAY, 0)
    set(Calendar.MINUTE, 0)
    set(Calendar.SECOND, 0)
    set(Calendar.MILLISECOND, 0)
}.timeInMillis

/** "₹1,250", "−₹99.50": [formatAmount] with the currency symbol, or the code when there is none. */
fun formatCurrency(amount: Double, currencyCode: String, locale: Locale = Locale.getDefault()): String {
    val symbol = runCatching { Currency.getInstance(currencyCode).getSymbol(locale) }
        .getOrDefault(currencyCode)
    val gap  = if (symbol.length > 2) " " else ""
    val sign = if (amount < 0) "−" else ""
    return sign + symbol + gap + formatAmount(abs(amount), locale)
}

/** Always shows the direction, so income and expense differ by more than colour. */
fun formatSignedMoney(amount: Double, currencyCode: String, locale: Locale = Locale.getDefault()): String =
    if (amount > 0) "+" + formatCurrency(amount, currencyCode, locale)
    else formatCurrency(amount, currencyCode, locale)
