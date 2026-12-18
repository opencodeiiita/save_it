package com.phi.nance.ui.screens.boarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.phi.nance.data.datastore.PreferencesDataStore
import com.phi.nance.domain.model.Account
import com.phi.nance.domain.model.AmountInput
import com.phi.nance.domain.usecase.AddAccountUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class BoardingStep(val index: Int) {
    WELCOME(0), CURRENCY(1), ACCOUNT(2), LIMITS(3), READY(4)
}

data class BoardingState(
    val step: BoardingStep        = BoardingStep.WELCOME,
    val currency: String          = "USD",
    val accountName: String       = "",
    val accountColorIndex: Int    = 0,
    val dailyCap: String          = "",
    val yearlyCap: String         = "",
    val monthlyCap: String        = "",
)

class BoardingViewModel(
    private val preferencesDataStore: PreferencesDataStore,
    private val addAccount: AddAccountUseCase
) : ViewModel() {

    private val _state = MutableStateFlow(BoardingState())
    val state: StateFlow<BoardingState> = _state.asStateFlow()

    fun setCurrency(currency: String) = _state.update { it.copy(currency = currency) }
    fun setAccountName(name: String)  = _state.update { it.copy(accountName = name) }
    fun setColorIndex(index: Int)     = _state.update { it.copy(accountColorIndex = index) }
    fun setDailyCap(v: String)        = _state.update { it.copy(dailyCap = v) }
    fun setYearlyCap(v: String)        = _state.update { it.copy(yearlyCap = v) }
    fun setMonthlyCap(v: String)      = _state.update { it.copy(monthlyCap = v) }

    fun nextStep() {
        val next = BoardingStep.entries.getOrNull(_state.value.step.index + 1) ?: return
        _state.update { it.copy(step = next) }
    }

    fun prevStep() {
        val prev = BoardingStep.entries.getOrNull(_state.value.step.index - 1) ?: return
        _state.update { it.copy(step = prev) }
    }

    fun finish(onDone: () -> Unit) {
        viewModelScope.launch {
            val s = _state.value
            preferencesDataStore.updateCurrency(s.currency)
            preferencesDataStore.updateDailyCap(capValue(s.dailyCap))
            preferencesDataStore.updateYearlyCap(capValue(s.yearlyCap))
            preferencesDataStore.updateMonthlyCap(capValue(s.monthlyCap))
            if (s.accountName.isNotBlank()) {
                addAccount(Account(name = s.accountName, colorIndex = s.accountColorIndex))
            }
            preferencesDataStore.setOnboardingComplete(true)
            onDone()
        }
    }

    /** The limits step won't continue while a limit is invalid, so this only sees valid text or blank. */
    private fun capValue(text: String): Double =
        (AmountInput.parseOptional(text) as? AmountInput.Result.Valid)?.amount ?: 0.0
}
