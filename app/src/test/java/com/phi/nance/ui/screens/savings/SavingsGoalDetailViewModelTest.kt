package com.phi.nance.ui.screens.savings

import com.phi.nance.domain.model.Money
import com.phi.nance.domain.model.SavingsGoal
import com.phi.nance.domain.model.SavingsGoalStatus
import com.phi.nance.domain.usecase.AddSavingsContributionUseCase
import com.phi.nance.domain.usecase.DeleteSavingsContributionUseCase
import com.phi.nance.domain.usecase.DeleteSavingsGoalUseCase
import com.phi.nance.domain.usecase.GetSavingsGoalProgressUseCase
import com.phi.nance.domain.usecase.UpdateSavingsContributionUseCase
import com.phi.nance.domain.usecase.UpdateSavingsGoalUseCase
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.math.BigDecimal

@OptIn(ExperimentalCoroutinesApi::class)
class SavingsGoalDetailViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var repository: InMemorySavingsGoalRepository
    private lateinit var currencyFlow: MutableStateFlow<String>
    private lateinit var ticker: MutableSharedFlow<Unit>
    private var nowMillis: Long = 1_000L
    private var goalId: Long = 0L
    private lateinit var viewModel: SavingsGoalDetailViewModel

    @Before
    fun setUp() = runBlocking {
        repository = InMemorySavingsGoalRepository()
        currencyFlow = MutableStateFlow("INR")
        ticker = MutableSharedFlow(extraBufferCapacity = 8)
        nowMillis = 1_000L
        goalId = repository.createGoal(
            SavingsGoal(
                name = "Phone Upgrade",
                targetAmount = Money.of(BigDecimal("10000")),
                createdAt = 500L,
                targetDate = 5_000L
            )
        )
        viewModel = SavingsGoalDetailViewModel(
            goalId = goalId,
            getProgress = GetSavingsGoalProgressUseCase(repository),
            updateGoalUseCase = UpdateSavingsGoalUseCase(repository),
            deleteGoalUseCase = DeleteSavingsGoalUseCase(repository),
            addContributionUseCase = AddSavingsContributionUseCase(repository),
            updateContributionUseCase = UpdateSavingsContributionUseCase(repository),
            deleteContributionUseCase = DeleteSavingsContributionUseCase(repository),
            currencyFlow = currencyFlow,
            clock = { nowMillis },
            ticker = ticker
        )
    }

    @Test
    fun `deleting a contribution from a completed goal reverts status and metrics immediately`() {
        nowMillis = 1_000L
        viewModel.saveContribution("9000", "Salary")
        nowMillis = 2_000L
        viewModel.saveContribution("3000", "Side gig")

        var progress = viewModel.uiState.value.progress!!
        assertEquals(Money.of(BigDecimal("12000")), progress.savedAmount)
        assertEquals(Money.of(BigDecimal("2000")), progress.excessAmount)
        assertEquals(120.0, progress.completionPercent, 0.001)
        assertEquals(SavingsGoalStatus.COMPLETED, progress.status)

        val secondContribution = progress.contributions.first { it.note == "Side gig" }
        var deleted = false
        viewModel.deleteContribution(secondContribution.id) { deleted = true }
        assertTrue(deleted)

        progress = viewModel.uiState.value.progress!!
        assertEquals(Money.of(BigDecimal("9000")), progress.savedAmount)
        assertEquals(Money.of(BigDecimal("1000")), progress.remainingAmount)
        assertEquals(Money.ZERO, progress.excessAmount)
        assertEquals(90.0, progress.completionPercent, 0.001)
        assertEquals(SavingsGoalStatus.IN_PROGRESS, progress.status)
    }

    @Test
    fun `deleting contribution on completed goal past deadline transitions status to overdue`() {
        viewModel.saveContribution("10000", "Full amount")
        nowMillis = 6_000L
        assertTrue(ticker.tryEmit(Unit))
        assertEquals(SavingsGoalStatus.COMPLETED, viewModel.uiState.value.progress!!.status)

        val contribId = viewModel.uiState.value.progress!!.contributions.single().id
        viewModel.deleteContribution(contribId)

        val updated = viewModel.uiState.value.progress!!
        assertEquals(Money.ZERO, updated.savedAmount)
        assertEquals(SavingsGoalStatus.OVERDUE, updated.status)
    }

    @Test
    fun `editing contribution amount and note updates progress immediately`() {
        viewModel.saveContribution("4000", "Initial")
        val initial = viewModel.uiState.value.progress!!.contributions.single()

        var saved = false
        viewModel.saveContribution(
            amountText = "6500",
            note = "Updated amount",
            existingContribution = initial,
            onSaved = { saved = true }
        )
        assertTrue(saved)

        val progress = viewModel.uiState.value.progress!!
        assertEquals(Money.of(BigDecimal("6500")), progress.savedAmount)
        assertEquals(Money.of(BigDecimal("3500")), progress.remainingAmount)
        assertEquals(65.0, progress.completionPercent, 0.001)
        assertEquals("Updated amount", progress.contributions.single().note)
        assertEquals(initial.timestamp, progress.contributions.single().timestamp)
    }

    @Test
    fun `editing target below saved amount transitions goal to completed with excess`() {
        viewModel.saveContribution("7000", "Saved")
        assertEquals(SavingsGoalStatus.IN_PROGRESS, viewModel.uiState.value.progress!!.status)

        var updated = false
        viewModel.updateGoal(
            name = "Budget Phone",
            targetAmountText = "5000",
            targetDate = null,
            onSaved = { updated = true }
        )
        assertTrue(updated)

        val progress = viewModel.uiState.value.progress!!
        assertEquals("Budget Phone", progress.goal.name)
        assertNull(progress.goal.targetDate)
        assertEquals(Money.of(BigDecimal("2000")), progress.excessAmount)
        assertEquals(140.0, progress.completionPercent, 0.001)
        assertEquals(SavingsGoalStatus.COMPLETED, progress.status)
    }

    @Test
    fun `deleting goal marks detail state missing and triggers callback`() {
        var deleted = false
        viewModel.deleteGoal { deleted = true }

        assertTrue(deleted)
        assertNull(viewModel.uiState.value.progress)
        assertTrue(viewModel.uiState.value.isMissing)
    }

    @Test
    fun `rapid contribution submissions and invalid amounts are guarded cleanly`() = runTest {
        viewModel.saveContribution("0", "")
        assertEquals("Amount must be more than 0", viewModel.uiState.value.actionError)
        viewModel.clearActionError()

        viewModel.saveContribution("abc", "")
        assertEquals("Enter a valid amount", viewModel.uiState.value.actionError)
        viewModel.clearActionError()

        val gate = CompletableDeferred<Unit>()
        var addCalls = 0
        repository.addContributionHook = {
            addCalls += 1
            gate.await()
        }

        viewModel.saveContribution("1500", "First tap")
        assertTrue(viewModel.uiState.value.isSaving)

        // Rapid second tap while first save is in flight must be ignored.
        viewModel.saveContribution("1500", "Duplicate tap")
        assertEquals(1, addCalls)

        gate.complete(Unit)
        assertFalse(viewModel.uiState.value.isSaving)
        assertEquals(1, viewModel.uiState.value.progress!!.contributions.size)
        assertEquals(Money.of(BigDecimal("1500")), viewModel.uiState.value.progress!!.savedAmount)
    }
}
