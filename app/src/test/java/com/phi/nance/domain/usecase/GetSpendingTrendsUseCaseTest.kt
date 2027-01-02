package com.phi.nance.domain.usecase

import com.phi.nance.domain.model.Category
import com.phi.nance.domain.model.Money
import com.phi.nance.domain.model.MonthlySpendingTrends
import com.phi.nance.domain.model.Transaction
import com.phi.nance.domain.model.TransactionType
import com.phi.nance.domain.model.YearlySpendingTrends
import com.phi.nance.domain.repository.TransactionRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.util.Calendar
import java.util.TimeZone

class GetSpendingTrendsUseCaseTest {

    private val transactionRepo = FakeTrendsTransactionRepository()
    private val useCase = GetSpendingTrendsUseCase(transactionRepo)

    private val utc: TimeZone = TimeZone.getTimeZone("UTC")
    private val ist: TimeZone = TimeZone.getTimeZone("Asia/Kolkata")

    private fun timestampAt(
        year: Int,
        month: Int,
        day: Int,
        hour: Int = 12,
        minute: Int = 0,
        second: Int = 0,
        millis: Int = 0,
        tz: TimeZone = utc
    ): Long = Calendar.getInstance(tz).apply {
        clear()
        set(year, month - 1, day, hour, minute, second)
        set(Calendar.MILLISECOND, millis)
    }.timeInMillis

    private fun expense(
        id: Long = 1L,
        amount: Double,
        timestamp: Long
    ) = Transaction(
        id = id,
        amount = amount,
        title = "Expense $id",
        category = Category.FOOD.label,
        timestamp = timestamp,
        type = TransactionType.EXPENSE
    )

    private fun income(
        id: Long = 100L,
        amount: Double,
        timestamp: Long
    ) = Transaction(
        id = id,
        amount = amount,
        title = "Income $id",
        category = Category.OTHER.label,
        timestamp = timestamp,
        type = TransactionType.INCOME
    )

    // 1. Empty transaction history
    @Test
    fun `empty transaction history produces zero-filled monthly and yearly results`() {
        val monthly = useCase.calculateMonthlyTrends(2026, 4, emptyList(), utc)
        assertEquals(30, monthly.dailyTrends.size)
        assertEquals((1..30).toList(), monthly.dailyTrends.map { it.dayOfMonth })
        assertTrue(monthly.dailyTrends.all { it.income == Money.ZERO && it.expense == Money.ZERO && it.netSavings == Money.ZERO })
        assertEquals(Money.ZERO, monthly.summary.totalIncome)
        assertEquals(Money.ZERO, monthly.summary.totalExpense)
        assertEquals(Money.ZERO, monthly.summary.netSavings)
        assertNull(monthly.summary.highestSpendingDay)
        assertEquals(Money.ZERO, monthly.summary.averageDailySpending)
        assertEquals(Money.ZERO, monthly.comparisonWithPreviousMonth.income.difference)
        assertNull(monthly.comparisonWithPreviousMonth.income.percentageChange)
        assertEquals(Money.ZERO, monthly.comparisonWithPreviousMonth.expense.difference)
        assertNull(monthly.comparisonWithPreviousMonth.expense.percentageChange)
        assertEquals(Money.ZERO, monthly.comparisonWithPreviousMonth.netSavingsDifference)

        val yearly = useCase.calculateYearlyTrends(2026, emptyList(), utc)
        assertEquals(12, yearly.monthlyTrends.size)
        assertEquals((1..12).toList(), yearly.monthlyTrends.map { it.month })
        assertTrue(yearly.monthlyTrends.all { it.income == Money.ZERO && it.expense == Money.ZERO && it.netSavings == Money.ZERO })
        assertEquals(Money.ZERO, yearly.summary.totalIncome)
        assertEquals(Money.ZERO, yearly.summary.totalExpense)
        assertEquals(Money.ZERO, yearly.summary.netSavings)
        assertNull(yearly.summary.highestSpendingDay)
        assertEquals(Money.ZERO, yearly.summary.averageDailySpending)
        assertNull(yearly.comparisonWithPreviousYear.income.percentageChange)
        assertNull(yearly.comparisonWithPreviousYear.expense.percentageChange)
        assertEquals(Money.ZERO, yearly.comparisonWithPreviousYear.netSavingsDifference)
    }

