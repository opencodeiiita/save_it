package com.phi.nance.ui.screens.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.phi.nance.R
import com.phi.nance.domain.model.Account
import com.phi.nance.domain.model.AmountInput
import com.phi.nance.domain.model.Category
import com.phi.nance.domain.model.Recurrence
import com.phi.nance.domain.model.Transaction
import com.phi.nance.domain.model.TransactionType
import com.phi.nance.domain.model.errorOrNull
import com.phi.nance.ui.components.CategoryChipRow
import com.phi.nance.ui.components.EmptyTransactionsState
import com.phi.nance.ui.components.QuickEntryBar
import com.phi.nance.ui.components.SummaryCard
import com.phi.nance.ui.components.TransactionItem
import com.phi.nance.ui.util.formatAmount
import com.phi.nance.ui.theme.CategoryColors
import com.phi.nance.ui.theme.IncomeGreen
import com.phi.nance.ui.theme.IncomeGreenDark
import com.phi.nance.ui.theme.PhiBlueAccent
import com.phi.nance.ui.theme.PhiShimmer
import com.phi.nance.ui.util.DatePattern
import com.phi.nance.ui.util.formatAmountForInput
import com.phi.nance.ui.util.formatDate
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel


// "All accounts" card gradient — signature deep-blue fintech diagonal
private val allAccountsBrush = Brush.linearGradient(
    colors = listOf(Color(0xFF0A3A7E), Color(0xFF1565C0), Color(0xFF1E88E5)),
    start  = Offset(0f, 0f),
    end    = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
)

