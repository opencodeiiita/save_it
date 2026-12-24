package com.phi.nance.ui.screens.budget

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.phi.nance.domain.model.Budget
import com.phi.nance.domain.model.BudgetProgress
import com.phi.nance.domain.model.BudgetStatus
import com.phi.nance.domain.usecase.BudgetRules
import com.phi.nance.ui.components.ledger.sketchCard
import com.phi.nance.ui.theme.HandwrittenFont
import com.phi.nance.ui.theme.Ledger
import com.phi.nance.ui.theme.LedgerTheme
import com.phi.nance.ui.util.formatAmount
import com.phi.nance.ui.util.formatMoney
import org.koin.androidx.compose.koinViewModel
import java.text.DateFormatSymbols

@Composable
fun BudgetScreen(
    onBack: () -> Unit,
    viewModel: BudgetViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    var showEditor by rememberSaveable(state.selectedMonth) {
        mutableStateOf(false)
    }

    var editingBudgetId by rememberSaveable(state.selectedMonth) {
        mutableStateOf<Long?>(null)
    }

    val editingBudget = state.progress?.let { progress ->
        val budgets = listOfNotNull(progress.overall?.budget) +
            progress.categoryProgress.map { it.budget }

        budgets.firstOrNull { it.id == editingBudgetId }
    }

    var deletingBudget by remember(state.selectedMonth) {
        mutableStateOf<Budget?>(null)
    }

    LedgerTheme {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Ledger.colors.paper)
                .safeDrawingPadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onBack) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back"
                            )
                        }

                        Text(
                            text = "Monthly Budget",
                            fontFamily = HandwrittenFont,
                            fontSize = 30.sp,
                            color = Ledger.colors.ink
                        )
                    }
                }

                item {
                    MonthSelector(
                        month = state.selectedMonth,
                        enabled = !state.isSaving,
                        onPrevious = viewModel::previousMonth,
                        onNext = viewModel::nextMonth
                    )
                }

                when {
                    state.isLoading -> {
                        item {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment =
                                    Alignment.CenterHorizontally
                            ) {
                                CircularProgressIndicator()
                                Spacer(Modifier.height(12.dp))
                                Text("Loading monthly budgets...")
                            }
                        }
                    }

                    state.loadError != null -> {
                        item {
                            Text(
                                state.loadError.orEmpty(),
                                color = Ledger.colors.danger
                            )

                            OutlinedButton(
                                onClick = viewModel::retry
                            ) {
                                Text("Try again")
                            }
                        }
                    }

                    else -> {
                        val progress = state.progress

                        if (progress != null) {

                            item {
                                Button(
                                    onClick = {
                                        viewModel.clearActionError()
                                        editingBudgetId = null
                                        showEditor = true
                                    },
                                    enabled = !state.isSaving,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("+ Create budget")
                                }
                            }

                            item {
                                BudgetHeading("Overall budget")
                            }

                            if (progress.overall != null) {
                                item {
                                    BudgetProgressCard(
                                        progress = progress.overall,
                                        currency = state.currency,
                                        enabled = !state.isSaving,
                                        onEdit = {
                                            viewModel.clearActionError()
                                            editingBudgetId =
                                                progress.overall.budget.id
                                            showEditor = true
                                        },
                                        onDelete = {
                                            viewModel.clearActionError()
                                            deletingBudget =
                                                progress.overall.budget
                                        }
                                    )
                                }
                            } else {
                                item {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .sketchCard(
                                                fill = Ledger.colors.sheet,
                                                stroke = Ledger.colors.ink
                                            )
                                            .padding(20.dp),
                                        verticalArrangement =
                                            Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text("Total monthly expenses")

                                        Text(
                                            formatMoney(
                                                progress.totalExpensesThisMonth
                                                    .toDouble(),
                                                state.currency
                                            ),
                                            fontSize = 26.sp,
                                            fontFamily = HandwrittenFont,
                                            color = Ledger.colors.ink
                                        )

                                        Text(
                                            "No overall budget configured.",
                                            color = Ledger.colors.inkMuted
                                        )
                                    }
                                }
                            }

                            item {
                                BudgetHeading("Category budgets")
                            }

                            if (progress.categoryProgress.isEmpty()) {
                                item {
                                    Text(
                                        "No category budgets yet. Create one to track category spending.",
                                        color = Ledger.colors.inkMuted
                                    )
                                }
                            }

                            items(
                                progress.categoryProgress,
                                key = { it.budget.id }
                            ) { categoryProgress ->

                                BudgetProgressCard(
                                    progress = categoryProgress,
                                    currency = state.currency,
                                    enabled = !state.isSaving,
                                    onEdit = {
                                        viewModel.clearActionError()
                                        editingBudgetId =
                                            categoryProgress.budget.id
                                        showEditor = true
                                    },
                                    onDelete = {
                                        viewModel.clearActionError()
                                        deletingBudget =
                                            categoryProgress.budget
                                    }
                                )
                            }

                            if (!progress.hasAnyBudget) {
                                item {
                                    Text(
                                        "Start by creating your first monthly budget.",
                                        color = Ledger.colors.inkMuted
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (showEditor && (editingBudgetId == null || editingBudget != null)) {
            BudgetEditorDialog(
                budget = editingBudget,
                currency = state.currency,
                isSaving = state.isSaving,
                error = state.actionError,
                onDismiss = {
                    showEditor = false
                    viewModel.clearActionError()
                },
                onClearError = viewModel::clearActionError,
                onSave = { amount, category ->
                    viewModel.saveBudget(
                        month = state.selectedMonth,
                        amountText = amount,
                        category = category,
                        existingId = editingBudget?.id,
                        onSaved = { showEditor = false }
                    )
                }
            )
        }

        deletingBudget?.let { budget ->
            DeleteBudgetDialog(
                budget = budget,
                isSaving = state.isSaving,
                error = state.actionError,
                onDismiss = {
                    deletingBudget = null
                    viewModel.clearActionError()
                },
                onConfirm = {
                    viewModel.deleteBudget(budget) {
                        deletingBudget = null
                    }
                }
            )
        }
    }
}

@Composable
private fun MonthSelector(
    month: BudgetMonth,
    enabled: Boolean,
    onPrevious: () -> Unit,
    onNext: () -> Unit
) {
    val monthName = DateFormatSymbols().months[month.month - 1]

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .sketchCard(
                fill = Ledger.colors.sheet,
                stroke = Ledger.colors.ink
            )
            .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onPrevious,
            enabled = enabled &&
                !(month.year == BudgetRules.YEARS.first &&
                    month.month == 1)
        ) {
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                contentDescription = "Previous month"
            )
        }

        Text(
            text = "$monthName ${month.year}",
            modifier = Modifier.weight(1f),
            fontFamily = HandwrittenFont,
            fontSize = 24.sp,
            textAlign = TextAlign.Center,
            color = Ledger.colors.ink
        )

        IconButton(
            onClick = onNext,
            enabled = enabled &&
                !(month.year == BudgetRules.YEARS.last &&
                    month.month == 12)
        ) {
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "Next month"
            )
        }
    }
}

