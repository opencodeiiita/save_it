package com.phi.nance.domain.usecase

import com.phi.nance.domain.model.Achievement
import com.phi.nance.domain.repository.GamificationRepository
import javax.inject.Inject

class CheckAchievementsUseCase @Inject constructor(
    private val repository: GamificationRepository
) {
    operator suspend fun invoke(): List<Achievement> = repository.checkAndUnlockAchievements()
}