package com.phi.nance.domain.usecase

import com.phi.nance.data.datastore.UserPreferences
import com.phi.nance.data.datastore.currencySymbol
import com.phi.nance.domain.model.Category
import com.phi.nance.domain.model.Classification
import com.phi.nance.domain.model.Transaction
import com.phi.nance.domain.model.TransactionType

/**
 * On-device AI financial assistant that inspects the user's live ledger,
 * identifies missing setup/data, analyzes expenditure, and answers questions.
 */
class FinancialAiAssistant {

    private val categorize = CategorizeExpenseUseCase()

    fun getAuditSummary(
        transactions: List<Transaction>,
        prefs: UserPreferences
    ): List<String> {
        val curr = currencySymbol(prefs.currency)
        val expenses = transactions.filter { it.type == TransactionType.EXPENSE }
        val income = transactions.filter { it.type == TransactionType.INCOME }
        val missing = mutableListOf<String>()

        if (transactions.isEmpty()) {
            missing += "No transactions logged yet — use Quick Entry (e.g. '120 coffee #food') to start tracking."
        }
        if (income.isEmpty()) {
            missing += "No income recorded — log your salary or allowance so AI can calculate your exact savings rate."
        }
        if (prefs.dailyCap <= 0.0 || prefs.monthlyCap <= 0.0) {
            missing += "Budget caps aren't fully set — configure Daily & Monthly caps in Settings to unlock Safe-to-Spend tracking."
        }
        val otherCount = expenses.count { Category.fromSlug(it.category) == Category.OTHER }
        if (expenses.isNotEmpty() && otherCount.toDouble() / expenses.size > 0.5) {
            missing += "Over half of your expenses are tagged 'Other' — use #food, #transport, #shopping for sharper AI insights."
        }
        if (missing.isEmpty()) {
            val totalExp = expenses.sumOf { it.amount }
            val totalInc = income.sumOf { it.amount }
            val rate = if (totalInc > 0) (((totalInc - totalExp) / totalInc) * 100).toInt() else 0
            missing += "Everything looks complete! Your current savings rate is $rate% ($curr${fmt(totalInc - totalExp)} net)."
        }
        return missing
    }

    fun answerQuestion(
        question: String,
        transactions: List<Transaction>,
        prefs: UserPreferences
    ): String {
        val q = question.trim().lowercase()
        val curr = currencySymbol(prefs.currency)
        val expenses = transactions.filter { it.type == TransactionType.EXPENSE }
        val income = transactions.filter { it.type == TransactionType.INCOME }
        val totalExp = expenses.sumOf { it.amount }
        val totalInc = income.sumOf { it.amount }
        val categorized = categorize.categorizeAll(expenses)
        val useful = categorized.filter { it.second.classification == Classification.USEFUL }.sumOf { it.first.amount }
        val nonUseful = categorized.filter { it.second.classification == Classification.NON_USEFUL }.sumOf { it.first.amount }

        val topCat = expenses.groupBy { Category.fromSlug(it.category) }
            .mapValues { (_, list) -> list.sumOf { it.amount } }
            .maxByOrNull { it.value }

        val topNonUseful = categorized
            .filter { it.second.classification == Classification.NON_USEFUL }
            .groupBy { it.first.title.trim().replaceFirstChar { c -> c.uppercase() } }
            .mapValues { (_, list) -> list.sumOf { it.first.amount } }
            .maxByOrNull { it.value }

        return when {
            q.contains("missing") || q.contains("need") || q.contains("setup") || q.contains("complete") -> {
                val items = getAuditSummary(transactions, prefs)
                "Here is what I checked in your account:\n\n" + items.joinToString("\n• ", prefix = "• ")
            }
            q.contains("save") || q.contains("cut") || q.contains("reduce") || q.contains("max") -> {
                val cut20 = nonUseful * 0.20
                val cut30 = nonUseful * 0.30
                buildString {
                    append("To maximize savings:\n")
                    if (nonUseful > 0) {
                        append("• You spent $curr${fmt(nonUseful)} on non-essential items.\n")
                        append("• Cutting 20% saves $curr${fmt(cut20)} (${curr}${fmt(cut20 * 12)}/year).\n")
                        append("• Cutting 30% saves $curr${fmt(cut30)} (${curr}${fmt(cut30 * 12)}/year).\n")
                        topNonUseful?.let { append("• Biggest cut opportunity: ${it.key} ($curr${fmt(it.value)}).") }
                    } else {
                        append("• Great job — your logged expenses are currently essential! Keep logging daily to spot discretionary leaks.")
                    }
                }
            }
            q.contains("budget") || q.contains("cap") || q.contains("limit") -> {
                val dailyStatus = if (prefs.dailyCap > 0) "Daily cap: $curr${fmt(prefs.dailyCap)}" else "Daily cap: Not set"
                val monthlyStatus = if (prefs.monthlyCap > 0) "Monthly cap: $curr${fmt(prefs.monthlyCap)}" else "Monthly cap: Not set"
                "Budget Status:\n• $dailyStatus\n• $monthlyStatus\n• Total spent: $curr${fmt(totalExp)}" +
                    if (prefs.monthlyCap > 0 && totalExp > prefs.monthlyCap) "\n• You are over your monthly cap by $curr${fmt(totalExp - prefs.monthlyCap)}."
                    else if (prefs.monthlyCap > 0) "\n• Remaining in monthly cap: $curr${fmt((prefs.monthlyCap - totalExp).coerceAtLeast(0.0))}."
                    else "\n• Tip: Set caps in Settings to track Safe-to-Spend."
            }
            q.contains("where") || q.contains("category") || q.contains("going") || q.contains("analy") || q.contains("spend") || q.contains("expenditure") -> {
                if (expenses.isEmpty()) {
                    "You haven't logged any expenses yet. Add a few spends using Quick Entry (e.g. '150 coffee #food') and I'll break them down!"
                } else {
                    val pctNonUseful = if (totalExp > 0) ((nonUseful / totalExp) * 100).toInt() else 0
                    buildString {
                        append("Expenditure Analysis (${expenses.size} expenses):\n")
                        append("• Total Spent: $curr${fmt(totalExp)} | Income: $curr${fmt(totalInc)}\n")
                        append("• Essential: $curr${fmt(useful)} | Non-Essential: $curr${fmt(nonUseful)} ($pctNonUseful%)\n")
                        topCat?.let { append("• Top Category: ${it.key.label} ($curr${fmt(it.value)})\n") }
                        topNonUseful?.let { append("• Top Discretionary Spend: ${it.key} ($curr${fmt(it.value)})") }
                    }
                }
            }
            else -> {
                val net = totalInc - totalExp
                val audit = getAuditSummary(transactions, prefs).firstOrNull() ?: ""
                "Snapshot for your ledger:\n" +
                    "• Income: $curr${fmt(totalInc)} | Spent: $curr${fmt(totalExp)} | Net: ${if (net >= 0) "+" else "-"}$curr${fmt(kotlin.math.abs(net))}\n" +
                    "• Essential: $curr${fmt(useful)} | Non-Essential: $curr${fmt(nonUseful)}\n" +
                    "• Tip: $audit\n\n" +
                    "Try asking: \"What am I missing?\", \"Analyze my expenditure\", or \"How can I save more?\""
            }
        }
    }

    private fun fmt(v: Double): String =
        if (v % 1.0 == 0.0) v.toLong().toString() else "%.2f".format(v)
}
