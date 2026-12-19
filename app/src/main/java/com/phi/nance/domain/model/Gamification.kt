package com.phi.nance.domain.model

import kotlinx.serialization.Serializable

// ════════════════════════════════════════════════════════════════════════════
//  GAMIFICATION MODELS — Streaks, Achievements, Levels, Rewards
// ════════════════════════════════════════════════════════════════════════════

@Serializable
data class UserProfile(
    val level: Int = 1,
    val xp: Int = 0,
    val xpToNextLevel: Int = 100,
    val currentStreak: Int = 0,
    val longestStreak: Int = 0,
    val lastActiveDate: Long = 0,
    val totalTransactions: Int = 0,
    val totalSaved: Double = 0.0,
    val achievementsUnlocked: List<String> = emptyList(),
    val dailyCheckIns: List<Long> = emptyList(),
    val joinDate: Long = System.currentTimeMillis()
) {
    val progressToNextLevel: Float get() = if (xpToNextLevel > 0) xp.toFloat() / xpToNextLevel else 1f
    val levelTitle: String get() = when {
        level >= 50 -> "Financial Legend"
        level >= 30 -> "Wealth Architect"
        level >= 20 -> "Money Master"
        level >= 15 -> "Savings Pro"
        level >= 10 -> "Budget Boss"
        level >= 5 -> "Smart Saver"
        else -> "Rookie"
    }
    val levelColor: Int get() = when {
        level >= 50 -> 0xFF7C3AED.toInt()  // Purple
        level >= 30 -> 0xFF0D9488.toInt()  // Teal
        level >= 20 -> 0xFF1D4ED8.toInt()  // Blue
        level >= 15 -> 0xFF059669.toInt()  // Emerald
        level >= 10 -> 0xFF2563EB.toInt()  // Blue-600
        level >= 5 -> 0xFF3B82F6.toInt()   // Blue-500
        else -> 0xFF64748B.toInt()         // Slate
    }
}

@Serializable
data class StreakData(
    val current: Int = 0,
    val longest: Int = 0,
    val lastDate: Long = 0,
    val isActiveToday: Boolean = false,
    val freezeAvailable: Int = 1,  // streak freezes
    val freezeUsed: Int = 0
) {
    fun canFreeze(): Boolean = freezeAvailable > freezeUsed
    val streakStatus: StreakStatus get() = when {
        current == 0 -> StreakStatus.START
        current < 7 -> StreakStatus.BUILDING
        current < 30 -> StreakStatus.CONSISTENT
        current < 100 -> StreakStatus.STRONG
        else -> StreakStatus.LEGENDARY
    }
}

enum class StreakStatus(val label: String, val icon: String) {
    START("Just starting", "🌱"),
    BUILDING("Building momentum", "🔥"),
    CONSISTENT("Consistent saver", "⚡"),
    STRONG("Streak master", "💎"),
    LEGENDARY("Legendary", "👑")
}

@Serializable
data class Achievement(
    val id: String,
    val title: String,
    val description: String,
    val icon: String,
    val category: AchievementCategory,
    val xpReward: Int,
    val requirement: AchievementRequirement,
    val unlockedAt: Long = 0,
    val isSecret: Boolean = false
) {
    val isUnlocked: Boolean get() = unlockedAt > 0
}

enum class AchievementCategory(val label: String, val icon: String) {
    STREAK("Streaks", "🔥"),
    SAVINGS("Savings", "💰"),
    BUDGETING("Budgeting", "📊"),
    TRACKING("Tracking", "📝"),
    SOCIAL("Social", "👥"),
    SPECIAL("Special", "✨")
}

@Serializable
sealed class AchievementRequirement {
    data class LogTransactions(val count: Int, val days: Int = 1) : AchievementRequirement()
    data class SaveAmount(val amount: Double) : AchievementRequirement()
    data class MaintainStreak(val days: Int) : AchievementRequirement()
    data class CompleteCategory(val category: String, val count: Int) : AchievementRequirement()
    data class ReduceSpending(val percent: Int, val category: String) : AchievementRequirement()
    data class LevelUp(val level: Int) : AchievementRequirement()
    data class DailyCheckIn(val consecutiveDays: Int) : AchievementRequirement()
    object FirstTransaction : AchievementRequirement()
    object FirstBill : AchievementRequirement()
    object FirstBudget : AchievementRequirement()
}

@Serializable
data class DailyCheckIn(
    val date: Long,
    val xpEarned: Int,
    val streakAfter: Int,
    val bonus: CheckInBonus? = null
)

