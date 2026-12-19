package com.phi.nance.ui.screens.bills

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size

import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.phi.nance.R
import com.phi.nance.domain.model.BillCategory
import com.phi.nance.domain.model.RecurringBill
import com.phi.nance.domain.model.Recurrence
import com.phi.nance.ui.theme.PhiBlue
import com.phi.nance.ui.theme.PhiBlueAccent
import com.phi.nance.ui.theme.PhiShimmer
import com.phi.nance.ui.theme.GlassElevation
import com.phi.nance.ui.theme.LiquidGlassCard
import com.phi.nance.ui.theme.LiquidGlassSpec
import com.phi.nance.ui.theme.LiquidGlassStyles
import com.phi.nance.ui.theme.SemanticColors
import com.phi.nance.ui.theme.Spacing
import org.koin.androidx.compose.koinViewModel
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BillsScreen(
    onNavigateBack: () -> Unit = {},
    viewModel: BillsViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle(initialValue = BillsUiState())
    var name by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(BillCategory.OTHER) }
    var selectedRecurrence by remember { mutableStateOf(Recurrence.MONTHLY) }
    var dueDay by remember { mutableStateOf(Calendar.getInstance().get(Calendar.DAY_OF_MONTH)) }
    var selectedAccountId by remember { mutableStateOf(0L) }
    var reminderDays by remember { mutableStateOf(3) }
    var notes by remember { mutableStateOf("") }
    var amountError by remember { mutableStateOf<String?>(null) }
    var nameError by remember { mutableStateOf<String?>(null) }
    
    val screenAlpha = remember { Animatable(0f) }
    LaunchedEffect(Unit) { screenAlpha.animateTo(1f, tween(350)) }
    
    // Reset form when sheet opens/closes
    LaunchedEffect(uiState.showAddSheet) {
        if (uiState.showAddSheet) {
            if (uiState.editingBill != null) {
                val bill = uiState.editingBill!!
                name = bill.name
                amount = bill.amount.toString()
                selectedCategory = bill.category
                selectedRecurrence = bill.recurrence
                val cal = Calendar.getInstance()
                cal.timeInMillis = bill.nextDueDate
                dueDay = cal.get(Calendar.DAY_OF_MONTH)
                selectedAccountId = bill.accountId
                reminderDays = bill.reminderDaysBefore
                notes = bill.notes
            } else {
                name = ""
                amount = ""
                selectedCategory = BillCategory.OTHER
                selectedRecurrence = Recurrence.MONTHLY
                dueDay = Calendar.getInstance().get(Calendar.DAY_OF_MONTH)
                selectedAccountId = 0L
                reminderDays = 3
                notes = ""
            }
            amountError = null
            nameError = null
        }
    }
    
    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = screenAlpha.value }
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top App Bar
            TopAppBar(
                title = { Text("Bills & Subscriptions", style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "Back",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                },
                actions = {
                    IconButton(onClick = viewModel::showAddBillSheet) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Add Bill",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
            
            // Bills List
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                if (uiState.bills.isEmpty()) {
                    // Empty state
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Box(
                                modifier = Modifier.size(120.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer)
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.calendar),
                                    contentDescription = "No bills",
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(64.dp).align(Alignment.Center)
                                )
                            }
                            Text("No Bills Yet", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurface)
                            Text("Add your recurring bills and subscriptions\nto never miss a payment", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                        }
                    }
                } else {
                    // Summary cards
                    val totalMonthly = uiState.bills.filter { it.recurrence == Recurrence.MONTHLY && it.isActive }.sumOf { it.amount }
                    val totalWeekly = uiState.bills.filter { it.recurrence == Recurrence.WEEKLY && it.isActive }.sumOf { it.amount }
                    val overdueCount = uiState.bills.count { it.isOverdue() }
                    val dueSoonCount = uiState.bills.count { it.needsReminder() && !it.isOverdue() }
                    
                    Column(modifier = Modifier.fillMaxWidth()) {
                        // Summary row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            SummaryCard("Monthly", formatAmount(totalMonthly), PhiBlue, "📅")
                            SummaryCard("Weekly", formatAmount(totalWeekly), MaterialTheme.colorScheme.tertiary, "📅")
                            if (overdueCount > 0) {
                                SummaryCard("Overdue", overdueCount.toString(), MaterialTheme.colorScheme.error, "⚠️")
                            }
                            if (dueSoonCount > 0) {
                                SummaryCard("Due Soon", dueSoonCount.toString(), MaterialTheme.colorScheme.tertiary, "⏰")
                            }
                        }
                        
                        Spacer(Modifier.height(16.dp))
                        
                        // Bills list
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            contentPadding = PaddingValues(bottom = 160.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(uiState.bills) { bill ->
                                BillCard(
                                    bill = bill,
                                    onEdit = { viewModel.showEditBillSheet(bill) },
                                    onDelete = { viewModel.deleteBill(bill.id) },
                                    onMarkPaid = { viewModel.markBillPaid(bill.id) }
                                )
                            }
                        }
                    }
                }
            }
        }
        
        // Floating Action Button
        FloatingActionButton(
            onClick = viewModel::showAddBillSheet,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 16.dp, bottom = 92.dp),
            containerColor = PhiBlueAccent
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = "Add Bill",
                tint = Color.White
            )
        }
        
        // Add/Edit Bill Sheet
        if (uiState.showAddSheet) {
            BillEditSheet(
                isEditing = uiState.editingBill != null,
                name = name, onNameChange = { name = it; nameError = null },
                amount = amount, onAmountChange = { amount = it; amountError = null },
                selectedCategory = selectedCategory, onCategoryChange = { selectedCategory = it },
                selectedRecurrence = selectedRecurrence, onRecurrenceChange = { selectedRecurrence = it },
                dueDay = dueDay, onDueDayChange = { dueDay = it },
                selectedAccountId = selectedAccountId, onAccountChange = { selectedAccountId = it },
                reminderDays = reminderDays, onReminderChange = { reminderDays = it },
                notes = notes, onNotesChange = { notes = it },
                nameError = nameError, amountError = amountError,
                onSave = {
                    if (name.isBlank()) { nameError = "Enter bill name"; return@BillEditSheet }
                    if (amount.isBlank() || amount.toDoubleOrNull() == null || amount.toDouble() <= 0) { amountError = "Enter valid amount"; return@BillEditSheet }
                    
                    val cal = Calendar.getInstance()
                    cal.set(Calendar.DAY_OF_MONTH, dueDay)
                    cal.set(Calendar.HOUR_OF_DAY, 9)
                    cal.set(Calendar.MINUTE, 0)
                    cal.set(Calendar.SECOND, 0)
                    cal.set(Calendar.MILLISECOND, 0)
                    
                    // If the day has passed this month, set to next month
                    val now = Calendar.getInstance()
                    if (cal.before(now)) {
                        cal.add(Calendar.MONTH, 1)
                    }
                    
                    val bill = RecurringBill(
                        id = uiState.editingBill?.id ?: 0L,
                        name = name.trim(),
                        amount = amount.toDouble(),
                        category = selectedCategory,
                        recurrence = selectedRecurrence,
                        nextDueDate = cal.timeInMillis,
                        dayOfMonth = dueDay,
                        accountId = selectedAccountId,
                        reminderDaysBefore = reminderDays,
                        notes = notes,
                        isActive = true
                    )
                    viewModel.saveBill(bill)
                },
                onDismiss = viewModel::dismissSheet
            )
        }
    }
}

