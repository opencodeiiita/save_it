package com.phi.nance.ui.screens.savings

import androidx.compose.foundation.background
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.phi.nance.domain.model.Money
import com.phi.nance.domain.model.SavingsContribution
import com.phi.nance.domain.model.SavingsGoalProgress
import com.phi.nance.domain.model.SavingsGoalStatus
import com.phi.nance.ui.components.ledger.ledgerLine
import com.phi.nance.ui.components.ledger.penUnderline
import com.phi.nance.ui.components.ledger.sketchCard
import com.phi.nance.ui.screens.home.formatCurrency
import com.phi.nance.ui.theme.HandwrittenFont
import com.phi.nance.ui.theme.Ledger
import com.phi.nance.ui.theme.LedgerTheme
import com.phi.nance.ui.util.DatePattern
import com.phi.nance.ui.util.formatDate
import com.phi.nance.ui.util.formatDayHeader
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun SavingsGoalDetailScreen(
    goalId: Long,
    onBack: () -> Unit,
    viewModel: SavingsGoalDetailViewModel = koinViewModel(
        key = "savings_goal_$goalId",
        parameters = { parametersOf(goalId) }
    )
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val progress = state.progress

    var showEditGoal by rememberSaveable(goalId) { mutableStateOf(false) }
    var showDeleteGoal by rememberSaveable(goalId) { mutableStateOf(false) }
    var showContributionEditor by rememberSaveable(goalId) { mutableStateOf(false) }
    var editingContributionId by rememberSaveable(goalId) { mutableStateOf<Long?>(null) }
    var deletingContributionId by rememberSaveable(goalId) { mutableStateOf<Long?>(null) }

    val contributions = progress?.contributions.orEmpty()
    val editingContribution = editingContributionId?.let { id ->
        contributions.firstOrNull { it.id == id }
    }
    val deletingContribution = deletingContributionId?.let { id ->
        contributions.firstOrNull { it.id == id }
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
                item(key = "top_bar") {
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
                            text = progress?.goal?.name ?: "Goal Details",
                            fontFamily = HandwrittenFont,
                            fontSize = 28.sp,
                            color = colors.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f)
                                .penUnderline(colors.accent)
                        )
                        if (progress != null) {
                            IconButton(
                                onClick = {
                                    viewModel.clearActionError()
                                    showEditGoal = true
                                },
                                enabled = !state.isSaving
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Edit,
                                    contentDescription = "Edit goal",
                                    tint = colors.ink
                                )
                            }
                            IconButton(
                                onClick = {
                                    viewModel.clearActionError()
                                    showDeleteGoal = true
                                },
                                enabled = !state.isSaving
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Delete,
                                    contentDescription = "Delete goal",
                                    tint = colors.danger
                                )
                            }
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
                                Text("Loading goal details...", color = colors.inkMuted)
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
                                Text(state.loadError.orEmpty(), color = colors.danger)
                                OutlinedButton(onClick = viewModel::retry) {
                                    Text("Try again")
                                }
                            }
                        }
                    }

                    state.isMissing || progress == null -> {
                        item(key = "missing") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .sketchCard(fill = colors.sheet, stroke = colors.inkMuted)
                                    .padding(24.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = "Savings goal not found",
                                    fontFamily = HandwrittenFont,
                                    fontSize = 24.sp,
                                    color = colors.ink
                                )
                                Text(
                                    text = "This goal may have been deleted.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.inkMuted
                                )
                                Button(onClick = onBack) {
                                    Text("Back to Savings Goals")
                                }
                            }
                        }
                    }

                    else -> {
                        item(key = "hero") {
                            GoalDetailHeroCard(
                                progress = progress,
                                currency = state.currency,
                                enabled = !state.isSaving,
                                onAddContribution = {
                                    viewModel.clearActionError()
                                    editingContributionId = null
                                    showContributionEditor = true
                                }
                            )
                        }

                        item(key = "history_heading") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Contribution History",
                                    fontFamily = HandwrittenFont,
                                    fontSize = 24.sp,
                                    color = colors.ink
                                )
                                Text(
                                    text = "${contributions.size} ${if (contributions.size == 1) "entry" else "entries"}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.inkMuted
                                )
                            }
                        }

                        if (contributions.isEmpty()) {
                            item(key = "empty_contributions") {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .sketchCard(fill = colors.sheet, stroke = colors.inkMuted, seed = 41)
                                        .padding(20.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "No contributions yet",
                                        fontFamily = HandwrittenFont,
                                        fontSize = 22.sp,
                                        color = colors.ink
                                    )
                                    Text(
                                        text = "Add your first contribution above to start building towards ${progress.goal.name}.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.inkMuted
                                    )
                                }
                            }
                        } else {
                            items(
                                items = contributions,
                                key = { it.id }
                            ) { contribution ->
                                ContributionHistoryRow(
                                    contribution = contribution,
                                    currency = state.currency,
                                    enabled = !state.isSaving,
                                    onEdit = {
                                        viewModel.clearActionError()
                                        editingContributionId = contribution.id
                                        showContributionEditor = true
                                    },
                                    onDelete = {
                                        viewModel.clearActionError()
                                        deletingContributionId = contribution.id
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        if (showEditGoal && progress != null) {
            GoalEditorDialog(
                goal = progress.goal,
                currency = state.currency,
                isSaving = state.isSaving,
                error = state.actionError,
                onDismiss = {
                    showEditGoal = false
                    viewModel.clearActionError()
                },
                onClearError = viewModel::clearActionError,
                onSave = { name, amountText, targetDate ->
                    viewModel.updateGoal(
                        name = name,
                        targetAmountText = amountText,
                        targetDate = targetDate,
                        onSaved = { showEditGoal = false }
                    )
                }
            )
        }

        if (showDeleteGoal && progress != null) {
            DeleteGoalDialog(
                goal = progress.goal,
                contributionCount = contributions.size,
                isSaving = state.isSaving,
                error = state.actionError,
                onDismiss = {
                    showDeleteGoal = false
                    viewModel.clearActionError()
                },
                onConfirm = {
                    viewModel.deleteGoal(
                        onDeleted = {
                            showDeleteGoal = false
                            onBack()
                        }
                    )
                }
            )
        }

        if (showContributionEditor && progress != null && (editingContributionId == null || editingContribution != null)) {
            ContributionEditorDialog(
                goalName = progress.goal.name,
                contribution = editingContribution,
                currency = state.currency,
                isSaving = state.isSaving,
                error = state.actionError,
                onDismiss = {
                    showContributionEditor = false
                    editingContributionId = null
                    viewModel.clearActionError()
                },
                onClearError = viewModel::clearActionError,
                onSave = { amountText, note ->
                    viewModel.saveContribution(
                        amountText = amountText,
                        note = note,
                        existingContribution = editingContribution,
                        onSaved = {
                            showContributionEditor = false
                            editingContributionId = null
                        }
                    )
                }
            )
        }

        deletingContribution?.let { contribution ->
            DeleteContributionDialog(
                contribution = contribution,
                currency = state.currency,
                isSaving = state.isSaving,
                error = state.actionError,
                onDismiss = {
                    deletingContributionId = null
                    viewModel.clearActionError()
                },
                onConfirm = {
                    viewModel.deleteContribution(
                        contributionId = contribution.id,
                        onDeleted = { deletingContributionId = null }
                    )
                }
            )
        }
    }
}

@Composable
private fun GoalDetailHeroCard(
    progress: SavingsGoalProgress,
    currency: String,
    enabled: Boolean,
    onAddContribution: () -> Unit
) {
    val colors = Ledger.colors
    val locale = LocalLocale.current.platformLocale
    val goal = progress.goal

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .sketchCard(
                fill = colors.sheet,
                stroke = colors.ink,
                corner = 20.dp,
                seed = (goal.id.toInt().coerceAtLeast(1) * 11)
            )
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            GoalStatusBadge(status = progress.status)
            goal.targetDate?.let { deadline ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CalendarToday,
                        contentDescription = null,
                        tint = if (progress.status == SavingsGoalStatus.OVERDUE) colors.danger else colors.inkMuted,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = formatDate(deadline, DatePattern.DAY_MONTH_YEAR, locale),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (progress.status == SavingsGoalStatus.OVERDUE) colors.danger else colors.inkMuted
                    )
                }
            } ?: Text(
                text = "No deadline",
                style = MaterialTheme.typography.bodySmall,
                color = colors.inkMuted
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = formatCurrency(progress.savedAmount.toDouble(), currency),
                fontFamily = HandwrittenFont,
                fontSize = 38.sp,
                lineHeight = 42.sp,
                color = colors.ink
            )
            Text(
                text = "saved of ${formatCurrency(progress.targetAmount.toDouble(), currency)} target",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.inkMuted
            )
        }

        SavingsProgressBar(
            completionPercent = progress.completionPercent,
            status = progress.status,
            seed = (goal.id.toInt().coerceAtLeast(1) * 13)
        )

        Text(
            text = "${formatCompletionPercent(progress.completionPercent)} completed",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = savingsStatusColor(progress.status)
        )

        HorizontalDivider(color = colors.inkMuted.copy(alpha = 0.25f))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Remaining",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.inkMuted
                )
                Text(
                    text = formatCurrency(progress.remainingAmount.toDouble(), currency),
                    fontFamily = HandwrittenFont,
                    fontSize = 22.sp,
                    color = colors.ink
                )
            }

            if (progress.excessAmount > Money.ZERO) {
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "Excess saved",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.income
                    )
                    Text(
                        text = "+${formatCurrency(progress.excessAmount.toDouble(), currency)}",
                        fontFamily = HandwrittenFont,
                        fontSize = 22.sp,
                        color = colors.income
                    )
                }
            } else {
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "Target",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.inkMuted
                    )
                    Text(
                        text = formatCurrency(progress.targetAmount.toDouble(), currency),
                        fontFamily = HandwrittenFont,
                        fontSize = 22.sp,
                        color = colors.ink
                    )
                }
            }
        }

        Spacer(Modifier.height(2.dp))

        Button(
            onClick = onAddContribution,
            enabled = enabled,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Text("Add Contribution", modifier = Modifier.padding(start = 6.dp))
        }
    }
}

