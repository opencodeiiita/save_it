package com.phi.nance.ui.screens.add

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.phi.nance.domain.model.Category
import com.phi.nance.domain.model.Recurrence
import com.phi.nance.domain.model.TransactionType
import com.phi.nance.ui.components.CategoryChipRow
import org.koin.androidx.compose.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddTransactionScreen(
    onBack: () -> Unit,
    viewModel: AddTransactionViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(uiState.isSaved) {
        if (uiState.isSaved) onBack()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Add Transaction") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState())
                .imePadding(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Spacer(Modifier.height(8.dp))

            // Expense / Income toggle
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                TransactionType.entries.forEachIndexed { index, type ->
                    SegmentedButton(
                        selected = uiState.type == type,
                        onClick  = { viewModel.onTypeChange(type) },
                        shape    = SegmentedButtonDefaults.itemShape(index, TransactionType.entries.size),
                        label    = { Text(type.name.lowercase().replaceFirstChar { it.uppercase() }) }
                    )
                }
            }

            // Amount
            OutlinedTextField(
                value         = uiState.amount,
                onValueChange = viewModel::onAmountChange,
                modifier      = Modifier.fillMaxWidth(),
                label         = { Text("Amount") },
                placeholder   = { Text("0.00") },
                isError       = uiState.amountError != null,
                supportingText = uiState.amountError?.let { { Text(it) } },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine    = true,
                textStyle     = MaterialTheme.typography.headlineMedium
            )

            // Title
            OutlinedTextField(
                value         = uiState.title,
                onValueChange = viewModel::onTitleChange,
                modifier      = Modifier.fillMaxWidth(),
                label         = { Text("Title") },
                placeholder   = { Text("e.g. Pizza, Uber, Salary...") },
                isError       = uiState.titleError != null,
                supportingText = uiState.titleError?.let { { Text(it) } },
                singleLine    = true
            )

            // Account selector (shown only when more than one account exists)
            if (uiState.accounts.size > 1) {
                Text("Account", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    uiState.accounts.forEach { account ->
                        FilterChip(
                            selected = uiState.accountId == account.id,
                            onClick  = { viewModel.onAccountChange(account.id) },
                            label    = { Text(account.name) }
                        )
                    }
                }
            }

            // Category
            Text("Category", style = MaterialTheme.typography.labelLarge)
            CategoryChipRow(
                selected = uiState.category,
                onSelect = viewModel::onCategoryChange
            )

            // Recurrence
            Text("Recurrence", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Recurrence.entries.forEach { r ->
                    FilterChip(
                        selected = uiState.recurrence == r,
                        onClick  = { viewModel.onRecurrenceChange(r) },
                        label    = { Text(r.displayName) }
                    )
                }
            }

            // Note
            OutlinedTextField(
                value         = uiState.note,
                onValueChange = viewModel::onNoteChange,
                modifier      = Modifier.fillMaxWidth(),
                label         = { Text("Note (optional)") },
                minLines      = 2,
                maxLines      = 4
            )

            Spacer(Modifier.height(8.dp))

            Button(
                onClick  = viewModel::save,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Save Transaction")
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}
