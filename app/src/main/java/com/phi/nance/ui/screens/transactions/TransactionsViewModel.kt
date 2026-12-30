package com.phi.nance.ui.screens.transactions

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.phi.nance.data.datastore.PreferencesDataStore
import com.phi.nance.data.datastore.UserPreferences
import com.phi.nance.domain.model.Category
import com.phi.nance.domain.model.Money
import com.phi.nance.domain.model.Transaction
import com.phi.nance.domain.usecase.CalculateDailySpendingHeatmapUseCase
import com.phi.nance.domain.usecase.DailySpendingCell
import com.phi.nance.domain.usecase.DateRangeFilter
import com.phi.nance.domain.usecase.DeleteTransactionUseCase
import com.phi.nance.domain.usecase.FilterTransactionsUseCase
import com.phi.nance.domain.usecase.GetTransactionsUseCase
import com.phi.nance.domain.usecase.TransactionFilter
import com.phi.nance.domain.usecase.TransactionSortOption
import com.phi.nance.domain.usecase.TransactionTypeFilter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class TransactionsTab { LIST, CALENDAR }

data class TransactionsUiState(
    val transactions: List<Transaction> = emptyList(),
    val totalTransactionCount: Int = 0,
    val groupedByDate: Map<String, List<Transaction>> = emptyMap(),
    val filter: TransactionFilter = TransactionFilter(),
    val minAmountInput: String = "",
    val maxAmountInput: String = "",
    val selectedTab: TransactionsTab = TransactionsTab.LIST,
    val selectedCalendarYear: Int = Calendar.getInstance().get(Calendar.YEAR),
    val selectedCalendarMonth: Int = Calendar.getInstance().get(Calendar.MONTH),
    val selectedDay: Int? = null,
    val dayTransactions: List<Transaction> = emptyList(),
    val dailySpendingHeatmap: Map<Int, DailySpendingCell> = emptyMap(),
    val maxDailyExpense: Money = Money.ZERO,
    val currency: String = "USD"
)

