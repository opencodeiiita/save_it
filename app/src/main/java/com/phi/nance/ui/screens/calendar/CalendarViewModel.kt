package com.phi.nance.ui.screens.calendar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.phi.nance.domain.model.RecurringBill
import com.phi.nance.domain.model.Transaction
import com.phi.nance.domain.usecase.GetActiveRecurringBillsUseCase
import com.phi.nance.domain.usecase.GetTransactionsUseCase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class CalendarUiState(
    val selectedDate: Long = System.currentTimeMillis(),
    val transactions: List<Transaction> = emptyList(),
    val bills: List<RecurringBill> = emptyList(),
    val isLoading: Boolean = true
)

class CalendarViewModel @Inject constructor(
    private val getTransactions: GetTransactionsUseCase,
    private val getActiveBills: GetActiveRecurringBillsUseCase
) : ViewModel() {
    
    private val _selectedDate = MutableStateFlow(System.currentTimeMillis())
    val selectedDate: Flow<Long> = _selectedDate
    
    val uiState: StateFlow<CalendarUiState> = combine(
        getTransactions(),
        getActiveBills(),
        _selectedDate
    ) { transactions, bills, selectedDate ->
        CalendarUiState(
            selectedDate = selectedDate,
            transactions = transactions,
            bills = bills,
            isLoading = false
        )
    }.stateIn(viewModelScope, kotlinx.coroutines.flow.SharingStarted.WhileSubscribed(5000), CalendarUiState())
    
    fun selectDate(date: Long) {
        _selectedDate.update { date }
    }
}