// Per-account gradient derived from the account's accent color
private fun accountBrush(baseColor: Color): Brush {
    val darker  = lerp(baseColor, Color.Black, 0.42f)
    val lighter = lerp(baseColor, Color.White, 0.14f)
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
    onNavigateToTransactions: () -> Unit = {},
    viewModel: HomeViewModel = koinViewModel()
) {
    val uiState           by viewModel.uiState.collectAsStateWithLifecycle()
    val scrollBehavior    = TopAppBarDefaults.enterAlwaysScrollBehavior()
    val snackbarHostState = remember { SnackbarHostState() }
    val screenAlpha       = remember { Animatable(0f) }
    var showAddAccount    by rememberSaveable { mutableStateOf(false) }
    var txToDelete        by remember { mutableStateOf<Transaction?>(null) }
    var txToEdit          by remember { mutableStateOf<Transaction?>(null) }
    var showAddSheet      by rememberSaveable { mutableStateOf(false) }

    val isLightTheme = MaterialTheme.colorScheme.surface.luminance() > 0.5f

    LaunchedEffect(Unit) { screenAlpha.animateTo(1f, tween(320)) }

    LaunchedEffect(uiState.snackbarMessage) {
        uiState.snackbarMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    val totalTxCount = remember(uiState.transactionsByDate) {
        uiState.transactionsByDate.sumOf { it.second.size }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .graphicsLayer { alpha = screenAlpha.value }
            .imePadding()
    ) {
        // Soft theme-aware ambient blue aura behind header & hero card
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(290.dp)
                .alpha(if (isLightTheme) 0.22f else 0.30f)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            PhiShimmer,
                            PhiBlueAccent.copy(alpha = 0.45f),
                            Color.Transparent
                        )
                    )
                )
        )

        Scaffold(
            modifier            = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
            containerColor      = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost        = {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier  = Modifier
                        .navigationBarsPadding()
                        .padding(bottom = 86.dp)
                )
            },
            topBar = {
                MediumTopAppBar(
                    title = {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            val dateAlpha = 1f - (scrollBehavior.state.collapsedFraction * 2f).coerceIn(0f, 1f)
                            Text(
                                text     = formatDate(System.currentTimeMillis(), DatePattern.FULL_WEEKDAY_DAY_MONTH, LocalLocale.current.platformLocale),
                                style    = MaterialTheme.typography.labelLarge,
                                color    = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.graphicsLayer { alpha = dateAlpha }
                            )
                            Text(
                                text = buildAnnotatedString {
                                    append("Save")
                                    withStyle(SpanStyle(color = MaterialTheme.colorScheme.primary)) {
                                        append(".")
                                    }
                                    append("it")
                                },
                                style = MaterialTheme.typography.headlineLarge.copy(
                                    fontWeight = FontWeight.Bold
                                ),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    },
                    actions = {
                        HeaderActionButton(
                            onClick = onNavigateToTransactions,
                            content = {
                                Icon(
                                    imageVector        = Icons.Default.Search,
                                    contentDescription = "Search & Transaction History",
                                    tint               = MaterialTheme.colorScheme.onSurface,
                                    modifier           = Modifier.size(20.dp)
                                )
                            }
                        )
                        Spacer(Modifier.width(8.dp))
                        HeaderActionButton(
                            onClick = onNavigateToSettings,
                            content = {
                                Icon(
                                    painter            = painterResource(R.drawable.settings),
                                    contentDescription = "Settings",
                                    tint               = MaterialTheme.colorScheme.onSurface,
                                    modifier           = Modifier.size(20.dp)
                                )
                            }
                        )
                        Spacer(Modifier.width(12.dp))
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor         = Color.Transparent,
                        scrolledContainerColor = MaterialTheme.colorScheme.background.copy(alpha = 0.92f)
                    ),
                    scrollBehavior = scrollBehavior
                )
            },
        ) { innerPadding ->
            LazyColumn(
                modifier       = Modifier
                    .fillMaxSize()
                    .padding(top = innerPadding.calculateTopPadding()),
                contentPadding = PaddingValues(top = 8.dp, bottom = 16.dp),
            ) {
                // Account switcher + Hero Summary Card Carousel
                item(key = "account_carousel") {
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
                        currency              = uiState.preferences.currency,
                        dailyCap              = uiState.preferences.dailyCap,
                        monthlyCap            = uiState.preferences.monthlyCap,
                        yearlyCap             = uiState.preferences.yearlyCap,
                        globalDailyExpenses   = uiState.globalDailyExpenses,
                        globalMonthlyExpenses = uiState.globalMonthlyExpenses,
                        globalYearlyExpenses  = uiState.globalYearlyExpenses,
                        totalOwedToMe         = uiState.totalOwedToMe,
                        totalIOwe             = uiState.totalIOwe
                    )
                }

                // Contextual budget cap warning banner (only when >= 90% of a configured cap)
                item(key = "cap_warning") {
                    AnimatedVisibility(
                        visible = uiState.capWarning != null,
                        enter   = expandVertically(tween(260)) + fadeIn(tween(220)),
                        exit    = shrinkVertically(tween(200)) + fadeOut(tween(160))
                    ) {
                        uiState.capWarning?.let { warning ->
                            CapWarningBanner(
                                message  = warning,
                                currency = uiState.preferences.currency,
                                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp)
                            )
                        }
                    }
                }

                // Contextual Friends split bento row (only when active friend balances exist)
                if (uiState.totalOwedToMe > 0.0 || uiState.totalIOwe > 0.0) {
                    item(key = "friends_bento") {
                        FriendsBalanceStrip(
                            owedToMe     = uiState.totalOwedToMe,
                            iOwe         = uiState.totalIOwe,
                            currency     = uiState.preferences.currency,
                            isLightTheme = isLightTheme,
                            modifier     = Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp)
                        )
                    }
                }

                // Transactions section
                if (!uiState.isLoading && uiState.transactionsByDate.isEmpty()) {
                    item(key = "empty_state") {
                        EmptyTransactionsState()
                    }
                } else if (!uiState.isLoading) {
                    item(key = "activity_header") {
                        Row(
                            modifier              = Modifier
                                .fillMaxWidth()
                                .padding(start = 18.dp, end = 10.dp, top = 20.dp, bottom = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment     = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment     = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text  = "Recent Activity",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f))
                                        .padding(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text  = totalTxCount.toString(),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                            TextButton(onClick = onNavigateToTransactions) {
                                Text(
                                    text  = "See all",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    uiState.transactionsByDate.forEach { (dateLabel, transactions) ->
                        val dayExpenses = transactions
                            .filter { it.type == TransactionType.EXPENSE }
                            .sumOf { it.amount }
                        val dayIncome = transactions
                            .filter { it.type == TransactionType.INCOME }
                            .sumOf { it.amount }

                        item(key = "header_$dateLabel") {
                            Row(
                                modifier              = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 18.dp, end = 18.dp, top = 10.dp, bottom = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment     = Alignment.CenterVertically
                            ) {
                                Text(
                                    text  = dateLabel,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (dayExpenses > 0.0 || dayIncome > 0.0) {
                                    val summaryText = when {
                                        dayExpenses > 0.0 && dayIncome > 0.0 ->
                                            "+${formatAmount(dayIncome)} / −${formatAmount(dayExpenses)} ${uiState.preferences.currency}"
                                        dayExpenses > 0.0 ->
                                            "−${formatAmount(dayExpenses)} ${uiState.preferences.currency}"
                                        else ->
                                            "+${formatAmount(dayIncome)} ${uiState.preferences.currency}"
                                    }
                                    Text(
                                        text  = summaryText,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f)
                                    )
                                }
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
                                backgroundContent           = {
                                    val isActive = dismissState.targetValue == SwipeToDismissBoxValue.EndToStart
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(horizontal = 16.dp, vertical = 4.dp)
                                            .clip(RoundedCornerShape(18.dp))
                                            .background(
                                                if (isActive) Color(0xFFB71C1C)
                                                else MaterialTheme.colorScheme.errorContainer
                                            ),
                                        contentAlignment = Alignment.CenterEnd
                                    ) {
                                        Row(
                                            modifier              = Modifier.padding(end = 20.dp),
                                            verticalAlignment     = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text  = "Delete",
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                                color = if (isActive) Color.White else MaterialTheme.colorScheme.onErrorContainer
                                            )
                                            Icon(
                                                imageVector        = Icons.Default.Delete,
                                                contentDescription = "Delete",
                                                tint               = if (isActive) Color.White else MaterialTheme.colorScheme.onErrorContainer
                                            )
                                        }
                                    }
                                }
                            ) {
                                TransactionItem(
                                    transaction = tx,
                                    currency    = uiState.preferences.currency,
                                    modifier    = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                                    onClick     = { txToEdit = tx }
                                )
                            }
                        }

                        item(key = "gap_$dateLabel") {
                            Spacer(Modifier.height(8.dp))
                        }
                    }
                }

                item(key = "bottom_spacer") { Spacer(Modifier.height(104.dp)) }
            }
        }

        // Theme-aware pinned quick-entry dock
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.Transparent,
                            MaterialTheme.colorScheme.background.copy(alpha = 0.92f),
                            MaterialTheme.colorScheme.background
                        )
                    )
                )
                .navigationBarsPadding()
                .padding(start = 16.dp, end = 16.dp, bottom = 14.dp, top = 42.dp),
            contentAlignment = Alignment.BottomCenter
        ) {
            QuickEntryBar(
                value             = uiState.quickEntryText,
                onValueChange     = viewModel::onQuickEntryChange,
                onSubmit          = viewModel::submitQuickEntry,
                error             = uiState.quickEntryError,
                isSaving          = uiState.isSavingQuickEntry,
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

// ── Header Action Button ──────────────────────────────────────────────────────

@Composable
private fun HeaderActionButton(
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    Surface(
        onClick  = onClick,
        shape    = CircleShape,
        color    = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.85f),
        border   = androidx.compose.foundation.BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
        ),
        modifier = Modifier.size(44.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            content()
        }
    }
}

