package com.phi.nance.ui.screens.home

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumTopAppBar
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.phi.nance.R
import com.phi.nance.data.datastore.currencySymbol
import com.phi.nance.domain.model.Account
import com.phi.nance.domain.model.Achievement
import com.phi.nance.domain.model.Category
import com.phi.nance.domain.model.DailyCheckIn
import com.phi.nance.domain.model.ExpenseCategory
import com.phi.nance.domain.model.LevelUpReward
import com.phi.nance.domain.model.Recurrence
import com.phi.nance.domain.model.RecurringBill
import com.phi.nance.domain.model.StreakData
import com.phi.nance.domain.model.Transaction
import com.phi.nance.domain.model.TransactionType
import com.phi.nance.domain.model.UserProfile
import com.phi.nance.ui.components.DailyCheckInDialog
import com.phi.nance.ui.components.EmptyTransactionsState
import com.phi.nance.ui.components.FinancialHealthGauge
import com.phi.nance.ui.components.IncomeExpenseBalanceRow
import com.phi.nance.ui.components.LevelProgressBar
import com.phi.nance.ui.components.LevelUpCelebration
import com.phi.nance.ui.components.QuickEntryBar
import com.phi.nance.ui.components.SafeToSpendCard
import com.phi.nance.ui.components.SavingsProjectionCard
import com.phi.nance.ui.components.StreakWidget
import com.phi.nance.ui.components.TransactionItem
import com.phi.nance.ui.components.UpcomingBillsCarousel
import com.phi.nance.ui.components.WeeklySpendingChart
import com.phi.nance.ui.theme.CategoryColors
import com.phi.nance.ui.theme.GlassElevation
import com.phi.nance.ui.theme.LiquidGlassCard
import com.phi.nance.ui.theme.LiquidGlassStyles
import com.phi.nance.ui.theme.Motion
import com.phi.nance.ui.theme.PhiBlue
import com.phi.nance.ui.theme.PhiBlueAccent
import com.phi.nance.ui.theme.PhiShimmer
import com.phi.nance.ui.theme.Shapes
import com.phi.nance.ui.theme.Spacing
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SelectableChipColors
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.ui.Alignment
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll

// "All accounts" card gradient — premium deep-blue diagonal
private val allAccountsBrush = Brush.linearGradient(
    colors = listOf(Color(0xFF0D47A1), Color(0xFF1565C0), Color(0xFF1E88E5)),
    start  = Offset(0f, 0f),
    end    = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
)

// Per-account gradient derived from the account's accent color
private fun accountBrush(baseColor: Color): Brush {
    val darker  = lerp(baseColor, Color.Black, 0.38f)
    val lighter = lerp(baseColor, Color.White, 0.18f)
    return Brush.linearGradient(
        colors = listOf(darker, baseColor, lighter),
        start  = Offset(0f, 0f),
        end    = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
    )
}

