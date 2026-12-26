package com.phi.nance.ui.screens.savings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.phi.nance.domain.model.SavingsContribution
import com.phi.nance.domain.model.SavingsGoal
import com.phi.nance.ui.screens.home.formatCurrency
import com.phi.nance.ui.theme.HandwrittenFont
import com.phi.nance.ui.util.DatePattern
import com.phi.nance.ui.util.formatAmountForInput
import com.phi.nance.ui.util.formatDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun GoalEditorDialog(
    goal: SavingsGoal?,
    currency: String,
    isSaving: Boolean,
    error: String?,
    onDismiss: () -> Unit,
    onClearError: () -> Unit,
    onSave: (name: String, targetAmountText: String, targetDate: Long?) -> Unit
) {
    val key = goal?.id ?: -1L
    var name by rememberSaveable(key) { mutableStateOf(goal?.name ?: "") }
    var targetAmount by rememberSaveable(key) {
        mutableStateOf(goal?.let { formatAmountForInput(it.targetAmount.toDouble()) } ?: "")
    }
    var targetDate by rememberSaveable(key) { mutableStateOf(goal?.targetDate) }
    var showDatePicker by remember { mutableStateOf(false) }

    val locale = LocalLocale.current.platformLocale

    AlertDialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        title = {
            Text(
                text = if (goal == null) "New Savings Goal" else "Edit Savings Goal",
                fontFamily = HandwrittenFont,
                fontSize = 26.sp
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        onClearError()
                    },
                    label = { Text("Goal name") },
                    placeholder = { Text("e.g. New Laptop, Goa Trip") },
                    singleLine = true,
                    enabled = !isSaving,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = targetAmount,
                    onValueChange = {
                        targetAmount = it
                        onClearError()
                    },
                    label = { Text("Target amount ($currency)") },
                    placeholder = { Text("e.g. 50000") },
                    singleLine = true,
                    enabled = !isSaving,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { showDatePicker = true },
                        enabled = !isSaving,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CalendarToday,
                            contentDescription = null,
                            modifier = Modifier.padding(end = 8.dp)
                        )
                        Text(
                            text = targetDate?.let {
                                "Due ${formatDate(it, DatePattern.DAY_MONTH_YEAR, locale)}"
                            } ?: "Target date (optional)",
                            maxLines = 1
                        )
                    }
                    if (targetDate != null) {
                        IconButton(
                            onClick = {
                                targetDate = null
                                onClearError()
                            },
                            enabled = !isSaving
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Clear target date"
                            )
                        }
                    }
                }

                if (error != null) {
                    Text(
                        text = error,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name, targetAmount, targetDate) },
                enabled = !isSaving
            ) {
                Text(if (isSaving) "Saving..." else "Save")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isSaving
            ) {
                Text("Cancel")
            }
        }
    )

    if (showDatePicker) {
        val initialUtcMillis = remember(targetDate) {
            localMillisToUtcDatePickerMillis(targetDate ?: System.currentTimeMillis())
        }
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialUtcMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { selectedUtc ->
                            targetDate = utcDatePickerMillisToLocalEndOfDay(selectedUtc)
                            onClearError()
                        }
                        showDatePicker = false
                    }
                ) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@Composable
internal fun ContributionEditorDialog(
    goalName: String,
    contribution: SavingsContribution?,
    currency: String,
    isSaving: Boolean,
    error: String?,
    onDismiss: () -> Unit,
    onClearError: () -> Unit,
    onSave: (amountText: String, note: String) -> Unit
) {
    val key = contribution?.id ?: -1L
    var amount by rememberSaveable(key) {
        mutableStateOf(contribution?.let { formatAmountForInput(it.amount.toDouble()) } ?: "")
    }
    var note by rememberSaveable(key) { mutableStateOf(contribution?.note ?: "") }

    AlertDialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        title = {
            Text(
                text = if (contribution == null) "Add Contribution" else "Edit Contribution",
                fontFamily = HandwrittenFont,
                fontSize = 26.sp
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Towards $goalName",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = amount,
                    onValueChange = {
                        amount = it
                        onClearError()
                    },
                    label = { Text("Amount ($currency)") },
                    placeholder = { Text("e.g. 5000") },
                    singleLine = true,
                    enabled = !isSaving,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = note,
                    onValueChange = {
                        note = it
                        onClearError()
                    },
                    label = { Text("Note (optional)") },
                    placeholder = { Text("e.g. Monthly bonus, Birthday gift") },
                    singleLine = true,
                    enabled = !isSaving,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.fillMaxWidth()
                )

                if (error != null) {
                    Text(
                        text = error,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(amount, note) },
                enabled = !isSaving
            ) {
                Text(if (isSaving) "Saving..." else "Save")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isSaving
            ) {
                Text("Cancel")
            }
        }
    )
}

@Composable
internal fun DeleteGoalDialog(
    goal: SavingsGoal,
    contributionCount: Int,
    isSaving: Boolean,
    error: String?,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        title = {
            Text(
                text = "Delete savings goal?",
                fontFamily = HandwrittenFont,
                fontSize = 24.sp
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val extra = if (contributionCount > 0) {
                    " and its $contributionCount contribution${if (contributionCount == 1) "" else "s"}"
                } else {
                    ""
                }
                Text(
                    "Delete \"${goal.name}\"$extra? Your regular transactions, accounts, and budgets won't be affected."
                )
                if (error != null) {
                    Text(
                        text = error,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                enabled = !isSaving
            ) {
                Text(
                    text = if (isSaving) "Deleting..." else "Delete",
                    color = MaterialTheme.colorScheme.error
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isSaving
            ) {
                Text("Cancel")
            }
        }
    )
}

@Composable
internal fun DeleteContributionDialog(
    contribution: SavingsContribution,
    currency: String,
    isSaving: Boolean,
    error: String?,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        title = {
            Text(
                text = "Delete contribution?",
                fontFamily = HandwrittenFont,
                fontSize = 24.sp
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Remove this ${formatCurrency(contribution.amount.toDouble(), currency)} contribution? Goal progress will update immediately."
                )
                if (error != null) {
                    Text(
                        text = error,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                enabled = !isSaving
            ) {
                Text(
                    text = if (isSaving) "Deleting..." else "Delete",
                    color = MaterialTheme.colorScheme.error
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isSaving
            ) {
                Text("Cancel")
            }
        }
    )
}