@Composable
private fun ContributionHistoryRow(
    contribution: SavingsContribution,
    currency: String,
    enabled: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = Ledger.colors
    val locale = LocalLocale.current.platformLocale
    val dayLabel = formatDayHeader(contribution.timestamp, locale = locale)
    val timeLabel = formatDate(contribution.timestamp, DatePattern.TIME, locale)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .ledgerLine(colors.rule, colors.margin, 24.dp)
            .padding(start = 34.dp, top = 12.dp, bottom = 12.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = "+${formatCurrency(contribution.amount.toDouble(), currency)}",
                fontFamily = HandwrittenFont,
                fontSize = 22.sp,
                color = colors.income
            )
            contribution.note?.let { note ->
                Text(
                    text = note,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.ink,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = "$dayLabel · $timeLabel",
                style = MaterialTheme.typography.bodySmall,
                color = colors.inkMuted
            )
        }

        IconButton(onClick = onEdit, enabled = enabled) {
            Icon(
                imageVector = Icons.Outlined.Edit,
                contentDescription = "Edit contribution",
                tint = colors.inkMuted
            )
        }
        IconButton(onClick = onDelete, enabled = enabled) {
            Icon(
                imageVector = Icons.Outlined.Delete,
                contentDescription = "Delete contribution",
                tint = colors.danger
            )
        }
    }
}
