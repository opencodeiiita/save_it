package com.phi.nance

import com.phi.nance.domain.model.Money
import com.phi.nance.domain.model.Transaction
import com.phi.nance.domain.model.TransactionType
import com.phi.nance.domain.usecase.CalculateDailySpendingHeatmapUseCase
import com.phi.nance.domain.usecase.HeatmapIntensity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class CalculateDailySpendingHeatmapUseCaseTest {

    private val useCase = CalculateDailySpendingHeatmapUseCase()
    private val utc = TimeZone.getTimeZone("UTC")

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

    private fun expense(
        id: Long,
        amount: Double,
        year: Int,
        month: Int,
        day: Int,
        hour: Int = 12
    ) = Transaction(
        id = id,
        amount = amount,
        title = "Expense $id",
        category = "FOOD",
        timestamp = millis(year, month, day, hour),
        type = TransactionType.EXPENSE
    )

    private fun income(
        id: Long,
        amount: Double,
        year: Int,
        month: Int,
        day: Int
    ) = Transaction(
        id = id,
        amount = amount,
        title = "Income $id",
        category = "OTHER",
        timestamp = millis(year, month, day),
        type = TransactionType.INCOME
    )

    @Test
    fun emptyMonth_returnsAllDaysNeutralAndZeroMax() {
        val result = useCase(
            year = 2026,
            month = Calendar.JANUARY,
            transactions = emptyList(),
            timeZone = utc
        )

        assertEquals(31, result.cells.size)
        assertEquals(Money.ZERO, result.maxDailyExpense)
        assertTrue(result.cells.values.all { it.total == Money.ZERO })
        assertTrue(result.cells.values.all { it.intensity == HeatmapIntensity.NONE })
        assertTrue(result.cells.values.all { it.normalizedScore == 0.0 })
    }

    @Test
    fun incomeOnlyDay_doesNotAffectSpendingOrIntensity() {
        val txs = listOf(
            income(1, 50_000.0, 2026, Calendar.JANUARY, 10),
            expense(2, 500.0, 2026, Calendar.JANUARY, 12)
        )

        val result = useCase(2026, Calendar.JANUARY, txs, timeZone = utc)

        assertEquals(Money.fromDouble(500.0), result.maxDailyExpense)
        assertEquals(Money.ZERO, result.cells[10]?.total)
        assertEquals(HeatmapIntensity.NONE, result.cells[10]?.intensity)
        assertEquals(Money.fromDouble(500.0), result.cells[12]?.total)
        assertEquals(HeatmapIntensity.MAX, result.cells[12]?.intensity)
    }

    @Test
    fun multipleExpensesOnSameDay_sumExactlyInMinorUnits() {
        // 0.1 + 0.2 should sum to exact 0.30 with zero floating-point drift
        val txs = listOf(
            expense(1, 0.1, 2026, Calendar.MARCH, 5, hour = 9),
            expense(2, 0.2, 2026, Calendar.MARCH, 5, hour = 14),
            expense(3, 100.0, 2026, Calendar.MARCH, 5, hour = 20),
            income(4, 999.0, 2026, Calendar.MARCH, 5)
        )

        val result = useCase(2026, Calendar.MARCH, txs, timeZone = utc)
        val day5 = result.cells.getValue(5)

        assertEquals(Money.fromDouble(100.30), day5.total)
        assertEquals(10030L, day5.total.minorUnits)
        assertEquals(HeatmapIntensity.MAX, day5.intensity)
        assertEquals(Money.fromDouble(100.30), result.maxDailyExpense)
    }

    @Test
    fun identicalNonZeroDays_allReceiveMaxIntensity() {
        val txs = listOf(
            expense(1, 250.0, 2026, Calendar.APRIL, 1),
            expense(2, 250.0, 2026, Calendar.APRIL, 7),
            expense(3, 250.0, 2026, Calendar.APRIL, 15)
        )

        val result = useCase(2026, Calendar.APRIL, txs, timeZone = utc)

        assertEquals(Money.fromDouble(250.0), result.maxDailyExpense)
        assertEquals(HeatmapIntensity.MAX, result.cells[1]?.intensity)
        assertEquals(HeatmapIntensity.MAX, result.cells[7]?.intensity)
        assertEquals(HeatmapIntensity.MAX, result.cells[15]?.intensity)
        assertEquals(1.0, result.cells.getValue(1).normalizedScore, 1e-9)
        assertEquals(HeatmapIntensity.NONE, result.cells[2]?.intensity)
    }

    @Test
    fun extremeSpike_logScalingKeepsSmallDaysVisible() {
        val txs = listOf(
            expense(1, 50.0, 2026, Calendar.MAY, 2),
            expense(2, 100.0, 2026, Calendar.MAY, 3),
            expense(3, 200.0, 2026, Calendar.MAY, 4),
            expense(4, 50_000.0, 2026, Calendar.MAY, 5)
        )

        val result = useCase(2026, Calendar.MAY, txs, timeZone = utc)

        assertEquals(Money.fromDouble(50_000.0), result.maxDailyExpense)
        assertEquals(HeatmapIntensity.NONE, result.cells[1]?.intensity)
        assertEquals(HeatmapIntensity.LOW, result.cells[2]?.intensity)
        assertEquals(HeatmapIntensity.LOW, result.cells[3]?.intensity)
        assertEquals(HeatmapIntensity.MEDIUM, result.cells[4]?.intensity)
        assertEquals(HeatmapIntensity.MAX, result.cells[5]?.intensity)

        // Verify approximate log scores: ln(51)/ln(50001) ≈ 0.363, ln(101)/ln(50001) ≈ 0.427, ln(201)/ln(50001) ≈ 0.490
        assertEquals(0.363, result.cells.getValue(2).normalizedScore, 0.01)
        assertEquals(0.427, result.cells.getValue(3).normalizedScore, 0.01)
        assertEquals(0.490, result.cells.getValue(4).normalizedScore, 0.01)
        assertEquals(1.0, result.cells.getValue(5).normalizedScore, 1e-9)
    }

    @Test
    fun leapYearAndYearTransitions_handleMonthBoundariesCleanly() {
        val txs = listOf(
            expense(1, 300.0, 2024, Calendar.FEBRUARY, 29, hour = 23),
            expense(2, 100.0, 2024, Calendar.MARCH, 1, hour = 0),
            expense(3, 400.0, 2025, Calendar.FEBRUARY, 28, hour = 23),
            expense(4, 500.0, 2025, Calendar.DECEMBER, 31, hour = 23),
            expense(5, 600.0, 2026, Calendar.JANUARY, 1, hour = 0)
        )

        val feb2024 = useCase(2024, Calendar.FEBRUARY, txs, timeZone = utc)
        assertEquals(29, feb2024.cells.size)
        assertEquals(Money.fromDouble(300.0), feb2024.cells[29]?.total)
        assertEquals(HeatmapIntensity.MAX, feb2024.cells[29]?.intensity)

        val feb2025 = useCase(2025, Calendar.FEBRUARY, txs, timeZone = utc)
        assertEquals(28, feb2025.cells.size)
        assertNull(feb2025.cells[29])
        assertEquals(Money.fromDouble(400.0), feb2025.cells[28]?.total)
        assertEquals(HeatmapIntensity.MAX, feb2025.cells[28]?.intensity)

        val dec2025 = useCase(2025, Calendar.DECEMBER, txs, timeZone = utc)
        assertEquals(31, dec2025.cells.size)
        assertEquals(Money.fromDouble(500.0), dec2025.cells[31]?.total)
        assertEquals(Money.fromDouble(500.0), dec2025.maxDailyExpense)

        val jan2026 = useCase(2026, Calendar.JANUARY, txs, timeZone = utc)
        assertEquals(31, jan2026.cells.size)
        assertEquals(Money.fromDouble(600.0), jan2026.cells[1]?.total)
        assertEquals(Money.fromDouble(600.0), jan2026.maxDailyExpense)
    }
}
