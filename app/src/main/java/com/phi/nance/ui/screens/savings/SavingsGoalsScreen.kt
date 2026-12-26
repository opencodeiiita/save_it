package com.phi.nance.ui.screens.savings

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.phi.nance.domain.model.Money
import com.phi.nance.domain.model.SavingsGoalProgress
import com.phi.nance.domain.model.SavingsGoalStatus
import com.phi.nance.ui.components.ledger.penUnderline
import com.phi.nance.ui.components.ledger.sketchCard
import com.phi.nance.ui.screens.home.formatCurrency
import com.phi.nance.ui.theme.HandwrittenFont
import com.phi.nance.ui.theme.Ledger
import com.phi.nance.ui.theme.LedgerTheme
import com.phi.nance.ui.util.DatePattern
import com.phi.nance.ui.util.formatDate
import org.koin.androidx.compose.koinViewModel

@Composable
fun SavingsGoalsScreen(
    onBack: () -> Unit,
    onGoalClick: (Long) -> Unit,
    viewModel: SavingsGoalsViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    var showGoalEditor by rememberSaveable { mutableStateOf(false) }
    var editingGoalId by rememberSaveable { mutableStateOf<Long?>(null) }
    var contributingGoalId by rememberSaveable { mutableStateOf<Long?>(null) }
    var deletingGoalId by rememberSaveable { mutableStateOf<Long?>(null) }

    val editingGoal = editingGoalId?.let { id ->
        state.goals.firstOrNull { it.goal.id == id }?.goal
    }
    val contributingGoal = contributingGoalId?.let { id ->
        state.goals.firstOrNull { it.goal.id == id }?.goal
    }
    val deletingGoalProgress = deletingGoalId?.let { id ->
        state.goals.firstOrNull { it.goal.id == id }
    }

    LedgerTheme {
        val colors = Ledger.colors
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.paper)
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
                item(key = "header") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = colors.ink
                            )
                        }
                        Text(
                            text = "Savings Goals",
                            fontFamily = HandwrittenFont,
                            fontSize = 25.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = colors.ink,
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 8.dp)
                                .penUnderline(colors.accent)
                        )
                        Button(
                            onClick = {
                                viewModel.clearActionError()
                                editingGoalId = null
                                showGoalEditor = true
                            },
                            enabled = !state.isSaving,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Text("New Goal", modifier = Modifier.padding(start = 4.dp), maxLines = 1)
                        }
                    }
                }

                when {
                    state.isLoading -> {
                        item(key = "loading") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(32.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CircularProgressIndicator()
                                Text(
                                    text = "Loading savings goals...",
                                    color = colors.inkMuted
                                )
                            }
                        }
                    }

                    state.loadError != null -> {
                        item(key = "error") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .sketchCard(fill = colors.sheet, stroke = colors.danger)
                                    .padding(20.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = state.loadError.orEmpty(),
                                    color = colors.danger
                                )
                                OutlinedButton(onClick = viewModel::retry) {
                                    Text("Try again")
                                }
                            }
                        }
                    }

                    state.goals.isEmpty() -> {
                        item(key = "empty") {
                            EmptyGoalsCard(
                                onCreateGoal = {
                                    viewModel.clearActionError()
                                    editingGoalId = null
                                    showGoalEditor = true
                                }
                            )
                        }
                    }

                    else -> {
                        item(key = "summary") {
                            SavingsSummaryCard(uiState = state)
                        }

                        items(
                            items = state.goals,
                            key = { it.goal.id }
                        ) { progress ->
                            SavingsGoalCard(
                                progress = progress,
                                currency = state.currency,
                                enabled = !state.isSaving,
                                onOpenDetail = { onGoalClick(progress.goal.id) },
                                onContribute = {
                                    viewModel.clearActionError()
                                    contributingGoalId = progress.goal.id
                                },
                                onEdit = {
                                    viewModel.clearActionError()
                                    editingGoalId = progress.goal.id
                                    showGoalEditor = true
                                },
                                onDelete = {
                                    viewModel.clearActionError()
                                    deletingGoalId = progress.goal.id
                                }
                            )
                        }
                    }
                }
            }
        }

        if (showGoalEditor && (editingGoalId == null || editingGoal != null)) {
            GoalEditorDialog(
                goal = editingGoal,
                currency = state.currency,
                isSaving = state.isSaving,
                error = state.actionError,
                onDismiss = {
                    showGoalEditor = false
                    editingGoalId = null
                    viewModel.clearActionError()
                },
                onClearError = viewModel::clearActionError,
                onSave = { name, amountText, targetDate ->
                    viewModel.saveGoal(
                        name = name,
                        targetAmountText = amountText,
                        targetDate = targetDate,
                        existingGoal = editingGoal,
                        onSaved = {
                            showGoalEditor = false
                            editingGoalId = null
                        }
                    )
                }
            )
        }

        contributingGoal?.let { goal ->
            ContributionEditorDialog(
                goalName = goal.name,
                contribution = null,
                currency = state.currency,
                isSaving = state.isSaving,
                error = state.actionError,
                onDismiss = {
                    contributingGoalId = null
                    viewModel.clearActionError()
                },
                onClearError = viewModel::clearActionError,
                onSave = { amountText, note ->
                    viewModel.addContribution(
                        goalId = goal.id,
                        amountText = amountText,
                        note = note,
                        onSaved = { contributingGoalId = null }
                    )
                }
            )
        }

        deletingGoalProgress?.let { progress ->
            DeleteGoalDialog(
                goal = progress.goal,
                contributionCount = progress.contributions.size,
                isSaving = state.isSaving,
                error = state.actionError,
                onDismiss = {
                    deletingGoalId = null
                    viewModel.clearActionError()
                },
                onConfirm = {
                    viewModel.deleteGoal(progress.goal.id) {
                        deletingGoalId = null
                    }
                }
            )
        }
    }
}

