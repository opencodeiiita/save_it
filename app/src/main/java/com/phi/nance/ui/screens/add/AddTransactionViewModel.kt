package com.phi.nance.ui.screens.add

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.phi.nance.domain.model.Account
import com.phi.nance.domain.model.AmountInput
import com.phi.nance.domain.model.Category
import com.phi.nance.domain.model.Recurrence
import com.phi.nance.domain.model.Transaction
import com.phi.nance.domain.model.TransactionType
import com.phi.nance.domain.usecase.AddTransactionUseCase
import com.phi.nance.domain.usecase.GetAccountsUseCase
import com.phi.nance.domain.usecase.ParseQuickEntryUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AddTransactionUiState(
    val amount: String = "",
    val title: String = "",
    val category: Category = Category.OTHER,
    val note: String = "",
    val type: TransactionType = TransactionType.EXPENSE,
    val recurrence: Recurrence = Recurrence.NONE,
    val timestamp: Long = System.currentTimeMillis(),
    val accounts: List<Account> = emptyList(),
    val accountId: Long = 0L,
    val amountError: String? = null,
    val titleError: String? = null,
    val isSaved: Boolean = false
)

class AddTransactionViewModel(
    private val addTransaction: AddTransactionUseCase,
    private val parseQuickEntry: ParseQuickEntryUseCase,
    private val getAccounts: GetAccountsUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(AddTransactionUiState())
    val uiState: StateFlow<AddTransactionUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            getAccounts().collect { accounts ->
                _uiState.update { state ->
                    state.copy(
                        accounts  = accounts,
                        accountId = if (state.accountId == 0L && accounts.isNotEmpty())
                                        accounts.first().id
                                    else state.accountId
                    )
                }
            }
        }
    }

    fun onAmountChange(value: String) {
        _uiState.update { it.copy(amount = value, amountError = null) }
    }

    fun onTitleChange(value: String) {
        _uiState.update { it.copy(title = value, titleError = null) }
    }

    fun onCategoryChange(category: Category) {
        _uiState.update { it.copy(category = category) }
    }

    fun onNoteChange(value: String) {
        _uiState.update { it.copy(note = value) }
    }

    fun onTypeChange(type: TransactionType) {
        _uiState.update { it.copy(type = type) }
    }

    fun onRecurrenceChange(recurrence: Recurrence) {
        _uiState.update { it.copy(recurrence = recurrence) }
    }

    fun onAccountChange(id: Long) {
        _uiState.update { it.copy(accountId = id) }
    }

    fun onTimestampChange(ts: Long) {
        _uiState.update { it.copy(timestamp = ts) }
    }

    fun save() {
        val state = _uiState.value
        var hasError = false

        val amountResult = AmountInput.parse(state.amount)
        if (amountResult is AmountInput.Result.Invalid) {
            _uiState.update { it.copy(amountError = amountResult.message) }
            hasError = true
        }
        if (state.title.isBlank()) {
            _uiState.update { it.copy(titleError = "Title is required") }
            hasError = true
        }
        if (hasError || amountResult !is AmountInput.Result.Valid) return

        viewModelScope.launch {
            addTransaction(
                Transaction(
                    amount     = amountResult.amount,
                    title      = state.title.trim(),
                    category   = state.category.name.lowercase(),
                    note       = state.note.trim(),
                    timestamp  = state.timestamp,
                    type       = state.type,
                    recurrence = state.recurrence,
                    accountId  = state.accountId
                )
            )
            _uiState.update { it.copy(isSaved = true) }
        }
    }
}