enum class CheckInBonus(val message: String, val xp: Int) {
    STREAK_MILESTONE("Streak milestone!", 50),
    PERFECT_WEEK("Perfect week!", 100),
    PERFECT_MONTH("Perfect month!", 500),
    COMEBACK("Welcome back!", 25)
}

@Serializable
data class LevelUpReward(
    val newLevel: Int,
    val title: String,
    val xpReward: Int,
    val unlocks: List<String> = emptyList(),
    val badgeIcon: String = "🏆"
)

// ════════════════════════════════════════════════════════════════════════════
//  PREDEFINED ACHIEVEMENTS
// ════════════════════════════════════════════════════════════════════════════

object Achievements {
    val ALL = listOf(
        // Streak achievements
        Achievement(
            id = "streak_3",
            title = "Getting Started",
            description = "Log expenses for 3 days in a row",
            icon = "🌱",
            category = AchievementCategory.STREAK,
            xpReward = 50,
            requirement = AchievementRequirement.MaintainStreak(3)
        ),
        Achievement(
            id = "streak_7",
            title = "Week Warrior",
            description = "Maintain a 7-day streak",
            icon = "🔥",
            category = AchievementCategory.STREAK,
            xpReward = 100,
            requirement = AchievementRequirement.MaintainStreak(7)
        ),
        Achievement(
            id = "streak_30",
            title = "Monthly Master",
            description = "30-day streak — incredible consistency!",
            icon = "⚡",
            category = AchievementCategory.STREAK,
            xpReward = 300,
            requirement = AchievementRequirement.MaintainStreak(30)
        ),
        Achievement(
            id = "streak_100",
            title = "Centurion",
            description = "100 days straight. You're a legend.",
            icon = "💎",
            category = AchievementCategory.STREAK,
            xpReward = 1000,
            requirement = AchievementRequirement.MaintainStreak(100)
        ),
        Achievement(
            id = "streak_365",
            title = "Year of Discipline",
            description = "365 days. Financial discipline personified.",
            icon = "👑",
            category = AchievementCategory.STREAK,
            xpReward = 5000,
            requirement = AchievementRequirement.MaintainStreak(365)
        ),
        
        // Savings achievements
        Achievement(
            id = "save_1k",
            title = "First Thousand",
            description = "Save ₹1,000 in a month",
            icon = "💰",
            category = AchievementCategory.SAVINGS,
            xpReward = 100,
            requirement = AchievementRequirement.SaveAmount(1000.0)
        ),
        Achievement(
            id = "save_10k",
            title = "Ten K Club",
            description = "Save ₹10,000 in a month",
            icon = "💎",
            category = AchievementCategory.SAVINGS,
            xpReward = 500,
            requirement = AchievementRequirement.SaveAmount(10000.0)
        ),
        Achievement(
            id = "save_1lakh",
            title = "Lakhpati",
            description = "Save ₹1,00,000 in a month",
            icon = "👑",
            category = AchievementCategory.SAVINGS,
            xpReward = 2000,
            requirement = AchievementRequirement.SaveAmount(100000.0)
        ),
        
        // Budgeting achievements
        Achievement(
            id = "budget_first",
            title = "Budget Beginner",
            description = "Set your first monthly budget",
            icon = "📊",
            category = AchievementCategory.BUDGETING,
            xpReward = 50,
            requirement = AchievementRequirement.FirstBudget
        ),
        Achievement(
            id = "budget_under",
            title = "Under Budget",
            description = "Stay under budget for a full month",
            icon = "✅",
            category = AchievementCategory.BUDGETING,
            xpReward = 200,
            requirement = AchievementRequirement.CompleteCategory("budget", 1)
        ),
        
        // Tracking achievements
        Achievement(
            id = "txn_first",
            title = "First Steps",
            description = "Log your first transaction",
            icon = "📝",
            category = AchievementCategory.TRACKING,
            xpReward = 25,
            requirement = AchievementRequirement.FirstTransaction
        ),
        Achievement(
            id = "txn_100",
            title = "Century Logger",
            description = "Log 100 transactions",
            icon = "📚",
            category = AchievementCategory.TRACKING,
            xpReward = 200,
            requirement = AchievementRequirement.LogTransactions(100)
        ),
        Achievement(
            id = "txn_1000",
            title = "Data Master",
            description = "Log 1,000 transactions",
            icon = "🧠",
            category = AchievementCategory.TRACKING,
            xpReward = 1000,
            requirement = AchievementRequirement.LogTransactions(1000)
        ),
        
        // Bill achievements
        Achievement(
            id = "bill_first",
            title = "Bill Tracker",
            description = "Add your first recurring bill",
            icon = "📅",
            category = AchievementCategory.TRACKING,
            xpReward = 50,
            requirement = AchievementRequirement.FirstBill
        ),
        Achievement(
            id = "bill_ontime_10",
            title = "Never Late",
            description = "Pay 10 bills on time",
            icon = "⏰",
            category = AchievementCategory.BUDGETING,
            xpReward = 150,
            requirement = AchievementRequirement.CompleteCategory("bill_paid", 10)
        ),
        
        // Special achievements
        Achievement(
            id = "reduce_20",
            title = "Smart Cutter",
            description = "Reduce non-essential spending by 20%",
            icon = "✂️",
            category = AchievementCategory.SAVINGS,
            xpReward = 300,
            requirement = AchievementRequirement.ReduceSpending(20, "non_useful")
        ),
        Achievement(
            id = "checkin_7",
            title = "Daily Devotee",
            description = "Check in 7 days in a row",
            icon = "☕",
            category = AchievementCategory.STREAK,
            xpReward = 100,
            requirement = AchievementRequirement.DailyCheckIn(7)
        ),
        Achievement(
            id = "level_10",
            title = "Budget Boss",
            description = "Reach level 10",
            icon = "🎖️",
            category = AchievementCategory.SPECIAL,
            xpReward = 500,
            requirement = AchievementRequirement.LevelUp(10)
        ),
        Achievement(
            id = "level_25",
            title = "Money Master",
            description = "Reach level 25",
            icon = "🏆",
            category = AchievementCategory.SPECIAL,
            xpReward = 1500,
            requirement = AchievementRequirement.LevelUp(25)
        )
    )
    