    // 2. Income-only periods
    @Test
    fun `income-only period reports positive net savings, null highest spending day and zero average`() {
        val txs = listOf(
            income(id = 1, amount = 2_500.0, timestamp = timestampAt(2026, 6, 5)),
            income(id = 2, amount = 1_500.0, timestamp = timestampAt(2026, 6, 20))
        )

        val monthly = useCase.calculateMonthlyTrends(2026, 6, txs, utc)
        assertEquals(Money.fromDouble(4_000.0), monthly.summary.totalIncome)
        assertEquals(Money.ZERO, monthly.summary.totalExpense)
        assertEquals(Money.fromDouble(4_000.0), monthly.summary.netSavings)
        assertNull(monthly.summary.highestSpendingDay)
        assertEquals(Money.ZERO, monthly.summary.averageDailySpending)

        val yearly = useCase.calculateYearlyTrends(2026, txs, utc)
        assertEquals(Money.fromDouble(4_000.0), yearly.summary.totalIncome)
        assertEquals(Money.ZERO, yearly.summary.totalExpense)
        assertEquals(Money.fromDouble(4_000.0), yearly.summary.netSavings)
        assertNull(yearly.summary.highestSpendingDay)
        assertEquals(Money.ZERO, yearly.summary.averageDailySpending)
    }

    // 3. Expense-only periods
    @Test
    fun `expense-only period reports negative net savings and accurate daily stats`() {
        val txs = listOf(
            expense(id = 1, amount = 600.0, timestamp = timestampAt(2026, 4, 2)),
            expense(id = 2, amount = 300.0, timestamp = timestampAt(2026, 4, 15))
        )

        val monthly = useCase.calculateMonthlyTrends(2026, 4, txs, utc)
        assertEquals(Money.ZERO, monthly.summary.totalIncome)
        assertEquals(Money.fromDouble(900.0), monthly.summary.totalExpense)
        assertEquals(Money.fromDouble(-900.0), monthly.summary.netSavings)
        assertEquals(2, monthly.summary.highestSpendingDay?.dayOfMonth)
        // 900.00 / 30 days = 30.00
        assertEquals(Money.fromDouble(30.0), monthly.summary.averageDailySpending)
    }

    // 4. Days with no transactions
    @Test
    fun `daily trends include every calendar day in chronological order with zero-filled gaps`() {
        val txs = listOf(
            expense(id = 1, amount = 100.0, timestamp = timestampAt(2026, 3, 25)),
            income(id = 2, amount = 500.0, timestamp = timestampAt(2026, 3, 3))
        )

        val monthly = useCase.calculateMonthlyTrends(2026, 3, txs, utc)
        assertEquals(31, monthly.dailyTrends.size)
        assertEquals((1..31).toList(), monthly.dailyTrends.map { it.dayOfMonth })
        assertEquals(Money.fromDouble(500.0), monthly.dailyTrends[2].income)
        assertEquals(Money.ZERO, monthly.dailyTrends[2].expense)
        assertEquals(Money.fromDouble(100.0), monthly.dailyTrends[24].expense)
        assertEquals(Money.ZERO, monthly.dailyTrends[0].income)
        assertEquals(Money.ZERO, monthly.dailyTrends[0].expense)
        assertEquals(timestampAt(2026, 3, 1, 0, 0, 0, 0), monthly.dailyTrends.first().dayStartMillis)
        assertEquals(timestampAt(2026, 3, 31, 0, 0, 0, 0), monthly.dailyTrends.last().dayStartMillis)
    }

