package com.phi.nance.domain.repository

import com.phi.nance.domain.model.Achievement
import com.phi.nance.domain.model.DailyCheckIn
import com.phi.nance.domain.model.LevelUpReward
import com.phi.nance.domain.model.StreakData
import com.phi.nance.domain.model.UserProfile
import kotlinx.coroutines.flow.Flow

interface GamificationRepository {
    // User Profile
    val userProfile: Flow<UserProfile>
    suspend fun saveUserProfile(profile: UserProfile)
    
    // Streaks
    val streakData: Flow<StreakData>
    suspend fun saveStreakData(streak: StreakData)
    
    // Achievements
    val achievements: Flow<List<Achievement>>
    suspend fun saveAchievements(achievements: List<Achievement>)
    
    // Daily Check-ins
    val dailyCheckIns: Flow<List<DailyCheckIn>>
    suspend fun saveDailyCheckIns(checkIns: List<DailyCheckIn>)
    
    // Pending Rewards
    val pendingRewards: Flow<List<LevelUpReward>>
    suspend fun savePendingRewards(rewards: List<LevelUpReward>)
    
    // Helpers
    suspend fun performDailyCheckIn(): DailyCheckIn
    suspend fun checkAndUnlockAchievements(): List<Achievement>
    suspend fun checkLevelUp(): LevelUpReward?
}