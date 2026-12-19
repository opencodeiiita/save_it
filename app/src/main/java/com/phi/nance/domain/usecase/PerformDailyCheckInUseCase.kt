package com.phi.nance.domain.usecase

import com.phi.nance.domain.model.DailyCheckIn
import com.phi.nance.domain.repository.GamificationRepository
import javax.inject.Inject

class PerformDailyCheckInUseCase @Inject constructor(
    private val repository: GamificationRepository
) {
    operator suspend fun invoke(): DailyCheckIn = repository.performDailyCheckIn()
}