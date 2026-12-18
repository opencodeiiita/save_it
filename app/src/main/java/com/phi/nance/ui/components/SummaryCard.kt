package com.phi.nance.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOutQuart
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.phi.nance.ui.theme.GradientEnd
import com.phi.nance.ui.theme.GradientMid
import com.phi.nance.ui.theme.IncomeGreenDark
import com.phi.nance.ui.theme.PhiShimmer
import com.phi.nance.ui.util.formatAmount
import com.phi.nance.ui.util.formatMoney
import kotlin.math.abs

private enum class SummaryPeriod(val tab: String, val spentLabel: String) {
    TODAY("Today", "Spent today"),
    MONTH("Month", "Spent this month"),
    YEAR ("Year",  "Spent this year")
}

@Composable
fun SummaryCard(
    dailyExpenses: Double,
    dailyIncome: Double,
    monthlyExpenses: Double,
    monthlyIncome: Double,
    yearlyExpenses: Double,
    yearlyIncome: Double,
    currency: String,
    dailyCap: Double              = 0.0,
    monthlyCap: Double            = 0.0,
    yearlyCap: Double             = 0.0,
    globalDailyExpenses: Double   = 0.0,
    globalMonthlyExpenses: Double = 0.0,
    globalYearlyExpenses: Double  = 0.0,
    totalOwedToMe: Double = 0.0,
    totalIOwe: Double     = 0.0,
    brush: Brush?         = null,
    accountLabel: String  = "All Accounts",
    accountDotColor: Color? = null,
    modifier: Modifier    = Modifier
) {
    var activePeriod by remember { mutableStateOf(SummaryPeriod.TODAY) }
    var cardSize     by remember { mutableStateOf(IntSize.Zero) }

    val expense = when (activePeriod) {
        SummaryPeriod.TODAY -> dailyExpenses
        SummaryPeriod.MONTH -> monthlyExpenses
        SummaryPeriod.YEAR  -> yearlyExpenses
    }
    val income = when (activePeriod) {
        SummaryPeriod.TODAY -> dailyIncome
        SummaryPeriod.MONTH -> monthlyIncome
        SummaryPeriod.YEAR  -> yearlyIncome
    }
    val cap = when (activePeriod) {
        SummaryPeriod.TODAY -> dailyCap
        SummaryPeriod.MONTH -> monthlyCap
        SummaryPeriod.YEAR  -> yearlyCap
    }
    val capExpense = when (activePeriod) {
        SummaryPeriod.TODAY -> globalDailyExpenses
        SummaryPeriod.MONTH -> globalMonthlyExpenses
        SummaryPeriod.YEAR  -> globalYearlyExpenses
    }

    // ── Animated expense counter ─────────────────────────────────────────────
    // Animates 0→1 progress rather than the amount itself: a Float can't hold
    // large amounts to the paisa, so the counter would settle on a wrong value.
    var counterFrom     by remember { mutableDoubleStateOf(0.0) }
    var counterTo       by remember { mutableDoubleStateOf(0.0) }
    val counterProgress = remember { Animatable(1f) }
    LaunchedEffect(expense) {
        counterFrom = counterFrom + (counterTo - counterFrom) * counterProgress.value
        counterTo   = expense
        counterProgress.snapTo(0f)
        counterProgress.animateTo(
            targetValue   = 1f,
            animationSpec = tween(durationMillis = 650, easing = EaseOutQuart)
        )
    }
    val shownExpense =
        if (counterProgress.value >= 1f) counterTo
        else counterFrom + (counterTo - counterFrom) * counterProgress.value

    val rawCapRatio = if (cap > 0.0) (capExpense / cap) else 0.0
    val targetBarProgress = rawCapRatio.coerceIn(0.0, 1.0).toFloat()
    val animatedBarProgress by animateFloatAsState(
        targetValue   = targetBarProgress,
        animationSpec = tween(durationMillis = 650, easing = EaseOutQuart),
        label         = "bar_progress"
    )
    val barColor by animateColorAsState(
        targetValue = when {
            rawCapRatio >= 0.95 -> Color(0xFFFF8A80)
            rawCapRatio >= 0.75 -> Color(0xFFFFD54F)
            else                -> Color.White
        },
        animationSpec = tween(350),
        label         = "bar_color"
    )

    val shimmerTransition = rememberInfiniteTransition(label = "summary_shimmer")
    val shimmerOffset by shimmerTransition.animateFloat(
        initialValue  = -2f * cardSize.width.toFloat().coerceAtLeast(1f),
        targetValue   =  2f * cardSize.width.toFloat().coerceAtLeast(1f),
        animationSpec = infiniteRepeatable(
            animation  = tween(3400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_x"
    )

    val defaultBrush = Brush.linearGradient(
        colors = listOf(Color(0xFF0A3A7E), GradientEnd, GradientMid),
        start  = Offset(0f, 0f),
        end    = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
    )
    val shimmerBrush = Brush.linearGradient(
        colors   = listOf(Color.Transparent, PhiShimmer.copy(alpha = 0.14f), Color.Transparent),
        start    = Offset(shimmerOffset, 0f),
        end      = Offset(shimmerOffset + cardSize.width.toFloat().coerceAtLeast(1f), cardSize.height.toFloat().coerceAtLeast(1f)),
        tileMode = TileMode.Clamp
    )

    val cardShape = RoundedCornerShape(28.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(brush ?: defaultBrush)
            .border(1.dp, Color.White.copy(alpha = 0.16f), cardShape)
            .onGloballyPositioned { cardSize = it.size }
            .semantics {
                contentDescription = "$accountLabel ${activePeriod.spentLabel}: ${formatAmount(expense)} $currency"
            }
    ) {
        // Subtle geometric depth highlights
        Canvas(modifier = Modifier.matchParentSize()) {
            drawCircle(
                color  = Color.White.copy(alpha = 0.07f),
                radius = size.minDimension * 0.65f,
                center = Offset(size.width * 0.92f, size.height * 0.12f)
            )
            drawCircle(
                color  = Color.White.copy(alpha = 0.045f),
                radius = size.minDimension * 0.48f,
                center = Offset(size.width * 0.08f, size.height * 0.96f)
            )
        }

        // Gentle glass shimmer sweep
        Box(modifier = Modifier.matchParentSize().background(shimmerBrush))

        Column(modifier = Modifier.padding(20.dp)) {

            // ── Top row: Account badge + Period segmented pills ─────────────
            Row(
                modifier              = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment     = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.14f))
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment     = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(accountDotColor ?: PhiShimmer)
                    )
                    Text(
                        text     = accountLabel,
                        style    = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color    = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.22f))
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    SummaryPeriod.entries.forEach { period ->
                        val selected = period == activePeriod
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (selected) Color.White else Color.Transparent)
                                .clickable(role = Role.Tab) { activePeriod = period }
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text  = period.tab,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (selected) Color(0xFF0D47A1) else Color.White.copy(alpha = 0.78f)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(18.dp))

            // ── Period label + Net flow badge ───────────────────────────────
            Row(
                modifier              = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment     = Alignment.CenterVertically
            ) {
                Text(
                    text  = activePeriod.spentLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.78f)
                )

                if (income > 0.0) {
                    val net = income - expense
                    val netPrefix = if (net >= 0.0) "+" else "−"
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(
                                if (net >= 0.0) IncomeGreenDark.copy(alpha = 0.22f)
                                else Color(0xFFFF8A80).copy(alpha = 0.22f)
                            )
                            .padding(horizontal = 9.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text  = "Net $netPrefix${formatAmount(abs(net))} $currency",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = if (net >= 0.0) Color(0xFFB9F6CA) else Color(0xFFFFCDD2)
                        )
                    }
                }
            }

            Spacer(Modifier.height(4.dp))

            // ── Hero animated total ─────────────────────────────────────────
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text  = formatAmount(shownExpense),
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontWeight    = FontWeight.Bold,
                        fontSize      = 40.sp,
                        letterSpacing = (-1).sp
                    ),
                    color    = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text     = currency,
                    style    = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color    = Color.White.copy(alpha = 0.82f),
                    modifier = Modifier.padding(bottom = 6.dp)
                )
            }

            Spacer(Modifier.height(16.dp))

            // ── Frosted dual Income / Expenses metric row ───────────────────
            AnimatedContent(
                targetState   = Triple(activePeriod, income, expense),
                transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(160)) },
                label         = "period_metrics"
            ) { (_, periodIncome, periodExpense) ->
                Row(
                    modifier              = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HeroMiniMetric(
                        label      = "Income",
                        value      = "+${formatAmount(periodIncome)} $currency",
                        isIncome   = true,
                        modifier   = Modifier.weight(1f)
                    )
                    HeroMiniMetric(
                        label      = "Expenses",
                        value      = "−${formatAmount(periodExpense)} $currency",
                        isIncome   = false,
                        modifier   = Modifier.weight(1f)
                    )
                }
            }

            // ── Budget cap progress bar (when cap configured) ───────────────
            AnimatedVisibility(
                visible = cap > 0.0,
                enter   = expandVertically(
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
                ) + fadeIn(tween(280)),
                exit    = shrinkVertically(tween(220)) + fadeOut(tween(180))
            ) {
                val pct = (rawCapRatio * 100).toInt()
                val remaining = cap - capExpense
                val statusText = if (remaining >= 0.0) {
                    "${formatAmount(remaining)} $currency left"
                } else {
                    "Over by ${formatAmount(abs(remaining))} $currency"
                }

                Column(modifier = Modifier.padding(top = 14.dp)) {
                    Row(
                        modifier              = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment     = Alignment.CenterVertically
                    ) {
                        Text(
                            text  = "Budget · $statusText",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                            color = Color.White.copy(alpha = 0.88f)
                        )
                        Text(
                            text  = "$pct% of ${formatMoney(cap, currency)}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = barColor
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress          = { animatedBarProgress },
                        modifier          = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(CircleShape),
                        color             = barColor,
                        trackColor        = Color.White.copy(alpha = 0.22f),
                        drawStopIndicator = {},
                        strokeCap         = StrokeCap.Round
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroMiniMetric(
    label: String,
    value: String,
    isIncome: Boolean,
    modifier: Modifier = Modifier
) {
    val iconTint = if (isIncome) Color(0xFF80E2B5) else Color(0xFFFFB4AB)

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White.copy(alpha = 0.12f))
            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(16.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment     = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(iconTint.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector        = if (isIncome) Icons.Rounded.ArrowUpward else Icons.Rounded.ArrowDownward,
                contentDescription = label,
                tint               = iconTint,
                modifier           = Modifier.size(16.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text     = label,
                style    = MaterialTheme.typography.labelSmall,
                color    = Color.White.copy(alpha = 0.72f),
                maxLines = 1
            )
            Text(
                text     = value,
                style    = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                color    = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
