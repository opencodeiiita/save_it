package com.phi.nance.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.phi.nance.domain.model.ComponentScore
import com.phi.nance.domain.model.FinancialHealth
import com.phi.nance.domain.model.Grade
import com.phi.nance.domain.model.HealthInsight
import com.phi.nance.domain.model.InsightType
import com.phi.nance.domain.model.ProjectionPoint
import com.phi.nance.domain.model.SavingsProjection
import com.phi.nance.domain.model.Trend
import com.phi.nance.ui.theme.PhiBlue
import com.phi.nance.ui.theme.PhiBlueAccent
import androidx.lifecycle.viewModelScope
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.animation.core.EaseOutQuart
import androidx.compose.animation.core.Animatable

// ════════════════════════════════════════════════════════════════════════════
//  FinancialHealthGauge — circular gauge showing financial health score 0-100
// ════════════════════════════════════════════════════════════════════════════

@Composable
fun FinancialHealthGauge(
    health: FinancialHealth?,
    modifier: Modifier = Modifier
) {
    val score = health?.score ?: 0
    val grade = health?.grade ?: Grade.CRITICAL
    val color = health?.color?.toLong() ?: 0xFFB71C1C
    
    val progress = remember { Animatable(0f) }
    LaunchedEffect(score) {
        progress.snapTo(0f)
        progress.animateTo(score / 100f, tween(1000, easing = EaseOutQuart))
    }
    
    val animatedScore = remember { Animatable(0f) }
    LaunchedEffect(score) {
        animatedScore.snapTo(0f)
        animatedScore.animateTo(score.toFloat(), tween(1000, easing = EaseOutQuart))
    }
    
    val progressValue = progress.value
    val scoreValue = animatedScore.value.toInt()
    
    val sweepProgress: Float = progressValue
    
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Financial Health", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
        Spacer(Modifier.height(8.dp))
        
        Box(contentAlignment = Alignment.Center) {
            val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
            Canvas(modifier = Modifier.size(120.dp)) {
                val strokeWidth = 16.dp.toPx()
                val radius = (120.dp.toPx() - strokeWidth) / 2
                val center = Offset(size.width / 2f, size.height / 2f)
                
                // Background track
                drawArc(
                    color = trackColor,
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = Stroke(strokeWidth, cap = StrokeCap.Round)
                )
                
                // Progress arc
                val progressSweep: Float = 360f * sweepProgress
                drawArc(
                    color = Color(color),
                    startAngle = -90f,
                    sweepAngle = progressSweep,
                    useCenter = false,
                    style = Stroke(strokeWidth, cap = StrokeCap.Round)
                )
            }
            
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "$scoreValue",
                    style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
                    color = Color(color)
                )
                Text(
                    text = "/100 · ${grade.label}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        
        Spacer(Modifier.height(16.dp))
        
        // Breakdown chips
        BreakdownChipsRowOrEmpty(health?.breakdown)
    }
}

@Composable
private fun BreakdownChipsRowOrEmpty(breakdown: com.phi.nance.domain.model.Breakdown?) {
    breakdown?.let {
        BreakdownChipsRow(it)
    }
}

@Composable
private fun BreakdownChipsRow(breakdown: com.phi.nance.domain.model.Breakdown) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        listOf(
            breakdown.savingsRate,
            breakdown.budgetAdherence,
            breakdown.billPaymentHistory,
            breakdown.emergencyFund,
            breakdown.debtToIncome
        ).forEach { component ->
            HealthComponentChip(component = component, modifier = Modifier.weight(1f, fill = true))
        }
    }
}

@Composable
private fun HealthComponentChip(
    component: ComponentScore,
    modifier: Modifier = Modifier
) {
    val progress: Float = component.score / component.maxPoints.toFloat()
    val color = when (component.trend) {
        Trend.IMPROVING -> MaterialTheme.colorScheme.tertiary
        Trend.DECLINING -> MaterialTheme.colorScheme.error
        else -> PhiBlueAccent
    }
    
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(contentAlignment = Alignment.Center) {
            val trackColor = MaterialTheme.colorScheme.surfaceContainerLow
            Canvas(modifier = Modifier.size(48.dp)) {
                val stroke = 6.dp.toPx()
                val progressSweep: Float = 360f * progress
                drawArc(
                    color = trackColor,
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = Stroke(stroke, cap = StrokeCap.Round)
                )
                drawArc(
                    color = color,
                    startAngle = -90f,
                    sweepAngle = progressSweep,
                    useCenter = false,
                    style = Stroke(stroke, cap = StrokeCap.Round)
                )
            }
            Text(
                text = "${component.score}",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = component.name,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            maxLines = 2
        )
    }
}