@Composable
private fun BudgetHeading(title: String) {
    Text(
        text = title,
        fontFamily = HandwrittenFont,
        fontSize = 24.sp,
        color = Ledger.colors.ink
    )
}

@Composable
private fun BudgetProgressCard(
    progress: BudgetProgress,
    currency: String,
    enabled: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val statusColor = budgetStatusColor(progress.status)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .sketchCard(
                fill = Ledger.colors.sheet,
                stroke = Ledger.colors.ink
            )
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = progress.category?.label ?: "Monthly budget",
            fontSize = 24.sp,
            fontFamily = HandwrittenFont,
            color = Ledger.colors.ink
        )

        Text(
            text = formatMoney(
                progress.totalBudget.toDouble(),
                currency
            ),
            fontSize = 30.sp,
            fontFamily = HandwrittenFont,
            color = Ledger.colors.ink
        )

        Text(
            text = "${formatAmount(progress.utilizationPercent)}% used — ${progress.status.label}",
            color = statusColor
        )

        LinearProgressIndicator(
            progress = {
                (progress.utilizationPercent / 100)
                    .toFloat()
                    .coerceIn(0f, 1f)
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp),
            color = statusColor,
            trackColor = Ledger.colors.rule
        )

        HorizontalDivider(color = Ledger.colors.rule)

        Text(
            "Spent: ${formatMoney(progress.totalSpent.toDouble(), currency)}"
        )

        Text(
            "Remaining: ${formatMoney(progress.remaining.toDouble(), currency)}"
        )

        if (progress.status == BudgetStatus.EXCEEDED) {
            Text(
                text = "Overspent: ${formatMoney(progress.exceeded.toDouble(), currency)}",
                color = Ledger.colors.danger
            )
        }

        TextButton(
            onClick = onEdit,
            enabled = enabled
        ) {
            Text("Edit budget")
        }

        TextButton(
            onClick = onDelete,
            enabled = enabled
        ) {
            Text(
                "Delete budget",
                color = Ledger.colors.danger
            )
        }
    }
}

@Composable
private fun budgetStatusColor(status: BudgetStatus): Color {
    val colors = Ledger.colors
    val dark = colors.paper.luminance() < 0.5f

    return when (status) {
        BudgetStatus.SAFE -> colors.income

        BudgetStatus.WARNING ->
            if (dark) Color(0xFFFFDF70)
            else Color(0xFF806000)

        BudgetStatus.CRITICAL -> colors.warning

        BudgetStatus.LIMIT_REACHED -> colors.accent

        BudgetStatus.EXCEEDED -> colors.danger
    }
}