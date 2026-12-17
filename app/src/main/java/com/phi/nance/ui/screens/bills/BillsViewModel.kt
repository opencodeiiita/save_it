package com.phi.nance.ui.screens.bills

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.phi.nance.domain.model.RecurringBill
import com.phi.nance.domain.usecase.AddRecurringBillUseCase
import com.phi.nance.domain.usecase.DeleteRecurringBillByIdUseCase
import com.phi.nance.domain.usecase.GetActiveRecurringBillsUseCase
import com.phi.nance.domain.usecase.GetRecurringBillsUseCase
import com.phi.nance.domain.usecase.MarkRecurringBillPaidUseCase
import com.phi.nance.domain.usecase.UpdateRecurringBillUseCase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class BillsUiState(
    val bills: List<RecurringBill> = emptyList(),
    val isLoading: Boolean = true,
    val showAddSheet: Boolean = false,
    val editingBill: RecurringBill? = null
)

class BillsViewModel @Inject constructor(
    private val getBills: GetRecurringBillsUseCase,
    private val getActiveBills: GetActiveRecurringBillsUseCase,
    private val addBill: AddRecurringBillUseCase,
    private val updateBill: UpdateRecurringBillUseCase,
    private val deleteBill: DeleteRecurringBillByIdUseCase,
    private val markPaid: MarkRecurringBillPaidUseCase
) : ViewModel() {
    
    private val _showAddSheet = MutableStateFlow(false)
    private val _editingBill = MutableStateFlow<RecurringBill?>(null)
    
    val uiState: Flow<BillsUiState> = combine(
        getActiveBills(),
        _showAddSheet,
        _editingBill
    ) { bills, showAddSheet, editingBill ->
        BillsUiState(
            bills = bills,
            isLoading = false,
            showAddSheet = showAddSheet,
            editingBill = editingBill
        )
    }.stateIn(viewModelScope, kotlinx.coroutines.flow.SharingStarted.WhileSubscribed(5000), BillsUiState())
    
    fun showAddBillSheet() {
        _showAddSheet.value = true
        _editingBill.value = null
    }
    
    fun showEditBillSheet(bill: RecurringBill) {
        _editingBill.value = bill
        _showAddSheet.value = true
    }
    
    fun dismissSheet() {
        _showAddSheet.value = false
        _editingBill.value = null
    }
    
    fun saveBill(bill: RecurringBill) {
        viewModelScope.launch {
            if (_editingBill.value != null) {
                updateBill(bill)
            } else {
                addBill(bill)
            }
            dismissSheet()
        }
    }
    
    fun deleteBill(billId: Long) {
        viewModelScope.launch { deleteBill(billId) }
    }
    
    fun markBillPaid(billId: Long) {
        viewModelScope.launch { markPaid(billId) }
    }
}