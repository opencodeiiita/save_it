package com.phi.nance.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.phi.nance.ui.util.formatMoney
import kotlin.math.abs

internal enum class FlowPeriod(val title: String, val limitLabel: String) {
    DAY("Today", "Daily"), MONTH("Month", "Monthly"), YEAR("Year", "Yearly")
}

internal data class FlowSummary(
    val income: Double,
    val spent: Double,
    val limit: Double,
    val globalSpent: Double
)

@Composable
internal fun SummaryCard(
    period: FlowPeriod,
    onPeriodChange: (FlowPeriod) -> Unit,
    summary: FlowSummary,
    currency: String,
    accountName: String,
    modifier: Modifier = Modifier
) {
    val (income, spent, limit, used) = summary
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val blue = if (dark) Color(0xFF143B73) else Color(0xFF134FC0)
    val navy = if (dark) Color(0xFF091D41) else Color(0xFF092761)
    val shape = RoundedCornerShape(26.dp)
    Column(modifier.clip(shape).background(MaterialTheme.colorScheme.surfaceContainerHigh)) {
        Box(Modifier.fillMaxWidth().clip(shape).background(Brush.linearGradient(listOf(blue, navy)))) {
            Canvas(Modifier.matchParentSize()) {
                val origin = Offset(size.width * 1.04f, size.height * 0.44f)
                repeat(12) { i ->
                    drawCircle(Color.White.copy(alpha = 0.09f), (26 + i * 9).dp.toPx(),
                        center = origin, style = Stroke(1.dp.toPx()))
                }
            }
            Column(Modifier.padding(horizontal = 18.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(Modifier.fillMaxWidth().selectableGroup()
                    .background(Color.Black.copy(alpha = 0.18f), RoundedCornerShape(18.dp))
                    .padding(3.dp)) {
                    FlowPeriod.entries.forEach { option ->
                        val chosen = option == period
                        Box(
                            Modifier.weight(1f).heightIn(min = 48.dp).clip(RoundedCornerShape(15.dp))
                                .background(if (chosen) Color.White else Color.Transparent)
                                .selectable(chosen, role = Role.Tab) { onPeriodChange(option) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(option.title, color = if (chosen) navy else Color.White,
                                style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                Column(Modifier.semantics(mergeDescendants = true) {}) {
                    Text("Net flow  \u00b7  $accountName", color = Color(0xFFDDEBFF),
                        style = MaterialTheme.typography.labelLarge)
                    Text(formatMoney(income - spent, currency), color = Color.White,
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontWeight = FontWeight.Bold, letterSpacing = (-0.6).sp,
                            fontFeatureSettings = "tnum"))
                }
                val peak = maxOf(income, spent)
                FlowLine("Income", income, peak, currency, Color(0xFF78EAD0))
                FlowLine("Spent", spent, peak, currency, Color(0xFFFFC69B))
            }
        }
        if (limit > 0.0) {
            val remaining = limit - used
            val colors = MaterialTheme.colorScheme
            Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("All accounts \u00b7 " + period.limitLabel + " limit " + formatMoney(limit, currency),
                    style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                LinearProgressIndicator(
                    progress = { (used / limit).coerceIn(0.0, 1.0).toFloat() },
                    modifier = Modifier.fillMaxWidth(),
                    color = if (remaining < 0) colors.error else colors.primary
                )
                val status = if (remaining < 0) " over limit" else " left"
                Text(formatMoney(abs(remaining), currency) + status,
                    color = if (remaining < 0) colors.error else colors.onSurface,
                    style = MaterialTheme.typography.titleSmall)
            }
        }
    }
}

@Composable
private fun FlowLine(label: String, amount: Double, peak: Double, currency: String, tint: Color) {
    val fraction by animateFloatAsState(
        targetValue = if (peak > 0) (amount / peak).coerceIn(0.0, 1.0).toFloat() else 0f,
        label = label
    )
    Column(Modifier.semantics(mergeDescendants = true) {}, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(label, color = Color.White, style = MaterialTheme.typography.bodyMedium)
            Text(formatMoney(amount, currency), modifier = Modifier.weight(1f).padding(start = 8.dp),
                textAlign = androidx.compose.ui.text.style.TextAlign.End, color = Color.White,
                style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"))
        }
        Box(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp))
            .background(Color.White.copy(alpha = 0.18f))) {
            Box(Modifier.fillMaxWidth(fraction.coerceIn(0f, 1f)).fillMaxHeight()
                .background(tint, RoundedCornerShape(3.dp)))
        }
    }
}
