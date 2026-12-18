package com.phi.nance.ui.screens.friends

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.phi.nance.domain.model.AmountInput
import com.phi.nance.domain.model.Friend
import com.phi.nance.domain.usecase.AddFriendUseCase
import com.phi.nance.domain.usecase.GetFriendsUseCase
import com.phi.nance.domain.usecase.SettleFriendDebtUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class FriendsUiState(
    val friends: List<Friend>        = emptyList(),
    val showAddSheet: Boolean        = false,
    val addName: String              = "",
    val addAmount: String            = "",
    val addNote: String              = "",
    val addTheyOweMe: Boolean        = true,   // true = they owe me, false = I owe them
    val addError: String?            = null,
    val totalOwedToMe: Double        = 0.0,
    val totalIOwe: Double            = 0.0
)

class FriendsViewModel(
    private val getFriends: GetFriendsUseCase,
    private val addFriend: AddFriendUseCase,
    private val settleFriend: SettleFriendDebtUseCase
) : ViewModel() {

    private val _ui = MutableStateFlow(FriendsUiState())

    val uiState: StateFlow<FriendsUiState> = combine(
        getFriends(),
        _ui
    ) { friends, ui ->
        val active = friends.filter { !it.settled }
        val owedToMe = active.filter { it.amountOwed > 0 }.sumOf { it.amountOwed }
        val iOwe     = active.filter { it.amountOwed < 0 }.sumOf { -it.amountOwed }
        ui.copy(
            friends       = friends,
            totalOwedToMe = owedToMe,
            totalIOwe     = iOwe
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), FriendsUiState())

    fun showAddSheet()  = _ui.update { it.copy(showAddSheet = true) }
    fun hideAddSheet()  = _ui.update { it.copy(showAddSheet = false, addName = "", addAmount = "", addNote = "", addError = null) }

    fun onNameChange(v: String)   = _ui.update { it.copy(addName = v, addError = null) }
    fun onAmountChange(v: String) = _ui.update { it.copy(addAmount = v, addError = null) }
    fun onNoteChange(v: String)   = _ui.update { it.copy(addNote = v) }
    fun onDirectionChange(theyOweMe: Boolean) = _ui.update { it.copy(addTheyOweMe = theyOweMe) }

    fun submitFriend() {
        val state = _ui.value
        val name = state.addName.trim()
        if (name.isBlank()) {
            _ui.update { it.copy(addError = "Name is required") }
            return
        }
        val amount = when (val result = AmountInput.parse(state.addAmount)) {
            is AmountInput.Result.Valid   -> result.amount
            is AmountInput.Result.Invalid -> {
                _ui.update { it.copy(addError = result.message) }
                return
            }
        }
        val signedAmount = if (state.addTheyOweMe) amount else -amount
        viewModelScope.launch {
            addFriend(Friend(name = name, amountOwed = signedAmount, note = state.addNote.trim()))
            hideAddSheet()
        }
    }

    fun settle(friend: Friend) = viewModelScope.launch {
        settleFriend(friend.id)
    }
}
