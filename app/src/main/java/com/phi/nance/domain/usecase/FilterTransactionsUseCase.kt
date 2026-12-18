package com.phi.nance.domain.usecase

import com.phi.nance.domain.model.Category
import com.phi.nance.domain.model.Transaction
import com.phi.nance.domain.model.TransactionType
import java.util.Calendar
import java.util.TimeZone

enum class TransactionTypeFilter(val label: String) {
    ALL("All"),
    EXPENSE("Expense"),
    INCOME("Income")
}

enum class DateRangeFilter(val label: String) {
    ALL("All Time"),
    TODAY("Today"),
    THIS_WEEK("This Week"),
    THIS_MONTH("This Month"),
    CUSTOM("Custom")
}

enum class TransactionSortOption(val label: String) {
    DATE_NEWEST("Newest"),
    DATE_OLDEST("Oldest"),
    AMOUNT_HIGH_TO_LOW("Amount: High → Low"),
    AMOUNT_LOW_TO_HIGH("Amount: Low → High")
}

data class TransactionFilter(
    val query: String = "",
    val type: TransactionTypeFilter = TransactionTypeFilter.ALL,
    val category: Category? = null,
    val dateRange: DateRangeFilter = DateRangeFilter.ALL,
    val customStartMillis: Long? = null,
    val customEndMillis: Long? = null,
    val minAmount: Double? = null,
    val maxAmount: Double? = null,
    val sortOption: TransactionSortOption = TransactionSortOption.DATE_NEWEST
) {
    val hasActiveFilters: Boolean
        get() = query.isNotBlank() ||
            type != TransactionTypeFilter.ALL ||
            category != null ||
            dateRange != DateRangeFilter.ALL ||
            minAmount != null ||
            maxAmount != null ||
            sortOption != TransactionSortOption.DATE_NEWEST

    val activeFilterCount: Int
        get() {
            var count = 0
            if (type != TransactionTypeFilter.ALL) count++
            if (category != null) count++
            if (dateRange != DateRangeFilter.ALL) count++
            if (minAmount != null || maxAmount != null) count++
            if (sortOption != TransactionSortOption.DATE_NEWEST) count++
            return count
        }
}

class FilterTransactionsUseCase {

    operator fun invoke(
        transactions: List<Transaction>,
        filter: TransactionFilter,
        nowMillis: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault()
    ): List<Transaction> {
        if (!filter.hasActiveFilters) return transactions

        val normalizedQuery = filter.query.trim()
        val dateBounds = computeDateBounds(filter, nowMillis, timeZone)

        val filtered = transactions.filter { tx ->
            matchesQuery(tx, normalizedQuery) &&
                matchesType(tx, filter.type) &&
                matchesCategory(tx, filter.category) &&
                matchesDateBounds(tx.timestamp, dateBounds) &&
                matchesAmountRange(tx.amount, filter.minAmount, filter.maxAmount)
        }

        return applySort(filtered, filter.sortOption)
    }

    private fun applySort(
        transactions: List<Transaction>,
        sortOption: TransactionSortOption
    ): List<Transaction> = when (sortOption) {
        TransactionSortOption.DATE_NEWEST ->
            transactions.sortedByDescending { it.timestamp }
        TransactionSortOption.DATE_OLDEST ->
            transactions.sortedBy { it.timestamp }
        TransactionSortOption.AMOUNT_HIGH_TO_LOW ->
            transactions.sortedWith(
                compareByDescending<Transaction> { it.amount }.thenByDescending { it.timestamp }
            )
        TransactionSortOption.AMOUNT_LOW_TO_HIGH ->
            transactions.sortedWith(
                compareBy<Transaction> { it.amount }.thenByDescending { it.timestamp }
            )
    }

    private fun matchesQuery(tx: Transaction, query: String): Boolean {
        if (query.isEmpty()) return true
        val categoryLabel = Category.fromSlug(tx.category).label
        return tx.title.contains(query, ignoreCase = true) ||
            tx.note.contains(query, ignoreCase = true) ||
            tx.category.contains(query, ignoreCase = true) ||
            categoryLabel.contains(query, ignoreCase = true)
    }

    private fun matchesType(tx: Transaction, typeFilter: TransactionTypeFilter): Boolean =
        when (typeFilter) {
            TransactionTypeFilter.ALL -> true
            TransactionTypeFilter.INCOME -> tx.type == TransactionType.INCOME
            TransactionTypeFilter.EXPENSE -> tx.type == TransactionType.EXPENSE
        }

