package com.phi.nance

import com.phi.nance.domain.model.Category
import com.phi.nance.domain.model.Transaction
import com.phi.nance.domain.model.TransactionType
import com.phi.nance.domain.usecase.DateRangeFilter
import com.phi.nance.domain.usecase.FilterTransactionsUseCase
import com.phi.nance.domain.usecase.TransactionFilter
import com.phi.nance.domain.usecase.TransactionSortOption
import com.phi.nance.domain.usecase.TransactionTypeFilter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class FilterTransactionsUseCaseTest {

    private val useCase = FilterTransactionsUseCase()
    private val utc = TimeZone.getTimeZone("UTC")

    // Fixed anchor: Wednesday, 16 Dec 2026 14:30:00.000 UTC
    private val anchorMillis = millis(2026, Calendar.DECEMBER, 16, 14, 30, 0, 0)

    private fun millis(
        year: Int,
        month: Int,
        day: Int,
        hour: Int = 12,
        minute: Int = 0,
        second: Int = 0,
        ms: Int = 0
    ): Long = Calendar.getInstance(utc).apply {
        clear()
        set(year, month, day, hour, minute, second)
        set(Calendar.MILLISECOND, ms)
    }.timeInMillis

    private val sampleTransactions = listOf(
        Transaction(
            id = 1,
            amount = 120.0,
            title = "Morning Coffee",
            category = "FOOD",
            note = "Latte at cafe",
            timestamp = millis(2026, Calendar.DECEMBER, 16, 9, 15),
            type = TransactionType.EXPENSE
        ),
        Transaction(
            id = 2,
            amount = 5000.0,
            title = "Monthly Salary",
            category = "OTHER",
            note = "December payroll",
            timestamp = millis(2026, Calendar.DECEMBER, 15, 10, 0),
            type = TransactionType.INCOME
        ),
        Transaction(
            id = 3,
            amount = 450.0,
            title = "Metro Card",
            category = "TRANSPORT",
            note = "Weekly pass",
            timestamp = millis(2026, Calendar.DECEMBER, 14, 0, 0, 0, 0), // Monday start of week
            type = TransactionType.EXPENSE
        ),
        Transaction(
            id = 4,
            amount = 999.0,
            title = "Coffee Beans",
            category = "SHOPPING",
            note = "Roastery order",
            timestamp = millis(2026, Calendar.DECEMBER, 5, 18, 0),
            type = TransactionType.EXPENSE
        ),
        Transaction(
            id = 5,
            amount = 200.0,
            title = "Iced Coffee",
            category = "FOOD",
            note = "Last month",
            timestamp = millis(2026, Calendar.NOVEMBER, 30, 23, 59, 59, 999),
            type = TransactionType.EXPENSE
        )
    )

    @Test
    fun searchByTitle_isCaseInsensitive() {
        val result = useCase(
            sampleTransactions,
            TransactionFilter(query = "cOfFeE"),
            nowMillis = anchorMillis,
            timeZone = utc
        )
        assertEquals(listOf(1L, 4L, 5L), result.map { it.id })
    }

    @Test
    fun searchByCategoryAndNote_matchesExpectedTransactions() {
        val byCategory = useCase(
            sampleTransactions,
            TransactionFilter(query = "transport"),
            nowMillis = anchorMillis,
            timeZone = utc
        )
        assertEquals(listOf(3L), byCategory.map { it.id })

        val byNote = useCase(
            sampleTransactions,
            TransactionFilter(query = "payroll"),
            nowMillis = anchorMillis,
            timeZone = utc
        )
        assertEquals(listOf(2L), byNote.map { it.id })
    }

    @Test
    fun filterByTransactionType_filtersIncomeAndExpense() {
        val income = useCase(
            sampleTransactions,
            TransactionFilter(type = TransactionTypeFilter.INCOME),
            nowMillis = anchorMillis,
            timeZone = utc
        )
        assertEquals(listOf(2L), income.map { it.id })

        val expenses = useCase(
            sampleTransactions,
            TransactionFilter(type = TransactionTypeFilter.EXPENSE),
            nowMillis = anchorMillis,
            timeZone = utc
        )
        assertEquals(listOf(1L, 3L, 4L, 5L), expenses.map { it.id })
    }

    @Test
    fun combinedFilters_searchTypeCategoryAndMonthWorkTogether() {
        val result = useCase(
            sampleTransactions,
            TransactionFilter(
                query = "coffee",
                type = TransactionTypeFilter.EXPENSE,
                category = Category.FOOD,
                dateRange = DateRangeFilter.THIS_MONTH
            ),
            nowMillis = anchorMillis,
            timeZone = utc
        )
        assertEquals(listOf(1L), result.map { it.id })
    }

    @Test
    fun emptyResults_returnedWhenNoTransactionMatches() {
        val result = useCase(
            sampleTransactions,
            TransactionFilter(query = "nonexistent", category = Category.HEALTH),
            nowMillis = anchorMillis,
            timeZone = utc
        )
        assertTrue(result.isEmpty())
    }

    @Test
    fun clearingFilters_restoresOriginalList() {
        val restored = useCase(
            sampleTransactions,
            TransactionFilter(),
            nowMillis = anchorMillis,
            timeZone = utc
        )
        assertEquals(sampleTransactions, restored)
    }

    @Test
    fun todayDateBoundaries_includeExactStartAndEndAndExcludeAdjacentMillis() {
        val boundaryTxs = listOf(
            Transaction(id = 10, amount = 10.0, title = "Before", category = "FOOD", timestamp = millis(2026, Calendar.DECEMBER, 15, 23, 59, 59, 999)),
            Transaction(id = 11, amount = 10.0, title = "Start", category = "FOOD", timestamp = millis(2026, Calendar.DECEMBER, 16, 0, 0, 0, 0)),
            Transaction(id = 12, amount = 10.0, title = "End", category = "FOOD", timestamp = millis(2026, Calendar.DECEMBER, 16, 23, 59, 59, 999)),
            Transaction(id = 13, amount = 10.0, title = "After", category = "FOOD", timestamp = millis(2026, Calendar.DECEMBER, 17, 0, 0, 0, 0))
        )

        val result = useCase(
            boundaryTxs,
            TransactionFilter(dateRange = DateRangeFilter.TODAY),
            nowMillis = anchorMillis,
            timeZone = utc
        )
        assertEquals(listOf(12L, 11L), result.map { it.id })
    }

    @Test
    fun thisWeekDateBoundaries_mondayToSundayInclusive() {
        val boundaryTxs = listOf(
            Transaction(id = 20, amount = 10.0, title = "PrevSun", category = "FOOD", timestamp = millis(2026, Calendar.DECEMBER, 13, 23, 59, 59, 999)),
            Transaction(id = 21, amount = 10.0, title = "MonStart", category = "FOOD", timestamp = millis(2026, Calendar.DECEMBER, 14, 0, 0, 0, 0)),
            Transaction(id = 22, amount = 10.0, title = "SunEnd", category = "FOOD", timestamp = millis(2026, Calendar.DECEMBER, 20, 23, 59, 59, 999)),
            Transaction(id = 23, amount = 10.0, title = "NextMon", category = "FOOD", timestamp = millis(2026, Calendar.DECEMBER, 21, 0, 0, 0, 0))
        )

        val result = useCase(
            boundaryTxs,
            TransactionFilter(dateRange = DateRangeFilter.THIS_WEEK),
            nowMillis = anchorMillis,
            timeZone = utc
        )
        assertEquals(listOf(22L, 21L), result.map { it.id })
    }

    @Test
    fun thisMonthDateBoundaries_firstToLastDayInclusive() {
        val boundaryTxs = listOf(
            Transaction(id = 30, amount = 10.0, title = "PrevMonth", category = "FOOD", timestamp = millis(2026, Calendar.NOVEMBER, 30, 23, 59, 59, 999)),
            Transaction(id = 31, amount = 10.0, title = "Dec1", category = "FOOD", timestamp = millis(2026, Calendar.DECEMBER, 1, 0, 0, 0, 0)),
            Transaction(id = 32, amount = 10.0, title = "Dec31", category = "FOOD", timestamp = millis(2026, Calendar.DECEMBER, 31, 23, 59, 59, 999)),
            Transaction(id = 33, amount = 10.0, title = "Jan1", category = "FOOD", timestamp = millis(2027, Calendar.JANUARY, 1, 0, 0, 0, 0))
        )

        val result = useCase(
            boundaryTxs,
            TransactionFilter(dateRange = DateRangeFilter.THIS_MONTH),
            nowMillis = anchorMillis,
            timeZone = utc
        )
        assertEquals(listOf(32L, 31L), result.map { it.id })
    }

    @Test
    fun customDateRange_supportsSingleDayAndSwappedBounds() {
        val singleDay = useCase(
            sampleTransactions,
            TransactionFilter(
                dateRange = DateRangeFilter.CUSTOM,
                customStartMillis = millis(2026, Calendar.DECEMBER, 15, 0, 0),
                customEndMillis = null
            ),
            nowMillis = anchorMillis,
            timeZone = utc
        )
        assertEquals(listOf(2L), singleDay.map { it.id })

        val swappedRange = useCase(
            sampleTransactions,
            TransactionFilter(
                dateRange = DateRangeFilter.CUSTOM,
                customStartMillis = millis(2026, Calendar.DECEMBER, 15, 12, 0),
                customEndMillis = millis(2026, Calendar.DECEMBER, 5, 12, 0)
            ),
            nowMillis = anchorMillis,
            timeZone = utc
        )
        assertEquals(listOf(2L, 3L, 4L), swappedRange.map { it.id })
    }

    @Test
    fun filterByAmountRange_supportsMinMaxInclusiveAndInvalidBounds() {
        val minOnly = useCase(
            sampleTransactions,
            TransactionFilter(minAmount = 450.0),
            nowMillis = anchorMillis,
            timeZone = utc
        )
        assertEquals(listOf(2L, 3L, 4L), minOnly.map { it.id })

        val maxOnly = useCase(
            sampleTransactions,
            TransactionFilter(maxAmount = 200.0),
            nowMillis = anchorMillis,
            timeZone = utc
        )
        assertEquals(listOf(1L, 5L), maxOnly.map { it.id })

        val minAndMax = useCase(
            sampleTransactions,
            TransactionFilter(minAmount = 200.0, maxAmount = 999.0),
            nowMillis = anchorMillis,
            timeZone = utc
        )
        assertEquals(listOf(3L, 4L, 5L), minAndMax.map { it.id })

        val impossibleRange = useCase(
            sampleTransactions,
            TransactionFilter(minAmount = 1000.0, maxAmount = 500.0),
            nowMillis = anchorMillis,
            timeZone = utc
        )
        assertTrue(impossibleRange.isEmpty())
    }

    @Test
    fun sortOptions_orderByDateAndAmountAccurately() {
        val oldest = useCase(
            sampleTransactions,
            TransactionFilter(sortOption = TransactionSortOption.DATE_OLDEST),
            nowMillis = anchorMillis,
            timeZone = utc
        )
        assertEquals(listOf(5L, 4L, 3L, 2L, 1L), oldest.map { it.id })

        val highestAmount = useCase(
            sampleTransactions,
            TransactionFilter(sortOption = TransactionSortOption.AMOUNT_HIGH_TO_LOW),
            nowMillis = anchorMillis,
            timeZone = utc
        )
        assertEquals(listOf(2L, 4L, 3L, 5L, 1L), highestAmount.map { it.id })

        val lowestAmount = useCase(
            sampleTransactions,
            TransactionFilter(sortOption = TransactionSortOption.AMOUNT_LOW_TO_HIGH),
            nowMillis = anchorMillis,
            timeZone = utc
        )
        assertEquals(listOf(1L, 5L, 3L, 4L, 2L), lowestAmount.map { it.id })
    }

    @Test
    fun combinedFilters_amountRangeAndSortWorkWithSearchTypeAndDate() {
        val result = useCase(
            sampleTransactions,
            TransactionFilter(
                query = "coffee",
                type = TransactionTypeFilter.EXPENSE,
                minAmount = 100.0,
                maxAmount = 1000.0,
                sortOption = TransactionSortOption.AMOUNT_HIGH_TO_LOW
            ),
            nowMillis = anchorMillis,
            timeZone = utc
        )
        assertEquals(listOf(4L, 5L, 1L), result.map { it.id })
    }
}