// ── Cap Warning Banner ────────────────────────────────────────────────────────

@Composable
private fun CapWarningBanner(
    message: String,
    currency: String,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.72f))
            .border(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.35f), shape)
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment     = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector        = Icons.Rounded.WarningAmber,
            contentDescription = "Budget limit warning",
            tint               = MaterialTheme.colorScheme.error,
            modifier           = Modifier.size(20.dp)
        )
        Text(
            text     = "$message $currency",
            style    = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
            color    = MaterialTheme.colorScheme.onErrorContainer,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
    }
}

// ── Friends Balance Bento Strip ───────────────────────────────────────────────

@Composable
private fun FriendsBalanceStrip(
    owedToMe: Double,
    iOwe: Double,
    currency: String,
    isLightTheme: Boolean,
    modifier: Modifier = Modifier
) {
    val positiveColor = if (isLightTheme) IncomeGreen else IncomeGreenDark
    val negativeColor = MaterialTheme.colorScheme.error

    Row(
        modifier              = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (owedToMe > 0.0) {
            FriendsMiniCard(
                label    = "Owed to you",
                value    = "+${formatAmount(owedToMe)} $currency",
                accent   = positiveColor,
                modifier = Modifier.weight(1f)
            )
        }
        if (iOwe > 0.0) {
            FriendsMiniCard(
                label    = "You owe",
                value    = "−${formatAmount(iOwe)} $currency",
                accent   = negativeColor,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun FriendsMiniCard(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier = modifier
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f), shape)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment     = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text  = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text  = value,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = accent
            )
        }
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(accent)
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
    totalIOwe: Double
) {
    // null = "All" page; each account = its own page
    val pages: List<Account?> = remember(accounts) { listOf<Account?>(null) + accounts }
    val pagerState = rememberPagerState(pageCount = { pages.size })
    val scope      = rememberCoroutineScope()

    // Pager scroll -> ViewModel
    LaunchedEffect(pagerState.settledPage) {
        val id = pages.getOrNull(pagerState.settledPage)?.id ?: 0L
        if (id != selectedAccountId) onAccountSelected(id)
    }

    // ViewModel selection -> Pager scroll
    LaunchedEffect(selectedAccountId, pages) {
        val target = pages.indexOfFirst { (it?.id ?: 0L) == selectedAccountId }.coerceAtLeast(0)
        if (pagerState.settledPage != target) pagerState.animateScrollToPage(target)
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {

        // Account filter chip row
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
                    shape = CircleShape,
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor     = MaterialTheme.colorScheme.onPrimary
                    ),
                    label = {
                        Text(
                            "All",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium)
                        )
                    }
                )
            }
            itemsIndexed(accounts, key = { _, a -> a.id }) { idx, account ->
                val accent = CategoryColors[account.colorIndex % CategoryColors.size]
                val isSelected = selectedAccountId == account.id
                FilterChip(
                    selected = isSelected,
                    onClick  = {
                        onAccountSelected(account.id)
                        scope.launch { pagerState.animateScrollToPage(idx + 1) }
                    },
                    shape = CircleShape,
                    leadingIcon = {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(if (isSelected) MaterialTheme.colorScheme.onPrimary else accent)
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor     = MaterialTheme.colorScheme.onPrimary
                    ),
                    label = {
                        Text(
                            account.name,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium)
                        )
                    }
                )
            }
            item {
                AssistChip(
                    onClick = onAddAccount,
                    shape   = CircleShape,
                    label   = { Text("+ New", style = MaterialTheme.typography.labelLarge) }
                )
            }
        }

        // Hero card pager with smooth parallax
        HorizontalPager(
            state          = pagerState,
            contentPadding = PaddingValues(horizontal = 16.dp),
            pageSpacing    = 12.dp,
            modifier       = Modifier.fillMaxWidth()
        ) { page ->
            val account = pages.getOrNull(page)
            val accentColor = account?.let { CategoryColors[it.colorIndex % CategoryColors.size] }
            val brush   = if (account == null) allAccountsBrush
                          else accountBrush(accentColor!!)

            val pageOffset = ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction)
                .let { if (it < 0) -it else it }
                .coerceIn(0f, 1f)
            val cardScale  = 1f - pageOffset * 0.05f
            val cardAlpha  = 1f - pageOffset * 0.40f

            SummaryCard(
                dailyExpenses         = dailyExpenses,
                dailyIncome           = dailyIncome,
                monthlyExpenses       = monthlyExpenses,
                monthlyIncome         = monthlyIncome,
                yearlyExpenses        = yearlyExpenses,
                yearlyIncome          = yearlyIncome,
                currency              = currency,
                dailyCap              = dailyCap,
                monthlyCap            = monthlyCap,
                yearlyCap             = yearlyCap,
                globalDailyExpenses   = globalDailyExpenses,
                globalMonthlyExpenses = globalMonthlyExpenses,
                globalYearlyExpenses  = globalYearlyExpenses,
                totalOwedToMe         = totalOwedToMe,
                totalIOwe             = totalIOwe,
                brush                 = brush,
                accountLabel          = account?.name ?: "All Accounts",
                accountDotColor       = accentColor,
                modifier              = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        scaleX = cardScale
                        scaleY = cardScale
                        alpha  = cardAlpha
                    }
            )
        }

        // Theme-aware animated pill-dot indicator
        if (pages.size > 1) {
            Row(
                modifier              = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment     = Alignment.CenterVertically
            ) {
                pages.forEachIndexed { idx, _ ->
                    val selected = pagerState.currentPage == idx
                    val width by animateDpAsState(
                        targetValue   = if (selected) 22.dp else 6.dp,
                        animationSpec = tween(280),
                        label         = "dot_w_$idx"
                    )
                    val color by animateColorAsState(
                        targetValue   = if (selected) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.outlineVariant,
                        animationSpec = tween(280),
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
                modifier      = Modifier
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
                value         = formatDate(timestamp, DatePattern.DAY_MONTH_YEAR),
                onValueChange = {},
                readOnly      = true,
                label         = { Text("Date") },
                trailingIcon  = {
                    IconButton(onClick = { showDatePicker = true }) {
                        Icon(Icons.Default.CalendarToday, contentDescription = "Pick date")
                    }
                },
                modifier      = Modifier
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
