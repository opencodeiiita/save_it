package com.phi.nance.ui.screens.home

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumTopAppBar
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.phi.nance.R
import com.phi.nance.domain.model.Account
import com.phi.nance.domain.model.Category
import com.phi.nance.domain.model.Recurrence
import com.phi.nance.domain.model.Transaction
import com.phi.nance.domain.model.TransactionType
import com.phi.nance.ui.components.CategoryChipRow
import com.phi.nance.ui.components.EmptyTransactionsState
import com.phi.nance.ui.components.QuickEntryBar
import com.phi.nance.ui.theme.CategoryColors
import com.phi.nance.ui.theme.ExpenseRed
import com.phi.nance.ui.theme.ExpenseRedBg
import com.phi.nance.ui.theme.ExpenseRedBgDark
import com.phi.nance.ui.theme.ExpenseRedDark
import com.phi.nance.ui.theme.IncomeGreen
import com.phi.nance.ui.theme.IncomeGreenBg
import com.phi.nance.ui.theme.IncomeGreenBgDark
import com.phi.nance.ui.theme.IncomeGreenDark
import com.phi.nance.ui.theme.LedgerCobalt
import com.phi.nance.ui.theme.LedgerNavy
import com.phi.nance.ui.theme.LedgerNavyInset
import org.koin.androidx.compose.koinViewModel
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs

private val accountEmojis = listOf("💳", "🏦", "💰", "💵", "🏧", "🪙", "💎", "👜", "🎒", "🏠")

private enum class PeriodTab(val label: String) {
    TODAY("Today"),
    MONTH("Month"),
    YEAR("Year")
}

