package com.phi.nance.ui.screens.home

import com.phi.nance.data.datastore.UserPreferences
import com.phi.nance.domain.model.Account
import com.phi.nance.domain.model.Transaction
import com.phi.nance.domain.model.TransactionType
import com.phi.nance.ui.components.withTag
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Calendar
import java.util.Locale

class HomeSummaryTest {

    private val noon = at(2026, Calendar.DECEMBER, 16, 12)

    private fun at(year: Int, month: Int, day: Int, hour: Int): Long =
        Calendar.getInstance().apply {
            clear()
            set(year, month, day, hour, 0)
        }.timeInMillis

    private fun tx(amount: Double, type: TransactionType, time: Long = noon) =
        Transaction(amount = amount, title = "t", category = "other", type = type, timestamp = time)

    @Test
    fun `balance adds opening balances, income and expenses`() {
        val accounts = listOf(
            Account(id = 1, name = "Bank", initialBalance = 1000.0),
            Account(id = 2, name = "Cash", initialBalance = 50.0)
        )
        val txns = listOf(tx(200.0, TransactionType.INCOME), tx(75.0, TransactionType.EXPENSE))

        assertEquals(1175.0, balanceOf(accounts, 0L, txns), 0.001)
        assertEquals(175.0, balanceOf(accounts, 2L, txns), 0.001)
    }

    @Test
    fun `budget is missing without a limit and uses spending from all accounts`() {
        val state = HomeUiState(
            monthlyExpenses       = 100.0,
            globalMonthlyExpenses = 900.0,
            preferences           = UserPreferences(monthlyCap = 1000.0)
        )

        assertNull(state.budgetFor(SpendingPeriod.TODAY))
        val month = state.budgetFor(SpendingPeriod.MONTH)!!
        assertEquals(100.0, month.remaining, 0.001)
        assertEquals(BudgetLevel.CLOSE, month.level)
    }

    @Test
    fun `budget level changes at 80 percent and above the limit`() {
        assertEquals(BudgetLevel.ON_TRACK, BudgetProgress(79.0, 100.0).level)
        assertEquals(BudgetLevel.CLOSE, BudgetProgress(80.0, 100.0).level)
        assertEquals(BudgetLevel.CLOSE, BudgetProgress(100.0, 100.0).level)
        assertEquals(BudgetLevel.OVER, BudgetProgress(100.5, 100.0).level)
    }

    @Test
    fun `last seven days keeps empty days and ignores income and older entries`() {
        val week = lastSevenDays(
            listOf(
                tx(30.0, TransactionType.EXPENSE),
                tx(20.0, TransactionType.EXPENSE, at(2026, Calendar.DECEMBER, 16, 1)),
                tx(10.0, TransactionType.EXPENSE, at(2026, Calendar.DECEMBER, 10, 23)),
                tx(99.0, TransactionType.EXPENSE, at(2026, Calendar.DECEMBER, 9, 23)),
                tx(500.0, TransactionType.INCOME)
            ),
            now = noon
        )

        assertEquals(listOf(10.0, 0.0, 0.0, 0.0, 0.0, 0.0, 50.0), week.map { it.amount })
    }

    @Test
    fun `days left in month counts today`() {
        assertEquals(16, daysLeftInMonth(noon))
        assertEquals(1, daysLeftInMonth(at(2026, Calendar.DECEMBER, 31, 23)))
    }

    @Test
    fun `money is grouped and signed`() {
        assertEquals("$1,250", formatCurrency(1250.0, "USD", Locale.US))
        assertEquals("−$99.50", formatCurrency(-99.5, "USD", Locale.US))
        assertEquals("+$5", formatSignedMoney(5.0, "USD", Locale.US))
        assertEquals("$0", formatSignedMoney(0.0, "USD", Locale.US))
    }

    @Test
    fun `totals stay exact to the paisa`() {
        assertEquals(0.3, balanceOf(emptyList(), 0L, List(3) { tx(0.1, TransactionType.INCOME) }), 0.0)
        assertEquals(-0.2, PeriodTotals(spent = 0.3, income = 0.1).net, 0.0)
        assertEquals(0.2, BudgetProgress(spent = 0.1, limit = 0.3).remaining, 0.0)
    }

    @Test
    fun `picking a tag replaces the old one`() {
        assertEquals("Coffee 120 #food", withTag("Coffee 120", "food"))
        assertEquals("Coffee 120 #health", withTag("Coffee 120 #food", "health"))
    }
}
