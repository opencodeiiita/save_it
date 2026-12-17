package com.phi.nance.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class RecurringBill(
    val id: Long = 0L,
    val name: String,
    val amount: Double,
    val category: BillCategory,
    val recurrence: Recurrence,
    val nextDueDate: Long, // timestamp
    val dayOfMonth: Int, // 1-31
    val accountId: Long,
    val isActive: Boolean = true,
    val reminderDaysBefore: Int = 3,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    fun copyWithNextDueDate(newDueDate: Long) = copy(
        nextDueDate = newDueDate,
        updatedAt = System.currentTimeMillis()
    )
    
    fun isOverdue(): Boolean = System.currentTimeMillis() > nextDueDate && isActive
    
    fun daysUntilDue(): Long = (nextDueDate - System.currentTimeMillis()) / (1000 * 60 * 60 * 24)
    
    fun needsReminder(): Boolean = daysUntilDue() <= reminderDaysBefore && daysUntilDue() >= 0 && isActive
}

enum class BillCategory(val displayName: String, val icon: String) {
    RENT("Rent", "🏠"),
    UTILITIES("Utilities", "⚡"),
    INTERNET("Internet", "🌐"),
    PHONE("Phone", "📱"),
    SUBSCRIPTION("Subscription", "📺"),
    INSURANCE("Insurance", "🛡️"),
    LOAN("Loan", "💳"),
    CREDIT_CARD("Credit Card", "💳"),
    SAVINGS("Savings", "💰"),
    INVESTMENT("Investment", "📈"),
    OTHER("Other", "📦");
}

enum class Recurrence(val displayName: String) {
    WEEKLY("Weekly"),
    BIWEEKLY("Bi-weekly"),
    MONTHLY("Monthly"),
    QUARTERLY("Quarterly"),
    YEARLY("Yearly"),
    CUSTOM("Custom");
    
    fun getNextDate(from: Long): Long {
        val cal = java.util.Calendar.getInstance()
        cal.timeInMillis = from
        return when (this) {
            WEEKLY -> { cal.add(java.util.Calendar.WEEK_OF_YEAR, 1); cal.timeInMillis }
            BIWEEKLY -> { cal.add(java.util.Calendar.WEEK_OF_YEAR, 2); cal.timeInMillis }
            MONTHLY -> { cal.add(java.util.Calendar.MONTH, 1); cal.timeInMillis }
            QUARTERLY -> { cal.add(java.util.Calendar.MONTH, 3); cal.timeInMillis }
            YEARLY -> { cal.add(java.util.Calendar.YEAR, 1); cal.timeInMillis }
            CUSTOM -> from // Handled separately
        }
    }
    
    companion object {
        fun getNextDate(name: String, from: Long): Long {
            val rec = values().firstOrNull { it.name == name } ?: MONTHLY
            val cal = java.util.Calendar.getInstance()
            cal.timeInMillis = from
            return when (rec) {
                WEEKLY -> { cal.add(java.util.Calendar.WEEK_OF_YEAR, 1); cal.timeInMillis }
                BIWEEKLY -> { cal.add(java.util.Calendar.WEEK_OF_YEAR, 2); cal.timeInMillis }
                MONTHLY -> { cal.add(java.util.Calendar.MONTH, 1); cal.timeInMillis }
                QUARTERLY -> { cal.add(java.util.Calendar.MONTH, 3); cal.timeInMillis }
                YEARLY -> { cal.add(java.util.Calendar.YEAR, 1); cal.timeInMillis }
                CUSTOM -> from
            }
        }
    }
}