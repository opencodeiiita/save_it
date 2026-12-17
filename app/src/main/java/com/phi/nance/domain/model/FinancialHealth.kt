package com.phi.nance.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class FinancialHealth(
    val score: Int, // 0-100
    val grade: Grade,
    val breakdown: Breakdown,
    val insights: List<HealthInsight>,
    val calculatedAt: Long = System.currentTimeMillis()
) {
    val color: Int
        get() = when (grade) {
            Grade.EXCELLENT -> 0xFF2E7D32.toInt() // Dark green
            Grade.GOOD -> 0xFF4CAF50.toInt() // Green
            Grade.FAIR -> 0xFFFF9800.toInt() // Orange
            Grade.POOR -> 0xFFF44336.toInt() // Red
            Grade.CRITICAL -> 0xFFB71C1C.toInt() // Dark red
        }
}

enum class Grade(val minScore: Int, val maxScore: Int, val label: String) {
    EXCELLENT(90, 100, "Excellent"),
    GOOD(70, 89, "Good"),
    FAIR(50, 69, "Fair"),
    POOR(30, 49, "Poor"),
    CRITICAL(0, 29, "Critical");
    
    companion object {
        fun fromScore(score: Int): Grade = values().first { it.minScore <= score && score <= it.maxScore }
    }
}

@Serializable
data class Breakdown(
    val savingsRate: ComponentScore,        // 0-25 pts
    val budgetAdherence: ComponentScore,    // 0-25 pts
    val billPaymentHistory: ComponentScore, // 0-20 pts
    val emergencyFund: ComponentScore,      // 0-15 pts
    val debtToIncome: ComponentScore        // 0-15 pts
) {
    val total: Int
        get() = savingsRate.score + budgetAdherence.score + billPaymentHistory.score + emergencyFund.score + debtToIncome.score
}

@Serializable
data class ComponentScore(
    val name: String,
    val score: Int, // 0 - maxPoints
    val maxPoints: Int,
    val detail: String,
    val trend: Trend = Trend.STABLE
)

enum class Trend { IMPROVING, STABLE, DECLINING }

@Serializable
data class HealthInsight(
    val type: InsightType,
    val title: String,
    val description: String,
    val actionable: Boolean,
    val actionText: String? = null
)

enum class InsightType(val icon: String) {
    POSITIVE("✅"),
    WARNING("⚠️"),
    CRITICAL("🚨"),
    INFO("ℹ️");
}

@Serializable
data class SavingsProjection(
    val currentMonthlySavings: Double,
    val currentNonUsefulSpend: Double,
    val projections: List<ProjectionPoint>
) {
    fun getProjectionAt(reductionPercent: Int): ProjectionPoint? =
        projections.firstOrNull { it.reductionPercent == reductionPercent }
}

@Serializable
data class ProjectionPoint(
    val reductionPercent: Int, // 5, 10, 15, 20, 25
    val monthlySavingsIncrease: Double,
    val annualSavingsIncrease: Double,
    val newMonthlySavings: Double,
    val description: String
)