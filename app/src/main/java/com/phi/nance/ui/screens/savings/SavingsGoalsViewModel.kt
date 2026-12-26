package com.phi.nance.ui.screens.savings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.phi.nance.domain.model.AmountInput
import com.phi.nance.domain.model.Money
import com.phi.nance.domain.model.SavingsContribution
import com.phi.nance.domain.model.SavingsGoal
import com.phi.nance.domain.model.SavingsGoalProgress
import com.phi.nance.domain.model.SavingsGoalStatus
import com.phi.nance.domain.model.sumOfMoney
import com.phi.nance.domain.usecase.AddSavingsContributionUseCase
import com.phi.nance.domain.usecase.CreateSavingsGoalUseCase
import com.phi.nance.domain.usecase.DeleteSavingsGoalUseCase
import com.phi.nance.domain.usecase.GetSavingsGoalProgressUseCase
import com.phi.nance.domain.usecase.SavingsContributionResult
import com.phi.nance.domain.usecase.SavingsGoalError
import com.phi.nance.domain.usecase.SavingsGoalResult
import com.phi.nance.domain.usecase.UpdateSavingsGoalUseCase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.TimeZone

data class SavingsGoalsUiState(
    val goals: List<SavingsGoalProgress> = emptyList(),
    val totalTarget: Money = Money.ZERO,
    val totalSaved: Money = Money.ZERO,
    val activeCount: Int = 0,
    val completedCount: Int = 0,
    val overdueCount: Int = 0,
    val currency: String = "USD",
    val isLoading: Boolean = true,
    val isSaving: Boolean = false,
    val loadError: String? = null,
    val actionError: String? = null
)

/**
 * Converts a Material 3 DatePicker UTC midnight timestamp into end-of-day (23:59:59.999)
 * in the local timezone so same-day deadlines remain valid throughout that day.
 */
fun utcDatePickerMillisToLocalEndOfDay(utcMillis: Long): Long {
    val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        timeInMillis = utcMillis
    }
    return Calendar.getInstance().apply {
        clear()
        set(
            utcCal.get(Calendar.YEAR),
            utcCal.get(Calendar.MONTH),
            utcCal.get(Calendar.DAY_OF_MONTH),
            23,
            59,
            59
        )
        set(Calendar.MILLISECOND, 999)
    }.timeInMillis
}

/**
 * Converts a local timestamp into UTC midnight for Material 3 DatePicker pre-selection.
 */
fun localMillisToUtcDatePickerMillis(localMillis: Long): Long {
    val localCal = Calendar.getInstance().apply {
        timeInMillis = localMillis
    }
    return Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        clear()
        set(
            localCal.get(Calendar.YEAR),
            localCal.get(Calendar.MONTH),
            localCal.get(Calendar.DAY_OF_MONTH),
            0,
            0,
            0
        )
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis
}

