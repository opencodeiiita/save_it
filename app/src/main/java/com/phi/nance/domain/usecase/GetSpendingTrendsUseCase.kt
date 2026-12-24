package com.phi.nance.domain.usecase

import com.phi.nance.domain.model.DailySpendingPoint
import com.phi.nance.domain.model.FinancialSummary
import com.phi.nance.domain.model.MetricComparison
import com.phi.nance.domain.model.Money
import com.phi.nance.domain.model.MonthlySpendingPoint
import com.phi.nance.domain.model.MonthlySpendingTrends
import com.phi.nance.domain.model.PeriodComparison
import com.phi.nance.domain.model.Transaction
import com.phi.nance.domain.model.TransactionType
import com.phi.nance.domain.model.YearlySpendingTrends
import com.phi.nance.domain.model.money
import com.phi.nance.domain.model.sumOfMoney
import com.phi.nance.domain.repository.TransactionRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.math.BigDecimal
import java.math.RoundingMode
import java.util.Calendar
import java.util.TimeZone

/**
 * Computes daily spending trends, monthly spending trends, period-over-period comparisons,
 * and financial summaries using minor-unit [Money] arithmetic and reactive [Flow] streams.
 */
class GetSpendingTrendsUseCase(
    private val transactionRepository: TransactionRepository
) {

    /**
     * Observes [MonthlySpendingTrends] for [year] and 1-based [month] (1..12).
     *
     * Queries a single contiguous range covering both the previous month and the selected month
     * so additions, updates, and deletions in either month trigger automatic recalculation.
     */
    fun observeMonthlyTrends(
        year: Int,
        month: Int,
        timeZone: TimeZone = TimeZone.getDefault()
    ): Flow<MonthlySpendingTrends> {
        require(month in 1..12) { "Month must be between 1 and 12, got $month" }
        val (prevYear, prevMonth) = previousMonth(year, month)
        val (prevMonthStart, _) = monthBoundsMillis(prevYear, prevMonth, timeZone)
        val (_, nextMonthStart) = monthBoundsMillis(year, month, timeZone)

        return transactionRepository
            .getTransactionsByDateRange(prevMonthStart, nextMonthStart)
            .map { transactions ->
                calculateMonthlyTrends(
                    year = year,
                    month = month,
                    transactions = transactions,
                    timeZone = timeZone
                )
            }
    }

    /**
     * Observes [YearlySpendingTrends] for [year].
     *
     * Queries a single contiguous range covering both the previous year and the selected year
     * so additions, updates, and deletions in either year trigger automatic recalculation.
     */
    fun observeYearlyTrends(
        year: Int,
        timeZone: TimeZone = TimeZone.getDefault()
    ): Flow<YearlySpendingTrends> {
        val (prevYearStart, _) = yearBoundsMillis(year - 1, timeZone)
        val (_, nextYearStart) = yearBoundsMillis(year, timeZone)

        return transactionRepository
            .getTransactionsByDateRange(prevYearStart, nextYearStart)
            .map { transactions ->
                calculateYearlyTrends(
                    year = year,
                    transactions = transactions,
                    timeZone = timeZone
                )
            }
    }

    /**
     * Calculates daily trends, summary, and previous-month comparison for ([year], [month]).
     *
     * Average daily spending uses the total number of calendar days in the month (28/29/30/31),
     * including days with zero transactions, as its denominator.
     */
    fun calculateMonthlyTrends(
        year: Int,
        month: Int,
        transactions: List<Transaction>,
        timeZone: TimeZone = TimeZone.getDefault()
    ): MonthlySpendingTrends {
        require(month in 1..12) { "Month must be between 1 and 12, got $month" }
        val (prevYear, prevMonth) = previousMonth(year, month)
        val (prevStart, prevEnd) = monthBoundsMillis(prevYear, prevMonth, timeZone)
        val (monthStart, nextMonthStart) = monthBoundsMillis(year, month, timeZone)

        val previousTransactions = transactions.filter { it.timestamp >= prevStart && it.timestamp < prevEnd }
        val currentTransactions = transactions.filter { it.timestamp >= monthStart && it.timestamp < nextMonthStart }

        val cal = Calendar.getInstance(timeZone).apply {
            clear()
            set(year, month - 1, 1, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)

        val byDay = currentTransactions.groupBy { tx ->
            Calendar.getInstance(timeZone).run {
                timeInMillis = tx.timestamp
                get(Calendar.DAY_OF_MONTH)
            }
        }

        val dailyTrends = (1..daysInMonth).map { dayOfMonth ->
            val dayStartMillis = cal.timeInMillis
            val totals = aggregateTotals(byDay[dayOfMonth].orEmpty())
            cal.add(Calendar.DAY_OF_MONTH, 1)
            DailySpendingPoint(
                year = year,
                month = month,
                dayOfMonth = dayOfMonth,
                dayStartMillis = dayStartMillis,
                income = totals.income,
                expense = totals.expense
            )
        }

        val currentTotals = aggregateTotals(currentTransactions)
        val previousTotals = aggregateTotals(previousTransactions)
        val highestSpendingDay = dailyTrends
            .filter { it.expense > Money.ZERO }
            .maxByOrNull { it.expense }

        val summary = FinancialSummary(
            totalIncome = currentTotals.income,
            totalExpense = currentTotals.expense,
            netSavings = currentTotals.netSavings,
            highestSpendingDay = highestSpendingDay,
            averageDailySpending = calculateAverageDailySpending(currentTotals.expense, daysInMonth)
        )

        return MonthlySpendingTrends(
            year = year,
            month = month,
            dailyTrends = dailyTrends,
            summary = summary,
            comparisonWithPreviousMonth = comparePeriods(currentTotals, previousTotals)
        )
    }

    /**
     * Calculates 12 monthly trends, full-year summary, and previous-year comparison for [year].
     *
     * Internally aggregates daily expense totals across the entire year so
     * [FinancialSummary.highestSpendingDay] reflects the highest-spending calendar day of the year
     * even though [YearlySpendingTrends.monthlyTrends] exposes only 12 monthly entries.
     *
     * Average daily spending uses the total number of calendar days in the year (365 or 366),
     * including days with zero transactions, as its denominator.
     */
    fun calculateYearlyTrends(
        year: Int,
        transactions: List<Transaction>,
        timeZone: TimeZone = TimeZone.getDefault()
    ): YearlySpendingTrends {
        val (prevYearStart, prevYearEnd) = yearBoundsMillis(year - 1, timeZone)
        val (yearStart, nextYearStart) = yearBoundsMillis(year, timeZone)

        val previousTransactions = transactions.filter { it.timestamp >= prevYearStart && it.timestamp < prevYearEnd }
        val currentTransactions = transactions.filter { it.timestamp >= yearStart && it.timestamp < nextYearStart }

        val cal = Calendar.getInstance(timeZone).apply {
            clear()
            set(year, Calendar.JANUARY, 1, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val daysInYear = cal.getActualMaximum(Calendar.DAY_OF_YEAR)

        val byMonth = currentTransactions.groupBy { tx ->
            Calendar.getInstance(timeZone).run {
                timeInMillis = tx.timestamp
                get(Calendar.MONTH) + 1
            }
        }

        val monthlyTrends = (1..12).map { month ->
            val monthStartMillis = cal.timeInMillis
            val totals = aggregateTotals(byMonth[month].orEmpty())
            cal.add(Calendar.MONTH, 1)
            MonthlySpendingPoint(
                year = year,
                month = month,
                monthStartMillis = monthStartMillis,
                income = totals.income,
                expense = totals.expense
            )
        }

        val currentTotals = aggregateTotals(currentTransactions)
        val previousTotals = aggregateTotals(previousTransactions)
        val highestSpendingDay = findHighestSpendingDay(currentTransactions, timeZone)

        val summary = FinancialSummary(
            totalIncome = currentTotals.income,
            totalExpense = currentTotals.expense,
            netSavings = currentTotals.netSavings,
            highestSpendingDay = highestSpendingDay,
            averageDailySpending = calculateAverageDailySpending(currentTotals.expense, daysInYear)
        )

        return YearlySpendingTrends(
            year = year,
            monthlyTrends = monthlyTrends,
            summary = summary,
            comparisonWithPreviousYear = comparePeriods(currentTotals, previousTotals)
        )
    }

    private fun findHighestSpendingDay(
        transactions: List<Transaction>,
        timeZone: TimeZone
    ): DailySpendingPoint? {
        if (transactions.isEmpty()) return null

        val totalsByDay = transactions
            .groupBy { tx ->
                Calendar.getInstance(timeZone).run {
                    timeInMillis = tx.timestamp
                    DayKey(
                        year = get(Calendar.YEAR),
                        month = get(Calendar.MONTH) + 1,
                        dayOfMonth = get(Calendar.DAY_OF_MONTH)
                    )
                }
            }
            .mapValues { (_, dayTransactions) -> aggregateTotals(dayTransactions) }

        val highest = totalsByDay.entries
            .filter { it.value.expense > Money.ZERO }
            .sortedWith(compareBy({ it.key.year }, { it.key.month }, { it.key.dayOfMonth }))
            .maxByOrNull { it.value.expense }
            ?: return null

        val dayStartMillis = Calendar.getInstance(timeZone).apply {
            clear()
            set(highest.key.year, highest.key.month - 1, highest.key.dayOfMonth, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        return DailySpendingPoint(
            year = highest.key.year,
            month = highest.key.month,
            dayOfMonth = highest.key.dayOfMonth,
            dayStartMillis = dayStartMillis,
            income = highest.value.income,
            expense = highest.value.expense
        )
    }

    private fun aggregateTotals(transactions: List<Transaction>): PeriodTotals {
        val income = transactions
            .filter { it.type == TransactionType.INCOME }
            .sumOfMoney { it.money }
        val expense = transactions
            .filter { it.type == TransactionType.EXPENSE }
            .sumOfMoney { it.money }
        return PeriodTotals(income = income, expense = expense)
    }

    private fun comparePeriods(
        current: PeriodTotals,
        previous: PeriodTotals
    ): PeriodComparison = PeriodComparison(
        income = compareMetric(current.income, previous.income),
        expense = compareMetric(current.expense, previous.expense),
        netSavingsDifference = current.netSavings - previous.netSavings
    )

    private fun compareMetric(current: Money, previous: Money): MetricComparison {
        val difference = current - previous
        return MetricComparison(
            current = current,
            previous = previous,
            difference = difference,
            percentageChange = calculatePercentageChange(difference, previous)
        )
    }

    private fun calculatePercentageChange(difference: Money, previous: Money): BigDecimal? {
        if (previous == Money.ZERO) return null
        return BigDecimal.valueOf(difference.minorUnits)
            .multiply(ONE_HUNDRED)
            .divide(BigDecimal.valueOf(previous.minorUnits), PERCENT_SCALE, RoundingMode.HALF_UP)
    }

    private fun calculateAverageDailySpending(totalExpense: Money, dayCount: Int): Money {
        if (totalExpense == Money.ZERO) return Money.ZERO
        val avgMinorUnits = BigDecimal.valueOf(totalExpense.minorUnits)
            .divide(BigDecimal.valueOf(dayCount.toLong()), 0, RoundingMode.HALF_UP)
            .longValueExact()
        return Money(avgMinorUnits)
    }

    /**
     * Returns half-open [startInclusive, endExclusive) epoch millisecond bounds for ([year], [month]).
     */
    private fun monthBoundsMillis(
        year: Int,
        month: Int,
        timeZone: TimeZone
    ): Pair<Long, Long> {
        require(month in 1..12) { "Month must be between 1 and 12, got $month" }
        val cal = Calendar.getInstance(timeZone).apply {
            clear()
            set(year, month - 1, 1, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val startMillis = cal.timeInMillis
        cal.add(Calendar.MONTH, 1)
        val endExclusiveMillis = cal.timeInMillis
        return startMillis to endExclusiveMillis
    }

    /**
     * Returns half-open [startInclusive, endExclusive) epoch millisecond bounds for [year].
     */
    private fun yearBoundsMillis(
        year: Int,
        timeZone: TimeZone
    ): Pair<Long, Long> {
        val cal = Calendar.getInstance(timeZone).apply {
            clear()
            set(year, Calendar.JANUARY, 1, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val startMillis = cal.timeInMillis
        cal.add(Calendar.YEAR, 1)
        val endExclusiveMillis = cal.timeInMillis
        return startMillis to endExclusiveMillis
    }

    private fun previousMonth(year: Int, month: Int): Pair<Int, Int> =
        if (month == 1) (year - 1) to 12 else year to (month - 1)

    private data class PeriodTotals(
        val income: Money,
        val expense: Money
    ) {
        val netSavings: Money get() = income - expense
    }

    private data class DayKey(
        val year: Int,
        val month: Int,
        val dayOfMonth: Int
    )

    companion object {
        private val ONE_HUNDRED = BigDecimal.valueOf(100)
        private const val PERCENT_SCALE = 2
    }
}
