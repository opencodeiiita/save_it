package com.phi.nance.ui.screens.budget

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.phi.nance.data.datastore.PreferencesDataStore
import com.phi.nance.domain.model.AmountInput
import com.phi.nance.domain.model.Budget
import com.phi.nance.domain.model.Category
import com.phi.nance.domain.model.Money
import com.phi.nance.domain.model.MonthlyBudgetProgress
import com.phi.nance.domain.usecase.AddBudgetUseCase
import com.phi.nance.domain.usecase.BudgetResult
import com.phi.nance.domain.usecase.BudgetRules
import com.phi.nance.domain.usecase.DeleteBudgetUseCase
import com.phi.nance.domain.usecase.GetMonthlyBudgetProgressUseCase
import com.phi.nance.domain.usecase.UpdateBudgetUseCase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Calendar

data class BudgetMonth(
    val year: Int,
    val month: Int
) {
    companion object {
        fun current(): BudgetMonth {
            val calendar = Calendar.getInstance()

            return BudgetMonth(
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH) + 1
            )
        }
    }
}

data class BudgetUiState(
    val selectedMonth: BudgetMonth = BudgetMonth.current(),
    val progress: MonthlyBudgetProgress? = null,
    val currency: String = "USD",
    val isLoading: Boolean = true,
    val isSaving: Boolean = false,
    val loadError: String? = null,
    val actionError: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class BudgetViewModel(
    private val getMonthlyProgress: GetMonthlyBudgetProgressUseCase,
    private val addBudgetUseCase: AddBudgetUseCase,
    private val updateBudgetUseCase: UpdateBudgetUseCase,
    private val deleteBudgetUseCase: DeleteBudgetUseCase,
    private val preferencesDataStore: PreferencesDataStore
) : ViewModel() {

    private data class MonthRequest(
        val month: BudgetMonth,
        val version: Long = 0
    )

    private val initialMonth = BudgetMonth.current()

    private val selectedMonth =
        MutableStateFlow(MonthRequest(initialMonth))

    private val _uiState =
        MutableStateFlow(BudgetUiState(selectedMonth = initialMonth))

    val uiState = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            selectedMonth.flatMapLatest { request ->

                flow {
                    emitAll(
                        combine(
                            getMonthlyProgress(
                                request.month.year,
                                request.month.month
                            ),
                            preferencesDataStore.userPreferences
                        ) { progress, preferences ->

                            BudgetUiState(
                                selectedMonth = request.month,
                                progress = progress,
                                currency = preferences.currency,
                                isLoading = false
                            )
                        }
                    )
                }.catch {
                    emit(
                        BudgetUiState(
                            selectedMonth = request.month,
                            isLoading = false,
                            loadError = "Couldn't load budgets. Please try again."
                        )
                    )
                }.map { request to it }

            }.collect { (request, state) ->

                if (request == selectedMonth.value) {
                    _uiState.update { current ->
                        current.copy(
                            progress = state.progress,
                            currency = if (state.loadError == null) {
                                state.currency
                            } else {
                                current.currency
                            },
                            isLoading = state.isLoading,
                            loadError = state.loadError
                        )
                    }
                }
            }
        }
    }

    fun previousMonth() {
        val current = selectedMonth.value.month

        val previous = if (current.month == 1) {
            BudgetMonth(current.year - 1, 12)
        } else {
            BudgetMonth(current.year, current.month - 1)
        }

        selectMonth(previous)
    }

    fun nextMonth() {
        val current = selectedMonth.value.month

        val next = if (current.month == 12) {
            BudgetMonth(current.year + 1, 1)
        } else {
            BudgetMonth(current.year, current.month + 1)
        }

        selectMonth(next)
    }

    private fun selectMonth(month: BudgetMonth) {
        if (month.year !in BudgetRules.YEARS) return
        if (_uiState.value.isSaving) return

        _uiState.update {
            it.copy(
                selectedMonth = month,
                progress = null,
                isLoading = true,
                loadError = null,
                actionError = null
            )
        }

        selectedMonth.value = MonthRequest(
            month,
            selectedMonth.value.version + 1
        )
    }

    fun retry() {
        selectMonth(selectedMonth.value.month)
    }

    fun saveBudget(
        month: BudgetMonth,
        amountText: String,
        category: Category?,
        existingId: Long? = null,
        onSaved: () -> Unit = {}
    ) {
        val state = _uiState.value

        if (state.isSaving || state.isLoading ||
            state.loadError != null || month != state.selectedMonth
        ) {
            return
        }

        val result = AmountInput.parse(
            amountText,
            max = AmountInput.MAX_TOTAL
        )

        if (result is AmountInput.Result.Invalid) {
            _uiState.update {
                it.copy(actionError = result.message)
            }
            return
        }

        val amount = (result as AmountInput.Result.Valid).amount

        val budget = Budget(
            id = existingId ?: 0L,
            amount = Money.fromDouble(amount),
            year = month.year,
            month = month.month,
            category = category
        )

        _uiState.update {
            it.copy(isSaving = true, actionError = null)
        }

        viewModelScope.launch {
            try {
                val saveResult = if (existingId == null) {
                    addBudgetUseCase(budget)
                } else {
                    updateBudgetUseCase(budget)
                }

                when (saveResult) {
                    is BudgetResult.Saved -> {
                        onSaved()
                    }

                    is BudgetResult.Rejected -> {
                        _uiState.update {
                            it.copy(actionError = saveResult.error.message)
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(actionError = "Couldn't save budget.")
                }
            } finally {
                _uiState.update {
                    it.copy(isSaving = false)
                }
            }
        }
    }

    fun deleteBudget(
        budget: Budget,
        onDeleted: () -> Unit = {}
    ) {
        val state = _uiState.value

        if (state.isSaving || state.isLoading ||
            state.loadError != null
        ) return

        if (budget.year != state.selectedMonth.year ||
            budget.month != state.selectedMonth.month
        ) return

        _uiState.update {
            it.copy(isSaving = true, actionError = null)
        }

        viewModelScope.launch {
            try {
                if (deleteBudgetUseCase(budget.id)) {
                    onDeleted()
                } else {
                    _uiState.update {
                        it.copy(actionError = "Budget not found.")
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(actionError = "Couldn't delete budget.")
                }
            } finally {
                _uiState.update {
                    it.copy(isSaving = false)
                }
            }
        }
    }

    fun clearActionError() {
        _uiState.update {
            it.copy(actionError = null)
        }
    }
}