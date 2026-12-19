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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalDensity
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
    accountName: String?,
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
                val w = size.width
                val h = size.height
                val wave = Path()
                repeat(9) { i ->
                    wave.reset()
                    wave.moveTo(w * .36f, h + i * 9.dp.toPx())
                    wave.cubicTo(w * .64f, h * .10f, w * .78f, h * (.98f - i * .065f),
                        w, h * (.49f - i * .046f))
                    drawPath(wave, Color(0xFF82DEFF).copy(alpha = .18f), style = Stroke(1.dp.toPx()))
                }
            }
            Column(Modifier.padding(horizontal = 16.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                    Text("Net flow · ${accountName ?: "All accounts"}", color = Color(0xFFDDEBFF),
                        style = MaterialTheme.typography.labelLarge)
                    Text(formatMoney(income - spent, currency), color = Color.White,
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontWeight = FontWeight.Bold, letterSpacing = (-0.6).sp,
                            fontFeatureSettings = "tnum"))
                }
                val peak = maxOf(income, spent)
                BoxWithConstraints(Modifier.fillMaxWidth()) {
                    val stack = maxWidth / LocalDensity.current.fontScale < 200.dp
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        maxItemsInEachRow = if (stack) 1 else 2) {
                        FlowLine("Income", income, peak, currency, Color(0xFF78EAD0), Modifier.weight(1f))
                        FlowLine("Spent", spent, peak, currency, Color(0xFFFFC69B), Modifier.weight(1f))
                    }
                }
            }
        }
        if (limit > 0.0) {
            val remaining = limit - used
            val colors = MaterialTheme.colorScheme
            Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)) {
                FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    val status = if (remaining < 0) " over limit" else " left"
                    Text(formatMoney(abs(remaining), currency) + status,
                        modifier = Modifier.padding(end = 8.dp),
                        color = if (remaining < 0) colors.error else colors.onSurface,
                        style = MaterialTheme.typography.titleSmall)
                    Text(period.limitLabel + " cap · " + formatMoney(limit, currency),
                        style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                }
                LinearProgressIndicator(
                    progress = { (used / limit).coerceIn(0.0, 1.0).toFloat() },
                    modifier = Modifier.fillMaxWidth(),
                    color = if (remaining < 0) colors.error else colors.primary
                )
                if (accountName != null) {
                    Text("Limit shared by all accounts", color = colors.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
private fun FlowLine(label: String, amount: Double, peak: Double, currency: String, tint: Color, modifier: Modifier) {
    val fraction by animateFloatAsState(
        targetValue = if (peak > 0) (amount / peak).coerceIn(0.0, 1.0).toFloat() else 0f,
        label = label
    )
    Column(modifier.semantics(mergeDescendants = true) {}) {
        Text(label, color = tint, style = MaterialTheme.typography.labelMedium)
        Text(formatMoney(amount, currency), color = Color.White,
            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"))
        Spacer(Modifier.height(4.dp))
        Box(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp))
            .background(Color.White.copy(alpha = 0.18f))) {
            Box(Modifier.fillMaxWidth(fraction.coerceIn(0f, 1f)).fillMaxHeight()
                .background(tint, RoundedCornerShape(3.dp)))
        }
    }
}
