package com.phi.nance.ui.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.phi.nance.data.datastore.PreferencesDataStore
import com.phi.nance.data.datastore.UserPreferences
import com.phi.nance.domain.model.Account
import com.phi.nance.domain.model.Achievement
import com.phi.nance.domain.model.DailyCheckIn
import com.phi.nance.domain.model.ExpenseCategory
import com.phi.nance.domain.model.FinancialHealth
import com.phi.nance.domain.model.Friend
import com.phi.nance.domain.model.LevelUpReward
import com.phi.nance.domain.model.RecurringBill
import com.phi.nance.domain.model.SavingsProjection
import com.phi.nance.domain.model.StreakData
import com.phi.nance.domain.model.Transaction
import com.phi.nance.domain.model.TransactionType
import com.phi.nance.domain.model.UserProfile
import com.phi.nance.domain.usecase.AddAccountUseCase
import com.phi.nance.domain.usecase.AddTransactionUseCase
import com.phi.nance.domain.usecase.CalculateFinancialHealthUseCase
import com.phi.nance.domain.usecase.CalculateSavingsProjectionUseCase
import com.phi.nance.domain.usecase.CategorizeExpenseUseCase
import com.phi.nance.domain.usecase.CheckAchievementsUseCase
import com.phi.nance.domain.usecase.DeleteTransactionUseCase
import com.phi.nance.domain.usecase.GetAccountsUseCase
import com.phi.nance.domain.usecase.GetActiveRecurringBillsUseCase
import com.phi.nance.domain.usecase.GetFriendsUseCase
import com.phi.nance.domain.usecase.GetLevelProgressUseCase
import com.phi.nance.domain.usecase.GetStreakUseCase
import com.phi.nance.domain.usecase.GetTransactionsUseCase
import com.phi.nance.domain.usecase.GetUpcomingRecurringBillsUseCase
import com.phi.nance.domain.usecase.ParseQuickEntryUseCase
import com.phi.nance.domain.usecase.PerformDailyCheckInUseCase
import com.phi.nance.domain.usecase.UpdateTransactionUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class DashboardInsight(
    val label: String,
    val value: String
)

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
    val totalOwedToMe: Double    = 0.0,
    val totalIOwe: Double        = 0.0,
    val weeklyExpenses: List<Double> = List(7) { 0.0 },
    val insights: List<DashboardInsight> = emptyList(),
    val balance: Double = 0.0,
    val preferences: UserPreferences = UserPreferences(),
    val quickEntryText: String      = "",
    val quickEntryError: String?    = null,
    val quickEntryAccountId: Long   = 0L,
    val snackbarMessage: String?    = null,
    val capWarning: String?         = null,
    val isLoading: Boolean          = true,
    // New advanced features
    val financialHealth: FinancialHealth? = null,
    val savingsProjection: SavingsProjection? = null,
    val upcomingBills: List<RecurringBill> = emptyList(),
    val categorizedTransactions: List<Pair<Transaction, ExpenseCategory>> = emptyList(),
    val nonUsefulSpend: Double = 0.0,
    val usefulSpend: Double = 0.0,
    // Gamification
    val userProfile: UserProfile = UserProfile(),
    val streakData: StreakData = StreakData(),
    val todaysCheckIn: DailyCheckIn? = null,
    val recentAchievements: List<Achievement> = emptyList(),
    val pendingRewards: List<LevelUpReward> = emptyList()
)