private fun formatMoney(amount: Double, currency: String): String {
    val absAmt = abs(amount)
    val rounded = if (absAmt % 1.0 == 0.0) absAmt.toLong().toString() else "%.2f".format(Locale.US, absAmt)
    return if (currency.equals("INR", ignoreCase = true)) {
        val formatter = NumberFormat.getIntegerInstance(Locale("en", "IN"))
        val num = if (absAmt % 1.0 == 0.0) {
            formatter.format(absAmt.toLong())
        } else {
            "${formatter.format(absAmt.toLong())}.${"%.2f".format(Locale.US, absAmt).substringAfter('.')}"
        }
        "₹$num"
    } else {
        "$currency $rounded"
    }
}
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun HomeScreen(
    onNavigateToSettings: () -> Unit = {},
    onNavigateToTransactions: () -> Unit = {},
    viewModel: HomeViewModel = koinViewModel()
){
    val uiState        by viewModel.uiState.collectAsStateWithLifecycle()
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()
    val screenAlpha    = remember { Animatable(0f) }

    var selectedPeriod by rememberSaveable { mutableStateOf(PeriodTab.MONTH) }
    var showAddAccount by rememberSaveable { mutableStateOf(false) }
    var txToDelete     by remember { mutableStateOf<Transaction?>(null) }
    var txToEdit       by remember { mutableStateOf<Transaction?>(null) }
    var showAddSheet   by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) { screenAlpha.animateTo(1f, tween(300)) }

    val allTransactions: List<Transaction> = remember(uiState.transactionsByDate) {
        uiState.transactionsByDate.flatMap { it.second }
    }

    val topCategory: String = remember(allTransactions) {
        allTransactions
            .filter { it.type == TransactionType.EXPENSE }
            .groupBy { it.category }
            .maxByOrNull { (_, list) -> list.sumOf { it.amount } }
            ?.key
            ?.replaceFirstChar { it.uppercase() }
            ?: "None"
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .graphicsLayer { alpha = screenAlpha.value }
            .imePadding()
    ) {
        Scaffold(
            modifier            = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
            containerColor      = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                MediumTopAppBar(
                    title = {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            val dateAlpha = 1f - (scrollBehavior.state.collapsedFraction * 2f).coerceIn(0f, 1f)
                            Text(
                                text     = SimpleDateFormat("EEEE, d MMM", LocalLocale.current.platformLocale).format(Date()),
                                style    = MaterialTheme.typography.labelLarge,
                                color    = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.graphicsLayer { alpha = dateAlpha }
                            )
                            Text(
                                text  = "save_it.",
                                style = MaterialTheme.typography.headlineLarge.copy(
                                    fontWeight    = FontWeight.Bold,
                                    letterSpacing = (-0.5).sp
                                ),
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    },
                    actions = {
                        IconButton(onClick = onNavigateToSettings) {
                            Icon(
                                painter            = painterResource(R.drawable.settings),
                                contentDescription = "Settings",
                                tint               = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor         = Color.Transparent,
                        scrolledContainerColor = MaterialTheme.colorScheme.background.copy(alpha = 0.96f)
                    ),
                    scrollBehavior = scrollBehavior
                )
            }
        ) { innerPadding ->
            LazyColumn(
                modifier       = Modifier
                    .fillMaxSize()
                    .padding(top = innerPadding.calculateTopPadding()),
                contentPadding = PaddingValues(top = 4.dp, bottom = 104.dp)
            ) {
                // 1. Account Filter Chips
                item {
                    AccountChipsRow(
                        accounts          = uiState.accounts,
                        selectedAccountId = uiState.selectedAccountId,
                        onAccountSelected = viewModel::selectAccount,
                        onAddAccount      = { showAddAccount = true }
                    )
                    Spacer(Modifier.height(14.dp))
                }

                // 2. Tactical Ledger Board Hero Card
                item {
                    Text(
                        text     = "The Tactical Ledger Board",
                        style    = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color    = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                    )
                    Spacer(Modifier.height(6.dp))

                    val (expenses, income, cap) = when (selectedPeriod) {
                        PeriodTab.TODAY -> Triple(uiState.dailyExpenses, uiState.dailyIncome, uiState.preferences.dailyCap)
                        PeriodTab.MONTH -> Triple(uiState.monthlyExpenses, uiState.monthlyIncome, uiState.preferences.monthlyCap)
                        PeriodTab.YEAR  -> Triple(uiState.yearlyExpenses, uiState.yearlyIncome, uiState.preferences.yearlyCap)
                    }

                    TacticalLedgerCard(
                        selectedPeriod = selectedPeriod,
                        onPeriodSelect = { selectedPeriod = it },
                        expenses       = expenses,
                        income         = income,
                        cap            = cap,
                        currency       = uiState.preferences.currency,
                        modifier       = Modifier.padding(horizontal = 16.dp)
                    )
                    Spacer(Modifier.height(12.dp))
                }

                // 3. Utility Shortcuts Row (History / Insights / Friends)
                item {
                    UtilityShortcutsRow(
                        txCount     = allTransactions.size,
                        topCategory = topCategory,
                        netOwed     = uiState.totalOwedToMe - uiState.totalIOwe,
                        currency    = uiState.preferences.currency,
                        modifier    = Modifier.padding(horizontal = 16.dp)
                    )
                    Spacer(Modifier.height(12.dp))
                }

                // 4. 7-Day Spending Activity Pulse
                item {
                    WeeklyActivityCard(
                        transactions = allTransactions,
                        currency     = uiState.preferences.currency,
                        modifier     = Modifier.padding(horizontal = 16.dp)
                    )
                    Spacer(Modifier.height(18.dp))
                }

                // 5. Recent Transactions Section
                item {
                    Text(
                        text     = "Recent Transactions",
                        style    = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color    = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    Spacer(Modifier.height(6.dp))
                }

                if (!uiState.isLoading && uiState.transactionsByDate.isEmpty()) {
                    item { EmptyTransactionsState() }
                } else if (!uiState.isLoading) {
                    uiState.transactionsByDate.forEach { (dateLabel, transactions) ->
                        val dayNet = transactions.sumOf { tx ->
                            if (tx.type == TransactionType.INCOME) tx.amount else -tx.amount
                        }
                        item(key = "header_$dateLabel") {
                            Row(
                                modifier              = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment     = Alignment.CenterVertically
                            ) {
                                Text(
                                    text  = dateLabel,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                val netPrefix = if (dayNet >= 0) "+" else "−"
                                Text(
                                    text  = "Net $netPrefix${formatMoney(dayNet, uiState.preferences.currency)}",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        items(
                            items = transactions,
                            key   = { tx -> tx.id }
                        ) { tx ->
                            val dismissState = rememberSwipeToDismissBoxState(
                                confirmValueChange = { value ->
                                    if (value == SwipeToDismissBoxValue.EndToStart) {
                                        txToDelete = tx
                                    }
                                    false
                                }
                            )
                            SwipeToDismissBox(
                                state                       = dismissState,
                                modifier                    = Modifier.animateItem(
                                    fadeInSpec    = tween(260),
                                    fadeOutSpec   = tween(150),
                                    placementSpec = spring(stiffness = Spring.StiffnessMediumLow)
                                ),
                                enableDismissFromStartToEnd = false,
                                backgroundContent = {
                                    val isActive = dismissState.targetValue == SwipeToDismissBoxValue.EndToStart
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(horizontal = 16.dp, vertical = 4.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(
                                                if (isActive) ExpenseRed
                                                else ExpenseRed.copy(alpha = 0.25f)
                                            ),
                                        contentAlignment = Alignment.CenterEnd
                                    ) {
                                        Icon(
                                            imageVector        = Icons.Default.Delete,
                                            contentDescription = "Delete",
                                            tint               = Color.White,
                                            modifier           = Modifier.padding(end = 20.dp)
                                        )
                                    }
                                }
                            ) {
                                LedgerTransactionRow(
                                    transaction = tx,
                                    currency    = uiState.preferences.currency,
                                    onClick     = { txToEdit = tx },
                                    modifier    = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Theme-aware bottom Quick Entry Bar
        val bg = MaterialTheme.colorScheme.background
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(bg.copy(alpha = 0f), bg.copy(alpha = 0.92f), bg)
                    )
                )
                .navigationBarsPadding()
                .padding(start = 16.dp, end = 16.dp, bottom = 14.dp, top = 28.dp),
            contentAlignment = Alignment.BottomCenter
        ) {
            QuickEntryBar(
                value             = uiState.quickEntryText,
                onValueChange     = viewModel::onQuickEntryChange,
                onSubmit          = viewModel::submitQuickEntry,
                error             = uiState.quickEntryError,
                accounts          = uiState.accounts,
                selectedAccountId = uiState.quickEntryAccountId,
                onAccountSelected = viewModel::setQuickEntryAccount,
                onAddTransaction  = { showAddSheet = true },
                modifier          = Modifier.fillMaxWidth()
            )
        }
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

    if (txToDelete != null) {
        AlertDialog(
            onDismissRequest = { txToDelete = null },
            title            = { Text("Delete Transaction") },
            text             = { Text("Delete \"${txToDelete?.title}\"? This cannot be undone.") },
            confirmButton = {
                TextButton(onClick = {
                    txToDelete?.let { viewModel.deleteTransaction(it) }
                    txToDelete = null
                }) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { txToDelete = null }) { Text("Cancel") }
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
}

// ── 1. Account Chips Row ──────────────────────────────────────────────────────

@Composable
private fun AccountChipsRow(
    accounts: List<Account>,
    selectedAccountId: Long,
    onAccountSelected: (Long) -> Unit,
    onAddAccount: () -> Unit
) {
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding        = PaddingValues(horizontal = 16.dp)
    ) {
        item {
            LedgerChip(
                label     = "All Accounts",
                selected  = selectedAccountId == 0L,
                showCheck = true,
                onClick   = { onAccountSelected(0L) }
            )
        }
        items(accounts, key = { it.id }) { account ->
            LedgerChip(
                label     = account.name,
                selected  = selectedAccountId == account.id,
                showCheck = false,
                onClick   = { onAccountSelected(account.id) }
            )
        }
        item {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
                        shape = RoundedCornerShape(50)
                    )
                    .clickable(onClick = onAddAccount)
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Text(
                    text  = "+ Add",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun LedgerChip(
    label: String,
    selected: Boolean,
    showCheck: Boolean,
    onClick: () -> Unit
) {
    val bgColor by animateColorAsState(
        targetValue = if (selected) LedgerNavy else MaterialTheme.colorScheme.surfaceVariant,
        label       = "chip_bg"
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
        label       = "chip_fg"
    )
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(bgColor)
            .border(
                width = 1.dp,
                color = if (selected) LedgerNavy else MaterialTheme.colorScheme.outline,
                shape = RoundedCornerShape(50)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment     = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (selected && showCheck) {
            Icon(
                imageVector        = Icons.Default.Check,
                contentDescription = null,
                tint               = contentColor,
                modifier           = Modifier.size(14.dp)
            )
        }
        Text(
            text  = label,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
            color = contentColor
        )
    }
}

// ── 2. Tactical Ledger Board Hero Card ────────────────────────────────────────

@Composable
private fun TacticalLedgerCard(
    selectedPeriod: PeriodTab,
    onPeriodSelect: (PeriodTab) -> Unit,
    expenses: Double,
    income: Double,
    cap: Double,
    currency: String,
    modifier: Modifier = Modifier
) {
    val net        = income - expenses
    val safeCap    = cap.coerceAtLeast(1.0)
    val spentRatio = (expenses / safeCap).toFloat().coerceIn(0f, 1f)
    val remaining  = (cap - expenses).coerceAtLeast(0.0)
    val spentPct   = ((expenses / safeCap) * 100).toInt().coerceAtMost(999)

    val cal          = remember { Calendar.getInstance() }
    val dayOfMonth   = cal.get(Calendar.DAY_OF_MONTH)
    val daysInMonth  = cal.getActualMaximum(Calendar.DAY_OF_MONTH).coerceAtLeast(1)
    val daysLeft     = (daysInMonth - dayOfMonth + 1).coerceAtLeast(1)
    val paceFraction = (dayOfMonth.toFloat() / daysInMonth.toFloat()).coerceIn(0.05f, 0.95f)
    val perDayLeft   = if (cap > 0) remaining / daysLeft else 0.0

    val periodLabel = when (selectedPeriod) {
        PeriodTab.TODAY -> "Total Spent today"
        PeriodTab.MONTH -> "Total Spent this month"
        PeriodTab.YEAR  -> "Total Spent this year"
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(LedgerNavy)
            .border(1.dp, Color(0xFF243B5C), RoundedCornerShape(20.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Segmented Period Selector
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(LedgerNavyInset)
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            PeriodTab.entries.forEach { tab ->
                val isSelected = selectedPeriod == tab
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(9.dp))
                        .background(if (isSelected) Color(0xFFE2E8F0) else Color.Transparent)
                        .clickable { onPeriodSelect(tab) }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text  = tab.label,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                        ),
                        color = if (isSelected) LedgerNavy else Color(0xFFB6C6DB)
                    )
                }
            }
        }

        // Main Big Figure
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text  = formatMoney(expenses, currency),
                style = MaterialTheme.typography.displaySmall.copy(
                    fontWeight          = FontWeight.Bold,
                    fontFeatureSettings = "tnum",
                    letterSpacing       = (-0.5).sp
                ),
                color = Color.White
            )
            Text(
                text  = periodLabel,
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFF9FB0C7)
            )
        }

        // Trio Insets: Inflow | Outflow | Net
        Row(
            modifier              = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            HeroMetricTile(
                title      = "Inflow",
                value      = "+${formatMoney(income, currency)}",
                subtitle   = "Income",
                valueColor = Color(0xFF4ADE80),
                modifier   = Modifier.weight(1f)
            )
            HeroMetricTile(
                title      = "Outflow",
                value      = "−${formatMoney(expenses, currency)}",
                subtitle   = "Expenses",
                valueColor = Color(0xFFF87171),
                modifier   = Modifier.weight(1f)
            )
            HeroMetricTile(
                title      = "Net",
                value      = "${if (net >= 0) "+" else "−"}${formatMoney(net, currency)}",
                subtitle   = "Balance",
                valueColor = Color.White,
                modifier   = Modifier.weight(1f)
            )
        }

        // Smart Budget Gauge + Pace Marker
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier              = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text  = "Smart Budget Gauge",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = Color.White
                )
                Text(
                    text  = if (selectedPeriod == PeriodTab.MONTH) "Pace Marker" else "Limit",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF9FB0C7)
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color(0xFF24344D))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(spentRatio)
                        .clip(RoundedCornerShape(50))
                        .background(
                            when {
                                spentPct >= 100 -> Color(0xFFF87171)
                                spentPct >= 80  -> Color(0xFFFBBF24)
                                else            -> Color(0xFFCBD5E1)
                            }
                        )
                )
                if (selectedPeriod == PeriodTab.MONTH && cap > 0) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val x = size.width * paceFraction
                        drawLine(
                            color       = Color(0xFF4ADE80),
                            start       = Offset(x, 0f),
                            end         = Offset(x, size.height),
                            strokeWidth = 4f
                        )
                    }
                }
            }

            Row(
                modifier              = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text  = if (cap > 0) "$spentPct% Spent · ${formatMoney(remaining, currency)} left"
                            else "No budget limit set",
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    color = Color(0xFFB6C6DB)
                )
                if (cap > 0 && selectedPeriod == PeriodTab.MONTH) {
                    val onPace = spentRatio <= paceFraction
                    Text(
                        text  = if (onPace) "✓ On pace (${formatMoney(perDayLeft, currency)}/day)"
                                else "Over pace (${formatMoney(perDayLeft, currency)}/day)",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight          = FontWeight.Medium,
                            fontFeatureSettings = "tnum"
                        ),
                        color = if (onPace) Color(0xFF4ADE80) else Color(0xFFF87171)
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroMetricTile(
    title: String,
    value: String,
    subtitle: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(LedgerNavyInset)
            .border(1.dp, Color(0xFF284061), RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text     = title,
            style    = MaterialTheme.typography.labelSmall,
            color    = Color(0xFF9FB0C7),
            maxLines = 1
        )
        Text(
            text     = value,
            style    = MaterialTheme.typography.labelLarge.copy(
                fontWeight          = FontWeight.Bold,
                fontFeatureSettings = "tnum"
            ),
            color    = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text     = subtitle,
            style    = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color    = Color(0xFF7E95B4),
            maxLines = 1
        )
    }
}

// ── 3. Utility Shortcuts Row ──────────────────────────────────────────────────

@Composable
private fun UtilityShortcutsRow(
    txCount: Int,
    topCategory: String,
    netOwed: Double,
    currency: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier              = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        ShortcutTile(
            icon     = { Icon(Icons.Default.History, null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(18.dp)) },
            title    = "History",
            subtitle = "$txCount entries",
            modifier = Modifier.weight(1f)
        )
        ShortcutTile(
            icon     = { Icon(Icons.Default.Insights, null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(18.dp)) },
            title    = "Insights",
            subtitle = "Top: $topCategory",
            modifier = Modifier.weight(1f)
        )
        ShortcutTile(
            icon     = { Icon(Icons.Default.Group, null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(18.dp)) },
            title    = "Friends",
            subtitle = if (netOwed == 0.0) "All settled"
                       else "${if (netOwed > 0) "+" else "−"}${formatMoney(netOwed, currency)}",
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun ShortcutTile(
    icon: @Composable () -> Unit,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp))
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalAlignment     = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        icon()
        Column {
            Text(
                text     = title,
                style    = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color    = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
            Text(
                text     = subtitle,
                style    = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color    = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

// ── 4. 7-Day Spending Activity Pulse ──────────────────────────────────────────

@Composable
private fun WeeklyActivityCard(
    transactions: List<Transaction>,
    currency: String,
    modifier: Modifier = Modifier
) {
    val dayTotals = remember(transactions) {
        val labels = mutableListOf<String>()
        val totals = mutableListOf<Double>()
        val fmt = SimpleDateFormat("EEE", Locale.getDefault())
        for (i in 6 downTo 0) {
            val day = Calendar.getInstance().apply {
                add(Calendar.DAY_OF_YEAR, -i)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val start = day.timeInMillis
            val end = start + 86_400_000L
            val sum = transactions
                .filter { it.type == TransactionType.EXPENSE && it.timestamp in start until end }
                .sumOf { it.amount }
            labels.add(fmt.format(day.time))
            totals.add(sum)
        }
        labels.zip(totals)
    }

    val weekTotal  = dayTotals.sumOf { it.second }
    val maxVal     = (dayTotals.maxOfOrNull { it.second } ?: 1.0).coerceAtLeast(1.0)
    val trackColor = MaterialTheme.colorScheme.outlineVariant
    val mutedBar   = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.32f)
    val activeBar  = LedgerCobalt

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column {
            Text(
                text  = "7-Day Spending Activity",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text  = "${formatMoney(weekTotal, currency)} this week",
                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Box(modifier = Modifier.fillMaxWidth().height(76.dp)) {
            Canvas(modifier = Modifier.fillMaxSize().padding(bottom = 18.dp)) {
                drawLine(
                    color       = trackColor,
                    start       = Offset(0f, size.height * 0.5f),
                    end         = Offset(size.width, size.height * 0.5f),
                    strokeWidth = 2f,
                    pathEffect  = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                )
            }
            Row(
                modifier              = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment     = Alignment.Bottom
            ) {
                dayTotals.forEachIndexed { index, (label, total) ->
                    val isToday = index == dayTotals.lastIndex
                    val barFrac = (total / maxVal).toFloat().coerceIn(0.08f, 1f)
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(12.dp)
                                .height(50.dp)
                                .clip(RoundedCornerShape(50))
                                .background(trackColor.copy(alpha = 0.65f)),
                            contentAlignment = Alignment.BottomCenter
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .fillMaxHeight(barFrac)
                                    .clip(RoundedCornerShape(50))
                                    .background(if (isToday) activeBar else mutedBar)
                            )
                        }
                        Text(
                            text  = label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
                                fontSize   = 10.sp
                            ),
                            color = if (isToday) activeBar else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

// ── 5. Ledger Transaction Row (Theme-Safe, High-Contrast) ─────────────────────

@Composable
private fun LedgerTransactionRow(
    transaction: Transaction,
    currency: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark   = isSystemInDarkTheme()
    val isIncome = transaction.type == TransactionType.INCOME

    val badgeBg = when {
        isIncome && isDark  -> IncomeGreenBgDark
        isIncome && !isDark -> IncomeGreenBg
        !isIncome && isDark -> ExpenseRedBgDark
        else                -> ExpenseRedBg
    }
    val badgeFg = when {
        isIncome && isDark  -> IncomeGreenDark
        isIncome && !isDark -> IncomeGreen
        !isIncome && isDark -> ExpenseRedDark
        else                -> ExpenseRed
    }

    val timeText = remember(transaction.timestamp) {
        SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(transaction.timestamp))
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(14.dp)
    ) {
        Row(
            modifier              = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment     = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(badgeBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector        = Icons.Outlined.ReceiptLong,
                    contentDescription = null,
                    tint               = badgeFg,
                    modifier           = Modifier.size(20.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text     = transaction.title,
                    style    = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                    color    = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text  = "${transaction.category.replaceFirstChar { it.uppercase() }} · $timeText",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(badgeBg)
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                val sign = if (isIncome) "+" else "−"
                Text(
                    text  = "$sign${formatMoney(transaction.amount, currency)} $currency",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight          = FontWeight.SemiBold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = badgeFg
                )
            }
        }
    }
}

// ── Add account dialog ────────────────────────────────────────────────────────

@Composable
private fun AddAccountDialog(
    existingCount: Int,
    onDismiss: () -> Unit,
    onConfirm: (Account) -> Unit
) {
    var name           by remember { mutableStateOf("") }
    var selectedEmoji  by remember { mutableStateOf(accountEmojis.first()) }
    var colorIndex     by remember { mutableIntStateOf(existingCount % CategoryColors.size) }
    var initialBalance by remember { mutableStateOf("") }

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
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm(
                        Account(
                            name           = name.trim(),
                            colorIndex     = colorIndex,
                            initialBalance = initialBalance.toDoubleOrNull() ?: 0.0
                        )
                    )
                },
                enabled = name.isNotBlank()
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
private fun AddTransactionSheet(
    accounts: List<Account>,
    defaultAccountId: Long,
    onDismiss: () -> Unit,
    onSave: (Transaction) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var amount         by remember { mutableStateOf("") }
    var title          by remember { mutableStateOf("") }
    var note           by remember { mutableStateOf("") }
    var category       by remember { mutableStateOf(Category.OTHER) }
    var type           by remember { mutableStateOf(TransactionType.EXPENSE) }
    var recurrence     by remember { mutableStateOf(Recurrence.NONE) }
    var accountId      by remember { mutableLongStateOf(defaultAccountId) }
    var timestamp      by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var showDatePicker by remember { mutableStateOf(false) }
    var amountError    by remember { mutableStateOf<String?>(null) }
    var titleError     by remember { mutableStateOf<String?>(null) }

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

            SingleChoiceSegmentedButtonRow(
                modifier = Modifier.fillMaxWidth(0.7f).align(Alignment.CenterHorizontally)
            ) {
                TransactionType.entries.forEachIndexed { i, t ->
                    SegmentedButton(
                        selected = type == t,
                        onClick  = { type = t },
                        shape    = SegmentedButtonDefaults.itemShape(
                            i,
                            TransactionType.entries.size,
                            RoundedCornerShape(12.dp)
                        ),
                        label    = { Text(t.name.lowercase().replaceFirstChar { it.uppercase() }) }
                    )
                }
            }

            Spacer(Modifier.height(4.dp))

            OutlinedTextField(
                value          = title,
                onValueChange  = { title = it; titleError = null },
                label          = { Text("Title") },
                placeholder    = { Text("e.g. Pizza, Uber, Salary") },
                singleLine     = true,
                isError        = titleError != null,
                shape          = RoundedCornerShape(12.dp),
                supportingText = titleError?.let { msg -> { Text(msg) } },
                modifier       = Modifier.fillMaxWidth()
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
                modifier        = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(8.dp))

            Text("Category", style = MaterialTheme.typography.bodyMedium)
            CategoryChipRow(selected = category, onSelect = { category = it })

            Spacer(Modifier.height(4.dp))

            if (accounts.size > 1) {
                Text("Account", style = MaterialTheme.typography.bodyMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    accounts.forEach { account ->
                        FilterChip(
                            selected = accountId == account.id,
                            onClick  = { accountId = account.id },
                            label    = { Text(account.name) }
                        )
                    }
                }
            }

            Spacer(Modifier.height(4.dp))

            OutlinedTextField(
                value         = SimpleDateFormat("d MMM yyyy", LocalLocale.current.platformLocale).format(Date(timestamp)),
                onValueChange = {},
                readOnly      = true,
                label         = { Text("Date") },
                trailingIcon  = {
                    IconButton(onClick = { showDatePicker = true }) {
                        Icon(painter = painterResource(R.drawable.calendar), contentDescription = "Pick date")
                    }
                },
                shape    = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showDatePicker = true }
            )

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
                    val amt = amount.toDoubleOrNull()
                    if (amt == null || amt <= 0.0) { amountError = "Enter a valid amount"; return@Button }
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
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = timestamp)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { timestamp = it }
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
private fun TransactionDetailSheet(
    transaction: Transaction,
    accounts: List<Account>,
    currency: String,
    onDismiss: () -> Unit,
    onSave: (Transaction) -> Unit,
    onDelete: (Transaction) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var amount         by remember {
        mutableStateOf(
            if (transaction.amount % 1.0 == 0.0) transaction.amount.toLong().toString()
            else "%.2f".format(transaction.amount)
        )
    }
    var title          by remember { mutableStateOf(transaction.title) }
    var note           by remember { mutableStateOf(transaction.note) }
    var category       by remember { mutableStateOf(Category.fromSlug(transaction.category)) }
    var type           by remember { mutableStateOf(transaction.type) }
    var recurrence     by remember { mutableStateOf(transaction.recurrence) }
    var accountId      by remember { mutableLongStateOf(transaction.accountId) }
    var timestamp      by remember { mutableLongStateOf(transaction.timestamp) }
    var showDatePicker by remember { mutableStateOf(false) }
    var amountError    by remember { mutableStateOf<String?>(null) }
    var titleError     by remember { mutableStateOf<String?>(null) }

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
                value          = title,
                onValueChange  = { title = it; titleError = null },
                label          = { Text("Description") },
                singleLine     = true,
                isError        = titleError != null,
                supportingText = titleError?.let { msg -> { Text(msg) } },
                modifier       = Modifier.fillMaxWidth()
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

            Text("Recurrence", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Recurrence.entries.forEach { r ->
                    FilterChip(
                        selected = recurrence == r,
                        onClick  = { recurrence = r },
                        label    = { Text(r.label) }
                    )
                }
            }

            OutlinedTextField(
                value         = SimpleDateFormat("d MMM yyyy", Locale.getDefault()).format(Date(timestamp)),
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
                    val amt = amount.toDoubleOrNull()
                    if (amt == null || amt <= 0.0) { amountError = "Enter a valid amount"; return@Button }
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
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = timestamp)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { timestamp = it }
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