private val accountEmojis = listOf("💳", "🏦", "💰", "💵", "🏧", "🪙", "💎", "👜", "🎒", "🏠")

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun HomeScreen(
    onNavigateToSettings: () -> Unit = {},
    isNavBarVisible: Boolean = true,
    onShowNavBar: () -> Unit = {},
    viewModel: HomeViewModel = koinViewModel()
) {
    val uiState           by viewModel.uiState.collectAsStateWithLifecycle()
    val scrollBehavior    = TopAppBarDefaults.enterAlwaysScrollBehavior()
    val screenAlpha       = remember { Animatable(0f) }
    var showAddAccount    by rememberSaveable { mutableStateOf(false) }
    var txToDelete        by remember { mutableStateOf<Transaction?>(null) }
    var txToEdit          by remember { mutableStateOf<Transaction?>(null) }
    var showAddSheet      by rememberSaveable { mutableStateOf(false) }
    var searchQuery       by rememberSaveable { mutableStateOf("") }
    var selectedTxFilter  by rememberSaveable { mutableStateOf("ALL") } // ALL, EXPENSE, INCOME, NON_USEFUL

    LaunchedEffect(Unit) { screenAlpha.animateTo(1f, tween(350)) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = screenAlpha.value }
            .imePadding()
    ) {
        // Ambient Liquid Glass background with soft glowing orbs across top, middle & bottom
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            Box(
                modifier = Modifier
                    .size(320.dp)
                    .align(Alignment.TopStart)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(PhiBlue.copy(alpha = 0.24f), Color.Transparent)
                        )
                    )
            )
            Box(
                modifier = Modifier
                    .size(300.dp)
                    .align(Alignment.TopEnd)
                    .padding(top = 90.dp)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(com.phi.nance.ui.theme.PhiTeal.copy(alpha = 0.22f), Color.Transparent)
                        )
                    )
            )
            Box(
                modifier = Modifier
                    .size(340.dp)
                    .align(Alignment.CenterStart)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(Color(0xFF6366F1).copy(alpha = 0.16f), Color.Transparent)
                        )
                    )
            )
            Box(
                modifier = Modifier
                    .size(320.dp)
                    .align(Alignment.BottomEnd)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(PhiBlue.copy(alpha = 0.18f), Color.Transparent)
                        )
                    )
            )
        }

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
                                text  = "Save.it",
                                style = MaterialTheme.typography.headlineLarge.copy(
                                    fontWeight = FontWeight.Normal
                                )
                            )
                        }
                    },
                    actions = {
                        if (!isNavBarVisible) {
                            IconButton(onClick = onShowNavBar) {
                                Icon(
                                    imageVector        = Icons.Default.Menu,
                                    contentDescription = "Show navigation",
                                    tint               = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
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
                        scrolledContainerColor = Color.Transparent
                    ),
                    scrollBehavior = scrollBehavior
                )
            },
        ) { innerPadding ->
            LazyColumn(
                modifier            = Modifier
                    .fillMaxSize()
                    .padding(top = innerPadding.calculateTopPadding()),
                contentPadding      = PaddingValues(vertical = 16.dp),
            ) {
                // ── Account Carousel with LiquidGlass cards ────────────────────────
                item {
                    AccountCarousel(
                        accounts              = uiState.accounts,
                        selectedAccountId     = uiState.selectedAccountId,
                        onAccountSelected     = viewModel::selectAccount,
                        onAddAccount          = { showAddAccount = true },
                        dailyExpenses         = uiState.dailyExpenses,
                        dailyIncome           = uiState.dailyIncome,
                        monthlyExpenses       = uiState.monthlyExpenses,
                        monthlyIncome         = uiState.monthlyIncome,
                        yearlyExpenses        = uiState.yearlyExpenses,
                        yearlyIncome          = uiState.yearlyIncome,
                        currency              = currencySymbol(uiState.preferences.currency),
                        dailyCap              = uiState.preferences.dailyCap,
                        monthlyCap            = uiState.preferences.monthlyCap,
                        yearlyCap             = uiState.preferences.yearlyCap,
                        globalDailyExpenses   = uiState.globalDailyExpenses,
                        globalMonthlyExpenses = uiState.globalMonthlyExpenses,
                        globalYearlyExpenses  = uiState.globalYearlyExpenses,
                        totalOwedToMe         = uiState.totalOwedToMe,
                        totalIOwe             = uiState.totalIOwe,
                        weeklyExpenses        = uiState.weeklyExpenses,
                        balance               = uiState.balance
                    )
                }

                item { Spacer(Modifier.height(Spacing.md)) }

                // ── Savings Projection Card (What-If Cut % Calculator) ────────────
                uiState.savingsProjection?.let { projection ->
                    item {
                        SavingsProjectionCard(
                            projection = projection,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = Spacing.md)
                        )
                    }
                    item { Spacer(Modifier.height(Spacing.md)) }
                }

                // ── Insights Chips ───────────────────────────────────────────────
                if (!uiState.isLoading && uiState.insights.isNotEmpty()) {
                    item {
                        LiquidGlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = Spacing.md),
                            spec = LiquidGlassStyles.card,
                        ) {
                            Column(
                                modifier = Modifier.padding(Spacing.lg).fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(Spacing.sm)
                            ) {
                                Text(
                                    "Insights",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                LazyRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
                                ) {
                                    items(uiState.insights) { insight ->
                                        Box(
                                            modifier = Modifier
                                                .width(156.dp)
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.35f))
                                                .padding(Spacing.md)
                                        ) {
                                            Column(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalAlignment = Alignment.Start,
                                                verticalArrangement = Arrangement.spacedBy(Spacing.xs)
                                            ) {
                                                Text(
                                                    insight.label,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1
                                                )
                                                Text(
                                                    insight.value,
                                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = MaterialTheme.colorScheme.primary,
                                                    maxLines = 2
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    item { Spacer(Modifier.height(Spacing.md)) }
                }

                // ── Data-driven AI Spend Classification ──────────────────────────
                if (!uiState.isLoading && (uiState.nonUsefulSpend > 0 || uiState.usefulSpend > 0)) {
                    item {
                        LiquidGlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = Spacing.md),
                            spec = LiquidGlassStyles.elevated,
                            tintColor = com.phi.nance.ui.theme.SemanticColors.warning.copy(alpha = 0.08f)
                        ) {
                            Column(
                                modifier = Modifier.padding(Spacing.lg).fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(Spacing.md)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        "AI Spend Analysis",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        "Save ${currencySymbol(uiState.preferences.currency)}${"%.0f".format(uiState.nonUsefulSpend * 0.3)}/mo",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = com.phi.nance.ui.theme.SemanticColors.success
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(Spacing.md)
                                ) {
                                    // Useful spend
                                    Column(
                                        modifier = Modifier
                                            .weight(1f, fill = true)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(com.phi.nance.ui.theme.SemanticColors.useful.copy(alpha = 0.15f))
                                            .padding(Spacing.md)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(8.dp)
                                                    .clip(CircleShape)
                                                    .background(com.phi.nance.ui.theme.SemanticColors.useful)
                                            )
                                            Text("Essential", style = MaterialTheme.typography.labelMedium, color = com.phi.nance.ui.theme.SemanticColors.useful)
                                        }
                                        Spacer(Modifier.height(Spacing.xs))
                                        Text(
                                            "${currencySymbol(uiState.preferences.currency)}${"%.2f".format(uiState.usefulSpend)}",
                                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                            color = com.phi.nance.ui.theme.SemanticColors.useful
                                        )
                                        Text("${((uiState.usefulSpend / (uiState.usefulSpend + uiState.nonUsefulSpend)) * 100).toInt()}% of total", 
                                            style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    
                                    // Non-useful spend
                                    Column(
                                        modifier = Modifier
                                            .weight(1f, fill = true)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(com.phi.nance.ui.theme.SemanticColors.nonUseful.copy(alpha = 0.15f))
                                            .padding(Spacing.md)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(8.dp)
                                                    .clip(CircleShape)
                                                    .background(com.phi.nance.ui.theme.SemanticColors.nonUseful)
                                            )
                                            Text("Non-Essential", style = MaterialTheme.typography.labelMedium, color = com.phi.nance.ui.theme.SemanticColors.nonUseful)
                                        }
                                        Spacer(Modifier.height(Spacing.xs))
                                        Text(
                                            "${currencySymbol(uiState.preferences.currency)}${"%.2f".format(uiState.nonUsefulSpend)}",
                                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                            color = com.phi.nance.ui.theme.SemanticColors.nonUseful
                                        )
                                        Text("${((uiState.nonUsefulSpend / (uiState.usefulSpend + uiState.nonUsefulSpend)) * 100).toInt()}% of total", 
                                            style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                    item { Spacer(Modifier.height(Spacing.md)) }
                }

                // ── 1-Tap Quick Templates ────────────────────────────────────────
                item {
                    val quickTemplates = listOf(
                        "Coffee" to "120 coffee #food",
                        "Cab" to "250 cab #transport",
                        "Lunch" to "200 lunch #food",
                        "Groceries" to "500 groceries #food"
                    )
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp)
                    ) {
                        items(quickTemplates) { (label, entry) ->
                            AssistChip(
                                onClick = { viewModel.onQuickEntryChange(entry) },
                                label = { Text(label, style = MaterialTheme.typography.labelMedium) }
                            )
                        }
                    }
                }
                item { Spacer(Modifier.height(Spacing.sm)) }

                // ── Search & AI Filter Bar ───────────────────────────────────────
                if (!uiState.isLoading && uiState.transactionsByDate.isNotEmpty()) {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = Spacing.md),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                placeholder = { Text("Search transactions or #category...") },
                                leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search") },
                                trailingIcon = {
                                    if (searchQuery.isNotEmpty()) {
                                        IconButton(onClick = { searchQuery = "" }) {
                                            Icon(Icons.Default.Close, contentDescription = "Clear")
                                        }
                                    }
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                val filters = listOf(
                                    "ALL" to "All",
                                    "EXPENSE" to "Expenses",
                                    "INCOME" to "Income",
                                    "NON_USEFUL" to "Non-Essential"
                                )
                                items(filters) { (key, label) ->
                                    FilterChip(
                                        selected = selectedTxFilter == key,
                                        onClick = { selectedTxFilter = key },
                                        label = { Text(label) }
                                    )
                                }
                            }
                        }
                    }
                }

                // ── Transactions grouped by date ─────────────────────────────────
                val filteredByDate = uiState.transactionsByDate.mapNotNull { (dateLabel, txList) ->
                    val filteredTxns = txList.filter { tx ->
                        val matchesQuery = searchQuery.isBlank() ||
                            tx.title.contains(searchQuery, ignoreCase = true) ||
                            tx.category.contains(searchQuery, ignoreCase = true)
                        val matchesFilter = when (selectedTxFilter) {
                            "EXPENSE" -> tx.type == TransactionType.EXPENSE
                            "INCOME" -> tx.type == TransactionType.INCOME
                            "NON_USEFUL" -> uiState.categorizedTransactions
                                .firstOrNull { it.first.id == tx.id }
                                ?.second?.classification == com.phi.nance.domain.model.Classification.NON_USEFUL
                            else -> true
                        }
                        matchesQuery && matchesFilter
                    }
                    if (filteredTxns.isEmpty()) null else dateLabel to filteredTxns
                }

                if (!uiState.isLoading && filteredByDate.isEmpty()) {
                    item {
                        LiquidGlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = Spacing.md),
                            spec = LiquidGlassStyles.card,
                        ) {
                            EmptyTransactionsState()
                        }
                    }
                } else if (!uiState.isLoading) {
                    item { Spacer(Modifier.height(Spacing.sm)) }
                    filteredByDate.forEach { (dateLabel, transactions) ->
                        item(key = "header_$dateLabel") {
                            Text(
                                text     = dateLabel,
                                style    = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color    = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(start = 20.dp, top = 8.dp, bottom = 6.dp)
                            )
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
                                state            = dismissState,
                                modifier         = Modifier.animateItem(
                                    fadeInSpec    = tween(280),
                                    fadeOutSpec   = tween(150),
                                    placementSpec = spring(stiffness = Spring.StiffnessMediumLow)
                                ),
                                enableDismissFromStartToEnd = false,
                                backgroundContent = {
                                    if (dismissState.targetValue == SwipeToDismissBoxValue.EndToStart) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(horizontal = 16.dp, vertical = 4.dp)
                                                .clip(RoundedCornerShape(16.dp))
                                                .background(Color(0xFFB71C1C)),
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
                                }
                            ) {
                                LiquidGlassCard(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                                    spec = LiquidGlassStyles.card,
                                ) { contentModifier ->
                                    TransactionItem(
                                        transaction = tx,
                                        currency    = currencySymbol(uiState.preferences.currency),
                                        modifier    = Modifier.fillMaxWidth(),
                                        onClick     = { txToEdit = tx },
                                        expenseCategory = uiState.categorizedTransactions.firstOrNull { it.first.id == tx.id }?.second,
                                        containerColor = Color.Transparent
                                    )
                                }
                            }
                        }

                        item(key = "gap_$dateLabel") {
                            Spacer(Modifier.height(8.dp))
                        }
                    }
                }

                item { Spacer(Modifier.height(if (isNavBarVisible) 175.dp else 110.dp)) }
            }
        }

        val quickEntryBottomPadding by animateDpAsState(
            targetValue = if (isNavBarVisible) 84.dp else 16.dp,
            label = "quick_entry_bottom_pad"
        )

        // Pinned quick-entry bar (sits cleanly above floating nav bar when visible)
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            MaterialTheme.colorScheme.background.copy(alpha = 0.85f),
                            MaterialTheme.colorScheme.background.copy(alpha = 0.96f)
                        )
                    )
                )
                .navigationBarsPadding()
                .padding(start = 16.dp, end = 16.dp, top = 24.dp, bottom = quickEntryBottomPadding),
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

    // ── Dialogs & Sheets ────────────────────────────────────────────────────────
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
            title = { Text("Delete Transaction") },
            text  = { Text("Delete \"${txToDelete?.title}\"? This cannot be undone.") },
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
            currency    = currencySymbol(uiState.preferences.currency),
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

