package com.phi.nance.ui.screens.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.phi.nance.R
import com.phi.nance.domain.model.Account
import com.phi.nance.domain.model.AmountInput
import com.phi.nance.domain.model.Category
import com.phi.nance.domain.model.Recurrence
import com.phi.nance.domain.model.Transaction
import com.phi.nance.domain.model.TransactionType
import com.phi.nance.domain.model.errorOrNull
import com.phi.nance.ui.components.CategoryChipRow
import com.phi.nance.ui.theme.CategoryColors
import com.phi.nance.ui.util.DatePattern
import com.phi.nance.ui.util.datePickerMillisToLocalTimestamp
import com.phi.nance.ui.util.formatAmountForInput
import com.phi.nance.ui.util.formatDate
import com.phi.nance.ui.util.localTimestampToDatePickerMillis

private val accountEmojis = listOf("💳", "🏦", "💰", "💵", "🏧", "🪙", "💎", "👜", "🎒", "🏠")

// ── Add account dialog ────────────────────────────────────────────────────────

@Composable
internal fun AddAccountDialog(
    existingCount: Int,
    onDismiss: () -> Unit,
    onConfirm: (Account) -> Unit
) {
    var name           by remember { mutableStateOf("") }
    var selectedEmoji  by remember { mutableStateOf(accountEmojis.first()) }
    var colorIndex     by remember { mutableIntStateOf(existingCount % CategoryColors.size) }
    var initialBalance by remember { mutableStateOf("") }
    val balanceResult = AmountInput.parseOptional(initialBalance)
    val balanceError  = balanceResult.errorOrNull()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Account") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {

                Text(
                    "Icon",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(accountEmojis) { emoji ->
                        FilterChip(
                            selected = selectedEmoji == emoji,
                            onClick  = { selectedEmoji = emoji },
                            label    = { Text(emoji) }
                        )
                    }
                }

                OutlinedTextField(
                    value           = name,
                    onValueChange   = { name = it },
                    label           = { Text("Account Name") },
                    placeholder     = { Text("e.g. Cash, Bank, Savings") },
                    singleLine      = true,
                    modifier        = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words)
                )

                Text(
                    "Color",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CategoryColors.forEachIndexed { idx, color ->
                        val selected = colorIndex == idx
                        Box(
                            modifier = Modifier
                                .size(if (selected) 30.dp else 26.dp)
                                .clip(CircleShape)
                                .background(color)
                                .then(
                                    if (selected) Modifier.border(
                                        2.dp,
                                        MaterialTheme.colorScheme.onBackground,
                                        CircleShape
                                    )
                                    else Modifier
                                )
                                .clickable { colorIndex = idx }
                        )
                    }
                }

                OutlinedTextField(
                    value           = initialBalance,
                    onValueChange   = { initialBalance = it },
                    label           = { Text("Initial Balance (optional)") },
                    placeholder     = { Text("0.00") },
                    singleLine      = true,
                    modifier        = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    isError         = balanceError != null,
                    supportingText  = balanceError?.let { msg -> { Text(msg) } }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val balance = (balanceResult as? AmountInput.Result.Valid)?.amount ?: return@Button
                    onConfirm(
                        Account(
                            name           = name.trim(),
                            colorIndex     = colorIndex,
                            initialBalance = balance
                        )
                    )
                },
                enabled = name.isNotBlank() && balanceError == null
            ) { Text("Create") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

// ── Add Transaction Sheet ─────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AddTransactionSheet(
    accounts: List<Account>,
    defaultAccountId: Long,
    onDismiss: () -> Unit,
    onSave: (Transaction) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var amount       by remember { mutableStateOf("") }
    var title        by remember { mutableStateOf("") }
    var note         by remember { mutableStateOf("") }
    var category     by remember { mutableStateOf(Category.OTHER) }
    var type         by remember { mutableStateOf(TransactionType.EXPENSE) }
    var recurrence   by remember { mutableStateOf(Recurrence.NONE) }
    var accountId    by remember { mutableLongStateOf(defaultAccountId) }
    var timestamp    by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var showDatePicker by remember { mutableStateOf(false) }
    var amountError  by remember { mutableStateOf<String?>(null) }
    var titleError   by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest    = onDismiss,
        sheetState          = sheetState,
        contentWindowInsets = { WindowInsets(0) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .imePadding()
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                "Add Transaction",
                style    = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(bottom = 4.dp)
            )

            Spacer(Modifier.height(4.dp))

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth(0.7f).align(Alignment.CenterHorizontally)) {
                TransactionType.entries.forEachIndexed { i, t ->
                    SegmentedButton(
                        selected = type == t,
                        onClick  = { type = t },
                        shape    = SegmentedButtonDefaults.itemShape(i, TransactionType.entries.size,
                            RoundedCornerShape(12.dp)),
                        label    = { Text(t.name.lowercase().replaceFirstChar { it.uppercase() }) }
                    )
                }
            }

            Spacer(Modifier.height(4.dp))

            OutlinedTextField(
                value           = title,
                onValueChange   = { title = it; titleError = null },
                label           = { Text("Title") },
                placeholder     = { Text("e.g. Pizza, Uber, Salary") },
                singleLine      = true,
                isError         = titleError != null,
                shape           = RoundedCornerShape(12.dp),
                supportingText  = titleError?.let { msg -> { Text(msg) } },
                modifier        = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value           = amount,
                onValueChange   = { amount = it; amountError = null },
                label           = { Text("Amount") },
                placeholder     = { Text("0.00") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine      = true,
                shape           = RoundedCornerShape(12.dp),
                isError         = amountError != null,
                supportingText  = amountError?.let { msg -> { Text(msg) } },
                modifier        = Modifier.fillMaxWidth(),
            )

            Spacer(Modifier.height(8.dp))

            Text("Category", style = MaterialTheme.typography.bodyMedium)
            CategoryChipRow(selected = category, onSelect = { category = it })

            Spacer(Modifier.height(4.dp))

            if (accounts.size > 1) {
                Text("Account", style = MaterialTheme.typography.bodyMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    accounts.forEach { account ->
                        val accentColor = CategoryColors.getOrElse(account.colorIndex) { CategoryColors.first() }
                        FilterChip(
                            selected    = accountId == account.id,
                            onClick     = { accountId = account.id },
                            label       = { Text(account.name) }
                        )
                    }
                }
            }

            Spacer(Modifier.height(4.dp))

            OutlinedTextField(
                value         = formatDate(timestamp, DatePattern.DAY_MONTH_YEAR, LocalLocale.current.platformLocale),
                onValueChange = {},
                readOnly      = true,
                label         = { Text("Date") },
                trailingIcon  = {
                    IconButton(onClick = { showDatePicker = true }) {
                        Icon(painter = painterResource(R.drawable.calendar), contentDescription = "Pick date")
                    }
                },
                shape         = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showDatePicker = true }
            )

            Spacer(Modifier.height(4.dp))

            Text("Repeat", style = MaterialTheme.typography.bodyMedium)
            RecurrenceChipRow(selected = recurrence, onSelect = { recurrence = it })

            OutlinedTextField(
                value         = note,
                onValueChange = { note = it },
                label         = { Text("Notes (optional)") },
                minLines      = 2,
                shape         = RoundedCornerShape(12.dp),
                maxLines      = 4,
                modifier      = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(8.dp))

            Button(
                onClick = {
                    val amt = when (val result = AmountInput.parse(amount)) {
                        is AmountInput.Result.Valid   -> result.amount
                        is AmountInput.Result.Invalid -> { amountError = result.message; return@Button }
                    }
                    if (title.isBlank()) { titleError = "Description is required"; return@Button }
                    onSave(
                        Transaction(
                            amount     = amt,
                            title      = title.trim(),
                            category   = category.name.lowercase(),
                            type       = type,
                            note       = note.trim(),
                            recurrence = recurrence,
                            timestamp  = timestamp,
                            accountId  = accountId
                        )
                    )
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Text("Add Transaction")
            }
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = localTimestampToDatePickerMillis(timestamp)
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let {
                        timestamp = datePickerMillisToLocalTimestamp(it)
                    }
                    showDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

// ── Transaction Detail / Edit Sheet ──────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TransactionDetailSheet(
    transaction: Transaction,
    accounts: List<Account>,
    currency: String,
    onDismiss: () -> Unit,
    onSave: (Transaction) -> Unit,
    onDelete: (Transaction) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var amount       by remember { mutableStateOf(
        formatAmountForInput(transaction.amount)
    ) }
    var title        by remember { mutableStateOf(transaction.title) }
    var note         by remember { mutableStateOf(transaction.note) }
    var category     by remember { mutableStateOf(Category.fromSlug(transaction.category)) }
    var type         by remember { mutableStateOf(transaction.type) }
    var recurrence   by remember { mutableStateOf(transaction.recurrence) }
    var accountId    by remember { mutableLongStateOf(transaction.accountId) }
    var timestamp    by remember { mutableLongStateOf(transaction.timestamp) }
    var showDatePicker by remember { mutableStateOf(false) }
    var amountError  by remember { mutableStateOf<String?>(null) }
    var titleError   by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest    = onDismiss,
        sheetState          = sheetState,
        contentWindowInsets = { WindowInsets(0) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .imePadding()
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier              = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment     = Alignment.CenterVertically
            ) {
                Text("Edit Transaction", style = MaterialTheme.typography.titleLarge)
                TextButton(onClick = { onDelete(transaction) }) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            }

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                TransactionType.entries.forEachIndexed { i, t ->
                    SegmentedButton(
                        selected = type == t,
                        onClick  = { type = t },
                        shape    = SegmentedButtonDefaults.itemShape(i, TransactionType.entries.size),
                        label    = { Text(t.name.lowercase().replaceFirstChar { it.uppercase() }) }
                    )
                }
            }

            OutlinedTextField(
                value           = amount,
                onValueChange   = { amount = it; amountError = null },
                label           = { Text("Amount") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine      = true,
                isError         = amountError != null,
                supportingText  = amountError?.let { msg -> { Text(msg) } },
                modifier        = Modifier.fillMaxWidth(),
                textStyle       = MaterialTheme.typography.headlineMedium
            )

            OutlinedTextField(
                value           = title,
                onValueChange   = { title = it; titleError = null },
                label           = { Text("Description") },
                singleLine      = true,
                isError         = titleError != null,
                supportingText  = titleError?.let { msg -> { Text(msg) } },
                modifier        = Modifier.fillMaxWidth()
            )

            Text("Category", style = MaterialTheme.typography.labelLarge)
            CategoryChipRow(selected = category, onSelect = { category = it })

            if (accounts.size > 1) {
                Text("Account", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    accounts.forEach { account ->
                        val accentColor = CategoryColors.getOrElse(account.colorIndex) { CategoryColors.first() }
                        FilterChip(
                            selected    = accountId == account.id,
                            onClick     = { accountId = account.id },
                            label       = { Text(account.name) },
                            leadingIcon = {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(accentColor)
                                )
                            }
                        )
                    }
                }
            }

            Text("Repeat", style = MaterialTheme.typography.labelLarge)
            RecurrenceChipRow(selected = recurrence, onSelect = { recurrence = it })

            OutlinedTextField(
                value         = formatDate(timestamp, DatePattern.DAY_MONTH_YEAR, LocalLocale.current.platformLocale),
                onValueChange = {},
                readOnly      = true,
                label         = { Text("Date") },
                trailingIcon  = {
                    IconButton(onClick = { showDatePicker = true }) {
                        Icon(Icons.Default.CalendarToday, contentDescription = "Pick date")
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showDatePicker = true }
            )

            OutlinedTextField(
                value         = note,
                onValueChange = { note = it },
                label         = { Text("Note (optional)") },
                minLines      = 2,
                maxLines      = 4,
                modifier      = Modifier.fillMaxWidth()
            )

            Button(
                onClick = {
                    val amt = when (val result = AmountInput.parse(amount)) {
                        is AmountInput.Result.Valid   -> result.amount
                        is AmountInput.Result.Invalid -> { amountError = result.message; return@Button }
                    }
                    if (title.isBlank()) { titleError = "Description is required"; return@Button }
                    onSave(
                        transaction.copy(
                            amount     = amt,
                            title      = title.trim(),
                            category   = category.name.lowercase(),
                            type       = type,
                            note       = note.trim(),
                            recurrence = recurrence,
                            timestamp  = timestamp,
                            accountId  = accountId
                        )
                    )
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Save Changes")
            }
        }
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = localTimestampToDatePickerMillis(timestamp)
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let {
                        timestamp = datePickerMillisToLocalTimestamp(it)
                    }
                    showDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}

@Composable
private fun RecurrenceChipRow(
    selected: Recurrence,
    onSelect: (Recurrence) -> Unit
) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Recurrence.entries.forEach { option ->
            val isSelected = selected == option
            FilterChip(
                selected = isSelected,
                onClick  = { onSelect(option) },
                label    = { Text(option.label) },
                leadingIcon = if (isSelected) {
                    {
                        Icon(
                            imageVector        = Icons.Default.Check,
                            contentDescription = null,
                            modifier           = Modifier.size(FilterChipDefaults.IconSize)
                        )
                    }
                } else {
                    null
                }
            )
        }
    }
}