@Composable
private fun EmptyGoalsCard(onCreateGoal: () -> Unit) {
    val colors = Ledger.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .sketchCard(fill = colors.sheet, stroke = colors.inkMuted, corner = 20.dp, seed = 9)
            .padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = Icons.Outlined.Savings,
            contentDescription = null,
            tint = colors.accent,
            modifier = Modifier.size(44.dp)
        )
        Text(
            text = "No savings goals yet",
            fontFamily = HandwrittenFont,
            fontSize = 26.sp,
            color = colors.ink,
            textAlign = TextAlign.Center
        )
        Text(
            text = "Set a goal for a new laptop, a trip with friends, or an emergency fund. Contributions stay separate from regular expenses and budgets.",
            style = MaterialTheme.typography.bodyMedium,
            color = colors.inkMuted,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(4.dp))
        Button(onClick = onCreateGoal) {
            Text("+ Create your first goal")
        }
    }
}

@Composable
private fun SavingsGoalCard(
    progress: SavingsGoalProgress,
    currency: String,
    enabled: Boolean,
    onOpenDetail: () -> Unit,
    onContribute: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = Ledger.colors
    val locale = LocalLocale.current.platformLocale
    val goal = progress.goal
    val seed = (goal.id.toInt().coerceAtLeast(1) * 7)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onOpenDetail)
            .sketchCard(fill = colors.sheet, stroke = colors.ink, corner = 18.dp, seed = seed)
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = goal.name,
                fontFamily = HandwrittenFont,
                fontSize = 25.sp,
                lineHeight = 30.sp,
                color = colors.ink,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            GoalStatusBadge(status = progress.status)
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Text(
                text = formatCurrency(progress.savedAmount.toDouble(), currency),
                fontFamily = HandwrittenFont,
                fontSize = 28.sp,
                color = colors.ink
            )
            Text(
                text = "of ${formatCurrency(progress.targetAmount.toDouble(), currency)}",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.inkMuted
            )
        }

        SavingsProgressBar(
            completionPercent = progress.completionPercent,
            status = progress.status,
            seed = seed
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Top
        ) {
            Text(
                text = "${formatCompletionPercent(progress.completionPercent)} funded",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = savingsStatusColor(progress.status),
                maxLines = 1
            )
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "Remaining: ${formatCurrency(progress.remainingAmount.toDouble(), currency)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.inkMuted,
                    textAlign = TextAlign.End
                )
                if (progress.excessAmount > Money.ZERO) {
                    Text(
                        text = "${formatCurrency(progress.excessAmount.toDouble(), currency)} in excess",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.income,
                        textAlign = TextAlign.End
                    )
                }
            }
        }

        goal.targetDate?.let { deadline ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.CalendarToday,
                    contentDescription = null,
                    tint = if (progress.status == SavingsGoalStatus.OVERDUE) colors.danger else colors.inkMuted,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Target date: ${formatDate(deadline, DatePattern.DAY_MONTH_YEAR, locale)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (progress.status == SavingsGoalStatus.OVERDUE) colors.danger else colors.inkMuted
                )
            }
        }

        HorizontalDivider(color = colors.inkMuted.copy(alpha = 0.25f))

        val compactPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onContribute, enabled = enabled, contentPadding = compactPadding) {
                Text("+ Add", maxLines = 1)
            }
            TextButton(onClick = onOpenDetail, contentPadding = compactPadding) {
                Text("History (${progress.contributions.size})", maxLines = 1)
            }
            TextButton(onClick = onEdit, enabled = enabled, contentPadding = compactPadding) {
                Text("Edit", maxLines = 1)
            }
            TextButton(onClick = onDelete, enabled = enabled, contentPadding = compactPadding) {
                Text("Delete", color = colors.danger, maxLines = 1)
            }
        }
    }
}
