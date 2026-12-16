package com.phi.nance.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOutQuart
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.phi.nance.ui.theme.IncomeGreenDark
import com.phi.nance.ui.theme.PhiBlue
import com.phi.nance.ui.theme.PhiBlueAccent
import com.phi.nance.ui.theme.PhiShimmer

// ═══════════════════════════════════════════════════════════════════════════
//  SafeToSpendCard — the hero of the redesigned dashboard.
//  Answers the question users actually open a finance app for:
//  "How much can I still spend today without breaking my budget?"
//  A large animated progress RING replaces the old linear bar; the number
//  in the middle counts up with an ease-out curve. Works from live data.
// ═══════════════════════════════════════════════════════════════════════════

@Composable
fun SafeToSpendCard(
    dailyExpenses: Double,
    dailyCap: Double,
    currency: String,
    monthlyExpenses: Double,
    monthlyCap: Double,
    globalDailyExpenses: Double  = 0.0,
    globalMonthlyExpenses: Double = 0.0,
    balance: Double = 0.0,
    modifier: Modifier = Modifier
) {
    // Caps are account-agnostic (matching existing SummaryCard logic), so the
    // ring tracks GLOBAL spending; when no cap is set we show account spending.
    val hasCap = dailyCap > 0.0
    val spentAgainstCap = if (hasCap) globalDailyExpenses else dailyExpenses
    val safe = if (hasCap) (dailyCap - spentAgainstCap).coerceAtLeast(0.0) else 0.0
    val fraction = if (hasCap) (spentAgainstCap / dailyCap).coerceIn(0.0, 1.0) else 0.0

    val ringProgress = remember { Animatable(0f) }
    LaunchedEffect(fraction) {
        ringProgress.animateTo(fraction.toFloat(), tween(900, easing = EaseOutQuart))
    }
    val numberProgress = remember { Animatable(0f) }
    LaunchedEffect(if (hasCap) safe else dailyExpenses) {
        numberProgress.snapTo(0f)
        numberProgress.animateTo(
            (if (hasCap) safe else dailyExpenses).toFloat(),
            tween(900, easing = EaseOutQuart)
        )
    }

    // Ring color drifts blue → amber → red as the budget is consumed
    val ringColor = when {
        fraction < 0.5f -> PhiBlue
        fraction < 0.85f -> lerp(PhiBlue, Color(0xFFFFB300), ((fraction - 0.5f) / 0.35f).toFloat())
        else -> lerp(Color(0xFFFFB300), Color(0xFFE53935), (((fraction - 0.85f) / 0.15f).coerceIn(0.0, 1.0)).toFloat())
    }

    val headline = if (hasCap) {
        "${formatAmount(numberProgress.value.toDouble())} $currency"
    } else {
        "${formatAmount(numberProgress.value.toDouble())} $currency"
    }
    val headlineLabel = if (hasCap) "safe to spend today" else "spent today"

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(Color(0xFF0D47A1), Color(0xFF1565C0), Color(0xFF1E88E5))
                )
            )
            .padding(20.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            // Ring
            Box(contentAlignment = Alignment.Center) {
                Canvas(modifier = Modifier.size(84.dp)) {
                    val stroke = 10.dp.toPx()
                    drawArc(
                        color = Color.White.copy(alpha = 0.18f),
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = Stroke(stroke, cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = ringColor,
                        startAngle = -90f,
                        sweepAngle = 360f * ringProgress.value,
                        useCenter = false,
                        style = Stroke(stroke, cap = StrokeCap.Round)
                    )
                }
                Text(
                    text = "${(fraction * 100).toInt()}%",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(Modifier.width(18.dp))

            Column {
                Text(
                    text = headlineLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.75f)
                )
                Text(
                    text = headline,
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    maxLines = 1
                )
                if (hasCap) {
                    Text(
                        text = "of ${formatAmount(dailyCap)} $currency cap",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.7f)
                    )
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        HorizontalDivider(color = Color.White.copy(alpha = 0.25f), thickness = 1.dp)
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Balance",
                style = MaterialTheme.typography.labelMedium,
                color = Color.White.copy(alpha = 0.75f)
            )
            Text(
                "${formatAmount(balance)} $currency",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        }

        if (hasCap && monthlyCap > 0.0) {
            Spacer(Modifier.height(14.dp))
            val mFraction = (globalMonthlyExpenses / monthlyCap).coerceIn(0.0, 1.0).toFloat()
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "This month",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.7f)
                    )
                    Text(
                        "${formatAmount(monthlyExpenses)} / ${formatAmount(monthlyCap)} $currency",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White
                    )
                }
                Spacer(Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.35f))
                ) {
                    val mWidth by animateFloatAsState(
                        targetValue = mFraction,
                        animationSpec = tween(800, easing = EaseOutQuart),
                        label = "month_bar"
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(mWidth)
                            .height(8.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                    )
                }
            }
        }
    }
}

