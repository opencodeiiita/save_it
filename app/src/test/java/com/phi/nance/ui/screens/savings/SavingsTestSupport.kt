package com.phi.nance.ui.screens.savings

import com.phi.nance.domain.model.SavingsContribution
import com.phi.nance.domain.model.SavingsGoal
import com.phi.nance.domain.repository.SavingsGoalNotFoundException
import com.phi.nance.domain.repository.SavingsGoalRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.rules.TestWatcher
import org.junit.runner.Description

@OptIn(ExperimentalCoroutinesApi::class)
class MainDispatcherRule(
    val dispatcher: TestDispatcher = UnconfinedTestDispatcher()
) : TestWatcher() {
    override fun starting(description: Description) {
        Dispatchers.setMain(dispatcher)
    }

    override fun finished(description: Description) {
        Dispatchers.resetMain()
    }
}

internal class InMemorySavingsGoalRepository : SavingsGoalRepository {
    private var nextGoalId = 1L
    private var nextContributionId = 1L
    private val goals = MutableStateFlow<List<SavingsGoal>>(emptyList())
    private val contributions = MutableStateFlow<List<SavingsContribution>>(emptyList())

    var createGoalHook: (suspend () -> Unit)? = null
    var addContributionHook: (suspend () -> Unit)? = null

    override fun observeGoals(): Flow<List<SavingsGoal>> = goals

    override fun observeGoal(id: Long): Flow<SavingsGoal?> =
        goals.map { list -> list.firstOrNull { it.id == id } }

    override suspend fun getGoal(id: Long): SavingsGoal? =
        goals.value.firstOrNull { it.id == id }

    override suspend fun createGoal(goal: SavingsGoal): Long {
        createGoalHook?.invoke()
        val id = nextGoalId++
        goals.value = listOf(goal.copy(id = id)) + goals.value
        return id
    }

    override suspend fun updateGoal(goal: SavingsGoal): Boolean {
        if (goals.value.none { it.id == goal.id }) return false
        goals.value = goals.value.map { if (it.id == goal.id) goal else it }
        return true
    }

    override suspend fun deleteGoal(id: Long): Boolean {
        if (goals.value.none { it.id == id }) return false
        goals.value = goals.value.filterNot { it.id == id }
        contributions.value = contributions.value.filterNot { it.goalId == id }
        return true
    }

    override fun observeContributionsForGoal(goalId: Long): Flow<List<SavingsContribution>> =
        contributions.map { list -> list.filter { it.goalId == goalId } }

    override fun observeAllContributions(): Flow<List<SavingsContribution>> = contributions

    override suspend fun getContribution(id: Long): SavingsContribution? =
        contributions.value.firstOrNull { it.id == id }

    override suspend fun addContribution(contribution: SavingsContribution): Long {
        addContributionHook?.invoke()
        if (goals.value.none { it.id == contribution.goalId }) {
            throw SavingsGoalNotFoundException()
        }
        val id = nextContributionId++
        contributions.value = listOf(contribution.copy(id = id)) + contributions.value
        return id
    }

    override suspend fun updateContribution(contribution: SavingsContribution): Boolean {
        if (goals.value.none { it.id == contribution.goalId }) {
            throw SavingsGoalNotFoundException()
        }
        if (contributions.value.none { it.id == contribution.id }) return false
        contributions.value = contributions.value.map { if (it.id == contribution.id) contribution else it }
        return true
    }

    override suspend fun deleteContribution(id: Long): Boolean {
        if (contributions.value.none { it.id == id }) return false
        contributions.value = contributions.value.filterNot { it.id == id }
        return true
    }
}
