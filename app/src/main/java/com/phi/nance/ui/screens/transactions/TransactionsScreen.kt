package com.phi.nance.ui.screens.transactions

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumTopAppBar
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.phi.nance.domain.model.Category
import com.phi.nance.domain.model.Money
import com.phi.nance.domain.model.Transaction
import com.phi.nance.domain.model.totalAmount
import com.phi.nance.domain.usecase.DailySpendingCell
import com.phi.nance.domain.usecase.DateRangeFilter
import com.phi.nance.domain.usecase.HeatmapIntensity
import com.phi.nance.domain.usecase.TransactionFilter
import com.phi.nance.domain.usecase.TransactionSortOption
import com.phi.nance.domain.usecase.TransactionTypeFilter
import com.phi.nance.ui.components.EmptyTransactionsState
import com.phi.nance.ui.components.TransactionItem
import com.phi.nance.ui.components.iconRes
import com.phi.nance.ui.theme.Ledger
import com.phi.nance.ui.theme.LedgerTheme
import com.phi.nance.ui.util.DatePattern
import com.phi.nance.ui.util.formatDate
import com.phi.nance.ui.util.formatMoney
import org.koin.androidx.compose.koinViewModel
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionsScreen(
    onBack: (() -> Unit)? = null,
    viewModel: TransactionsViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()
    var pendingTransaction by remember { mutableStateOf<Transaction?>(null) }
    var showFilters by remember { mutableStateOf(true) }
    var showDateRangeDialog by remember { mutableStateOf(false) }

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            MediumTopAppBar(
                title = { Text("Transactions", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    if (onBack != null) {
                        IconButton(onClick = onBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back"
                            )
                        }
                    }
                },
                actions = {
                    TextButton(onClick = { showFilters = !showFilters }) {
                        val badge = uiState.filter.activeFilterCount
                        Text(
                            text = if (badge > 0) "Filters ($badge)" else if (showFilters) "Hide Filters" else "Filters"
                        )
                    }
                },
                colors = TopAppBarDefaults.mediumTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                ),
                scrollBehavior = scrollBehavior
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(innerPadding)
        ) {
            PrimaryTabRow(selectedTabIndex = uiState.selectedTab.ordinal) {
                Tab(
                    selected = uiState.selectedTab == TransactionsTab.LIST,
                    onClick = { viewModel.selectTab(TransactionsTab.LIST) },
                    text = { Text("List") }
                )
                Tab(
                    selected = uiState.selectedTab == TransactionsTab.CALENDAR,
                    onClick = { viewModel.selectTab(TransactionsTab.CALENDAR) },
                    text = { Text("Calendar") }
                )
            }

            SearchAndFilterHeader(
                filter = uiState.filter,
                minAmountInput = uiState.minAmountInput,
                maxAmountInput = uiState.maxAmountInput,
                currency = uiState.currency,
                showFilters = showFilters,
                matchingCount = uiState.transactions.size,
                totalCount = uiState.totalTransactionCount,
                onQueryChange = viewModel::onSearchQueryChange,
                onTypeSelect = viewModel::selectTypeFilter,
                onCategorySelect = viewModel::selectCategoryFilter,
                onDateRangeSelect = { range ->
                    if (range == DateRangeFilter.CUSTOM) {
                        showDateRangeDialog = true
                    } else {
                        viewModel.selectDateRangeFilter(range)
                    }
                },
                onMinAmountChange = viewModel::onMinAmountChange,
                onMaxAmountChange = viewModel::onMaxAmountChange,
                onSortSelect = viewModel::selectSortOption,
                onClearAll = viewModel::clearFilters
            )

            when (uiState.selectedTab) {
                TransactionsTab.LIST -> ListTab(
                    uiState = uiState,
                    onDeleteClick = { pendingTransaction = it },
                    onClearFilters = viewModel::clearFilters
                )
                TransactionsTab.CALENDAR -> CalendarTab(
                    uiState = uiState,
                    viewModel = viewModel,
                    onDeleteClick = { pendingTransaction = it }
                )
            }
        }
    }

    if (showDateRangeDialog) {
        CustomDateRangePickerDialog(
            onDismiss = { showDateRangeDialog = false },
            onConfirm = { startMillis, endMillis ->
                viewModel.setCustomDateRange(startMillis, endMillis)
                showDateRangeDialog = false
            }
        )
    }

    if (pendingTransaction != null) {
        AlertDialog(
            onDismissRequest = { pendingTransaction = null },
            title = { Text("Delete Transaction") },
            text = {
                Text("Are you sure you want to delete \"${pendingTransaction?.title}\"? This cannot be undone.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingTransaction?.let { viewModel.deleteTransaction(it) }
                        pendingTransaction = null
                    }
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingTransaction = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun SearchAndFilterHeader(
    filter: TransactionFilter,
    minAmountInput: String,
    maxAmountInput: String,
    currency: String,
    showFilters: Boolean,
    matchingCount: Int,
    totalCount: Int,
    onQueryChange: (String) -> Unit,
    onTypeSelect: (TransactionTypeFilter) -> Unit,
    onCategorySelect: (Category?) -> Unit,
    onDateRangeSelect: (DateRangeFilter) -> Unit,
    onMinAmountChange: (String) -> Unit,
    onMaxAmountChange: (String) -> Unit,
    onSortSelect: (TransactionSortOption) -> Unit,
    onClearAll: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp, bottom = 4.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedTextField(
            value = filter.query,
            onValueChange = onQueryChange,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            placeholder = { Text("Search by title, note, or category") },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = "Search transactions"
                )
            },
            trailingIcon = {
                if (filter.query.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Clear search"
                        )
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow
            )
        )

        AnimatedVisibility(visible = showFilters) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(TransactionTypeFilter.entries) { typeOption ->
                        FilterChip(
                            selected = filter.type == typeOption,
                            onClick = { onTypeSelect(typeOption) },
                            label = { Text(typeOption.label) }
                        )
                    }
                }

                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(DateRangeFilter.entries) { dateOption ->
                        val labelText = if (
                            dateOption == DateRangeFilter.CUSTOM &&
                            filter.dateRange == DateRangeFilter.CUSTOM &&
                            filter.customStartMillis != null
                        ) {
                            formatCustomRangeLabel(filter.customStartMillis, filter.customEndMillis)
                        } else {
                            dateOption.label
                        }
                        FilterChip(
                            selected = filter.dateRange == dateOption,
                            onClick = { onDateRangeSelect(dateOption) },
                            label = { Text(labelText) },
                            leadingIcon = if (dateOption == DateRangeFilter.CUSTOM) {
                                {
                                    Icon(
                                        imageVector = Icons.Default.DateRange,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            } else null
                        )
                    }
                }

                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        FilterChip(
                            selected = filter.category == null,
                            onClick = { onCategorySelect(null) },
                            label = { Text("All Categories") }
                        )
                    }
                    items(Category.all) { category ->
                        FilterChip(
                            selected = filter.category == category,
                            onClick = { onCategorySelect(category) },
                            label = { Text(category.label) },
                            leadingIcon = {
                                Icon(
                                    painter = painterResource(category.iconRes),
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = minAmountInput,
                        onValueChange = onMinAmountChange,
                        modifier = Modifier.weight(1f),
                        placeholder = { Text("Min ($currency)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        trailingIcon = {
                            if (minAmountInput.isNotEmpty()) {
                                IconButton(onClick = { onMinAmountChange("") }) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Clear minimum amount",
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow
                        )
                    )
                    OutlinedTextField(
                        value = maxAmountInput,
                        onValueChange = onMaxAmountChange,
                        modifier = Modifier.weight(1f),
                        placeholder = { Text("Max ($currency)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        trailingIcon = {
                            if (maxAmountInput.isNotEmpty()) {
                                IconButton(onClick = { onMaxAmountChange("") }) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Clear maximum amount",
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow
                        )
                    )
                }

                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(TransactionSortOption.entries) { sortOption ->
                        FilterChip(
                            selected = filter.sortOption == sortOption,
                            onClick = { onSortSelect(sortOption) },
                            label = { Text(sortOption.label) }
                        )
                    }
                }
            }
        }

        if (filter.hasActiveFilters) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Showing $matchingCount of $totalCount transactions",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                TextButton(onClick = onClearAll) {
                    Text("Clear filters")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CustomDateRangePickerDialog(
    onDismiss: () -> Unit,
    onConfirm: (Long?, Long?) -> Unit
) {
    val pickerState = rememberDateRangePickerState()

    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    onConfirm(pickerState.selectedStartDateMillis, pickerState.selectedEndDateMillis)
                },
                enabled = pickerState.selectedStartDateMillis != null
            ) {
                Text("Apply")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    ) {
        DateRangePicker(
            state = pickerState,
            modifier = Modifier.height(460.dp),
            title = {
                Text(
                    text = "Select date range",
                    modifier = Modifier.padding(start = 24.dp, top = 16.dp)
                )
            }
        )
    }
}

private fun formatCustomRangeLabel(startMillis: Long, endMillis: Long?): String {
    val fmt = SimpleDateFormat("d MMM", Locale.getDefault())
    val startStr = fmt.format(Date(startMillis))
    if (endMillis == null) return startStr
    val endStr = fmt.format(Date(endMillis))
    return if (startStr == endStr) startStr else "$startStr – $endStr"
}

@Composable
private fun ListTab(
    uiState: TransactionsUiState,
    onDeleteClick: (Transaction) -> Unit,
    onClearFilters: () -> Unit
) {
    if (uiState.groupedByDate.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            if (uiState.filter.hasActiveFilters && uiState.totalTransactionCount > 0) {
                Column(
                    modifier = Modifier.padding(horizontal = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(44.dp)
                    )
                    Text(
                        text = "No matching transactions",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Try a different search term or clear your active filters.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(4.dp))
                    OutlinedButton(onClick = onClearFilters) {
                        Text("Clear all filters")
                    }
                }
            } else {
                EmptyTransactionsState()
            }
        }
        return
    }

    val isAmountSort = uiState.filter.sortOption == TransactionSortOption.AMOUNT_HIGH_TO_LOW ||
        uiState.filter.sortOption == TransactionSortOption.AMOUNT_LOW_TO_HIGH

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 120.dp)
    ) {
        if (isAmountSort) {
            items(uiState.transactions, key = { it.id }) { tx ->
                SwipeableTransactionItem(
                    transaction = tx,
                    currency = uiState.currency,
                    onDeleteClick = onDeleteClick
                )
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        } else {
            uiState.groupedByDate.forEach { (date, txs) ->
                item {
                    Text(
                        text = date,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
                items(txs, key = { it.id }) { tx ->
                    SwipeableTransactionItem(
                        transaction = tx,
                        currency = uiState.currency,
                        onDeleteClick = onDeleteClick
                    )
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun CalendarTab(
    uiState: TransactionsUiState,
    viewModel: TransactionsViewModel,
    onDeleteClick: (Transaction) -> Unit
) {
    val daysWithTx = viewModel.getDaysWithTransactions(
        uiState.selectedCalendarYear,
        uiState.selectedCalendarMonth,
        uiState.transactions
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 120.dp)
    ) {
        item {
            LedgerTheme {
                MonthCalendar(
                    year = uiState.selectedCalendarYear,
                    month = uiState.selectedCalendarMonth,
                    selectedDay = uiState.selectedDay,
                    daysWithTransactions = daysWithTx,
                    heatmap = uiState.dailySpendingHeatmap,
                    maxDailyExpense = uiState.maxDailyExpense,
                    currency = uiState.currency,
                    onPrevMonth = viewModel::previousMonth,
                    onNextMonth = viewModel::nextMonth,
                    onDayClick = viewModel::selectDay
                )
            }
        }

        if (uiState.selectedDay != null) {
            item {
                Text(
                    text = "Transactions on ${uiState.selectedDay} ${
                        formatDate(
                            Calendar.getInstance().apply {
                                set(Calendar.MONTH, uiState.selectedCalendarMonth)
                            }.timeInMillis,
                            DatePattern.MONTH
                        )
                    }",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }

            if (uiState.dayTransactions.isEmpty()) {
                item {
                    Text(
                        "No transactions",
                        modifier = Modifier.padding(16.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                items(uiState.dayTransactions, key = { it.id }) { tx ->
                    SwipeableTransactionItem(
                        transaction = tx,
                        currency = uiState.currency,
                        onDeleteClick = onDeleteClick
                    )
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }

                item {
                    HourlyBreakdown(
                        hourlyMap = viewModel.getHourlyBreakdown(uiState.dayTransactions),
                        currency = uiState.currency
                    )
                }
            }
        }
    }
}

private fun heatmapFillColor(
    intensity: HeatmapIntensity,
    dangerColor: Color,
    isDark: Boolean
): Color {
    if (intensity == HeatmapIntensity.NONE) return Color.Transparent
    if (isDark) {
        val darkHeatBase = Color(0xFFE53935)
        return when (intensity) {
            HeatmapIntensity.NONE -> Color.Transparent
            HeatmapIntensity.LOW -> darkHeatBase.copy(alpha = 0.22f)
            HeatmapIntensity.MEDIUM -> darkHeatBase.copy(alpha = 0.42f)
            HeatmapIntensity.HIGH -> darkHeatBase.copy(alpha = 0.65f)
            HeatmapIntensity.MAX -> darkHeatBase.copy(alpha = 0.88f)
        }
    }
    return when (intensity) {
        HeatmapIntensity.NONE -> Color.Transparent
        HeatmapIntensity.LOW -> dangerColor.copy(alpha = 0.14f)
        HeatmapIntensity.MEDIUM -> dangerColor.copy(alpha = 0.28f)
        HeatmapIntensity.HIGH -> dangerColor.copy(alpha = 0.46f)
        HeatmapIntensity.MAX -> dangerColor.copy(alpha = 0.68f)
    }
}

private fun intensityAccessibilityLabel(intensity: HeatmapIntensity): String = when (intensity) {
    HeatmapIntensity.NONE -> "no expenses"
    HeatmapIntensity.LOW -> "low spending"
    HeatmapIntensity.MEDIUM -> "medium spending"
    HeatmapIntensity.HIGH -> "high spending"
    HeatmapIntensity.MAX -> "maximum spending"
}

@Composable
private fun MonthCalendar(
    year: Int,
    month: Int,
    selectedDay: Int?,
    daysWithTransactions: Set<Int>,
    heatmap: Map<Int, DailySpendingCell>,
    maxDailyExpense: Money,
    currency: String,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onDayClick: (Int) -> Unit
) {
    val colors = Ledger.colors
    val cal = Calendar.getInstance().apply {
        set(Calendar.YEAR, year)
        set(Calendar.MONTH, month)
        set(Calendar.DAY_OF_MONTH, 1)
    }
    val monthName = formatDate(cal.timeInMillis, DatePattern.MONTH_YEAR)
    val shortMonthName = formatDate(cal.timeInMillis, DatePattern.MONTH).take(3)
    val firstDayOfWeek = cal.get(Calendar.DAY_OF_WEEK) - 1
    val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    val today = Calendar.getInstance()
    val isCurrentMonth = today.get(Calendar.YEAR) == year && today.get(Calendar.MONTH) == month
    val todayDay = today.get(Calendar.DAY_OF_MONTH)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(colors.sheet)
            .border(1.dp, colors.rule, RoundedCornerShape(16.dp))
            .padding(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onPrevMonth) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Previous month",
                    tint = colors.ink
                )
            }
            Text(
                monthName,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = colors.ink
            )
            IconButton(onClick = onNextMonth) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = "Next month",
                    tint = colors.ink
                )
            }
        }

        Row(modifier = Modifier.fillMaxWidth()) {
            listOf("S", "M", "T", "W", "T", "F", "S").forEach { day ->
                Text(
                    text = day,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.inkMuted
                )
            }
        }

        Spacer(Modifier.height(6.dp))

        val totalCells = firstDayOfWeek + daysInMonth
        val rows = (totalCells + 6) / 7

        for (row in 0 until rows) {
            Row(modifier = Modifier.fillMaxWidth()) {
                for (col in 0..6) {
                    val cellIndex = row * 7 + col
                    val day = cellIndex - firstDayOfWeek + 1
                    if (day < 1 || day > daysInMonth) {
                        Box(modifier = Modifier.weight(1f).aspectRatio(1f))
                    } else {
                        val isSelected = day == selectedDay
                        val isToday = isCurrentMonth && day == todayDay
                        val hasTx = day in daysWithTransactions
                        val cell = heatmap[day]
                        val intensity = cell?.intensity ?: HeatmapIntensity.NONE
                        val isDark = colors.sheet.luminance() < 0.5f
                        val fillColor = heatmapFillColor(intensity, colors.danger, isDark)
                        val effectiveBg = fillColor.compositeOver(colors.sheet)
                        val highContrastLightText =
                            (intensity == HeatmapIntensity.MAX || (isDark && intensity == HeatmapIntensity.HIGH)) &&
                                effectiveBg.luminance() < 0.45f
                        val dayTextColor = when {
                            highContrastLightText -> Color.White
                            isSelected -> colors.accent
                            else -> colors.ink
                        }
                        val indicatorColor = when {
                            highContrastLightText -> Color.White
                            else -> colors.danger
                        }

                        val description = buildString {
                            append("$shortMonthName $day")
                            if (cell != null && cell.total > Money.ZERO) {
                                append(": ${formatMoney(cell.total.toDouble(), currency)}, ")
                                append(intensityAccessibilityLabel(intensity))
                            } else if (hasTx) {
                                append(": no expenses, has activity")
                            } else {
                                append(": no expenses")
                            }
                            if (isToday) append(", today")
                            if (isSelected) append(", selected")
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .padding(2.dp)
                                .semantics { contentDescription = description }
                                .clip(RoundedCornerShape(10.dp))
                                .background(fillColor)
                                .then(
                                    when {
                                        isSelected -> Modifier.border(2.dp, colors.accent, RoundedCornerShape(10.dp))
                                        isToday -> Modifier.border(1.5.dp, colors.ink, RoundedCornerShape(10.dp))
                                        else -> Modifier
                                    }
                                )
                                .clickable { onDayClick(day) },
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = day.toString(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = dayTextColor,
                                    fontWeight = if (isToday || isSelected || intensity == HeatmapIntensity.MAX) {
                                        FontWeight.Bold
                                    } else {
                                        FontWeight.Normal
                                    }
                                )
                                // Non-colour cue: subtle width-scaled bar reflects spending intensity level (1..4).
                                // Preserve a neutral dot on income-only dates without affecting spending intensity.
                                if (intensity != HeatmapIntensity.NONE) {
                                    val barWidth = (intensity.level * 5).dp
                                    Box(
                                        modifier = Modifier
                                            .size(width = barWidth, height = 2.dp)
                                            .clip(RoundedCornerShape(1.dp))
                                            .background(indicatorColor)
                                    )
                                } else if (hasTx) {
                                    Box(
                                        modifier = Modifier
                                            .size(4.dp)
                                            .clip(CircleShape)
                                            .background(colors.inkMuted)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        HorizontalDivider(color = colors.rule)
        Spacer(Modifier.height(8.dp))

        HeatmapLegend(
            maxDailyExpense = maxDailyExpense,
            currency = currency
        )
    }
}

@Composable
private fun HeatmapLegend(
    maxDailyExpense: Money,
    currency: String
) {
    val colors = Ledger.colors
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Daily spending",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = colors.inkMuted
            )
            if (maxDailyExpense > Money.ZERO) {
                Text(
                    text = "Peak: ${formatMoney(maxDailyExpense.toDouble(), currency)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.inkMuted
                )
            }
        }
        val isDark = colors.sheet.luminance() < 0.5f
        val swatchBorderColor = if (isDark) colors.inkMuted.copy(alpha = 0.45f) else colors.rule
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            HeatmapIntensity.entries.forEach { level ->
                val fill = heatmapFillColor(level, colors.danger, isDark)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(fill)
                            .border(1.dp, swatchBorderColor, RoundedCornerShape(4.dp))
                    )
                    Text(
                        text = level.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.inkMuted
                    )
                }
            }
        }
    }
}

@Composable
private fun HourlyBreakdown(
    hourlyMap: Map<Int, List<Transaction>>,
    currency: String
) {
    if (hourlyMap.isEmpty()) return

    Column(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            "Hourly Breakdown",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold
        )
        hourlyMap.entries.sortedBy { it.key }.forEach { (hour, txs) ->
            val total = txs.totalAmount()
            val label = formatDate(
                Calendar.getInstance().apply { set(Calendar.HOUR_OF_DAY, hour) }.timeInMillis,
                DatePattern.HOUR
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(label, style = MaterialTheme.typography.bodyMedium)
                Text(
                    "${txs.size} tx · ${formatMoney(total, currency)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeableTransactionItem(
    transaction: Transaction,
    currency: String,
    onDeleteClick: (Transaction) -> Unit
) {
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            if (value == SwipeToDismissBoxValue.EndToStart) {
                onDeleteClick(transaction)
            }
            false
        }
    )

    SwipeToDismissBox(
        state = dismissState,
        enableDismissFromStartToEnd = false,
        backgroundContent = {
            val isSwipedLeft = dismissState.targetValue == SwipeToDismissBoxValue.EndToStart
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        if (isSwipedLeft) Color(0xFFB71C1C)
                        else Color(0xFFEF9A9A).copy(alpha = 0.55f)
                    ),
                contentAlignment = Alignment.CenterEnd
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Delete",
                    tint = Color.White,
                    modifier = Modifier.padding(end = 20.dp)
                )
            }
        }
    ) {
        TransactionItem(
            transaction = transaction,
            currency = currency,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
        )
    }
}