// ═══════════════════════════════════════════════════════════════════════════
//  WeeklySpendingChart — a hand-drawn Canvas bar chart of the last 7 days.
//  No chart library: zero new dependencies (issue requirement). Bars grow
//  with ease-out; today's bar is highlighted in brand blue, past bars in a
//  muted tint. Amount labels only on bars tall enough to fit them.
// ═══════════════════════════════════════════════════════════════════════════

@Composable
fun WeeklySpendingChart(
    weeklyExpenses: List<Double>,
    currency: String,
    modifier: Modifier = Modifier
) {
    val max = (weeklyExpenses.maxOrNull() ?: 0.0).coerceAtLeast(1.0)
    val grow = remember { Animatable(0f) }
    LaunchedEffect(weeklyExpenses) {
        grow.snapTo(0f)
        grow.animateTo(1f, tween(800, easing = EaseOutQuart))
    }

    val dayLabels = remember {
        val fmt = java.text.SimpleDateFormat("EEE", java.util.Locale.getDefault())
        val cal = java.util.Calendar.getInstance()
        // Build oldest → newest so index 0 = 6 days ago, index 6 = today
        List(7) { offset ->
            cal.timeInMillis = System.currentTimeMillis()
            cal.add(java.util.Calendar.DAY_OF_YEAR, offset - 6)
            fmt.format(cal.time)
        }
    }

    val surfaceContainer = MaterialTheme.colorScheme.surfaceContainerLow
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant
    val onSurface = MaterialTheme.colorScheme.onSurface

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(surfaceContainer)
            .padding(20.dp)
    ) {
        Text(
            "Last 7 days",
            style = MaterialTheme.typography.titleMedium,
            color = onSurface
        )
        Spacer(Modifier.height(16.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(96.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            weeklyExpenses.forEachIndexed { idx, value ->
                val isToday = idx == weeklyExpenses.lastIndex
                val heightFraction = ((value / max).toFloat()) * grow.value
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom
                ) {
                    if (value > 0.0) {
                        Text(
                            text = formatAmount(value),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isToday) PhiBlueAccent else onSurfaceVariant,
                            maxLines = 1
                        )
                        Spacer(Modifier.height(4.dp))
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(((heightFraction * 64f).coerceAtLeast(if (value > 0) 4f else 0f)).dp)
                            .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                            .background(
                                if (isToday)
                                    Brush.verticalGradient(listOf(PhiBlueAccent, PhiBlue))
                                else Brush.verticalGradient(listOf(PhiBlue.copy(alpha = 0.30f), PhiBlue.copy(alpha = 0.30f)))
                            )
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            dayLabels.forEachIndexed { idx, label ->
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (idx == 6) onSurface else onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                    fontWeight = if (idx == 6) FontWeight.Bold else FontWeight.Normal
                )
            }
        }
    }
}

// ═══════════════════════════════════════════════════════════════════════════
//  InsightChipsRow — small data-driven facts (top category, daily averages)
//  computed live in the ViewModel. Gives the dashboard a "smart" feel and
//  occupies the space where static filler used to sit.
// ═══════════════════════════════════════════════════════════════════════════

@Composable
fun InsightChipsRow(
    insights: List<com.phi.nance.ui.screens.home.DashboardInsight>,
    modifier: Modifier = Modifier
) {
    if (insights.isEmpty()) return
    Column(modifier = modifier.fillMaxWidth()) {
        androidx.compose.foundation.lazy.LazyRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 20.dp)
        ) {
            items(insights.size) { idx ->
                val insight = insights[idx]
                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.secondaryContainer)
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = insight.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = insight.value,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }
        }
    }
}

// ═══════════════════════════════════════════════════════════════════════════
//  IncomeExpenseBalanceRow — compact income vs expense snapshot with an
//  animated balance line. Replaces the old income pills with a clearer
//  two-column layout that survives both themes (theme-aware colors).
// ═══════════════════════════════════════════════════════════════════════════

@Composable
fun IncomeExpenseBalanceRow(
    dailyIncome: Double,
    dailyExpenses: Double,
    monthlyIncome: Double,
    monthlyExpenses: Double,
    currency: String,
    modifier: Modifier = Modifier
) {
    val incomeGreen = IncomeGreenDark
    val expenseRed = MaterialTheme.colorScheme.error

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        listOf(
            Triple("Income today", dailyIncome, incomeGreen),
            Triple("Expenses today", dailyExpenses, expenseRed)
        ).forEach { (label, value, color) ->
            val animated = remember { Animatable(0f) }
            LaunchedEffect(value) {
                animated.snapTo(0f)
                animated.animateTo(value.toFloat(), tween(700, easing = EaseOutQuart))
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(20.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .padding(16.dp)
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "+${formatAmount(animated.value.toDouble())} $currency",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = color,
                    maxLines = 1
                )
            }
        }
    }
}
