package com.phi.nance.ui.screens.savings

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.phi.nance.domain.model.SavingsGoalStatus
import com.phi.nance.ui.components.ledger.drawHatchedBar
import com.phi.nance.ui.components.ledger.sketchCard
import com.phi.nance.ui.components.ledger.sketchRoundRect
import com.phi.nance.ui.screens.home.formatCurrency
import com.phi.nance.ui.theme.HandwrittenFont
import com.phi.nance.ui.theme.Ledger
import com.phi.nance.ui.util.formatAmount

@Composable
internal fun savingsStatusColor(status: SavingsGoalStatus): Color {
    val colors = Ledger.colors
    return when (status) {
        SavingsGoalStatus.NOT_STARTED -> colors.inkMuted
        SavingsGoalStatus.IN_PROGRESS -> colors.accent
        SavingsGoalStatus.COMPLETED -> colors.income
        SavingsGoalStatus.OVERDUE -> colors.danger
    }
}

internal fun SavingsGoalStatus.displayLabel(): String = when (this) {
    SavingsGoalStatus.NOT_STARTED -> "Not Started"
    SavingsGoalStatus.IN_PROGRESS -> "In Progress"
    SavingsGoalStatus.COMPLETED -> "Completed"
    SavingsGoalStatus.OVERDUE -> "Overdue"
}

internal fun formatCompletionPercent(percent: Double): String = "${formatAmount(percent)}%"

@Composable
internal fun GoalStatusBadge(
    status: SavingsGoalStatus,
    modifier: Modifier = Modifier
) {
    val statusColor = savingsStatusColor(status)
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(statusColor.copy(alpha = 0.14f))
            .border(1.dp, statusColor.copy(alpha = 0.45f), RoundedCornerShape(999.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = status.displayLabel(),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = statusColor,
            maxLines = 1
        )
    }
}

@Composable
internal fun SavingsProgressBar(
    completionPercent: Double,
    status: SavingsGoalStatus,
    seed: Int,
    modifier: Modifier = Modifier
) {
    val colors = Ledger.colors
    val barColor = savingsStatusColor(status)
    val cappedFraction = (completionPercent / 100.0).toFloat().coerceIn(0f, 1f)
    val animatedFraction by animateFloatAsState(
        targetValue = cappedFraction,
        animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing),
        label = "goal_progress_$seed"
    )
    val spokenPercent = formatCompletionPercent(completionPercent)

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(20.dp)
            .semantics {
                contentDescription = "Savings progress $spokenPercent"
                progressBarRangeInfo = ProgressBarRangeInfo(
                    current = cappedFraction,
                    range = 0f..1f
                )
            }
    ) {
        val inset = 1.dp.toPx()
        val area = Size(size.width - inset * 2, size.height - inset * 2)
        val origin = Offset(inset, inset)
        val corner = area.height / 2f

        if (animatedFraction > 0f) {
            drawHatchedBar(
                topLeft = origin,
                size = area.copy(width = area.width * animatedFraction),
                color = barColor,
                corner = corner,
                seed = seed
            )
        }
        drawPath(
            path = sketchRoundRect(origin, area, corner, 1.dp.toPx(), seed = seed + 17),
            color = colors.ink,
            style = Stroke(1.4.dp.toPx())
        )
    }
}

@Composable
internal fun SavingsSummaryCard(
    uiState: SavingsGoalsUiState,
    modifier: Modifier = Modifier
) {
    val colors = Ledger.colors
    val statusSummary = buildList {
        if (uiState.activeCount > 0) add("${uiState.activeCount} active")
        if (uiState.completedCount > 0) add("${uiState.completedCount} completed")
        if (uiState.overdueCount > 0) add("${uiState.overdueCount} overdue")
    }.joinToString(" · ")

    Column(
        modifier = modifier
            .fillMaxWidth()
            .sketchCard(
                fill = colors.sheet,
                stroke = colors.ink,
                corner = 20.dp,
                seed = 31
            )
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "Total Saved Across Goals",
            style = MaterialTheme.typography.bodyMedium,
            color = colors.inkMuted
        )

        Text(
            text = formatCurrency(uiState.totalSaved.toDouble(), uiState.currency),
            fontFamily = HandwrittenFont,
            fontSize = 36.sp,
            lineHeight = 42.sp,
            color = colors.ink
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Text(
                text = "Target: ${formatCurrency(uiState.totalTarget.toDouble(), uiState.currency)}",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.inkMuted
            )
            if (statusSummary.isNotEmpty()) {
                Text(
                    text = statusSummary,
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.accent,
                    textAlign = TextAlign.End,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Text(
            text = "Tracked separately from daily expenses, accounts, and budgets",
            style = MaterialTheme.typography.bodySmall,
            color = colors.inkMuted
        )
    }
}