@Composable
fun BillCard(
    bill: RecurringBill,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onMarkPaid: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isOverdue = bill.isOverdue()
    val daysLeft = bill.daysUntilDue()
    
    val glassSpec = when {
        isOverdue -> LiquidGlassStyles.elevated.copy(
            tintColor = SemanticColors.error
        )
        daysLeft <= 3 -> LiquidGlassStyles.elevated.copy(
            tintColor = MaterialTheme.colorScheme.tertiary
        )
        else -> LiquidGlassStyles.card
    }
    
    val textColor = when {
        isOverdue -> MaterialTheme.colorScheme.onErrorContainer
        daysLeft <= 3 -> MaterialTheme.colorScheme.onTertiaryContainer
        else -> MaterialTheme.colorScheme.onSurface
    }
    
    LiquidGlassCard(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(),
        spec = glassSpec,
    ) {
        Column(modifier = Modifier.padding(Spacing.md)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(bill.category.icon, style = MaterialTheme.typography.titleLarge)
                        Spacer(Modifier.width(8.dp))
                        Text(bill.name, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = textColor)
                    }
                    Spacer(Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(bill.recurrence.displayName, style = MaterialTheme.typography.labelSmall, color = textColor.copy(alpha = 0.7f))
                        Spacer(Modifier.width(8.dp))
                        Text("Day ${bill.dayOfMonth}", style = MaterialTheme.typography.labelSmall, color = textColor.copy(alpha = 0.7f))
                        if (bill.reminderDaysBefore > 0) {
                            Spacer(Modifier.width(8.dp))
                            Text("Remind ${bill.reminderDaysBefore}d before", style = MaterialTheme.typography.labelSmall, color = textColor.copy(alpha = 0.7f))
                        }
                    }
                }
                
                Column(horizontalAlignment = Alignment.End) {
                    Text("₹${formatAmount(bill.amount)}", style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold), color = textColor)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        if (isOverdue) "OVERDUE ${-daysLeft}d" else "Due in $daysLeft days",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                        color = if (isOverdue) MaterialTheme.colorScheme.error else textColor
                    )
                }
            }
            
            Spacer(Modifier.height(12.dp))
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TextButton(
                    onClick = onEdit,
                    modifier = Modifier.weight(1f)
                ) { Text("Edit", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)) }
                
                if (isOverdue || daysLeft <= 7) {
                    Button(
                        onClick = onMarkPaid,
                        modifier = Modifier.weight(1f),
                        colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                            containerColor = if (isOverdue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.tertiary
                        )
                    ) { Text(if (isOverdue) "Mark Paid" else "Pay Now", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = Color.White) }
                }
                
                TextButton(
                    onClick = onDelete,
                    modifier = Modifier.weight(1f)
                ) { Text("Delete", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)) }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BillEditSheet(
    isEditing: Boolean,
    name: String, onNameChange: (String) -> Unit,
    amount: String, onAmountChange: (String) -> Unit,
    selectedCategory: BillCategory, onCategoryChange: (BillCategory) -> Unit,
    selectedRecurrence: Recurrence, onRecurrenceChange: (Recurrence) -> Unit,
    dueDay: Int, onDueDayChange: (Int) -> Unit,
    selectedAccountId: Long, onAccountChange: (Long) -> Unit,
    reminderDays: Int, onReminderChange: (Int) -> Unit,
    notes: String, onNotesChange: (String) -> Unit,
    nameError: String?, amountError: String?,
    onSave: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = androidx.compose.material3.rememberModalBottomSheetState(skipPartiallyExpanded = true)
    
    androidx.compose.material3.ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        contentWindowInsets = { androidx.compose.foundation.layout.WindowInsets(0) }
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
            Text(if (isEditing) "Edit Bill" else "Add Bill", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(bottom = 4.dp).fillMaxWidth())
            
            Spacer(Modifier.height(4.dp))
            
            OutlinedTextField(
                value = name,
                onValueChange = onNameChange,
                label = { Text("Bill Name") },
                placeholder = { Text("e.g. Rent, Netflix, Phone Bill") },
                singleLine = true,
                isError = nameError != null,
                shape = RoundedCornerShape(12.dp),
                supportingText = nameError?.let { { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error) } },
                modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words)
            )
            
            OutlinedTextField(
                value = amount,
                onValueChange = onAmountChange,
                label = { Text("Amount") },
                placeholder = { Text("0.00") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                isError = amountError != null,
                shape = RoundedCornerShape(12.dp),
                supportingText = amountError?.let { { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error) } },
                modifier = Modifier.fillMaxWidth()
            )
            
            Spacer(Modifier.height(8.dp))
            
            Text("Category", style = MaterialTheme.typography.bodyMedium)
            androidx.compose.foundation.lazy.LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(BillCategory.entries.toList()) { cat ->
                    val selected = selectedCategory == cat
                    FilterChip(
                        selected = selected,
                        onClick = { onCategoryChange(cat) },
                        label = { Text("${cat.icon} ${cat.displayName}") },
                        modifier = Modifier.height(40.dp)
                    )
                }
            }
            
            Spacer(Modifier.height(8.dp))
            
            Text("Recurrence", style = MaterialTheme.typography.bodyMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Recurrence.entries.toList().forEach { rec ->
                    val selected = selectedRecurrence == rec
                    FilterChip(
                        selected = selected,
                        onClick = { onRecurrenceChange(rec) },
                        label = { Text(rec.displayName) },
                        modifier = Modifier.height(40.dp)
                    )
                }
            }
            
            Spacer(Modifier.height(8.dp))
            
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                OutlinedTextField(
                    value = dueDay.toString(),
                    onValueChange = { it.toIntOrNull()?.let { onDueDayChange(it.coerceIn(1, 31)) } },
                    label = { Text("Day of Month") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth().weight(1f)
                )
                
                OutlinedTextField(
                    value = reminderDays.toString(),
                    onValueChange = { it.toIntOrNull()?.let { onReminderChange(it.coerceIn(0, 14)) } },
                    label = { Text("Remind (days before)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth().weight(1f)
                )
            }
            
            Spacer(Modifier.height(8.dp))
            
            OutlinedTextField(
                value = notes,
                onValueChange = onNotesChange,
                label = { Text("Notes (optional)") },
                placeholder = { Text("e.g. Auto-pay enabled, shared with roommate") },
                modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)
            )
            
            Spacer(Modifier.height(16.dp))
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Cancel", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                }
                
                Button(
                    onClick = onSave,
                    modifier = Modifier.weight(1f),
                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = PhiBlueAccent)
                ) {
                    Text(if (isEditing) "Save Changes" else "Add Bill", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, color = Color.White))
                }
            }
        }
    }
}

private fun formatAmount(value: Double): String {
    return if (value % 1.0 == 0.0) value.toLong().toString() else "%.2f".format(value)
}

@Composable
private fun SummaryCard(label: String, amount: String, color: Color, prefix: String) {
    LiquidGlassCard(
        modifier = Modifier.fillMaxWidth(),
        spec = LiquidGlassStyles.card.copy(tintColor = color),
    ) {
        Column(
            modifier = Modifier.padding(Spacing.md),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = color)
            Spacer(Modifier.height(4.dp))
            Text("$prefix$amount", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = color)
        }
    }
}