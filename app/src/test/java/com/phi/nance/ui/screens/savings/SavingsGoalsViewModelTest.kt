package com.phi.nance.ui.screens.savings

import com.phi.nance.domain.model.Money
import com.phi.nance.domain.model.SavingsGoalStatus
import com.phi.nance.domain.usecase.AddSavingsContributionUseCase
import com.phi.nance.domain.usecase.CreateSavingsGoalUseCase
import com.phi.nance.domain.usecase.DeleteSavingsGoalUseCase
import com.phi.nance.domain.usecase.GetSavingsGoalProgressUseCase
import com.phi.nance.domain.usecase.SavingsGoalError
import com.phi.nance.domain.usecase.UpdateSavingsGoalUseCase
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.math.BigDecimal
import java.util.Calendar
import java.util.TimeZone

@OptIn(ExperimentalCoroutinesApi::class)
class SavingsGoalsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var repository: InMemorySavingsGoalRepository
    private lateinit var currencyFlow: MutableStateFlow<String>
    private lateinit var ticker: MutableSharedFlow<Unit>
    private var nowMillis: Long = 1_000L
    private lateinit var viewModel: SavingsGoalsViewModel

    @Before
    fun setUp() {
        repository = InMemorySavingsGoalRepository()
        currencyFlow = MutableStateFlow("INR")
        ticker = MutableSharedFlow(extraBufferCapacity = 8)
        nowMillis = 1_000L
        viewModel = SavingsGoalsViewModel(
            getProgress = GetSavingsGoalProgressUseCase(repository),
            createGoalUseCase = CreateSavingsGoalUseCase(repository),
            updateGoalUseCase = UpdateSavingsGoalUseCase(repository),
            deleteGoalUseCase = DeleteSavingsGoalUseCase(repository),
            addContributionUseCase = AddSavingsContributionUseCase(repository),
            currencyFlow = currencyFlow,
            clock = { nowMillis },
            ticker = ticker
        )
    }

    @Test
    fun `initial empty state loads and reflects currency preference updates`() {
        assertFalse(viewModel.uiState.value.isLoading)
        assertTrue(viewModel.uiState.value.goals.isEmpty())
        assertEquals("INR", viewModel.uiState.value.currency)

        currencyFlow.value = "EUR"
        assertEquals("EUR", viewModel.uiState.value.currency)
    }

    @Test
    fun `expected laptop goal progress and excess handling update reactively`() {
        var goalSaved = false
        viewModel.saveGoal(
            name = "New Laptop",
            targetAmountText = "50000",
            targetDate = null,
            onSaved = { goalSaved = true }
        )
        assertTrue(goalSaved)

        var laptop = viewModel.uiState.value.goals.single()
        assertEquals("New Laptop", laptop.goal.name)
        assertEquals(Money.ZERO, laptop.savedAmount)
        assertEquals(Money.of(BigDecimal("50000")), laptop.remainingAmount)
        assertEquals(0.0, laptop.completionPercent, 0.001)
        assertEquals(SavingsGoalStatus.NOT_STARTED, laptop.status)

        viewModel.addContribution(laptop.goal.id, "10000", "First save")
        laptop = viewModel.uiState.value.goals.single()
        assertEquals(Money.of(BigDecimal("10000")), laptop.savedAmount)
        assertEquals(Money.of(BigDecimal("40000")), laptop.remainingAmount)
        assertEquals(20.0, laptop.completionPercent, 0.001)
        assertEquals(SavingsGoalStatus.IN_PROGRESS, laptop.status)

        viewModel.addContribution(laptop.goal.id, "30000", "Bonus")
        laptop = viewModel.uiState.value.goals.single()
        assertEquals(Money.of(BigDecimal("40000")), laptop.savedAmount)
        assertEquals(Money.of(BigDecimal("10000")), laptop.remainingAmount)
        assertEquals(80.0, laptop.completionPercent, 0.001)
        assertEquals(SavingsGoalStatus.IN_PROGRESS, laptop.status)

        viewModel.addContribution(laptop.goal.id, "15000", "Extra")
        laptop = viewModel.uiState.value.goals.single()
        assertEquals(Money.of(BigDecimal("55000")), laptop.savedAmount)
        assertEquals(Money.ZERO, laptop.remainingAmount)
        assertEquals(Money.of(BigDecimal("5000")), laptop.excessAmount)
        assertEquals(110.0, laptop.completionPercent, 0.001)
        assertEquals(SavingsGoalStatus.COMPLETED, laptop.status)
        assertEquals(1, viewModel.uiState.value.completedCount)
    }

    @Test
    fun `incomplete goal transitions to overdue when deadline passes while completed goal stays completed`() {
        viewModel.saveGoal("Emergency Fund", "10000", targetDate = 5_000L)
        viewModel.saveGoal("Headphones", "2000", targetDate = 5_000L)

        val emergency = viewModel.uiState.value.goals.first { it.goal.name == "Emergency Fund" }
        val headphones = viewModel.uiState.value.goals.first { it.goal.name == "Headphones" }

        viewModel.addContribution(emergency.goal.id, "3000", "")
        viewModel.addContribution(headphones.goal.id, "2000", "")

        assertEquals(
            SavingsGoalStatus.IN_PROGRESS,
            viewModel.uiState.value.goals.first { it.goal.id == emergency.goal.id }.status
        )
        assertEquals(
            SavingsGoalStatus.COMPLETED,
            viewModel.uiState.value.goals.first { it.goal.id == headphones.goal.id }.status
        )

        // Advance time past deadline and emit tick.
        nowMillis = 6_000L
        assertTrue(ticker.tryEmit(Unit))

        val updatedEmergency = viewModel.uiState.value.goals.first { it.goal.id == emergency.goal.id }
        val updatedHeadphones = viewModel.uiState.value.goals.first { it.goal.id == headphones.goal.id }
        assertEquals(SavingsGoalStatus.OVERDUE, updatedEmergency.status)
        assertEquals(SavingsGoalStatus.COMPLETED, updatedHeadphones.status)
        assertEquals(1, viewModel.uiState.value.overdueCount)
        assertEquals(1, viewModel.uiState.value.completedCount)
    }

    @Test
    fun `editing and deleting goals updates totals and status accurately`() {
        viewModel.saveGoal("Trip", "10000", targetDate = 5_000L)
        val created = viewModel.uiState.value.goals.single()
        viewModel.addContribution(created.goal.id, "6000", "")

        // Edit target below current saved amount (₹10,000 -> ₹5,000) and remove deadline.
        viewModel.saveGoal(
            name = "Goa Trip",
            targetAmountText = "5000",
            targetDate = null,
            existingGoal = created.goal
        )

        val edited = viewModel.uiState.value.goals.single()
        assertEquals("Goa Trip", edited.goal.name)
        assertNull(edited.goal.targetDate)
        assertEquals(Money.of(BigDecimal("1000")), edited.excessAmount)
        assertEquals(SavingsGoalStatus.COMPLETED, edited.status)
        assertEquals(Money.of(BigDecimal("5000")), viewModel.uiState.value.totalTarget)
        assertEquals(Money.of(BigDecimal("6000")), viewModel.uiState.value.totalSaved)

        var deleted = false
        viewModel.deleteGoal(edited.goal.id) { deleted = true }
        assertTrue(deleted)
        assertTrue(viewModel.uiState.value.goals.isEmpty())
        assertEquals(Money.ZERO, viewModel.uiState.value.totalSaved)
    }

    @Test
    fun `invalid goal and contribution inputs set meaningful errors and clear cleanly`() {
        var onSavedCalled = false

        viewModel.saveGoal("   ", "1000", null) { onSavedCalled = true }
        assertFalse(onSavedCalled)
        assertEquals(SavingsGoalError.InvalidName.message, viewModel.uiState.value.actionError)
        viewModel.clearActionError()
        assertNull(viewModel.uiState.value.actionError)

        viewModel.saveGoal("Bike", "0", null) { onSavedCalled = true }
        assertFalse(onSavedCalled)
        assertEquals("Amount must be more than 0", viewModel.uiState.value.actionError)

        viewModel.saveGoal("Bike", "-250", null) { onSavedCalled = true }
        assertFalse(onSavedCalled)
        assertEquals("Enter a valid amount", viewModel.uiState.value.actionError)

        viewModel.saveGoal("Bike", "10000", null) { onSavedCalled = true }
        assertTrue(onSavedCalled)
        val bikeId = viewModel.uiState.value.goals.single().goal.id

        viewModel.addContribution(bikeId, "-10", "")
        assertEquals("Enter a valid amount", viewModel.uiState.value.actionError)

        viewModel.addContribution(bikeId, "0", "")
        assertEquals("Amount must be more than 0", viewModel.uiState.value.actionError)
    }

    @Test
    fun `rapid repeated submissions are ignored while a save is in progress`() = runTest {
        val gate = CompletableDeferred<Unit>()
        var calls = 0
        repository.createGoalHook = {
            calls += 1
            gate.await()
        }

        viewModel.saveGoal("Camera", "25000", null)
        assertTrue(viewModel.uiState.value.isSaving)

        // Second submission while in flight must be ignored.
        viewModel.saveGoal("Camera Duplicate", "25000", null)
        assertEquals(1, calls)

        gate.complete(Unit)
        assertFalse(viewModel.uiState.value.isSaving)
        assertEquals(1, viewModel.uiState.value.goals.size)
        assertEquals("Camera", viewModel.uiState.value.goals.single().goal.name)
    }

    @Test
    fun `utc date picker conversion preserves calendar day as local end of day`() {
        val utcMidnight = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(2026, Calendar.DECEMBER, 31, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val localEnd = utcDatePickerMillisToLocalEndOfDay(utcMidnight)
        val localCal = Calendar.getInstance().apply { timeInMillis = localEnd }

        assertEquals(2026, localCal.get(Calendar.YEAR))
        assertEquals(Calendar.DECEMBER, localCal.get(Calendar.MONTH))
        assertEquals(31, localCal.get(Calendar.DAY_OF_MONTH))
        assertEquals(23, localCal.get(Calendar.HOUR_OF_DAY))
        assertEquals(59, localCal.get(Calendar.MINUTE))

        assertEquals(utcMidnight, localMillisToUtcDatePickerMillis(localEnd))
    }
}
