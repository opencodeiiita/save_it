package com.phi.nance.ui.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.phi.nance.data.datastore.PreferencesDataStore
import com.phi.nance.data.datastore.UserPreferences
import com.phi.nance.domain.model.Account
import com.phi.nance.domain.model.Transaction
import com.phi.nance.domain.model.TransactionType
import com.phi.nance.domain.model.sumOfAmounts
import com.phi.nance.domain.model.totalAmount
import com.phi.nance.domain.usecase.AddAccountUseCase
import com.phi.nance.domain.usecase.AddTransactionUseCase
import com.phi.nance.domain.usecase.DeleteTransactionUseCase
import com.phi.nance.domain.usecase.UpdateTransactionUseCase
import com.phi.nance.domain.usecase.GetAccountsUseCase
import com.phi.nance.domain.usecase.GetFriendsUseCase
import com.phi.nance.domain.usecase.GetTransactionsUseCase
import com.phi.nance.domain.usecase.ParseQuickEntryUseCase
import com.phi.nance.domain.usecase.SubmitQuickEntryUseCase
import com.phi.nance.ui.util.formatAmount
import com.phi.nance.ui.util.formatDayHeader
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Date

data class HomeUiState(
    val transactionsByDate: List<Pair<String, List<Transaction>>> = emptyList(),
    val accounts: List<Account> = emptyList(),
    val selectedAccountId: Long = 0L,
    val monthlyExpenses: Double  = 0.0,
    val monthlyIncome: Double    = 0.0,
    val dailyExpenses: Double    = 0.0,
    val dailyIncome: Double      = 0.0,
    val yearlyExpenses: Double        = 0.0,
    val globalDailyExpenses: Double   = 0.0,
    val globalMonthlyExpenses: Double = 0.0,
    val globalYearlyExpenses: Double  = 0.0,
    val yearlyIncome: Double     = 0.0,
    val balance: Double          = 0.0,
    val lastSevenDays: List<DaySpending> = emptyList(),
    val totalOwedToMe: Double    = 0.0,
    val totalIOwe: Double        = 0.0,
    val preferences: UserPreferences = UserPreferences(),
    val quickEntryText: String      = "",
    val quickEntryError: String?    = null,
    /** What the current quick-entry text would be saved as, or null while it can't be saved. */
    val quickEntryPreview: Transaction? = null,
    val quickEntryAccountId: Long   = 0L,
    val isSavingQuickEntry: Boolean = false,
    val snackbarMessage: String?    = null,
    val capWarning: String?         = null,
    val isLoading: Boolean          = true
)

