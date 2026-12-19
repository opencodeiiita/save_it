package com.phi.nance.ui.screens.home

import com.phi.nance.data.datastore.UserPreferences
import com.phi.nance.ui.components.FlowPeriod
import com.phi.nance.ui.components.FlowSummary
import org.junit.Assert.assertEquals
import org.junit.Test

class HomeSummaryTest {
    @Test
    fun selectedAccountKeepsTheSharedLimitAndSpendingForEachPeriod() {
        val state = HomeUiState(
            selectedAccountId = 1L,
            dailyIncome = 60.0, dailyExpenses = 20.0, globalDailyExpenses = 105.0,
            monthlyIncome = 800.0, monthlyExpenses = 220.0, globalMonthlyExpenses = 570.0,
            yearlyIncome = 3200.0, yearlyExpenses = 1800.0, globalYearlyExpenses = 2100.0,
            preferences = UserPreferences(dailyCap = 100.0, monthlyCap = 600.0, yearlyCap = 2100.0)
        )

        assertEquals(FlowSummary(60.0, 20.0, 100.0, 105.0), state.summaryFor(FlowPeriod.DAY))
        assertEquals(FlowSummary(800.0, 220.0, 600.0, 570.0), state.summaryFor(FlowPeriod.MONTH))
        assertEquals(FlowSummary(3200.0, 1800.0, 2100.0, 2100.0), state.summaryFor(FlowPeriod.YEAR))
    }
}