// ════════════════════════════════════════════════════════════════════════════
//  SavingsProjectionCard — interactive what-if calculator
// ═══════════════════════════════════════════════════════════════════════════

@Composable
fun SavingsProjectionCard(
    projection: SavingsProjection?,
    onProjectionClick: (ProjectionPoint) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val selectedPercent = remember { mutableStateOf(15) } // Default 15%
    
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(PhiBlueAccent, PhiBlue),
                    start = Offset.Zero,
                    end = Offset.Infinite
                )
            )
            .padding(20.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("Savings Projection", style = MaterialTheme.typography.titleMedium, color = Color.White)
                Text(
                    "Reduce non-essential spend → save more",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.8f)
                )
            }
            Text(
                "+${formatAmountLocal(projection?.projections?.firstOrNull { it.reductionPercent == selectedPercent.value }?.annualSavingsIncrease ?: 0.0)} /yr",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = Color.White
            )
        }
        
        Spacer(Modifier.height(16.dp))
        
        // Slider
        projection?.projections?.let { projections ->
            Column {
                // Selected projection details
                val selected = projections.firstOrNull { it.reductionPercent == selectedPercent.value }
                selected?.let { p ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                "Cut ${p.reductionPercent}% non-essential",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.9f)
                            )
                            Text(
                                "Monthly: +${formatAmountLocal(p.monthlySavingsIncrease)} | Annual: +${formatAmountLocal(p.annualSavingsIncrease)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.7f)
                            )
                        }
                    }
                }
                
                Spacer(Modifier.height(8.dp))
                
                // Percent buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    projections.forEach { p ->
                        val isSelected = selectedPercent.value == p.reductionPercent
                        Box(
                            modifier = Modifier
                                .weight(1f, fill = true)
                                .height(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (isSelected) Color.White else Color.White.copy(alpha = 0.15f)
                                )
                                .clickable { 
                                    selectedPercent.value = p.reductionPercent
                                    onProjectionClick(p)
                                }
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    "${p.reductionPercent}%",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = if (isSelected) PhiBlue else Color.White
                                )
                                Text(
                                    "+${formatAmountLocal(p.monthlySavingsIncrease)}/mo",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isSelected) PhiBlue.copy(alpha = 0.8f) else Color.White.copy(alpha = 0.7f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ════════════════════════════════════════════════════════════════════════════
//  ExpenseCategoryBadge — shows useful/non-useful classification
// ═══════════════════════════════════════════════════════════════════════════

@Composable
fun ExpenseCategoryBadge(
    category: com.phi.nance.domain.model.ExpenseCategory?,
    modifier: Modifier = Modifier
) {
    category?.let { cat ->
        val bgColor = when (cat.classification) {
            com.phi.nance.domain.model.Classification.USEFUL -> MaterialTheme.colorScheme.tertiaryContainer
            com.phi.nance.domain.model.Classification.NEUTRAL -> MaterialTheme.colorScheme.secondaryContainer
            com.phi.nance.domain.model.Classification.NON_USEFUL -> MaterialTheme.colorScheme.errorContainer
        }
        
        val textColor = when (cat.classification) {
            com.phi.nance.domain.model.Classification.USEFUL -> MaterialTheme.colorScheme.onTertiaryContainer
            com.phi.nance.domain.model.Classification.NEUTRAL -> MaterialTheme.colorScheme.onSecondaryContainer
            com.phi.nance.domain.model.Classification.NON_USEFUL -> MaterialTheme.colorScheme.onErrorContainer
        }
        
        val dotColor = when (cat.classification) {
            com.phi.nance.domain.model.Classification.USEFUL -> MaterialTheme.colorScheme.tertiary
            com.phi.nance.domain.model.Classification.NEUTRAL -> MaterialTheme.colorScheme.secondary
            com.phi.nance.domain.model.Classification.NON_USEFUL -> MaterialTheme.colorScheme.error
        }
        
        Box(
            modifier = modifier
                .clip(RoundedCornerShape(8.dp))
                .background(bgColor)
                .padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            Row(
                modifier = Modifier.padding(2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
                Text(
                    cat.classification.displayName,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                    color = textColor
                )
            }
        }
    }
}

// ════════════════════════════════════════════════════════════════════════════
//  UpcomingBillsCarousel — horizontal scroll of upcoming bills
// ════════════════════════════════════════════════════════════════════════════

@Composable
fun UpcomingBillsCarousel(
    bills: List<com.phi.nance.domain.model.RecurringBill>,
    onBillClick: (com.phi.nance.domain.model.RecurringBill) -> Unit = {},
    modifier: Modifier = Modifier
) {
    if (bills.isEmpty()) return
    
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            "Upcoming Bills",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
        )
        
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 20.dp),
            modifier = Modifier.height(120.dp)
        ) {
            items(bills.size) { idx ->
                val bill = bills[idx]
                val isOverdue = bill.isOverdue()
                val daysLeft = bill.daysUntilDue()
                
                val cardColor = when {
                    isOverdue -> MaterialTheme.colorScheme.errorContainer
                    daysLeft <= 3 -> MaterialTheme.colorScheme.tertiaryContainer
                    else -> MaterialTheme.colorScheme.surfaceContainerLow
                }
                
                val textColor = when {
                    isOverdue -> MaterialTheme.colorScheme.onErrorContainer
                    daysLeft <= 3 -> MaterialTheme.colorScheme.onTertiaryContainer
                    else -> MaterialTheme.colorScheme.onSurface
                }
                
                Card(
                    modifier = Modifier
                        .width(200.dp)
                        .fillMaxHeight()
                        .clickable { onBillClick(bill) },
                    colors = CardDefaults.cardColors(
                        containerColor = cardColor
                    ),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                bill.category.icon,
                                style = MaterialTheme.typography.titleLarge
                            )
                            Text(
                                if (isOverdue) "OVERDUE" else "${daysLeft}d left",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = textColor.copy(alpha = 0.8f)
                            )
                        }
                        
                        Text(
                            bill.name,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = textColor,
                            maxLines = 1
                        )
                        
                        Text(
                            "₹${formatAmountLocal(bill.amount)}",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = textColor
                        )
                        
                        Spacer(Modifier.weight(1f, fill = true))
                        
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                bill.recurrence.displayName,
                                style = MaterialTheme.typography.labelSmall,
                                color = textColor.copy(alpha = 0.7f)
                            )
                            if (bill.needsReminder() && !isOverdue) {
                                Box(
                                    modifier = Modifier
                                        .padding(horizontal = 8.dp, vertical = 2.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(MaterialTheme.colorScheme.tertiary)
                                ) {
                                    Text(
                                        "Remind",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onTertiary
                                        ),
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ════════════════════════════════════════════════════════════════════════════
//  InsightCard — enhanced insight with icon and trend
// ════════════════════════════════════════════════════════════════════════════

@Composable
fun InsightCard(
    insight: HealthInsight,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val bgColor = when (insight.type) {
        InsightType.POSITIVE -> MaterialTheme.colorScheme.tertiaryContainer
        InsightType.WARNING -> MaterialTheme.colorScheme.tertiaryContainer
        InsightType.CRITICAL -> MaterialTheme.colorScheme.errorContainer
        InsightType.INFO -> MaterialTheme.colorScheme.secondaryContainer
    }
    
    val iconColor = when (insight.type) {
        InsightType.POSITIVE -> MaterialTheme.colorScheme.onTertiaryContainer
        InsightType.WARNING -> MaterialTheme.colorScheme.onTertiaryContainer
        InsightType.CRITICAL -> MaterialTheme.colorScheme.onErrorContainer
        InsightType.INFO -> MaterialTheme.colorScheme.onSecondaryContainer
    }
    
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 4.dp),
        colors = CardDefaults.cardColors(containerColor = bgColor),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        insight.type.icon,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            insight.title,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = iconColor
                        )
                        Text(
                            insight.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = iconColor.copy(alpha = 0.8f)
                        )
                    }
                }
            }
            
            insight.actionable?.let { action ->
                if (action && insight.actionText != null) {
                    Spacer(Modifier.height(8.dp))
                    androidx.compose.material3.TextButton(
                        onClick = { onAction?.invoke() },
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text(
                            insight.actionText!!,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
        }
    }
}

private fun formatAmountLocal(value: Double): String {
    return if (value % 1.0 == 0.0) value.toLong().toString() else "%.2f".format(value)
}