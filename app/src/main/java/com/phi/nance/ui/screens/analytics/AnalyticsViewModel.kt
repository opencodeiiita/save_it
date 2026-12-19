package com.phi.nance.ui.screens.analytics

import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.phi.nance.data.datastore.PreferencesDataStore
import com.phi.nance.data.datastore.UserPreferences
import com.phi.nance.domain.model.Category
import com.phi.nance.domain.model.Classification
import com.phi.nance.domain.model.TransactionType
import com.phi.nance.domain.usecase.CategorizeExpenseUseCase
import com.phi.nance.domain.usecase.FinancialAiAssistant
import com.phi.nance.domain.usecase.GetTransactionsUseCase
import com.phi.nance.ui.theme.CategoryColors
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

enum class AnalyticsTimeframe(val label: String) {
    THIS_MONTH("This Month"),
    LAST_30_DAYS("Last 30 Days"),
    ALL_TIME("All Time")
}

data class PieChartData(val label: String, val data: Double, val color: Color)

data class IncomeVsExpenseData(
    val label: String,
    val income: Double,
    val expense: Double
)

data class ExpenseCategoriesComparison(
    val label: String,
    val values: List<Double>,
    val color: Color
)

data class CategoryBreakdownItem(
    val categoryLabel: String,
    val amount: Double,
    val percent: Double,
    val txCount: Int,
    val color: Color
)

data class ImprovementTip(
    val title: String,
    val detail: String,
    val impact: String,
    val isWarning: Boolean
)

data class AnalyticsUiState(
    val timeframe: AnalyticsTimeframe = AnalyticsTimeframe.ALL_TIME,
    val avgMonthlyExpenditure: Double = 0.0,
    val avgMonthlyIncome: Double = 0.0,
    val totalExpenses: Double = 0.0,
    val totalIncome: Double = 0.0,
    val savingsRatePercent: Int = 0,
    val dailyBurnRate: Double = 0.0,
    val usefulSpend: Double = 0.0,
    val nonUsefulSpend: Double = 0.0,
    val topCutTargets: List<Pair<String, Double>> = emptyList(),
    val categoryBreakdown: List<CategoryBreakdownItem> = emptyList(),
    val improvementTips: List<ImprovementTip> = emptyList(),
    val aiAuditItems: List<String> = emptyList(),
    val preferences: UserPreferences = UserPreferences(),
    val allTransactions: List<com.phi.nance.domain.model.Transaction> = emptyList(),
    val expensePieChartData: List<PieChartData> = emptyList(),
    val incomePieChartData: List<PieChartData> = emptyList(),
    val incomeVsExpenseData: List<IncomeVsExpenseData> = emptyList(),
    val expenseCategoriesComparison: List<ExpenseCategoriesComparison> = emptyList(),
    val currency: String = "INR"
)