class HomeViewModel(
    private val getTransactions: GetTransactionsUseCase,
    private val addTransaction: AddTransactionUseCase,
    private val submitQuickEntryUseCase: SubmitQuickEntryUseCase,
    private val parseQuickEntry: ParseQuickEntryUseCase,
    private val preferencesDataStore: PreferencesDataStore,
    private val getFriends: GetFriendsUseCase,
    private val getAccounts: GetAccountsUseCase,
    private val addAccountUseCase: AddAccountUseCase,
    private val deleteTransactionUseCase: DeleteTransactionUseCase,
    private val updateTransactionUseCase: UpdateTransactionUseCase
) : ViewModel() {

    private val _quickEntryText      = MutableStateFlow("")
    private val _quickEntryError     = MutableStateFlow<String?>(null)
    private val _snackbarMessage     = MutableStateFlow<String?>(null)
    private val _selectedAccountId   = MutableStateFlow(0L)
    private val _quickEntryAccountId = MutableStateFlow(0L)

    // Kept as an eager StateFlow so submitQuickEntry can read current accounts synchronously
    private val accountsState = getAccounts()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    init {
        // Seed a default "Main" account if the DB is empty
        viewModelScope.launch {
            getAccounts().take(1).collect { accounts ->
                if (accounts.isEmpty()) {
                    addAccountUseCase(Account(name = "Main", colorIndex = 0))
                }
            }
        }
    }

    val uiState: StateFlow<HomeUiState> = combine(
        combine(
            getTransactions(),
            preferencesDataStore.userPreferences
        ) { txns, prefs -> txns to prefs },
        combine(
            _quickEntryText,
            _quickEntryError,
            _snackbarMessage,
            submitQuickEntryUseCase.isSaving
        ) { t, e, s, saving -> QuickEntryState(t, e, s, saving) },
        getFriends(),
        combine(accountsState, _selectedAccountId, _quickEntryAccountId) { accs, selId, qeId ->
            val resolvedQeId = when {
                qeId   > 0L -> qeId
                selId  > 0L -> selId
                else        -> accs.firstOrNull()?.id ?: 0L
            }
            Triple(accs, selId, resolvedQeId)
        }
    ) { (txns, prefs), quickEntry, friends, (accounts, selectedAccountId, quickEntryAccountId) ->

        val now = System.currentTimeMillis()
        val cal = Calendar.getInstance()

        cal.set(Calendar.MONTH, Calendar.JANUARY)
        cal.set(Calendar.DAY_OF_MONTH, 1)
        cal.set(Calendar.HOUR_OF_DAY, 0); cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0);      cal.set(Calendar.MILLISECOND, 0)
        val yearStart = cal.timeInMillis

        cal.time = Date(now)
        cal.set(Calendar.DAY_OF_MONTH, 1)
        cal.set(Calendar.HOUR_OF_DAY, 0); cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0);      cal.set(Calendar.MILLISECOND, 0)
        val monthStart = cal.timeInMillis

        cal.time = Date(now)
        cal.set(Calendar.HOUR_OF_DAY, 0); cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0);      cal.set(Calendar.MILLISECOND, 0)
        val dayStart = cal.timeInMillis

        // Global (all-account) expenses — used for cap comparison
        val allExpenses = txns.filter { it.type == TransactionType.EXPENSE }
        val globalDailyExpenses   = allExpenses.filter { it.timestamp >= dayStart   }.totalAmount()
        val globalMonthlyExpenses = allExpenses.filter { it.timestamp >= monthStart }.totalAmount()
        val globalYearlyExpenses  = allExpenses.filter { it.timestamp >= yearStart  }.totalAmount()

        // Account-filtered for display counter
        val filtered = if (selectedAccountId == 0L) txns
                       else txns.filter { it.accountId == selectedAccountId }

        val expenses = filtered.filter { it.type == TransactionType.EXPENSE }
        val income   = filtered.filter { it.type == TransactionType.INCOME  }

        val yearlyExpenses  = expenses.filter { it.timestamp >= yearStart  }.totalAmount()
        val monthlyExpenses = expenses.filter { it.timestamp >= monthStart }.totalAmount()
        val dailyExpenses   = expenses.filter { it.timestamp >= dayStart   }.totalAmount()

        val yearlyIncome  = income.filter { it.timestamp >= yearStart  }.totalAmount()
        val monthlyIncome = income.filter { it.timestamp >= monthStart }.totalAmount()
        val dailyIncome   = income.filter { it.timestamp >= dayStart   }.totalAmount()

        val active   = friends.filter { !it.settled }
        val owedToMe = active.filter { it.amountOwed > 0 }.sumOfAmounts { it.amountOwed }
        val iOwe     = active.filter { it.amountOwed < 0 }.sumOfAmounts { -it.amountOwed }

        val capWarning = buildCapWarning(prefs, globalDailyExpenses, globalMonthlyExpenses, globalYearlyExpenses)

        HomeUiState(
            transactionsByDate = groupByDate(filtered),
            accounts           = accounts,
            selectedAccountId  = selectedAccountId,
            monthlyExpenses    = monthlyExpenses,
            monthlyIncome         = monthlyIncome,
            dailyExpenses         = dailyExpenses,
            dailyIncome           = dailyIncome,
            yearlyExpenses        = yearlyExpenses,
            yearlyIncome          = yearlyIncome,
            globalDailyExpenses   = globalDailyExpenses,
            globalMonthlyExpenses = globalMonthlyExpenses,
            globalYearlyExpenses  = globalYearlyExpenses,
            balance            = balanceOf(accounts, selectedAccountId, filtered),
            lastSevenDays      = lastSevenDays(filtered, now),
            totalOwedToMe      = owedToMe,
            totalIOwe          = iOwe,
            preferences        = prefs,
            quickEntryText      = quickEntry.text,
            quickEntryError     = quickEntry.error,
            quickEntryPreview   = (parseQuickEntry(quickEntry.text) as? ParseQuickEntryUseCase.Result.Success)?.transaction,
            quickEntryAccountId = quickEntryAccountId,
            isSavingQuickEntry  = quickEntry.isSaving,
            snackbarMessage     = quickEntry.snackbar,
            capWarning         = capWarning,
            isLoading          = false
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), HomeUiState())

    fun deleteTransaction(transaction: Transaction) {
        viewModelScope.launch { deleteTransactionUseCase(transaction) }
    }

    fun updateTransaction(transaction: Transaction) {
        viewModelScope.launch { updateTransactionUseCase(transaction) }
    }

    fun selectAccount(id: Long) { _selectedAccountId.value = id }

    fun setQuickEntryAccount(id: Long) { _quickEntryAccountId.value = id }

    fun addTransactionManually(transaction: Transaction) {
        viewModelScope.launch { addTransaction(transaction) }
    }

    fun createAccount(account: Account) {
        viewModelScope.launch { addAccountUseCase(account) }
    }

    fun onQuickEntryChange(text: String) {
        _quickEntryText.value = text
        _quickEntryError.value = null
    }

    fun submitQuickEntry() {
        val text = _quickEntryText.value
        viewModelScope.launch {
            val acctId = when {
                _quickEntryAccountId.value > 0L -> _quickEntryAccountId.value
                _selectedAccountId.value > 0L   -> _selectedAccountId.value
                else                            -> accountsState.value.firstOrNull()?.id ?: 0L
            }
            when (val result = submitQuickEntryUseCase(text, acctId)) {
                is SubmitQuickEntryUseCase.Result.Saved -> {
                    // Only clear the field if the user hasn't started typing the next entry
                    if (_quickEntryText.value == text) _quickEntryText.value = ""
                    _quickEntryError.value = null
                    _snackbarMessage.value = "\"${result.transaction.title}\" added"
                }
                // The text stays in the field, so the user can fix it or try again
                is SubmitQuickEntryUseCase.Result.Rejected -> _quickEntryError.value = result.error.message
                // A second tap while the first entry is still saving: nothing to do
                SubmitQuickEntryUseCase.Result.AlreadySaving -> Unit
            }
        }
    }

    fun clearSnackbar() = _snackbarMessage.update { null }

    private fun groupByDate(
        txns: List<Transaction>
    ): List<Pair<String, List<Transaction>>> {
        if (txns.isEmpty()) return emptyList()

        return txns
            .sortedByDescending { it.timestamp }
            .groupBy { tx ->
                val c = Calendar.getInstance().apply { timeInMillis = tx.timestamp }
                c.set(Calendar.HOUR_OF_DAY, 0); c.set(Calendar.MINUTE, 0)
                c.set(Calendar.SECOND, 0);       c.set(Calendar.MILLISECOND, 0)
                c.timeInMillis
            }
            .entries
            .sortedByDescending { it.key }
            .map { (dayTs, dayTxns) ->
                formatDayHeader(dayTs) to dayTxns.sortedByDescending { it.timestamp }
            }
    }

    private fun buildCapWarning(
        prefs: UserPreferences,
        daily: Double,
        monthly: Double,
        yearly: Double
    ): String? {
        if (prefs.monthlyCap > 0 && monthly >= prefs.monthlyCap * 0.9)
            return "Monthly cap: ${formatAmount(monthly)} / ${formatAmount(prefs.monthlyCap)}"
        if (prefs.yearlyCap  > 0 && yearly  >= prefs.yearlyCap  * 0.9)
            return "Yearly cap: ${formatAmount(yearly)} / ${formatAmount(prefs.yearlyCap)}"
        if (prefs.dailyCap   > 0 && daily   >= prefs.dailyCap   * 0.9)
            return "Daily cap: ${formatAmount(daily)} / ${formatAmount(prefs.dailyCap)}"
        return null
    }
}

private data class QuickEntryState(
    val text: String,
    val error: String?,
    val snackbar: String?,
    val isSaving: Boolean
)