    // 5. Months with no transactions
    @Test
    fun `yearly trends include all twelve months in chronological order with zero-filled gaps`() {
        val txs = listOf(
            income(id = 1, amount = 3_000.0, timestamp = timestampAt(2026, 11, 10)),
            expense(id = 2, amount = 800.0, timestamp = timestampAt(2026, 2, 14))
        )

        val yearly = useCase.calculateYearlyTrends(2026, txs, utc)
        assertEquals(12, yearly.monthlyTrends.size)
        assertEquals((1..12).toList(), yearly.monthlyTrends.map { it.month })
        assertEquals(Money.ZERO, yearly.monthlyTrends[0].income)
        assertEquals(Money.ZERO, yearly.monthlyTrends[0].expense)
        assertEquals(Money.fromDouble(800.0), yearly.monthlyTrends[1].expense)
        assertEquals(Money.fromDouble(3_000.0), yearly.monthlyTrends[10].income)
        assertEquals(timestampAt(2026, 1, 1, 0, 0, 0, 0), yearly.monthlyTrends.first().monthStartMillis)
        assertEquals(timestampAt(2026, 12, 1, 0, 0, 0, 0), yearly.monthlyTrends.last().monthStartMillis)
    }

    // 6. Month transitions (January <-> December, December <-> January, exact boundaries)
    @Test
    fun `january compares with previous december and excludes exact boundary instants`() {
        val txs = listOf(
            // Belongs to Nov 2025 (excluded from Dec 2025)
            expense(id = 1, amount = 999.0, timestamp = timestampAt(2025, 11, 30, 23, 59, 59, 999)),
            // Exact start and end of Dec 2025
            income(id = 2, amount = 2_000.0, timestamp = timestampAt(2025, 12, 1, 0, 0, 0, 0)),
            expense(id = 3, amount = 1_000.0, timestamp = timestampAt(2025, 12, 31, 23, 59, 59, 999)),
            // Exact start and end of Jan 2026
            income(id = 4, amount = 2_500.0, timestamp = timestampAt(2026, 1, 1, 0, 0, 0, 0)),
            expense(id = 5, amount = 1_000.0, timestamp = timestampAt(2026, 1, 31, 23, 59, 59, 999)),
            // Exact start of Feb 2026 (excluded from Jan 2026)
            expense(id = 6, amount = 888.0, timestamp = timestampAt(2026, 2, 1, 0, 0, 0, 0))
        )

        val jan = useCase.calculateMonthlyTrends(2026, 1, txs, utc)
        assertEquals(Money.fromDouble(2_500.0), jan.summary.totalIncome)
        assertEquals(Money.fromDouble(1_000.0), jan.summary.totalExpense)
        assertEquals(Money.fromDouble(1_500.0), jan.summary.netSavings)

        val comparison = jan.comparisonWithPreviousMonth
        assertEquals(Money.fromDouble(2_000.0), comparison.income.previous)
        assertEquals(Money.fromDouble(500.0), comparison.income.difference)
        assertEquals(BigDecimal("25.00"), comparison.income.percentageChange)
        assertEquals(Money.fromDouble(1_000.0), comparison.expense.previous)
        assertEquals(Money.ZERO, comparison.expense.difference)
        assertEquals(BigDecimal("0.00"), comparison.expense.percentageChange)
        // Net savings went from 1,000 to 1,500 => +500
        assertEquals(Money.fromDouble(500.0), comparison.netSavingsDifference)
    }

    @Test
    fun `december excludes exact start of following january`() {
        val txs = listOf(
            expense(id = 1, amount = 400.0, timestamp = timestampAt(2026, 11, 15)),
            expense(id = 2, amount = 500.0, timestamp = timestampAt(2026, 12, 31, 23, 59, 59, 999)),
            expense(id = 3, amount = 700.0, timestamp = timestampAt(2027, 1, 1, 0, 0, 0, 0))
        )

        val dec = useCase.calculateMonthlyTrends(2026, 12, txs, utc)
        assertEquals(Money.fromDouble(500.0), dec.summary.totalExpense)
        assertEquals(Money.fromDouble(400.0), dec.comparisonWithPreviousMonth.expense.previous)
        assertEquals(Money.fromDouble(100.0), dec.comparisonWithPreviousMonth.expense.difference)
        assertEquals(BigDecimal("25.00"), dec.comparisonWithPreviousMonth.expense.percentageChange)
    }