class AnalyticsViewModel(
    private val getTransactions: GetTransactionsUseCase,
    private val preferencesDataStore: PreferencesDataStore
) : ViewModel() {

    private val categorizeExpense = CategorizeExpenseUseCase()
    private val aiAssistant = FinancialAiAssistant()
    private val _timeframe = MutableStateFlow(AnalyticsTimeframe.ALL_TIME)

    fun askAi(question: String, currentState: AnalyticsUiState): String =
        aiAssistant.answerQuestion(question, currentState.allTransactions, currentState.preferences)

    fun selectTimeframe(tf: AnalyticsTimeframe) {
        _timeframe.value = tf
    }

    val uiState: StateFlow<AnalyticsUiState> = combine(
        getTransactions(),
        preferencesDataStore.userPreferences,
        _timeframe
    ) { allTransactions, prefs, timeframe ->
        val now = System.currentTimeMillis()
        val cal = Calendar.getInstance()
        val minTs = when (timeframe) {
            AnalyticsTimeframe.THIS_MONTH -> {
                cal.timeInMillis = now
                cal.set(Calendar.DAY_OF_MONTH, 1)
                cal.set(Calendar.HOUR_OF_DAY, 0); cal.set(Calendar.MINUTE, 0)
                cal.set(Calendar.SECOND, 0); cal.set(Calendar.MILLISECOND, 0)
                cal.timeInMillis
            }
            AnalyticsTimeframe.LAST_30_DAYS -> now - 30L * 24 * 60 * 60 * 1000
            AnalyticsTimeframe.ALL_TIME -> 0L
        }

        val transactions = if (minTs == 0L) allTransactions
                           else allTransactions.filter { it.timestamp >= minTs }

        if (transactions.isEmpty()) {
            return@combine AnalyticsUiState(
                timeframe = timeframe,
                aiAuditItems = aiAssistant.getAuditSummary(allTransactions, prefs),
                preferences = prefs,
                allTransactions = allTransactions,
                currency = prefs.currency
            )
        }

        val sortKeyFmt = SimpleDateFormat("yyyy-MM", Locale.getDefault())
        val labelFmt   = SimpleDateFormat("MMM yy",  Locale.getDefault())

        fun sortKey(ts: Long): String { cal.timeInMillis = ts; return sortKeyFmt.format(cal.time) }
        fun label(ts: Long): String   { cal.timeInMillis = ts; return labelFmt.format(cal.time)   }

        val withKey    = transactions.map { it to sortKey(it.timestamp) }
        val keyToLabel = transactions.associate { sortKey(it.timestamp) to label(it.timestamp) }

        val expenses = transactions.filter { it.type == TransactionType.EXPENSE }
        val income   = transactions.filter { it.type == TransactionType.INCOME  }

        val monthlyExpense = withKey
            .filter { (tx, _) -> tx.type == TransactionType.EXPENSE }
            .groupBy { (_, k) -> k }
            .mapValues { e -> e.value.sumOf { (tx, _) -> tx.amount } }

        val monthlyIncome = withKey
            .filter { (tx, _) -> tx.type == TransactionType.INCOME }
            .groupBy { (_, k) -> k }
            .mapValues { e -> e.value.sumOf { (tx, _) -> tx.amount } }

        val avgExpense = if (monthlyExpense.isEmpty()) 0.0 else monthlyExpense.values.average()
        val avgIncome  = if (monthlyIncome.isEmpty())  0.0 else monthlyIncome.values.average()

        val sortedKeys = withKey.map { (_, k) -> k }.distinct().sorted()
        val incomeVsExpense = sortedKeys.map { key ->
            IncomeVsExpenseData(
                label   = keyToLabel[key] ?: key,
                income  = monthlyIncome[key]  ?: 0.0,
                expense = monthlyExpense[key] ?: 0.0
            )
        }

        val totalExpense = expenses.sumOf { it.amount }
        val totalIncome  = income.sumOf { it.amount }
        val savingsRate  = if (totalIncome > 0) (((totalIncome - totalExpense) / totalIncome) * 100).toInt().coerceIn(-100, 100) else 0

        // Daily burn rate over active span
        val oldestTs = transactions.minOf { it.timestamp }
        val spanDays = ((now - oldestTs) / (1000L * 60 * 60 * 24)).coerceAtLeast(1L)
        val dailyBurn = totalExpense / spanDays

        // AI Essential vs Non-Essential breakdown
        val categorized = categorizeExpense.categorizeAll(expenses)
        val usefulSpend = categorized
            .filter { it.second.classification == Classification.USEFUL }
            .sumOf { it.first.amount }
        val nonUsefulList = categorized.filter { it.second.classification == Classification.NON_USEFUL }
        val nonUsefulSpend = nonUsefulList.sumOf { it.first.amount }

        val topCutTargets = nonUsefulList
            .groupBy { it.first.title.trim().replaceFirstChar { c -> c.uppercase() } }
            .mapValues { (_, list) -> list.sumOf { it.first.amount } }
            .entries
            .sortedByDescending { it.value }
            .take(3)
            .map { it.key to it.value }

        val categoryBreakdown = expenses
            .groupBy { Category.fromSlug(it.category) }
            .map { (cat, txs) ->
                val sum = txs.sumOf { it.amount }
                val pct = if (totalExpense > 0) (sum / totalExpense) * 100.0 else 0.0
                CategoryBreakdownItem(
                    categoryLabel = cat.label,
                    amount = sum,
                    percent = pct,
                    txCount = txs.size,
                    color = CategoryColors[cat.ordinal % CategoryColors.size]
                )
            }
            .filter { it.amount > 0 }
            .sortedByDescending { it.amount }

        val expensePie = categoryBreakdown.map {
            PieChartData(label = it.categoryLabel, data = it.percent, color = it.color)
        }

        val incomePie = income
            .groupBy { Category.fromSlug(it.category) }
            .map { (cat, txs) ->
                val pct = if (totalIncome > 0) txs.sumOf { it.amount } / totalIncome * 100 else 0.0
                PieChartData(
                    label = cat.label,
                    data  = pct,
                    color = CategoryColors[cat.ordinal % CategoryColors.size]
                )
            }
            .filter { it.data > 0 }
            .sortedByDescending { it.data }

        val expenseCategories = expenses
            .map { Category.fromSlug(it.category) }
            .distinctBy { it.ordinal }

        val categoryTrends = expenseCategories.map { cat ->
            val values = sortedKeys.map { key ->
                withKey.filter { (tx, k) ->
                    k == key &&
                    tx.type == TransactionType.EXPENSE &&
                    Category.fromSlug(tx.category) == cat
                }.sumOf { (tx, _) -> tx.amount }
            }
            ExpenseCategoriesComparison(
                label  = cat.label,
                values = values,
                color  = CategoryColors[cat.ordinal % CategoryColors.size]
            )
        }

        // Actionable improvement tips
        val tips = buildList {
            if (nonUsefulSpend > 0) {
                val pctNonUseful = if (totalExpense > 0) ((nonUsefulSpend / totalExpense) * 100).toInt() else 0
                val save25 = nonUsefulSpend * 0.25
                add(
                    ImprovementTip(
                        title = "Trim Non-Essential Spend ($pctNonUseful% of total)",
                        detail = "Cutting 25% of discretionary purchases frees up cash immediately without affecting essentials.",
                        impact = "+${com.phi.nance.data.datastore.currencySymbol(prefs.currency)}${"%.0f".format(save25)} saved",
                        isWarning = pctNonUseful >= 30
                    )
                )
            }
            categoryBreakdown.firstOrNull()?.let { top ->
                add(
                    ImprovementTip(
                        title = "Top Spend: ${top.categoryLabel} (${top.percent.toInt()}%)",
                        detail = "${top.txCount} transactions totaling ${com.phi.nance.data.datastore.currencySymbol(prefs.currency)}${"%.0f".format(top.amount)}. Cap this category to boost monthly surplus.",
                        impact = "Target -15% = ${com.phi.nance.data.datastore.currencySymbol(prefs.currency)}${"%.0f".format(top.amount * 0.15)}",
                        isWarning = top.percent >= 45.0
                    )
                )
            }
            if (totalIncome > 0) {
                if (savingsRate < 20) {
                    add(
                        ImprovementTip(
                            title = "Boost Savings Rate toward 20%",
                            detail = "Current savings rate is $savingsRate%. Aim for the 50/30/20 rule by setting a daily cap.",
                            impact = "Target 20% = ${com.phi.nance.data.datastore.currencySymbol(prefs.currency)}${"%.0f".format(totalIncome * 0.20)}",
                            isWarning = true
                        )
                    )
                } else {
                    add(
                        ImprovementTip(
                            title = "Strong $savingsRate% Savings Discipline",
                            detail = "You are beating the 20% savings benchmark. Keep routing surplus into long-term goals.",
                            impact = "Surplus ${com.phi.nance.data.datastore.currencySymbol(prefs.currency)}${"%.0f".format(totalIncome - totalExpense)}",
                            isWarning = false
                        )
                    )
                }
            } else if (totalExpense > 0) {
                add(
                    ImprovementTip(
                        title = "Log Income for Full Cashflow Ratio",
                        detail = "Add your salary or allowance so Insights can calculate your exact savings rate and 50/30/20 split.",
                        impact = "Daily burn: ${com.phi.nance.data.datastore.currencySymbol(prefs.currency)}${"%.0f".format(dailyBurn)}/day",
                        isWarning = false
                    )
                )
            }
        }

        AnalyticsUiState(
            timeframe                   = timeframe,
            avgMonthlyExpenditure       = avgExpense,
            avgMonthlyIncome            = avgIncome,
            totalExpenses               = totalExpense,
            totalIncome                 = totalIncome,
            savingsRatePercent          = savingsRate,
            dailyBurnRate               = dailyBurn,
            usefulSpend                 = usefulSpend,
            nonUsefulSpend              = nonUsefulSpend,
            topCutTargets               = topCutTargets,
            categoryBreakdown           = categoryBreakdown,
            improvementTips             = tips,
            aiAuditItems                = aiAssistant.getAuditSummary(allTransactions, prefs),
            preferences                 = prefs,
            allTransactions             = allTransactions,
            expensePieChartData         = expensePie,
            incomePieChartData          = incomePie,
            incomeVsExpenseData         = incomeVsExpense,
            expenseCategoriesComparison = categoryTrends,
            currency                    = prefs.currency
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AnalyticsUiState())
}