class TransactionsViewModel(
    private val getTransactions: GetTransactionsUseCase,
    private val deleteTransaction: DeleteTransactionUseCase,
    private val preferencesDataStore: PreferencesDataStore,
    private val filterTransactions: FilterTransactionsUseCase = FilterTransactionsUseCase(),
    private val calculateDailySpendingHeatmap: CalculateDailySpendingHeatmapUseCase = CalculateDailySpendingHeatmapUseCase()
) : ViewModel() {

    private val _selectedTab = MutableStateFlow(TransactionsTab.LIST)
    private val _selectedYear = MutableStateFlow(Calendar.getInstance().get(Calendar.YEAR))
    private val _selectedMonth = MutableStateFlow(Calendar.getInstance().get(Calendar.MONTH))
    private val _selectedDay = MutableStateFlow<Int?>(null)
    private val _filter = MutableStateFlow(TransactionFilter())
    private val _minAmountInput = MutableStateFlow("")
    private val _maxAmountInput = MutableStateFlow("")

    val uiState: StateFlow<TransactionsUiState> = combine(
        getTransactions(),
        preferencesDataStore.userPreferences,
        _selectedTab,
        _selectedYear,
        _selectedMonth,
        _selectedDay,
        _filter,
        _minAmountInput,
        _maxAmountInput
    ) { args ->
        @Suppress("UNCHECKED_CAST")
        val allTransactions = args[0] as List<Transaction>
        val prefs = args[1] as UserPreferences
        val tab = args[2] as TransactionsTab
        val year = args[3] as Int
        val month = args[4] as Int
        val day = args[5] as Int?
        val filter = args[6] as TransactionFilter
        val minAmountInput = args[7] as String
        val maxAmountInput = args[8] as String

        val filtered = filterTransactions(allTransactions, filter)
        val heatmap = calculateDailySpendingHeatmap(year, month, filtered)

        val dateFormat = SimpleDateFormat("EEEE, d MMM yyyy", Locale.getDefault())
        val grouped = filtered.groupBy { tx ->
            dateFormat.format(Date(tx.timestamp))
        }

        val dayTx = if (day != null) {
            val cal = Calendar.getInstance().apply {
                set(Calendar.YEAR, year)
                set(Calendar.MONTH, month)
                set(Calendar.DAY_OF_MONTH, day)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val start = cal.timeInMillis
            cal.add(Calendar.DAY_OF_MONTH, 1)
            val end = cal.timeInMillis
            filtered.filter { it.timestamp in start until end }
        } else emptyList()

        TransactionsUiState(
            transactions = filtered,
            totalTransactionCount = allTransactions.size,
            groupedByDate = grouped,
            filter = filter,
            minAmountInput = minAmountInput,
            maxAmountInput = maxAmountInput,
            selectedTab = tab,
            selectedCalendarYear = year,
            selectedCalendarMonth = month,
            selectedDay = day,
            dayTransactions = dayTx,
            dailySpendingHeatmap = heatmap.cells,
            maxDailyExpense = heatmap.maxDailyExpense,
            currency = prefs.currency
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), TransactionsUiState())

    fun selectTab(tab: TransactionsTab) { _selectedTab.value = tab }

    fun onSearchQueryChange(query: String) {
        _filter.update { it.copy(query = query) }
    }

    fun selectTypeFilter(type: TransactionTypeFilter) {
        _filter.update { it.copy(type = type) }
    }

    fun selectCategoryFilter(category: Category?) {
        _filter.update { current ->
            val next = if (current.category == category) null else category
            current.copy(category = next)
        }
    }

    fun selectDateRangeFilter(dateRange: DateRangeFilter) {
        _filter.update { current ->
            if (dateRange == DateRangeFilter.CUSTOM) {
                current.copy(dateRange = dateRange)
            } else {
                current.copy(
                    dateRange = dateRange,
                    customStartMillis = null,
                    customEndMillis = null
                )
            }
        }
    }

    fun setCustomDateRange(startUtcMillis: Long?, endUtcMillis: Long?) {
        if (startUtcMillis == null) return
        val localStart = FilterTransactionsUseCase.utcDateMillisToLocalStartOfDay(startUtcMillis)
        val localEnd = FilterTransactionsUseCase.utcDateMillisToLocalEndOfDay(endUtcMillis ?: startUtcMillis)
        _filter.update {
            it.copy(
                dateRange = DateRangeFilter.CUSTOM,
                customStartMillis = localStart,
                customEndMillis = localEnd
            )
        }
    }

    fun onMinAmountChange(raw: String) {
        val sanitized = sanitizeDecimalInput(raw)
        _minAmountInput.value = sanitized
        val parsed = sanitized.toDoubleOrNull()?.takeIf { it >= 0.0 }
        _filter.update { it.copy(minAmount = parsed) }
    }

    fun onMaxAmountChange(raw: String) {
        val sanitized = sanitizeDecimalInput(raw)
        _maxAmountInput.value = sanitized
        val parsed = sanitized.toDoubleOrNull()?.takeIf { it >= 0.0 }
        _filter.update { it.copy(maxAmount = parsed) }
    }

    fun selectSortOption(sortOption: TransactionSortOption) {
        _filter.update { it.copy(sortOption = sortOption) }
    }

    fun clearFilters() {
        _minAmountInput.value = ""
        _maxAmountInput.value = ""
        _filter.value = TransactionFilter()
    }

    private fun sanitizeDecimalInput(raw: String): String {
        val sb = StringBuilder()
        var hasDot = false
        for (ch in raw) {
            if (ch.isDigit()) {
                sb.append(ch)
            } else if (ch == '.' && !hasDot) {
                hasDot = true
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun previousMonth() {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, _selectedYear.value)
            set(Calendar.MONTH, _selectedMonth.value)
            add(Calendar.MONTH, -1)
        }
        _selectedYear.value = cal.get(Calendar.YEAR)
        _selectedMonth.value = cal.get(Calendar.MONTH)
        _selectedDay.value = null
    }

    fun nextMonth() {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, _selectedYear.value)
            set(Calendar.MONTH, _selectedMonth.value)
            add(Calendar.MONTH, 1)
        }
        _selectedYear.value = cal.get(Calendar.YEAR)
        _selectedMonth.value = cal.get(Calendar.MONTH)
        _selectedDay.value = null
    }

    fun selectDay(day: Int) {
        _selectedDay.value = if (_selectedDay.value == day) null else day
    }

    fun deleteTransaction(transaction: Transaction) {
        viewModelScope.launch { deleteTransaction.invoke(transaction) }
    }

    fun getDaysWithTransactions(year: Int, month: Int, transactions: List<Transaction>): Set<Int> {
        val cal = Calendar.getInstance()
        return transactions.filter { tx ->
            cal.timeInMillis = tx.timestamp
            cal.get(Calendar.YEAR) == year && cal.get(Calendar.MONTH) == month
        }.map { tx ->
            cal.timeInMillis = tx.timestamp
            cal.get(Calendar.DAY_OF_MONTH)
        }.toSet()
    }

    fun getHourlyBreakdown(transactions: List<Transaction>): Map<Int, List<Transaction>> {
        val cal = Calendar.getInstance()
        return transactions.groupBy { tx ->
            cal.timeInMillis = tx.timestamp
            cal.get(Calendar.HOUR_OF_DAY)
        }
    }
}
