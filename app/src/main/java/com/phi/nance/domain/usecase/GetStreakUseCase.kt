package com.phi.nance.domain.usecase

import com.phi.nance.domain.model.StreakData
import com.phi.nance.domain.repository.GamificationRepository
import kotlinx.coroutines.flow.Flow

class GetStreakUseCase @javax.inject.Inject constructor(
    private val repository: GamificationRepository
) {
    val streakData: Flow<StreakData> = repository.streakData
    operator fun invoke(): Flow<StreakData> = streakData
}