package com.phi.nance.domain.usecase

import com.phi.nance.domain.model.UserProfile
import com.phi.nance.domain.repository.GamificationRepository
import kotlinx.coroutines.flow.Flow

class GetLevelProgressUseCase @javax.inject.Inject constructor(
    private val repository: GamificationRepository
) {
    val userProfile: Flow<UserProfile> = repository.userProfile
    operator fun invoke(): Flow<UserProfile> = userProfile
}