    private fun matchesCategory(tx: Transaction, categoryFilter: Category?): Boolean {
        if (categoryFilter == null) return true
        return Category.fromSlug(tx.category) == categoryFilter ||
            tx.category.equals(categoryFilter.label, ignoreCase = true) ||
            tx.category.equals(categoryFilter.name, ignoreCase = true)
    }

    private fun matchesDateBounds(timestamp: Long, bounds: LongRange?): Boolean {
        if (bounds == null) return true
        return timestamp in bounds
    }

    private fun matchesAmountRange(amount: Double, minAmount: Double?, maxAmount: Double?): Boolean {
        if (minAmount != null && amount < minAmount) return false
        if (maxAmount != null && amount > maxAmount) return false
        return true
    }

    internal fun computeDateBounds(
        filter: TransactionFilter,
        nowMillis: Long,
        timeZone: TimeZone
    ): LongRange? {
        return when (filter.dateRange) {
            DateRangeFilter.ALL -> null
            DateRangeFilter.TODAY -> {
                val start = startOfDay(nowMillis, timeZone)
                val end = endOfDay(nowMillis, timeZone)
                start..end
            }
            DateRangeFilter.THIS_WEEK -> {
                val cal = Calendar.getInstance(timeZone).apply {
                    timeInMillis = nowMillis
                    firstDayOfWeek = Calendar.MONDAY
                    val dayOfWeek = get(Calendar.DAY_OF_WEEK)
                    val diffFromMonday = (dayOfWeek - Calendar.MONDAY + 7) % 7
                    add(Calendar.DAY_OF_YEAR, -diffFromMonday)
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                val start = cal.timeInMillis
                cal.add(Calendar.DAY_OF_YEAR, 6)
                cal.set(Calendar.HOUR_OF_DAY, 23)
                cal.set(Calendar.MINUTE, 59)
                cal.set(Calendar.SECOND, 59)
                cal.set(Calendar.MILLISECOND, 999)
                start..cal.timeInMillis
            }
            DateRangeFilter.THIS_MONTH -> {
                val cal = Calendar.getInstance(timeZone).apply {
                    timeInMillis = nowMillis
                    set(Calendar.DAY_OF_MONTH, 1)
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                val start = cal.timeInMillis
                cal.set(Calendar.DAY_OF_MONTH, cal.getActualMaximum(Calendar.DAY_OF_MONTH))
                cal.set(Calendar.HOUR_OF_DAY, 23)
                cal.set(Calendar.MINUTE, 59)
                cal.set(Calendar.SECOND, 59)
                cal.set(Calendar.MILLISECOND, 999)
                start..cal.timeInMillis
            }
            DateRangeFilter.CUSTOM -> {
                val rawStart = filter.customStartMillis ?: return null
                val rawEnd = filter.customEndMillis ?: rawStart
                val low = minOf(rawStart, rawEnd)
                val high = maxOf(rawStart, rawEnd)
                startOfDay(low, timeZone)..endOfDay(high, timeZone)
            }
        }
    }

    companion object {
        fun startOfDay(millis: Long, timeZone: TimeZone = TimeZone.getDefault()): Long =
            Calendar.getInstance(timeZone).apply {
                timeInMillis = millis
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis

        fun endOfDay(millis: Long, timeZone: TimeZone = TimeZone.getDefault()): Long =
            Calendar.getInstance(timeZone).apply {
                timeInMillis = millis
                set(Calendar.HOUR_OF_DAY, 23)
                set(Calendar.MINUTE, 59)
                set(Calendar.SECOND, 59)
                set(Calendar.MILLISECOND, 999)
            }.timeInMillis

        /**
         * Material 3 DateRangePicker returns UTC midnight timestamps for selected calendar dates.
         * Convert the selected UTC calendar date to local start/end of day to avoid timezone shifts.
         */
        fun utcDateMillisToLocalStartOfDay(
            utcMillis: Long,
            localTimeZone: TimeZone = TimeZone.getDefault()
        ): Long {
            val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                timeInMillis = utcMillis
            }
            return Calendar.getInstance(localTimeZone).apply {
                clear()
                set(utc.get(Calendar.YEAR), utc.get(Calendar.MONTH), utc.get(Calendar.DAY_OF_MONTH), 0, 0, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
        }

        fun utcDateMillisToLocalEndOfDay(
            utcMillis: Long,
            localTimeZone: TimeZone = TimeZone.getDefault()
        ): Long {
            val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                timeInMillis = utcMillis
            }
            return Calendar.getInstance(localTimeZone).apply {
                clear()
                set(utc.get(Calendar.YEAR), utc.get(Calendar.MONTH), utc.get(Calendar.DAY_OF_MONTH), 23, 59, 59)
                set(Calendar.MILLISECOND, 999)
            }.timeInMillis
        }
    }
}
