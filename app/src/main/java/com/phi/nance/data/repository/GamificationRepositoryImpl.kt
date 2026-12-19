package com.phi.nance.data.repository

import com.phi.nance.data.datastore.PreferencesDataStore
import com.phi.nance.domain.model.Achievement
import com.phi.nance.domain.model.CheckInBonus
import com.phi.nance.domain.model.DailyCheckIn
import com.phi.nance.domain.model.LevelUpReward
import com.phi.nance.domain.model.StreakCalculator
import com.phi.nance.domain.model.StreakData
import com.phi.nance.domain.model.UserProfile
import com.phi.nance.domain.repository.GamificationRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class GamificationRepositoryImpl @Inject constructor(
    private val dataStore: PreferencesDataStore
) : GamificationRepository {

    override val userProfile: Flow<UserProfile> = dataStore.userProfile
    override suspend fun saveUserProfile(profile: UserProfile) {
        dataStore.setUserProfile(profile)
    }

    override val streakData: Flow<StreakData> = dataStore.streakData
    override suspend fun saveStreakData(streak: StreakData) {
        dataStore.setStreakData(streak)
    }

    override val achievements: Flow<List<Achievement>> = dataStore.achievements
    override suspend fun saveAchievements(achievements: List<Achievement>) {
        dataStore.setAchievements(achievements)
    }

    override val dailyCheckIns: Flow<List<DailyCheckIn>> = dataStore.dailyCheckIns
    override suspend fun saveDailyCheckIns(checkIns: List<DailyCheckIn>) {
        dataStore.setDailyCheckIns(checkIns)
    }

    override val pendingRewards: Flow<List<LevelUpReward>> = dataStore.pendingRewards
    override suspend fun savePendingRewards(rewards: List<LevelUpReward>) {
        dataStore.setPendingRewards(rewards)
    }

    override suspend fun performDailyCheckIn(): DailyCheckIn {
        val now = System.currentTimeMillis()
        val todayStart = startOfDay(now)
        
        // Get current state
        val profile = dataStore.userProfile.first()
        val streak = dataStore.streakData.first()
        val checkIns = dataStore.dailyCheckIns.first()
        
        // Check if already checked in today
        val alreadyCheckedIn = checkIns.any { startOfDay(it.date) == todayStart }
        if (alreadyCheckedIn) {
            return checkIns.first { startOfDay(it.date) == todayStart }
        }
        
        // Calculate new streak
        val newStreak = StreakCalculator.calculateStreak(
            lastActiveDate = streak.lastDate,
            currentStreak = streak.current,
            checkInDates = checkIns.map { it.date }
        )
        
        // Calculate XP (base + streak bonus)
        val baseXp = 10
        val streakBonus = when {
            newStreak.current >= 100 -> 50
            newStreak.current >= 30 -> 25
            newStreak.current >= 7 -> 15
            newStreak.current >= 3 -> 10
            else -> 5
        }
        
        // Check for milestone bonuses
        val bonus = when {
            newStreak.current % 365 == 0 && newStreak.current > 0 -> CheckInBonus.PERFECT_MONTH
            newStreak.current % 30 == 0 && newStreak.current > 0 -> CheckInBonus.PERFECT_MONTH
            newStreak.current % 7 == 0 && newStreak.current > 0 -> CheckInBonus.PERFECT_WEEK
            newStreak.current % 10 == 0 && newStreak.current > 0 -> CheckInBonus.STREAK_MILESTONE
            newStreak.current == 1 -> CheckInBonus.COMEBACK
            else -> null
        }
        
        val totalXp = baseXp + streakBonus + (bonus?.xp ?: 0)
        
        // Create check-in record
        val checkIn = DailyCheckIn(
            date = now,
            xpEarned = totalXp,
            streakAfter = newStreak.current,
            bonus = bonus
        )
        
        // Update profile
        val newProfile = profile.copy(
            xp = profile.xp + totalXp,
            currentStreak = newStreak.current,
            longestStreak = newStreak.longest,
            lastActiveDate = now,
            dailyCheckIns = (profile.dailyCheckIns + now).takeLast(365)
        )
        
        // Check for level up
        val newLevel = com.phi.nance.domain.model.LevelSystem.levelFromXp(newProfile.xp)
        var levelUpReward: LevelUpReward? = null
        if (newLevel > profile.level) {
            levelUpReward = LevelUpReward(
                newLevel = newLevel,
                title = newProfile.levelTitle,
                xpReward = newLevel * 50,
                unlocks = getUnlocksForLevel(newLevel),
                badgeIcon = when {
                    newLevel >= 50 -> "👑"
                    newLevel >= 30 -> "💎"
                    newLevel >= 20 -> "🏆"
                    newLevel >= 10 -> "🎖️"
                    else -> "⭐"
                }
            )
            val updatedProfile = newProfile.copy(level = newLevel)
            dataStore.setUserProfile(updatedProfile)
            // Append to pending rewards
            val currentRewards = dataStore.pendingRewards.first()
            dataStore.setPendingRewards(currentRewards + levelUpReward)
        } else {
            dataStore.setUserProfile(newProfile)
        }
        
        // Save everything
        dataStore.setStreakData(newStreak)
        dataStore.setDailyCheckIns((checkIns + checkIn).takeLast(365))
        
        // Check achievements
        checkAndUnlockAchievements()
        
        return checkIn
    }

    override suspend fun checkAndUnlockAchievements(): List<Achievement> {
        val profile = dataStore.userProfile.first()
        val achievements = dataStore.achievements.first()
        val streak = dataStore.streakData.first()
        val checkIns = dataStore.dailyCheckIns.first()
        
        val newlyUnlocked = mutableListOf<Achievement>()
        val updatedAchievements = achievements.map { achievement ->
            if (achievement.isUnlocked) return@map achievement
            
            val shouldUnlock = when (achievement.requirement) {
                is com.phi.nance.domain.model.AchievementRequirement.MaintainStreak ->
                    streak.current >= achievement.requirement.days
                is com.phi.nance.domain.model.AchievementRequirement.SaveAmount ->
                    profile.totalSaved >= achievement.requirement.amount
                is com.phi.nance.domain.model.AchievementRequirement.LogTransactions ->
                    profile.totalTransactions >= achievement.requirement.count
                is com.phi.nance.domain.model.AchievementRequirement.LevelUp ->
                    profile.level >= achievement.requirement.level
                is com.phi.nance.domain.model.AchievementRequirement.DailyCheckIn ->
                    checkIns.size >= achievement.requirement.consecutiveDays
                is com.phi.nance.domain.model.AchievementRequirement.FirstTransaction ->
                    profile.totalTransactions > 0
                is com.phi.nance.domain.model.AchievementRequirement.FirstBill ->
                    false // Would check bills
                is com.phi.nance.domain.model.AchievementRequirement.FirstBudget ->
                    false // Would check budgets
                is com.phi.nance.domain.model.AchievementRequirement.CompleteCategory ->
                    false // Would check category completion
                is com.phi.nance.domain.model.AchievementRequirement.ReduceSpending ->
                    false // Would check spending reduction
            }
            
            if (shouldUnlock) {
                val unlocked = achievement.copy(unlockedAt = System.currentTimeMillis())
                newlyUnlocked.add(unlocked)
                unlocked
            } else {
                achievement
            }
        }
        
        if (newlyUnlocked.isNotEmpty()) {
            dataStore.setAchievements(updatedAchievements)
            // Add XP for achievements
            val achievementXp = newlyUnlocked.sumOf { it.xpReward }
            if (achievementXp > 0) {
                val updatedProfile = profile.copy(xp = profile.xp + achievementXp)
                dataStore.setUserProfile(updatedProfile)
            }
        }
        
        return newlyUnlocked
    }

    override suspend fun checkLevelUp(): LevelUpReward? {
        val profile = dataStore.userProfile.first()
        val correctLevel = com.phi.nance.domain.model.LevelSystem.levelFromXp(profile.xp)
        
        if (correctLevel > profile.level) {
            val reward = LevelUpReward(
                newLevel = correctLevel,
                title = profile.levelTitle,
                xpReward = correctLevel * 50,
                unlocks = getUnlocksForLevel(correctLevel),
                badgeIcon = when {
                    correctLevel >= 50 -> "👑"
                    correctLevel >= 30 -> "💎"
                    correctLevel >= 20 -> "🏆"
                    correctLevel >= 10 -> "🎖️"
                    else -> "⭐"
                }
            )
            val updatedProfile = profile.copy(level = correctLevel)
            dataStore.setUserProfile(updatedProfile)
            val currentRewards = dataStore.pendingRewards.first()
            dataStore.setPendingRewards(currentRewards + reward)
            return reward
        }
        return null
    }

    private fun getUnlocksForLevel(level: Int): List<String> = when {
        level >= 50 -> listOf("Golden theme", "Priority support", "Custom categories")
        level >= 30 -> listOf("Advanced analytics", "Export to PDF", "Streak freeze +1")
        level >= 20 -> listOf("Bill reminders", "Savings goals", "Dark mode schedules")
        level >= 15 -> listOf("Category budgets", "Weekly reports")
        level >= 10 -> listOf("Multiple accounts", "Custom icons")
        level >= 5 -> listOf("Detailed insights", "Achievement gallery")
        else -> emptyList()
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