@OptIn(ExperimentalCoroutinesApi::class)
class SavingsGoalsViewModel(
    private val getProgress: GetSavingsGoalProgressUseCase,
    private val createGoalUseCase: CreateSavingsGoalUseCase,
    private val updateGoalUseCase: UpdateSavingsGoalUseCase,
    private val deleteGoalUseCase: DeleteSavingsGoalUseCase,
    private val addContributionUseCase: AddSavingsContributionUseCase,
    private val currencyFlow: Flow<String>,
    private val clock: () -> Long = { System.currentTimeMillis() },
    private val ticker: Flow<Unit>? = null
) : ViewModel() {

    private val reloadTrigger = MutableStateFlow(0)
    private val _uiState = MutableStateFlow(SavingsGoalsUiState())
    val uiState: StateFlow<SavingsGoalsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            reloadTrigger.flatMapLatest {
                combine(
                    getProgress.observeAllGoalsProgress(clock = clock, ticker = ticker),
                    currencyFlow
                ) { goals, currency ->
                    SavingsGoalsUiState(
                        goals = goals,
                        totalTarget = goals.sumOfMoney { it.targetAmount },
                        totalSaved = goals.sumOfMoney { it.savedAmount },
                        activeCount = goals.count {
                            it.status == SavingsGoalStatus.NOT_STARTED ||
                                it.status == SavingsGoalStatus.IN_PROGRESS
                        },
                        completedCount = goals.count { it.status == SavingsGoalStatus.COMPLETED },
                        overdueCount = goals.count { it.status == SavingsGoalStatus.OVERDUE },
                        currency = currency,
                        isLoading = false
                    )
                }.catch {
                    emit(
                        _uiState.value.copy(
                            isLoading = false,
                            loadError = "Couldn't load savings goals. Please try again."
                        )
                    )
                }
            }.collect { loaded ->
                _uiState.update { current ->
                    loaded.copy(
                        isSaving = current.isSaving,
                        actionError = current.actionError
                    )
                }
            }
        }
    }

    fun retry() {
        _uiState.update { it.copy(isLoading = true, loadError = null, actionError = null) }
        reloadTrigger.update { it + 1 }
    }

    fun saveGoal(
        name: String,
        targetAmountText: String,
        targetDate: Long?,
        existingGoal: SavingsGoal? = null,
        onSaved: () -> Unit = {}
    ) {
        if (_uiState.value.isSaving) return

        val trimmedName = name.trim()
        if (trimmedName.isEmpty()) {
            _uiState.update { it.copy(actionError = SavingsGoalError.InvalidName.message) }
            return
        }

        val parsedAmount = AmountInput.parse(targetAmountText, max = AmountInput.MAX_TOTAL)
        if (parsedAmount is AmountInput.Result.Invalid) {
            _uiState.update { it.copy(actionError = parsedAmount.message) }
            return
        }

        val targetMoney = Money.fromDouble((parsedAmount as AmountInput.Result.Valid).amount)
        val goal = if (existingGoal == null) {
            SavingsGoal(
                name = trimmedName,
                targetAmount = targetMoney,
                createdAt = clock(),
                targetDate = targetDate
            )
        } else {
            existingGoal.copy(
                name = trimmedName,
                targetAmount = targetMoney,
                targetDate = targetDate
            )
        }

        _uiState.update { it.copy(isSaving = true, actionError = null) }

        viewModelScope.launch {
            try {
                val result = if (existingGoal == null) {
                    createGoalUseCase(goal)
                } else {
                    updateGoalUseCase(goal)
                }
                when (result) {
                    is SavingsGoalResult.Saved -> onSaved()
                    is SavingsGoalResult.Rejected -> {
                        _uiState.update { it.copy(actionError = result.error.message) }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(actionError = SavingsGoalError.SaveFailed.message) }
            } finally {
                _uiState.update { it.copy(isSaving = false) }
            }
        }
    }

    fun deleteGoal(goalId: Long, onDeleted: () -> Unit = {}) {
        if (_uiState.value.isSaving) return

        _uiState.update { it.copy(isSaving = true, actionError = null) }

        viewModelScope.launch {
            try {
                if (deleteGoalUseCase(goalId)) {
                    onDeleted()
                } else {
                    _uiState.update { it.copy(actionError = SavingsGoalError.NotFound.message) }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(actionError = "Couldn't delete the savings goal, please try again") }
            } finally {
                _uiState.update { it.copy(isSaving = false) }
            }
        }
    }

    fun addContribution(
        goalId: Long,
        amountText: String,
        note: String,
        onSaved: () -> Unit = {}
    ) {
        if (_uiState.value.isSaving) return

        val parsedAmount = AmountInput.parse(amountText, max = AmountInput.MAX_TOTAL)
        if (parsedAmount is AmountInput.Result.Invalid) {
            _uiState.update { it.copy(actionError = parsedAmount.message) }
            return
        }

        val contribution = SavingsContribution(
            goalId = goalId,
            amount = Money.fromDouble((parsedAmount as AmountInput.Result.Valid).amount),
            timestamp = clock(),
            note = note.trim().takeIf { it.isNotEmpty() }
        )

        _uiState.update { it.copy(isSaving = true, actionError = null) }

        viewModelScope.launch {
            try {
                when (val result = addContributionUseCase(contribution)) {
                    is SavingsContributionResult.Saved -> onSaved()
                    is SavingsContributionResult.Rejected -> {
                        _uiState.update { it.copy(actionError = result.error.message) }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(actionError = "Couldn't save the contribution, please try again")
                }
            } finally {
                _uiState.update { it.copy(isSaving = false) }
            }
        }
    }

    fun clearActionError() {
        _uiState.update { it.copy(actionError = null) }
    }
}