// ── Account Carousel ──────────────────────────────────────────────────────────
@Composable
private fun AccountCarousel(
    accounts: List<Account>,
    selectedAccountId: Long,
    onAccountSelected: (Long) -> Unit,
    onAddAccount: () -> Unit,
    dailyExpenses: Double,
    dailyIncome: Double,
    monthlyExpenses: Double,
    monthlyIncome: Double,
    yearlyExpenses: Double,
    yearlyIncome: Double,
    currency: String,
    dailyCap: Double,
    monthlyCap: Double,
    yearlyCap: Double,
    globalDailyExpenses: Double,
    globalMonthlyExpenses: Double,
    globalYearlyExpenses: Double,
    totalOwedToMe: Double,
    totalIOwe: Double,
    weeklyExpenses: List<Double>,
    balance: Double
) {
    // null = "All" page; each account = its own page
    val pages: List<Account?> = remember(accounts) { listOf<Account?>(null) + accounts }
    val pagerState = rememberPagerState(pageCount = { pages.size })
    val scope      = rememberCoroutineScope()

    // Pager scroll → ViewModel
    LaunchedEffect(pagerState.settledPage) {
        val id = pages.getOrNull(pagerState.settledPage)?.id ?: 0L
        if (id != selectedAccountId) onAccountSelected(id)
    }

    // ViewModel selection → Pager scroll
    LaunchedEffect(selectedAccountId, pages) {
        val target = pages.indexOfFirst { (it?.id ?: 0L) == selectedAccountId }.coerceAtLeast(0)
        if (pagerState.settledPage != target) pagerState.animateScrollToPage(target)
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {

        // Chip row
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding        = PaddingValues(horizontal = 16.dp)
        ) {
            item {
                FilterChip(
                    selected = selectedAccountId == 0L,
                    onClick  = {
                        onAccountSelected(0L)
                        scope.launch { pagerState.animateScrollToPage(0) }
                    },
                    label = { Text("All") }
                )
            }
            itemsIndexed(accounts, key = { _, a -> a.id }) { idx, account ->
                FilterChip(
                    selected = selectedAccountId == account.id,
                    onClick  = {
                        onAccountSelected(account.id)
                        scope.launch { pagerState.animateScrollToPage(idx + 1) }
                    },
                    label = { Text(account.name) }
                )
            }
            item {
                AssistChip(onClick = onAddAccount, label = { Text("+ New") })
            }
        }

        // Card pager — contentPadding peek shows adjacent cards
        HorizontalPager(
            state          = pagerState,
            contentPadding = PaddingValues(horizontal = 16.dp),
            pageSpacing    = 12.dp,
            modifier       = Modifier.fillMaxWidth()
        ) { page ->
            val account = pages.getOrNull(page)
            val brush   = if (account == null) allAccountsBrush
                          else accountBrush(CategoryColors[account.colorIndex % CategoryColors.size])

            // Parallax: adjacent cards scale down and fade slightly
            val pageOffset = ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction)
                .let { if (it < 0) -it else it }
                .coerceIn(0f, 1f)
            val cardScale  = 1f - pageOffset * 0.06f
            val cardAlpha  = 1f - pageOffset * 0.45f

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        scaleX = cardScale
                        scaleY = cardScale
                        alpha  = cardAlpha
                    }
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(Spacing.md)
                ) {
                    SafeToSpendCard(
                        dailyExpenses         = dailyExpenses,
                        dailyCap              = dailyCap,
                        currency              = currency,
                        monthlyExpenses       = monthlyExpenses,
                        monthlyCap            = monthlyCap,
                        globalDailyExpenses   = globalDailyExpenses,
                        globalMonthlyExpenses = globalMonthlyExpenses,
                        balance               = balance
                    )
                    IncomeExpenseBalanceRow(
                        dailyIncome     = dailyIncome,
                        dailyExpenses   = dailyExpenses,
                        monthlyIncome   = monthlyIncome,
                        monthlyExpenses = monthlyExpenses,
                        currency        = currency
                    )
                    LiquidGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        spec = LiquidGlassStyles.elevated
                    ) { contentModifier ->
                        WeeklySpendingChart(
                            weeklyExpenses = weeklyExpenses,
                            currency       = currency,
                            modifier       = contentModifier.fillMaxWidth()
                        )
                    }
                }
                Spacer(Modifier.height(Spacing.md))
            }
        }

        // Animated pill-dot indicator
        Row(
            modifier              = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment     = Alignment.CenterVertically
        ) {
            pages.forEachIndexed { idx, _ ->
                val selected = pagerState.currentPage == idx
                val width by animateDpAsState(
                    targetValue   = if (selected) 20.dp else 6.dp,
                    animationSpec = tween(300),
                    label         = "dot_w_$idx"
                )
                val color by animateColorAsState(
                    targetValue   = if (selected) Color(0xFF1977D2) else Color(0xFFBBDEFB),
                    animationSpec = tween(300),
                    label         = "dot_c_$idx"
                )
                Box(
                    modifier = Modifier
                        .padding(horizontal = 3.dp)
                        .size(width = width, height = 6.dp)
                        .clip(CircleShape)
                        .background(color)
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

    var amount       by remember { mutableStateOf("") }
    var title        by remember { mutableStateOf("") }
    var note         by remember { mutableStateOf("") }
    var category     by remember { mutableStateOf(Category.OTHER) }
    var type         by remember { mutableStateOf(TransactionType.EXPENSE) }
    var recurrence   by remember { mutableStateOf(Recurrence.MONTHLY) }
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
                modifier        = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(8.dp))

            Text("Category", style = MaterialTheme.typography.bodyMedium)
            com.phi.nance.ui.components.CategoryChipRow(selected = category, onSelect = { category = it })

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
                value         = SimpleDateFormat("d MMM yyyy", LocalLocale.current.platformLocale).format(Date(timestamp)),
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

    var amount       by remember { mutableStateOf(
        if (transaction.amount % 1.0 == 0.0) transaction.amount.toLong().toString()
        else "%.2f".format(transaction.amount)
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
            com.phi.nance.ui.components.CategoryChipRow(selected = category, onSelect = { category = it })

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
                        label    = { Text(r.displayName) }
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