package com.phi.nance.ui.screens.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.phi.nance.domain.model.Transaction
import com.phi.nance.domain.model.sumOfAmounts
import com.phi.nance.ui.components.EmptyTransactionsState
import com.phi.nance.ui.components.QuickEntryBar
import com.phi.nance.ui.theme.Ledger
import com.phi.nance.ui.theme.LedgerTheme
import com.phi.nance.ui.theme.HandwrittenFont
import androidx.compose.ui.unit.sp
import org.koin.androidx.compose.koinViewModel

/** From this width on, the summary and the transactions sit side by side. */
private val TwoPaneMinWidth = 720.dp
private val ContentMaxWidth = 640.dp

@Composable
fun HomeScreen(
    onNavigateToSettings: () -> Unit = {},
    onNavigateToTransactions: () -> Unit = {},
    onNavigateToAnalytics: () -> Unit = {},
    onNavigateToFriends: () -> Unit = {},
    onNavigateToBudget: () -> Unit = {},
    onNavigateToSavingsGoals: () -> Unit = {},
    viewModel: HomeViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    var period         by rememberSaveable { mutableStateOf(SpendingPeriod.MONTH) }
    var showAddAccount by rememberSaveable { mutableStateOf(false) }
    var showAddSheet   by rememberSaveable { mutableStateOf(false) }
    var txToDelete     by remember { mutableStateOf<Transaction?>(null) }
    var txToEdit       by remember { mutableStateOf<Transaction?>(null) }

    LaunchedEffect(uiState.snackbarMessage) {
        uiState.snackbarMessage?.let { message ->
            snackbarHostState.showSnackbar(message)
            viewModel.clearSnackbar()
        }
    }

    // Shared by the one-column and two-column layouts
    val summary: LazyListScope.() -> Unit = {
        item(key = "header") { HomeHeader(onSearch = onNavigateToTransactions, onSettings = onNavigateToSettings) }
        item(key = "accounts") {
            AccountTabs(
                accounts          = uiState.accounts,
                selectedAccountId = uiState.selectedAccountId,
                onSelect          = viewModel::selectAccount,
                onAddAccount      = { showAddAccount = true }
            )
        }
        item(key = "spending") {
            SpendingCard(
                uiState         = uiState,
                period          = period,
                onPeriodChange  = { period = it },
                onSelectAccount = viewModel::selectAccount,
                onSetLimit      = onNavigateToSettings
            )
        }
        item(key = "budgets") {
            OutlinedButton(
                onClick = onNavigateToBudget,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Text(
                    text = "Monthly Budgets",
                    fontFamily = HandwrittenFont,
                    fontSize = 20.sp
                )
            }
        }
        item(key = "savings_goals") {
            OutlinedButton(
                onClick = onNavigateToSavingsGoals,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Savings,
                    contentDescription = null,
                    modifier = Modifier.padding(end = 8.dp)
                )
                Text(
                    text = "Savings Goals",
                    fontFamily = HandwrittenFont,
                    fontSize = 20.sp
                )
            }
        }

        item(key = "shortcuts") {
            ShortcutRow(
                owedToMe       = uiState.totalOwedToMe,
                iOwe           = uiState.totalIOwe,
                currency       = uiState.preferences.currency,
                onTransactions = onNavigateToTransactions,
                onAnalytics    = onNavigateToAnalytics,
                onFriends      = onNavigateToFriends
            )
        }
        if (uiState.lastSevenDays.any { it.amount > 0.0 }) {
            item(key = "week") {
                WeekCard(
                    days     = uiState.lastSevenDays,
                    currency = uiState.preferences.currency,
                    onClick  = onNavigateToAnalytics
                )
            }
        }
    }
    val transactions: LazyListScope.() -> Unit = {
        transactionLedger(
            uiState  = uiState,
            onEdit   = { txToEdit = it },
            onDelete = { txToDelete = it }
        )
    }

    LedgerTheme {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Ledger.colors.paper)
                .safeDrawingPadding()
        ) {
            BoxWithConstraints(
                modifier         = Modifier.weight(1f).fillMaxWidth(),
                contentAlignment = Alignment.TopCenter
            ) {
                val listPadding = PaddingValues(top = 8.dp, bottom = 24.dp)
                if (maxWidth >= TwoPaneMinWidth) {
                    Row(Modifier.fillMaxSize()) {
                        LazyColumn(Modifier.weight(1f), contentPadding = listPadding) { summary() }
                        LazyColumn(Modifier.weight(1f), contentPadding = listPadding) { transactions() }
                    }
                } else {
                    LazyColumn(
                        modifier       = Modifier.widthIn(max = ContentMaxWidth).fillMaxSize(),
                        contentPadding = listPadding
                    ) {
                        summary()
                        transactions()
                    }
                }
                SnackbarHost(snackbarHostState, Modifier.align(Alignment.BottomCenter))
            }

            QuickEntryBar(
                value             = uiState.quickEntryText,
                onValueChange     = viewModel::onQuickEntryChange,
                onSubmit          = viewModel::submitQuickEntry,
                currency          = uiState.preferences.currency,
                preview           = uiState.quickEntryPreview,
                error             = uiState.quickEntryError,
                isSaving          = uiState.isSavingQuickEntry,
                accounts          = uiState.accounts,
                selectedAccountId = uiState.quickEntryAccountId,
                onAccountSelected = viewModel::setQuickEntryAccount,
                onAddTransaction  = { showAddSheet = true },
                modifier          = Modifier
                    .align(Alignment.CenterHorizontally)
                    .widthIn(max = ContentMaxWidth)
                    .fillMaxWidth()
            )
        }

        if (showAddAccount) {
            AddAccountDialog(
                existingCount = uiState.accounts.size,
                onDismiss     = { showAddAccount = false },
                onConfirm     = { account ->
                    viewModel.createAccount(account)
                    showAddAccount = false
                }
            )
        }

        if (showAddSheet) {
            AddTransactionSheet(
                accounts         = uiState.accounts,
                defaultAccountId = uiState.quickEntryAccountId,
                onDismiss        = { showAddSheet = false },
                onSave           = viewModel::addTransactionManually
            )
        }

        txToEdit?.let { tx ->
            TransactionDetailSheet(
                transaction = tx,
                accounts    = uiState.accounts,
                currency    = uiState.preferences.currency,
                onDismiss   = { txToEdit = null },
                onSave      = { updated ->
                    viewModel.updateTransaction(updated)
                    txToEdit = null
                },
                onDelete    = { toDelete ->
                    txToEdit = null
                    txToDelete = toDelete
                }
            )
        }

        txToDelete?.let { tx ->
            DeleteTransactionDialog(
                title     = tx.title,
                onDismiss = { txToDelete = null },
                onConfirm = {
                    viewModel.deleteTransaction(tx)
                    txToDelete = null
                }
            )
        }
    }
}