    // 7. Year transitions
    @Test
    fun `yearly comparison crosses year boundaries cleanly and computes net savings difference`() {
        val txs = listOf(
            // Excluded from 2025
            income(id = 1, amount = 9_999.0, timestamp = timestampAt(2024, 12, 31, 23, 59, 59, 999)),
            // 2025: income 10,000, expense 6,000 => net 4,000
            income(id = 2, amount = 10_000.0, timestamp = timestampAt(2025, 1, 1, 0, 0, 0, 0)),
            expense(id = 3, amount = 6_000.0, timestamp = timestampAt(2025, 12, 31, 23, 59, 59, 999)),
            // 2026: income 12,000, expense 7,500 => net 4,500
            income(id = 4, amount = 12_000.0, timestamp = timestampAt(2026, 1, 1, 0, 0, 0, 0)),
            expense(id = 5, amount = 7_500.0, timestamp = timestampAt(2026, 12, 31, 23, 59, 59, 999)),
            // Excluded from 2026
            expense(id = 6, amount = 8_888.0, timestamp = timestampAt(2027, 1, 1, 0, 0, 0, 0))
        )

        val result = useCase.calculateYearlyTrends(2026, txs, utc)
        assertEquals(Money.fromDouble(12_000.0), result.summary.totalIncome)
        assertEquals(Money.fromDouble(7_500.0), result.summary.totalExpense)
        assertEquals(Money.fromDouble(4_500.0), result.summary.netSavings)

        val cmp = result.comparisonWithPreviousYear
        assertEquals(Money.fromDouble(2_000.0), cmp.income.difference)
        assertEquals(BigDecimal("20.00"), cmp.income.percentageChange)
        assertEquals(Money.fromDouble(1_500.0), cmp.expense.difference)
        assertEquals(BigDecimal("25.00"), cmp.expense.percentageChange)
        assertEquals(Money.fromDouble(500.0), cmp.netSavingsDifference)
    }

    // 8. Leap years
    @Test
    fun `february and full year respect leap year and non-leap year day counts`() {
        val leapFebTx = listOf(
            expense(id = 1, amount = 290.0, timestamp = timestampAt(2024, 2, 29))
        )
        val leapFeb = useCase.calculateMonthlyTrends(2024, 2, leapFebTx, utc)
        assertEquals(29, leapFeb.dailyTrends.size)
        assertEquals(Money.fromDouble(290.0), leapFeb.dailyTrends[28].expense)
        // 290.00 / 29 = 10.00
        assertEquals(Money.fromDouble(10.0), leapFeb.summary.averageDailySpending)

        val nonLeapFebTx = listOf(
            expense(id = 2, amount = 280.0, timestamp = timestampAt(2026, 2, 28))
        )
        val nonLeapFeb = useCase.calculateMonthlyTrends(2026, 2, nonLeapFebTx, utc)
        assertEquals(28, nonLeapFeb.dailyTrends.size)
        // 280.00 / 28 = 10.00
        assertEquals(Money.fromDouble(10.0), nonLeapFeb.summary.averageDailySpending)

        val leapYearTx = listOf(
            expense(id = 3, amount = 366.0, timestamp = timestampAt(2024, 2, 29))
        )
        val leapYear = useCase.calculateYearlyTrends(2024, leapYearTx, utc)
        // 366.00 / 366 = 1.00
        assertEquals(Money.fromDouble(1.0), leapYear.summary.averageDailySpending)

        val nonLeapYearTx = listOf(
            expense(id = 4, amount = 365.0, timestamp = timestampAt(2026, 7, 1))
        )
        val nonLeapYear = useCase.calculateYearlyTrends(2026, nonLeapYearTx, utc)
        // 365.00 / 365 = 1.00
        assertEquals(Money.fromDouble(1.0), nonLeapYear.summary.averageDailySpending)
    }

    // 9. Previous-period values of zero
    @Test
    fun `previous period zero returns null percentage change while keeping exact absolute difference`() {
        val currentOnly = listOf(
            income(id = 1, amount = 1_200.0, timestamp = timestampAt(2026, 5, 10)),
            expense(id = 2, amount = 700.0, timestamp = timestampAt(2026, 5, 12))
        )

        val monthly = useCase.calculateMonthlyTrends(2026, 5, currentOnly, utc)
        val cmp = monthly.comparisonWithPreviousMonth
        assertEquals(Money.fromDouble(1_200.0), cmp.income.difference)
        assertNull(cmp.income.percentageChange)
        assertEquals(Money.fromDouble(700.0), cmp.expense.difference)
        assertNull(cmp.expense.percentageChange)
        assertEquals(Money.fromDouble(500.0), cmp.netSavingsDifference)
    }

