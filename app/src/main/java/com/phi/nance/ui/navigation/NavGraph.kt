package com.phi.nance.ui.navigation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.sp
import com.phi.nance.ui.theme.LiquidGlassNavigationBar
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.EaseOutBack
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Menu
import androidx.compose.runtime.saveable.rememberSaveable
import com.phi.nance.ui.components.SplashMotionOverlay
import com.phi.nance.ui.theme.LiquidGlassCard
import com.phi.nance.ui.theme.LiquidGlassStyles
import androidx.compose.ui.graphics.TransformOrigin
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.phi.nance.domain.model.Category
import com.phi.nance.domain.model.Transaction
import com.phi.nance.domain.model.TransactionType
import com.phi.nance.domain.usecase.AddTransactionUseCase
import com.phi.nance.service.DetectedExpense
import com.phi.nance.service.DetectedExpenseSource
import com.phi.nance.service.NotificationEventBus
import androidx.navigation.NavDestination.Companion.hasRoute
import com.phi.nance.data.datastore.PreferencesDataStore
import com.phi.nance.ui.screens.add.AddTransactionScreen
import com.phi.nance.ui.screens.analytics.AnalyticsScreen
import com.phi.nance.ui.screens.boarding.BoardingScreen
import com.phi.nance.ui.screens.bills.BillsScreen
import com.phi.nance.ui.screens.calendar.CalendarScreen
import com.phi.nance.ui.screens.friends.FriendsScreen
import com.phi.nance.ui.screens.home.HomeScreen
import com.phi.nance.ui.screens.settings.SettingsScreen
import com.phi.nance.ui.screens.transactions.TransactionsScreen
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NavGraph() {
    val navController        = rememberNavController()
    val preferencesDataStore: PreferencesDataStore = koinInject()

    // Read onboarding flag once — suspend until DataStore emits its first value
    var startDestination by remember { mutableStateOf<Screen?>(null) }
    LaunchedEffect(Unit) {
        val prefs = preferencesDataStore.userPreferences.first()
        startDestination = if (prefs.onboardingComplete) Screen.Home else Screen.Boarding
    }

    var showSplash by rememberSaveable { mutableStateOf(true) }

    val addTransaction: AddTransactionUseCase = koinInject()
    val scope           = rememberCoroutineScope()
    val layoutDirection = LocalLayoutDirection.current

    var detectedExpense by remember { mutableStateOf<DetectedExpense?>(null) }
    var editAmount      by remember { mutableStateOf("") }
    var editTitle       by remember { mutableStateOf("") }
    var editCategory    by remember { mutableStateOf(Category.OTHER) }
    var editIsExpense   by remember { mutableStateOf(true) }

    LaunchedEffect(detectedExpense) {
        detectedExpense?.let { e ->
            editAmount    = if (e.amount % 1.0 == 0.0) e.amount.toLong().toString()
                           else "%.2f".format(e.amount)
            editTitle     = e.merchant
            editCategory  = Category.OTHER
            editIsExpense = e.isExpense
        }
    }

    LaunchedEffect(Unit) {
        NotificationEventBus.events.collect { expense ->
            detectedExpense = expense
        }
    }

    val backStack by navController.currentBackStackEntryAsState()
    val currentDest = backStack?.destination
    val showBottomBar = bottomNavItems.any { currentDest?.hasRoute(it.screen::class) == true }
    val isOnHome = currentDest?.hasRoute(Screen.Home::class) == true
    var isNavBarVisible by rememberSaveable { mutableStateOf(true) }

    Box(modifier = Modifier.fillMaxSize()) {
        if (startDestination != null) {

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    top   = innerPadding.calculateTopPadding(),
                    start = innerPadding.calculateStartPadding(layoutDirection),
                    end   = innerPadding.calculateEndPadding(layoutDirection)
                )
        ) {
            NavHost(
                navController    = navController,
                startDestination = startDestination!!,
                modifier         = Modifier.fillMaxSize()
            ) {
                composable<Screen.Boarding> {
                    BoardingScreen(
                        onComplete = {
                            navController.navigate(Screen.Home) {
                                popUpTo(Screen.Boarding) { inclusive = true }
                            }
                        }
                    )
                }
                composable<Screen.Home> {
                    HomeScreen(
                        onNavigateToSettings = { navController.navigate(Screen.Settings) },
                        isNavBarVisible = isNavBarVisible,
                        onShowNavBar = { isNavBarVisible = true }
                    )
                }
                composable<Screen.Transactions>   { TransactionsScreen() }
                composable<Screen.Analytics>      { AnalyticsScreen() }
                composable<Screen.Calendar>       { CalendarScreen(onNavigateBack = { navController.popBackStack() }) }
                composable<Screen.Bills>          { BillsScreen(onNavigateBack = { navController.popBackStack() }) }
                composable<Screen.Friends>        { FriendsScreen(onRegisterFabAction = {}) }
                composable<Screen.Settings>(
                    enterTransition = {
                        scaleIn(
                            initialScale    = 0.82f,
                            transformOrigin = TransformOrigin(1f, 0f),
                            animationSpec   = tween(340, easing = EaseOutBack)
                        ) + fadeIn(tween(220))
                    },
                    exitTransition = {
                        scaleOut(
                            targetScale     = 0.82f,
                            transformOrigin = TransformOrigin(1f, 0f),
                            animationSpec   = tween(260)
                        ) + fadeOut(tween(200))
                    },
                    popExitTransition = {
                        scaleOut(
                            targetScale     = 0.82f,
                            transformOrigin = TransformOrigin(1f, 0f),
                            animationSpec   = tween(260)
                        ) + fadeOut(tween(200))
                    }
                ) { SettingsScreen() }
                composable<Screen.AddTransaction> {
                    AddTransactionScreen(onBack = { navController.popBackStack() })
                }
            }

            AnimatedVisibility(
                visible = showBottomBar && isNavBarVisible,
                enter = slideInVertically { it } + fadeIn(),
                exit = slideOutVertically { it } + fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
            ) {
                LiquidGlassNavigationBar {
                    bottomNavItems.forEach { item ->
                        val selected = currentDest?.hasRoute(item.screen::class) == true
                        Column(
                            modifier = Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .background(
                                    if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
                                    else Color.Transparent
                                )
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = {
                                        navController.navigate(item.screen) {
                                            popUpTo(Screen.Home) { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    }
                                )
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = item.label,
                                tint = if (selected) MaterialTheme.colorScheme.primary
                                       else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = item.label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (selected) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // Close button to hide nav bar when not needed
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = { isNavBarVisible = false }
                            )
                            .padding(8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close navigation",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            if (showBottomBar && !isNavBarVisible && !isOnHome) {
                LiquidGlassCard(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .navigationBarsPadding()
                        .padding(16.dp),
                    spec = LiquidGlassStyles.fab,
                    onClick = { isNavBarVisible = true }
                ) { contentModifier ->
                    Icon(
                        imageVector = Icons.Default.Menu,
                        contentDescription = "Open navigation",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = contentModifier.size(22.dp)
                    )
                }
            }
        }
    } // end Scaffold
    } // end if (startDestination != null)

        SplashMotionOverlay(
            visible = showSplash,
            onFinished = { showSplash = false }
        )
    } // end outer Box

    // Detected expense bottom sheet
    detectedExpense?.let { expense ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

        ModalBottomSheet(
            onDismissRequest = { detectedExpense = null },
            sheetState       = sheetState,
            dragHandle       = { BottomSheetDefaults.DragHandle() }
        ) {
            DetectedExpenseSheet(
                expense           = expense,
                amount            = editAmount,
                title             = editTitle,
                category          = editCategory,
                isExpense         = editIsExpense,
                currency          = expense.currency,
                onAmountChange    = { editAmount = it },
                onTitleChange     = { editTitle = it },
                onCategoryChange  = { editCategory = it },
                onIsExpenseChange = { editIsExpense = it },
                onConfirm = {
                    val amt = editAmount.toDoubleOrNull() ?: return@DetectedExpenseSheet
                    scope.launch {
                        addTransaction(
                            Transaction(
                                amount   = amt,
                                title    = editTitle.ifBlank { "Expense" },
                                category = editCategory.name.lowercase(),
                                type     = if (editIsExpense) TransactionType.EXPENSE
                                           else TransactionType.INCOME
                            )
                        )
                        detectedExpense = null
                    }
                },
                onDismiss = { detectedExpense = null }
            )
        }
    }
}

@Composable
private fun DetectedExpenseSheet(
    expense: DetectedExpense,
    amount: String,
    title: String,
    category: Category,
    isExpense: Boolean,
    currency: String,
    onAmountChange: (String) -> Unit,
    onTitleChange: (String) -> Unit,
    onCategoryChange: (Category) -> Unit,
    onIsExpenseChange: (Boolean) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    Column(
        modifier            = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier          = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text  = if (expense.source == DetectedExpenseSource.SMS) "SMS Detected" else "Notification Detected",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    "Add to Save.it?",
                    style      = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Text(
            text  = expense.rawText.take(120) + if (expense.rawText.length > 120) "…" else "",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Row(
            modifier              = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment     = Alignment.CenterVertically
        ) {
            Text(if (isExpense) "Expense" else "Income", style = MaterialTheme.typography.bodyLarge)
            Switch(checked = isExpense, onCheckedChange = onIsExpenseChange)
        }

        OutlinedTextField(
            value         = amount,
            onValueChange = onAmountChange,
            label         = { Text("Amount ($currency)") },
            shape         = MaterialTheme.shapes.large,
            modifier      = Modifier.fillMaxWidth(),
            singleLine    = true,
            isError       = amount.toDoubleOrNull() == null && amount.isNotBlank()
        )

        OutlinedTextField(
            value         = title,
            onValueChange = onTitleChange,
            label         = { Text("Description") },
            shape         = MaterialTheme.shapes.large,
            modifier      = Modifier.fillMaxWidth(),
            singleLine    = true
        )

        Text("Category", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding        = PaddingValues(vertical = 2.dp)
        ) {
            items(Category.entries) { cat ->
                FilterChip(
                    selected = category == cat,
                    onClick  = { onCategoryChange(cat) },
                    label    = { Text(cat.label) }
                )
            }
        }

        Row(
            modifier              = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment     = Alignment.CenterVertically
        ) {
            TextButton(onClick = onDismiss) { Text("Dismiss") }
            Spacer(Modifier.width(8.dp))
            Button(
                onClick  = onConfirm,
                shape    = MaterialTheme.shapes.large,
                enabled  = amount.toDoubleOrNull() != null && amount.toDouble() > 0
            ) {
                Text("Add ${if (isExpense) "Expense" else "Income"}")
            }
        }

        Spacer(Modifier.height(16.dp))
    }
}