class HomeViewModel(
    private val getTransactions: GetTransactionsUseCase,
    private val addTransaction: AddTransactionUseCase,
    private val parseQuickEntry: ParseQuickEntryUseCase,
    private val preferencesDataStore: PreferencesDataStore,
    private val getFriends: GetFriendsUseCase,
    private val getAccounts: GetAccountsUseCase,
    private val addAccountUseCase: AddAccountUseCase,
    private val deleteTransactionUseCase: DeleteTransactionUseCase,
    private val updateTransactionUseCase: UpdateTransactionUseCase,
    private val calculateFinancialHealth: CalculateFinancialHealthUseCase,
    private val calculateSavingsProjection: CalculateSavingsProjectionUseCase,
    private val categorizeExpense: CategorizeExpenseUseCase,
    private val getUpcomingBills: GetUpcomingRecurringBillsUseCase,
    private val getActiveBills: GetActiveRecurringBillsUseCase,
    private val performDailyCheckInUseCase: PerformDailyCheckInUseCase,
    private val checkAchievementsUseCase: CheckAchievementsUseCase,
    private val getStreakUseCase: GetStreakUseCase,
    private val getLevelProgressUseCase: GetLevelProgressUseCase,
    private val gamificationRepository: com.phi.nance.domain.repository.GamificationRepository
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

    // Flow 1: transactions + preferences
    private val txnsPrefsFlow = combine(
        getTransactions(),
        preferencesDataStore.userPreferences
    ) { txns: List<Transaction>, prefs: UserPreferences -> txns to prefs }

    // Flow 2: quick entry state
    private val quickEntryFlow = combine(
        _quickEntryText,
        _quickEntryError,
        _snackbarMessage
    ) { t: String, e: String?, s: String? -> Triple(t, e, s) }

    // Flow 3: friends
    private val friendsFlow = getFriends()

    // Flow 4: accounts + selected
    private val accountsFlow = combine(accountsState, _selectedAccountId, _quickEntryAccountId) { accs: List<Account>, selId: Long, qeId: Long ->
        val resolvedQeId = when {
            qeId   > 0L -> qeId
            selId  > 0L -> selId
            else        -> accs.firstOrNull()?.id ?: 0L
        }
        Triple(accs, selId, resolvedQeId)
    }

    // Flow 5: advanced features combined (4 flows -> 1)
    private val advancedFlow = combine(
        calculateFinancialHealth(),
        calculateSavingsProjection(),
        getUpcomingBills(5),
        getActiveBills()
    ) { fh: FinancialHealth?, sp: SavingsProjection?, ub: List<RecurringBill>, ab: List<RecurringBill> ->
        AdvancedData(fh, sp, ub, ab)
    }

    // Flow 6: gamification (5 flows)
    private val gamificationFlow = combine(
        gamificationRepository.userProfile,
        gamificationRepository.streakData,
        gamificationRepository.achievements,
        gamificationRepository.dailyCheckIns,
        gamificationRepository.pendingRewards
    ) { profile: UserProfile, streak: StreakData, achievements: List<Achievement>, checkIns: List<DailyCheckIn>, rewards: List<LevelUpReward> ->
        GamificationData(profile, streak, achievements, checkIns, rewards)
    }

    // Combine core flows (5 flows max)
    private val coreFlows = combine(
        txnsPrefsFlow,
        quickEntryFlow,
        friendsFlow,
        accountsFlow,
        advancedFlow
    ) { txnsPrefs, quickEntry, friends, accounts, advanced ->
        CoreData(txnsPrefs, quickEntry, friends, accounts, advanced)
    }

    data class CoreData(
        val txnsPrefs: Pair<List<Transaction>, UserPreferences>,
        val quickEntry: Triple<String, String?, String?>,
        val friends: List<Friend>,
        val accounts: Triple<List<Account>, Long, Long>,
        val advanced: AdvancedData
    )

    data class AdvancedData(
        val financialHealth: FinancialHealth?,
        val savingsProjection: SavingsProjection?,
        val upcomingBills: List<RecurringBill>,
        val activeBills: List<RecurringBill>
    )

    data class GamificationData(
        val userProfile: UserProfile,
        val streakData: StreakData,
        val achievements: List<Achievement>,
        val dailyCheckIns: List<DailyCheckIn>,
        val pendingRewards: List<LevelUpReward>
    )

    // Now combine coreFlows with gamificationFlow (2 flows = OK)
    val uiState: StateFlow<HomeUiState> = combine(
        coreFlows,
        gamificationFlow
    ) { core, gamification ->
        val (txns, prefs) = core.txnsPrefs
        val (quickText, quickError, snackbar) = core.quickEntry
        val (accountsList, selectedAccountId, quickEntryAccountId) = core.accounts
        val financialHealth = core.advanced.financialHealth
        val savingsProjection = core.advanced.savingsProjection
        val upcomingBills = core.advanced.upcomingBills
        val activeBills = core.advanced.activeBills
        val userProfile = gamification.userProfile
        val streakData = gamification.streakData
        val achievements = gamification.achievements
        val dailyCheckIns = gamification.dailyCheckIns
        val pendingRewards = gamification.pendingRewards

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
        val globalDailyExpenses   = allExpenses.filter { it.timestamp >= dayStart   }.sumOf { it.amount }
        val globalMonthlyExpenses = allExpenses.filter { it.timestamp >= monthStart }.sumOf { it.amount }
        val globalYearlyExpenses  = allExpenses.filter { it.timestamp >= yearStart  }.sumOf { it.amount }

        // Account-filtered for display counter
        val filtered = if (selectedAccountId == 0L) txns
                       else txns.filter { it.accountId == selectedAccountId }

        val expenses = filtered.filter { it.type == TransactionType.EXPENSE }
        val income   = filtered.filter { it.type == TransactionType.INCOME  }

        val yearlyExpenses  = expenses.filter { it.timestamp >= yearStart  }.sumOf { it.amount }
        val monthlyExpenses = expenses.filter { it.timestamp >= monthStart }.sumOf { it.amount }
        val dailyExpenses   = expenses.filter { it.timestamp >= dayStart   }.sumOf { it.amount }

        val yearlyIncome  = income.filter { it.timestamp >= yearStart  }.sumOf { it.amount }
        val monthlyIncome = income.filter { it.timestamp >= monthStart }.sumOf { it.amount }
        val dailyIncome   = income.filter { it.timestamp >= dayStart   }.sumOf { it.amount }

        // Weekly expense series (oldest to today) for the dashboard chart
        val weeklyExpenses = List(7) { offset ->
            val dayStart = Calendar.getInstance().apply {
                timeInMillis = now
                add(Calendar.DAY_OF_YEAR, offset - 6)
                set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0);      set(Calendar.MILLISECOND, 0)
            }.timeInMillis
            val dayEnd = Calendar.getInstance().apply {
                timeInMillis = dayStart
                add(Calendar.DAY_OF_YEAR, 1)
            }.timeInMillis
            filtered.filter {
                it.type == TransactionType.EXPENSE && it.timestamp >= dayStart && it.timestamp < dayEnd
            }.sumOf { it.amount }
        }

        // Live balance: initial balances + all-time income minus expenses
        val baseBalance = if (selectedAccountId == 0L) accountsList.sumOf { it.initialBalance }
                          else accountsList.firstOrNull { it.id == selectedAccountId }?.initialBalance ?: 0.0
        val balance = baseBalance + income.sumOf { it.amount } - expenses.sumOf { it.amount }

        // Data-driven insights for the dashboard
        val monthlyByCategory: Map<String, Double> = expenses
            .filter { it.timestamp >= monthStart }
            .groupBy { it.category }
            .mapValues { entry -> entry.value.sumOf { it.amount } }

        val insights: List<DashboardInsight> = buildList {
            if (monthlyExpenses > 0.0) {
                val top = monthlyByCategory.maxByOrNull { it.value }
                if (top != null) {
                    val label: String = top.key.replaceFirstChar { it.uppercase() }
                    add(DashboardInsight("Top category", label + " \u00B7 " + formatAmt(top.value)))
                }
            }
            val weekTotal = weeklyExpenses.sum()
            if (weekTotal > 0.0) add(DashboardInsight("Daily avg (7d)", formatAmt(weekTotal / 7)))

            val monthDays = Calendar.getInstance().get(Calendar.DAY_OF_MONTH)
            if (monthlyExpenses > 0.0 && monthDays > 0) {
                add(DashboardInsight("Daily avg (month)", formatAmt(monthlyExpenses / monthDays)))
            }
            
            // Add savings potential insight
            savingsProjection?.let { projection ->
                val bestProjection = projection.projections.maxByOrNull { it.reductionPercent }
                bestProjection?.let { p ->
                    add(DashboardInsight("Savings potential", "+${formatAmt(p.annualSavingsIncrease)}/yr if cut ${p.reductionPercent}% non-essential"))
                }
            }
        }

        val friends = core.friends
        val active   = friends.filter { !it.settled }
        val owedToMe = active.filter { it.amountOwed > 0 }.sumOf {  it.amountOwed }
        val iOwe     = active.filter { it.amountOwed < 0 }.sumOf { -it.amountOwed }

        val capWarning = buildCapWarning(prefs, globalDailyExpenses, globalMonthlyExpenses, globalYearlyExpenses)

        // Categorize transactions for AI insights
        val categorizedTransactions = categorizeExpense.categorizeAll(filtered)
        val nonUsefulSpend = categorizedTransactions
            .filter { it.second.classification == com.phi.nance.domain.model.Classification.NON_USEFUL }
            .sumOf { it.first.amount }
        val usefulSpend = categorizedTransactions
            .filter { it.second.classification == com.phi.nance.domain.model.Classification.USEFUL }
            .sumOf { it.first.amount }

        HomeUiState(
            transactionsByDate = groupByDate(filtered),
            accounts           = accountsList,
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
            totalOwedToMe      = owedToMe,
            totalIOwe          = iOwe,
            weeklyExpenses     = weeklyExpenses,
            insights           = insights,
            balance            = balance,
            preferences        = prefs,
            quickEntryText      = quickText,
            quickEntryError     = quickError,
            quickEntryAccountId = quickEntryAccountId,
            snackbarMessage     = snackbar,
            capWarning         = capWarning,
            isLoading          = false,
            financialHealth    = financialHealth,
            savingsProjection  = savingsProjection,
            upcomingBills      = upcomingBills,
            categorizedTransactions = categorizedTransactions,
            nonUsefulSpend     = nonUsefulSpend,
            usefulSpend        = usefulSpend,
            userProfile        = userProfile,
            streakData         = streakData,
            todaysCheckIn      = dailyCheckIns.firstOrNull { 
                val cal = java.util.Calendar.getInstance()
                cal.timeInMillis = it.date
                val today = java.util.Calendar.getInstance()
                cal.get(java.util.Calendar.YEAR) == today.get(java.util.Calendar.YEAR) &&
                cal.get(java.util.Calendar.DAY_OF_YEAR) == today.get(java.util.Calendar.DAY_OF_YEAR)
            },
            recentAchievements = achievements.filter { it.isUnlocked }.takeLast(5).reversed(),
            pendingRewards     = pendingRewards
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

    fun performDailyCheckIn() {
        viewModelScope.launch {
            performDailyCheckInUseCase()
        }
    }

    fun checkAndUnlockAchievements() {
        viewModelScope.launch {
            checkAchievementsUseCase()
        }
    }

    fun checkLevelUp() {
        viewModelScope.launch {
            getLevelProgressUseCase()
        }
    }

    fun submitQuickEntry() {
        val text = _quickEntryText.value.trim()
        if (text.isBlank()) return

        val result = parseQuickEntry(text)
        if (result == null || result.error != null) {
            _quickEntryError.value = result?.error ?: "Invalid format. Try: 120 coffee #food"
            return
        }

        viewModelScope.launch {
            val acctId = when {
                _quickEntryAccountId.value > 0L -> _quickEntryAccountId.value
                _selectedAccountId.value > 0L   -> _selectedAccountId.value
                else                            -> accountsState.value.firstOrNull()?.id ?: 0L
            }
            addTransaction(result.transaction.copy(accountId = acctId))
            _quickEntryText.value  = ""
            _quickEntryError.value = null
            _snackbarMessage.value = "\"${result.transaction.title}\" added"
        }
    }

    fun clearSnackbar() = _snackbarMessage.update { null }

    private fun groupByDate(
        txns: List<Transaction>
    ): List<Pair<String, List<Transaction>>> {
        if (txns.isEmpty()) return emptyList()

        val today     = Calendar.getInstance()
        val yesterday = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
        val weekFmt   = SimpleDateFormat("EEE, d MMM", Locale.getDefault())
        val oldFmt    = SimpleDateFormat("d MMM yyyy",  Locale.getDefault())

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
                val c = Calendar.getInstance().apply { timeInMillis = dayTs }
                val label = when {
                    isSameDay(c, today)     -> "Today"
                    isSameDay(c, yesterday) -> "Yesterday"
                    c.get(Calendar.YEAR) == today.get(Calendar.YEAR) ->
                        weekFmt.format(c.time)
                    else -> oldFmt.format(c.time)
                }
                label to dayTxns.sortedByDescending { it.timestamp }
            }
    }

    private fun isSameDay(a: Calendar, b: Calendar) =
        a.get(Calendar.YEAR) == b.get(Calendar.YEAR) &&
        a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR)

    private fun buildCapWarning(
        prefs: UserPreferences,
        daily: Double,
        monthly: Double,
        yearly: Double
    ): String? {
        if (prefs.monthlyCap > 0 && monthly >= prefs.monthlyCap * 0.9)
            return "Monthly cap: ${fmt(monthly)} / ${fmt(prefs.monthlyCap)}"
        if (prefs.yearlyCap  > 0 && yearly  >= prefs.yearlyCap  * 0.9)
            return "Yearly cap: ${fmt(yearly)} / ${fmt(prefs.yearlyCap)}"
        if (prefs.dailyCap   > 0 && daily   >= prefs.dailyCap   * 0.9)
            return "Daily cap: ${fmt(daily)} / ${fmt(prefs.dailyCap)}"
        return null
    }

    private fun formatAmt(v: Double) =
        if (v % 1.0 == 0.0) v.toLong().toString() else "%.2f".format(v)

    private fun fmt(v: Double) =
        if (v % 1.0 == 0.0) v.toLong().toString() else "%.2f".format(v)
}