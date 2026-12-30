package com.phi.nance.domain.usecase

import com.phi.nance.domain.model.Money
import com.phi.nance.domain.model.Transaction
import com.phi.nance.domain.model.TransactionType
import com.phi.nance.domain.model.money
import com.phi.nance.domain.model.sumOfMoney
import java.util.Calendar
import java.util.TimeZone
import kotlin.math.ln

enum class HeatmapIntensity(val label: String, val level: Int) {
    NONE("None", 0),
    LOW("Low", 1),
    MEDIUM("Medium", 2),
    HIGH("High", 3),
    MAX("Max", 4)
}

data class DailySpendingCell(
    val dayOfMonth: Int,
    val total: Money,
    val intensity: HeatmapIntensity,
    val normalizedScore: Double = 0.0
)

data class MonthlySpendingHeatmap(
    val cells: Map<Int, DailySpendingCell> = emptyMap(),
    val maxDailyExpense: Money = Money.ZERO
)

/**
 * Computes daily expense totals and logarithmic heatmap intensities for a displayed month.
 * Uses [Money] minor units for exact summation and log1p scaling so extreme spikes do not
 * flatten smaller spending days to zero.
 */
class CalculateDailySpendingHeatmapUseCase {

    operator fun invoke(
        year: Int,
        month: Int,
        transactions: List<Transaction>,
        timeZone: TimeZone = TimeZone.getDefault()
    ): MonthlySpendingHeatmap {
        val monthCal = Calendar.getInstance(timeZone).apply {
            clear()
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        val daysInMonth = monthCal.getActualMaximum(Calendar.DAY_OF_MONTH)

        val txCal = Calendar.getInstance(timeZone)
        val expensesByDay = transactions
            .asSequence()
            .filter { it.type == TransactionType.EXPENSE }
            .mapNotNull { tx ->
                txCal.timeInMillis = tx.timestamp
                if (txCal.get(Calendar.YEAR) == year && txCal.get(Calendar.MONTH) == month) {
                    val amount = runCatching { tx.money }.getOrNull()
                    if (amount != null && amount > Money.ZERO) {
                        txCal.get(Calendar.DAY_OF_MONTH) to amount
                    } else null
                } else null
            }
            .groupBy({ it.first }, { it.second })
            .mapValues { (_, amounts) -> amounts.sumOfMoney { it } }

        val maxDailyExpense = expensesByDay.values.maxOrNull() ?: Money.ZERO
        val maxMajor = maxDailyExpense.toDouble()
        val logMax = if (maxMajor > 0.0) ln(1.0 + maxMajor) else 0.0

        val cells = (1..daysInMonth).associateWith { day ->
            val total = expensesByDay[day] ?: Money.ZERO
            val score = if (total > Money.ZERO && logMax > 0.0) {
                (ln(1.0 + total.toDouble()) / logMax).coerceIn(0.0, 1.0)
            } else {
                0.0
            }
            val intensity = if (total <= Money.ZERO || maxDailyExpense <= Money.ZERO) {
                HeatmapIntensity.NONE
            } else {
                intensityForScore(score)
            }
            DailySpendingCell(
                dayOfMonth = day,
                total = total,
                intensity = intensity,
                normalizedScore = score
            )
        }

        return MonthlySpendingHeatmap(
            cells = cells,
            maxDailyExpense = maxDailyExpense
        )
    }

    companion object {
        internal const val LOW_MAX_SCORE = 0.45
        internal const val MEDIUM_MAX_SCORE = 0.70
        internal const val HIGH_MAX_SCORE = 0.95

        fun intensityForScore(score: Double): HeatmapIntensity = when {
            score <= 0.0 -> HeatmapIntensity.NONE
            score < LOW_MAX_SCORE -> HeatmapIntensity.LOW
            score < MEDIUM_MAX_SCORE -> HeatmapIntensity.MEDIUM
            score < HIGH_MAX_SCORE -> HeatmapIntensity.HIGH
            else -> HeatmapIntensity.MAX
        }
    }
}