    // 10. Positive and negative percentage changes + rounding
    @Test
    fun `percentage changes handle positive, negative, unchanged and half-up rounding`() {
        val txs = listOf(
            // Previous month (April): income 300, expense 400 => net -100
            income(id = 1, amount = 300.0, timestamp = timestampAt(2026, 4, 10)),
            expense(id = 2, amount = 400.0, timestamp = timestampAt(2026, 4, 11)),
            // Current month (May): income 400 (+33.33%), expense 300 (-25.00%) => net +100 (diff +200)
            income(id = 3, amount = 400.0, timestamp = timestampAt(2026, 5, 10)),
            expense(id = 4, amount = 300.0, timestamp = timestampAt(2026, 5, 11))
        )

        val monthly = useCase.calculateMonthlyTrends(2026, 5, txs, utc)
        val cmp = monthly.comparisonWithPreviousMonth
        assertEquals(Money.fromDouble(100.0), cmp.income.difference)
        assertEquals(BigDecimal("33.33"), cmp.income.percentageChange)
        assertEquals(Money.fromDouble(-100.0), cmp.expense.difference)
        assertEquals(BigDecimal("-25.00"), cmp.expense.percentageChange)
        assertEquals(Money.fromDouble(200.0), cmp.netSavingsDifference)
    }

    // 11. Monetary decimal precision
    @Test
    fun `decimal totals avoid floating-point drift using exact minor units`() {
        val txs = listOf(
            expense(id = 1, amount = 0.1, timestamp = timestampAt(2026, 8, 1)),
            expense(id = 2, amount = 0.2, timestamp = timestampAt(2026, 8, 1)),
            expense(id = 3, amount = 2.675, timestamp = timestampAt(2026, 8, 2)), // HALF_UP -> 2.68
            income(id = 4, amount = 1.1, timestamp = timestampAt(2026, 8, 3)),
            income(id = 5, amount = 2.2, timestamp = timestampAt(2026, 8, 3))
        )

        val monthly = useCase.calculateMonthlyTrends(2026, 8, txs, utc)
        assertEquals(Money(30), monthly.dailyTrends[0].expense)
        assertEquals(Money(268), monthly.dailyTrends[1].expense)
        assertEquals(Money(330), monthly.summary.totalIncome)
        assertEquals(Money(298), monthly.summary.totalExpense)
        assertEquals(Money(32), monthly.summary.netSavings)
    }

    // 12. Highest-spending-day calculation (monthly, yearly, ties, ignoring income)
    @Test
    fun `highest spending day aggregates same-day expenses, ignores income and breaks ties by earliest day`() {
        val txs = listOf(
            // High income day should never be picked as highest spending day
            income(id = 1, amount = 10_000.0, timestamp = timestampAt(2026, 2, 1)),
            // Two expenses on Feb 5 sum to 450.00
            expense(id = 2, amount = 200.0, timestamp = timestampAt(2026, 2, 5, 9)),
            expense(id = 3, amount = 250.0, timestamp = timestampAt(2026, 2, 5, 18)),
            // Tie on Feb 12 (450.00) -> Feb 5 should win as earliest
            expense(id = 4, amount = 450.0, timestamp = timestampAt(2026, 2, 12, 10)),
            // Yearly peak on Oct 20 (900.00)
            expense(id = 5, amount = 900.0, timestamp = timestampAt(2026, 10, 20, 14)),
            income(id = 6, amount = 120.0, timestamp = timestampAt(2026, 10, 20, 16))
        )

        val feb = useCase.calculateMonthlyTrends(2026, 2, txs, utc)
        val febPeak = feb.summary.highestSpendingDay!!
        assertEquals(2026, febPeak.year)
        assertEquals(2, febPeak.month)
        assertEquals(5, febPeak.dayOfMonth)
        assertEquals(Money.fromDouble(450.0), febPeak.expense)

        val yearly = useCase.calculateYearlyTrends(2026, txs, utc)
        assertEquals(12, yearly.monthlyTrends.size)
        val yearPeak = yearly.summary.highestSpendingDay!!
        assertEquals(2026, yearPeak.year)
        assertEquals(10, yearPeak.month)
        assertEquals(20, yearPeak.dayOfMonth)
        assertEquals(Money.fromDouble(900.0), yearPeak.expense)
        assertEquals(Money.fromDouble(120.0), yearPeak.income)
        assertEquals(timestampAt(2026, 10, 20, 0, 0, 0, 0), yearPeak.dayStartMillis)
    }