    fun getById(id: String): Achievement? = ALL.find { it.id == id }
    fun getByCategory(category: AchievementCategory): List<Achievement> = ALL.filter { it.category == category }
}

// ════════════════════════════════════════════════════════════════════════════
//  XP TABLE & LEVEL CALCULATION
// ════════════════════════════════════════════════════════════════════════════

object LevelSystem {
    // XP required for each level (exponential curve)
    private val XP_TABLE = mutableMapOf<Int, Int>().apply {
        for (level in 1..100) {
            val baseXp = 100
            val growth = 1.15
            this[level] = (baseXp * Math.pow(growth.toDouble(), (level - 1).toDouble())).toInt()
        }
    }
    
    fun xpForLevel(level: Int): Int = XP_TABLE[level] ?: (100 * Math.pow(1.15, (level - 1).toDouble())).toInt()
    
    fun totalXpForLevel(level: Int): Int = (1 until level).sumOf { xpForLevel(it) }
    
    fun levelFromXp(xp: Int): Int {
        var total = 0
        for (level in 1..100) {
            total += xpForLevel(level)
            if (xp < total) return level
        }
        return 100
    }
    
    fun xpToNextLevel(currentXp: Int): Int {
        val level = levelFromXp(currentXp)
        val totalForCurrent = totalXpForLevel(level)
        return xpForLevel(level) - (currentXp - totalForCurrent)
    }
    
    fun progressInLevel(currentXp: Int): Float {
        val level = levelFromXp(currentXp)
        val totalForCurrent = totalXpForLevel(level)
        val xpInLevel = currentXp - totalForCurrent
        val xpNeeded = xpForLevel(level)
        return if (xpNeeded > 0) xpInLevel.toFloat() / xpNeeded else 1f
    }
}

// ════════════════════════════════════════════════════════════════════════════
//  STREAK CALCULATION
// ════════════════════════════════════════════════════════════════════════════

object StreakCalculator {
    fun calculateStreak(
        lastActiveDate: Long,
        currentStreak: Int,
        checkInDates: List<Long>
    ): StreakData {
        val now = System.currentTimeMillis()
        val today = startOfDay(now)
        val yesterday = today - 24 * 60 * 60 * 1000
        
        val lastActiveDay = startOfDay(lastActiveDate)
        val hasCheckedInToday = checkInDates.any { startOfDay(it) == today }
        
        val newStreak = when {
            lastActiveDate == 0L -> 0
            lastActiveDay == today -> currentStreak
            lastActiveDay == yesterday -> currentStreak + 1
            else -> 1
        }
        
        return StreakData(
            current = newStreak,
            longest = maxOf(currentStreak, newStreak),
            lastDate = now,
            isActiveToday = hasCheckedInToday
        )
    }
    
    private fun startOfDay(timestamp: Long): Long {
        val cal = java.util.Calendar.getInstance()
        cal.timeInMillis = timestamp
        cal.set(java.util.Calendar.HOUR_OF_DAY, 0)
        cal.set(java.util.Calendar.MINUTE, 0)
        cal.set(java.util.Calendar.SECOND, 0)
        cal.set(java.util.Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }
}