private fun LazyListScope.transactionLedger(
    uiState: HomeUiState,
    onEdit: (Transaction) -> Unit,
    onDelete: (Transaction) -> Unit
) {
    if (uiState.isLoading) return
    if (uiState.transactionsByDate.isEmpty()) {
        item(key = "empty") { EmptyTransactionsState() }
        return
    }

    // Only worth naming the account when several are mixed together
    val accountNames = if (uiState.selectedAccountId == 0L && uiState.accounts.size > 1) {
        uiState.accounts.associate { it.id to it.name }
    } else {
        emptyMap()
    }

    uiState.transactionsByDate.forEach { (dateLabel, transactions) ->
        item(key = "header_$dateLabel") {
            LedgerDayHeader(
                label    = dateLabel,
                dayTotal = transactions.sumOfAmounts { it.signedAmount },
                currency = uiState.preferences.currency,
                modifier = Modifier.animateItem()
            )
        }
        items(transactions, key = { it.id }) { tx ->
            LedgerEntry(
                transaction = tx,
                accountName = accountNames[tx.accountId],
                currency    = uiState.preferences.currency,
                onEdit      = { onEdit(tx) },
                onDelete    = { onDelete(tx) },
                modifier    = Modifier.animateItem()
            )
        }
    }
}

@Composable
private fun DeleteTransactionDialog(title: String, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Delete Transaction") },
        text  = { Text("Delete \"$title\"? This cannot be undone.") },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text("Delete", color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