    // 13. Average daily spending includes zero-transaction days in denominator
    @Test
    fun `average daily spending divides by all calendar days including zero-transaction days`() {
        // 100.00 across 1 active day in a 30-day month => 3.33 (not 100.00)
        val singleDayApril = listOf(
            expense(id = 1, amount = 100.0, timestamp = timestampAt(2026, 4, 15))
        )
        val april = useCase.calculateMonthlyTrends(2026, 4, singleDayApril, utc)
        assertEquals(Money(333), april.summary.averageDailySpending)

        // 50.00 across 1 active day in a 31-day month => 1.6129... -> 1.61
        val singleDayMay = listOf(
            expense(id = 2, amount = 50.0, timestamp = timestampAt(2026, 5, 1))
        )
        val may = useCase.calculateMonthlyTrends(2026, 5, singleDayMay, utc)
        assertEquals(Money(161), may.summary.averageDailySpending)

        // 100.00 across a 365-day year => 0.2739... -> 0.27
        val singleDayYear = listOf(
            expense(id = 3, amount = 100.0, timestamp = timestampAt(2026, 9, 10))
        )
        val year = useCase.calculateYearlyTrends(2026, singleDayYear, utc)
        assertEquals(Money(27), year.summary.averageDailySpending)

        // HALF_UP check: 15.00 / 30 = 0.50; 0.15 / 30 = 0.005 -> 0.01
        val roundingCheck = useCase.calculateMonthlyTrends(
            2026,
            4,
            listOf(expense(id = 4, amount = 0.15, timestamp = timestampAt(2026, 4, 1))),
            utc
        )
        assertEquals(Money(1), roundingCheck.summary.averageDailySpending)
    }

    // 14, 15, 16. Automatic Flow updates for additions, updates and deletions
    @Test
    fun `observeMonthlyTrends updates automatically on transaction add, update and delete`() = runBlocking {
        val emissions = mutableListOf<MonthlySpendingTrends>()
        val job = launch(Dispatchers.Unconfined) {
            useCase.observeMonthlyTrends(2026, 12, utc).collect { emissions.add(it) }
        }

        try {
            val prevTx = expense(id = 1, amount = 200.0, timestamp = timestampAt(2026, 11, 15))
            val decTx = expense(id = 2, amount = 300.0, timestamp = timestampAt(2026, 12, 10))
            val updatedDecTx = decTx.copy(amount = 500.0)

            withTimeout(5_000) {
                transactionRepo.addTransaction(prevTx)
                transactionRepo.addTransaction(decTx)
                transactionRepo.updateTransaction(updatedDecTx)
                transactionRepo.deleteTransaction(updatedDecTx)
            }

            assertTrue(emissions.size >= 5)
            // Initial empty emission
            assertEquals(Money.ZERO, emissions.first().summary.totalExpense)
            // After add in December
            assertTrue(
                emissions.any {
                    it.summary.totalExpense == Money.fromDouble(300.0) &&
                        it.comparisonWithPreviousMonth.expense.previous == Money.fromDouble(200.0) &&
                        it.comparisonWithPreviousMonth.expense.percentageChange == BigDecimal("50.00")
                }
            )
            // After update in December
            assertTrue(
                emissions.any {
                    it.summary.totalExpense == Money.fromDouble(500.0) &&
                        it.comparisonWithPreviousMonth.expense.percentageChange == BigDecimal("150.00")
                }
            )
            // After delete in December
            assertEquals(Money.ZERO, emissions.last().summary.totalExpense)
            assertNull(emissions.last().summary.highestSpendingDay)
            assertEquals(Money.fromDouble(-200.0), emissions.last().comparisonWithPreviousMonth.expense.difference)
        } finally {
            job.cancel()
        }
    }

    @Test
    fun `observeYearlyTrends updates automatically on transaction add, update and delete`() = runBlocking {
        val emissions = mutableListOf<YearlySpendingTrends>()
        val job = launch(Dispatchers.Unconfined) {
            useCase.observeYearlyTrends(2026, utc).collect { emissions.add(it) }
        }

        try {
            val prevYearIncome = income(id = 1, amount = 1_000.0, timestamp = timestampAt(2025, 6, 1))
            val currYearExpense = expense(id = 2, amount = 400.0, timestamp = timestampAt(2026, 3, 15))
            val movedToJuly = currYearExpense.copy(amount = 600.0, timestamp = timestampAt(2026, 7, 20))

            withTimeout(5_000) {
                transactionRepo.addTransaction(prevYearIncome)
                transactionRepo.addTransaction(currYearExpense)
                transactionRepo.updateTransaction(movedToJuly)
                transactionRepo.deleteTransaction(movedToJuly)
            }

            assertTrue(emissions.size >= 5)
            assertTrue(
                emissions.any {
                    it.summary.totalExpense == Money.fromDouble(400.0) &&
                        it.summary.highestSpendingDay?.month == 3 &&
                        it.summary.highestSpendingDay.dayOfMonth == 15
                }
            )
            assertTrue(
                emissions.any {
                    it.summary.totalExpense == Money.fromDouble(600.0) &&
                        it.monthlyTrends[2].expense == Money.ZERO &&
                        it.monthlyTrends[6].expense == Money.fromDouble(600.0) &&
                        it.summary.highestSpendingDay?.month == 7 &&
                        it.summary.highestSpendingDay.dayOfMonth == 20
                }
            )
            assertEquals(Money.ZERO, emissions.last().summary.totalExpense)
            assertNull(emissions.last().summary.highestSpendingDay)
            assertEquals(Money.fromDouble(1_000.0), emissions.last().comparisonWithPreviousYear.income.previous)
        } finally {
            job.cancel()
        }
    }

    @Test
    fun `timezone offsets assign instants to the correct local day, month and year`() {
        // 2026-12-31 19:00:00 UTC == 2027-01-01 00:30:00 Asia/Kolkata (+05:30)
        val instant = timestampAt(2026, 12, 31, 19, 0, 0, 0, utc)
        val txs = listOf(expense(id = 1, amount = 250.0, timestamp = instant))

        val utcDec = useCase.calculateMonthlyTrends(2026, 12, txs, utc)
        assertEquals(Money.fromDouble(250.0), utcDec.dailyTrends[30].expense)

        val istDec = useCase.calculateMonthlyTrends(2026, 12, txs, ist)
        assertEquals(Money.ZERO, istDec.summary.totalExpense)

        val istJan = useCase.calculateMonthlyTrends(2027, 1, txs, ist)
        assertEquals(Money.fromDouble(250.0), istJan.dailyTrends[0].expense)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `observeMonthlyTrends rejects month below 1`() {
        runBlocking {
            useCase.observeMonthlyTrends(2026, 0, utc).first()
        }
    }

    @Test(expected = IllegalArgumentException::class)
    fun `calculateMonthlyTrends rejects month above 12`() {
        useCase.calculateMonthlyTrends(2026, 13, emptyList(), utc)
    }
}

private class FakeTrendsTransactionRepository : TransactionRepository {
    private val state = MutableStateFlow<List<Transaction>>(emptyList())
    private var nextId = 1L

    override fun getAllTransactions(): Flow<List<Transaction>> = state

    override fun getTransactionsByDateRange(start: Long, end: Long): Flow<List<Transaction>> =
        state.map { list -> list.filter { it.timestamp >= start && it.timestamp < end } }

    override suspend fun addTransaction(transaction: Transaction): Long {
        val assignedId = if (transaction.id > 0) transaction.id else nextId++
        state.value = state.value + transaction.copy(id = assignedId)
        return assignedId
    }

    override suspend fun deleteTransaction(transaction: Transaction) {
        state.value = state.value.filterNot { it.id == transaction.id }
    }

    override suspend fun updateTransaction(transaction: Transaction) {
        state.value = state.value.map { if (it.id == transaction.id) transaction else it }
    }

    override suspend fun processRecurringTransactions() = Unit
}
