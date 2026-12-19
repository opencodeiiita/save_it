package com.phi.nance.ui.screens.analytics

import android.widget.Toast
import androidx.compose.animation.core.Animatable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Email
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.ui.platform.LocalContext
import androidx.compose.animation.core.EaseOutQuart
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.phi.nance.data.datastore.currencySymbol
import com.phi.nance.ui.components.formatAmount
import com.phi.nance.ui.theme.LiquidGlassCard
import com.phi.nance.ui.theme.LiquidGlassStyles
import com.phi.nance.ui.theme.PhiBlue
import com.phi.nance.ui.theme.PhiTeal
import com.phi.nance.ui.theme.SemanticColors
import com.phi.nance.ui.theme.Spacing
import ir.ehsannarmani.compose_charts.PieChart
import ir.ehsannarmani.compose_charts.models.Pie
import org.koin.androidx.compose.koinViewModel
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnalyticsScreen(viewModel: AnalyticsViewModel = koinViewModel()) {
    val state          by viewModel.uiState.collectAsStateWithLifecycle()
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val screenAlpha    = remember { Animatable(0f) }
    val curr           = currencySymbol(state.currency)
    val context        = LocalContext.current

    var cutPercent by remember { mutableFloatStateOf(20f) }
    var selectedCategory by remember { mutableStateOf<String?>(null) }
    var selectedReportPeriod by remember { mutableStateOf(ReportPeriod.MONTHLY) }
    var aiQuery by remember { mutableStateOf("") }
    var aiAnswer by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) { screenAlpha.animateTo(1f, tween(350)) }

    val expensePies = remember { mutableStateListOf<Pie>() }
    LaunchedEffect(state.expensePieChartData) {
        expensePies.clear()
        expensePies.addAll(state.expensePieChartData.map { it.toPie() })
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .graphicsLayer { alpha = screenAlpha.value }
    ) {
        // Ambient Liquid Glass orbs
        Box(
            modifier = Modifier
                .size(280.dp)
                .align(Alignment.TopStart)
                .background(Brush.radialGradient(listOf(PhiBlue.copy(alpha = 0.24f), Color.Transparent)))
        )
        Box(
            modifier = Modifier
                .size(240.dp)
                .align(Alignment.TopEnd)
                .padding(top = 120.dp)
                .background(Brush.radialGradient(listOf(PhiTeal.copy(alpha = 0.20f), Color.Transparent)))
        )

        Scaffold(
            modifier       = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
            containerColor = Color.Transparent,
            topBar = {
                LargeTopAppBar(
                    title  = { Text("Insights & Reports", fontWeight = FontWeight.Bold) },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor         = Color.Transparent,
                        scrolledContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
                    ),
                    scrollBehavior = scrollBehavior
                )
            }
        ) { innerPadding ->
            LazyColumn(
                modifier            = Modifier.fillMaxSize().padding(innerPadding),
                contentPadding      = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 120.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // ── Timeframe selector ───────────────────────────────────────
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(AnalyticsTimeframe.entries) { tf ->
                            FilterChip(
                                selected = state.timeframe == tf,
                                onClick  = { viewModel.selectTimeframe(tf) },
                                label    = { Text(tf.label) }
                            )
                        }
                    }
                }

                // ── Ask Save.it AI Assistant ─────────────────────────────────
                item {
                    LiquidGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        spec = LiquidGlassStyles.elevated,
                        tintColor = PhiTeal
                    ) { contentModifier ->
                        Column(
                            modifier = contentModifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = PhiTeal,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    "Ask Save.it AI",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                )
                            }

                            if (state.aiAuditItems.isNotEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(PhiTeal.copy(alpha = 0.12f))
                                        .padding(12.dp)
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(
                                            "What's Needed / Audit",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = PhiTeal
                                        )
                                        state.aiAuditItems.forEach { audit ->
                                            Text(
                                                "• $audit",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }

                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                val prompts = listOf(
                                    "What am I missing?",
                                    "Analyze my expenditure",
                                    "How can I save more?",
                                    "Am I on budget?"
                                )
                                items(prompts) { prompt ->
                                    AssistChip(
                                        onClick = {
                                            aiQuery = prompt
                                            aiAnswer = viewModel.askAi(prompt, state)
                                        },
                                        label = { Text(prompt, style = MaterialTheme.typography.labelMedium) }
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = aiQuery,
                                onValueChange = { aiQuery = it },
                                placeholder = { Text("Ask about your spending, budget, or savings...") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                trailingIcon = {
                                    IconButton(
                                        onClick = {
                                            if (aiQuery.isNotBlank()) {
                                                aiAnswer = viewModel.askAi(aiQuery, state)
                                            }
                                        }
                                    ) {
                                        Icon(
                                            Icons.AutoMirrored.Filled.Send,
                                            contentDescription = "Ask AI",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            )

                            aiAnswer?.let { answer ->
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.55f))
                                        .padding(12.dp)
                                ) {
                                    Text(
                                        text = answer,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }

                // ── Export & Share Report (PDF + Gmail + Download) ───────────
                item {
                    LiquidGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        spec = LiquidGlassStyles.elevated,
                        tintColor = PhiBlue
                    ) { contentModifier ->
                        Column(
                            modifier = contentModifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                "Export Detailed Report",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                "Includes KPIs, bar graphs, category distribution, AI spend analysis & ledger",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                ReportPeriod.entries.forEach { period ->
                                    FilterChip(
                                        selected = selectedReportPeriod == period,
                                        onClick  = { selectedReportPeriod = period },
                                        label    = { Text(period.label) }
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        val (bytes, fileName) = ReportGenerator.generatePdfBytes(
                                            period = selectedReportPeriod,
                                            allTransactions = state.allTransactions,
                                            currencyCode = state.currency
                                        )
                                        val res = ReportGenerator.savePdfToDownloads(context, fileName, bytes)
                                        Toast.makeText(
                                            context,
                                            res.getOrElse { "Export failed: ${it.message}" },
                                            Toast.LENGTH_LONG
                                        ).show()
                                    },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Download PDF")
                                }
                                Button(
                                    onClick = {
                                        val (bytes, fileName) = ReportGenerator.generatePdfBytes(
                                            period = selectedReportPeriod,
                                            allTransactions = state.allTransactions,
                                            currencyCode = state.currency
                                        )
                                        val summary = "Attached is your Save.it ${selectedReportPeriod.label} Financial Report.\n" +
                                            "Total Income: $curr${formatAmount(state.totalIncome)}\n" +
                                            "Total Spent: $curr${formatAmount(state.totalExpenses)}\n" +
                                            "Savings Rate: ${state.savingsRatePercent}%"
                                        ReportGenerator.sharePdfViaGmail(
                                            context = context,
                                            fileName = fileName,
                                            pdfBytes = bytes,
                                            period = selectedReportPeriod,
                                            summaryBody = summary
                                        )
                                    },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = PhiBlue)
                                ) {
                                    Icon(Icons.Default.Email, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Send Gmail", color = Color.White)
                                }
                            }
                        }
                    }
                }

                // ── Hero Summary Cards ───────────────────────────────────────
                item {
                    Row(
                        modifier              = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        AvgSummaryCard(
                            title    = "Total Spent",
                            subtitle = "Burn: $curr${formatAmount(state.dailyBurnRate)}/day",
                            value    = "$curr${formatAmount(state.totalExpenses)}",
                            brush    = Brush.linearGradient(listOf(Color(0xFFB83B18), Color(0xFFFA6539))),
                            modifier = Modifier.weight(1f)
                        )
                        AvgSummaryCard(
                            title    = "Total Income",
                            subtitle = "Savings rate: ${state.savingsRatePercent}%",
                            value    = "$curr${formatAmount(state.totalIncome)}",
                            brush    = Brush.linearGradient(listOf(Color(0xFF0D47A1), Color(0xFF2563EB))),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // ── Cashflow & Essential Split ───────────────────────────────
                item {
                    LiquidGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        spec = LiquidGlassStyles.elevated
                    ) { contentModifier ->
                        Column(
                            modifier = contentModifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "Spending Efficiency",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                )
                                Text(
                                    text = if (state.totalIncome > 0) "${state.savingsRatePercent}% saved" else "Avg ${curr}${formatAmount(state.avgMonthlyExpenditure)}/mo",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = if (state.savingsRatePercent >= 20) SemanticColors.success else PhiBlue
                                )
                            }

                            val totalClassified = (state.usefulSpend + state.nonUsefulSpend).coerceAtLeast(1.0)
                            val essentialRatio = (state.usefulSpend / totalClassified).toFloat().coerceIn(0f, 1f)
                            val animatedRatio by animateFloatAsState(
                                targetValue = essentialRatio,
                                animationSpec = tween(700, easing = EaseOutQuart),
                                label = "essential_ratio"
                            )

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(10.dp)
                                    .clip(CircleShape)
                                    .background(SemanticColors.nonUseful.copy(alpha = 0.35f))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(animatedRatio)
                                        .height(10.dp)
                                        .clip(CircleShape)
                                        .background(SemanticColors.useful)
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Box(Modifier.size(8.dp).clip(CircleShape).background(SemanticColors.useful))
                                    Text("Essential: $curr${formatAmount(state.usefulSpend)}", style = MaterialTheme.typography.labelMedium)
                                }
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Box(Modifier.size(8.dp).clip(CircleShape).background(SemanticColors.nonUseful))
                                    Text("Non-Essential: $curr${formatAmount(state.nonUsefulSpend)}", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                }

                // ── Interactive "Maximize Savings" Simulator ─────────────────
                item {
                    val cutFraction = (cutPercent / 100f).toDouble()
                    val monthlySave = state.nonUsefulSpend * cutFraction
                    val annualSave  = monthlySave * 12.0

                    LiquidGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        spec = LiquidGlassStyles.hero,
                        tintColor = PhiBlue
                    ) { contentModifier ->
                        Column(
                            modifier = contentModifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        "Maximize Your Savings",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                    )
                                    Text(
                                        "Slide to simulate cutting non-essential spend",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    "${cutPercent.roundToInt()}%",
                                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }

                            Slider(
                                value = cutPercent,
                                onValueChange = { cutPercent = it },
                                valueRange = 0f..50f,
                                steps = 9,
                                colors = SliderDefaults.colors(
                                    thumbColor = MaterialTheme.colorScheme.primary,
                                    activeTrackColor = MaterialTheme.colorScheme.primary
                                )
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(SemanticColors.success.copy(alpha = 0.14f))
                                        .padding(12.dp)
                                ) {
                                    Column {
                                        Text("Potential Saved", style = MaterialTheme.typography.labelSmall, color = SemanticColors.success)
                                        Text("+$curr${formatAmount(monthlySave)}", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = SemanticColors.success)
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(PhiBlue.copy(alpha = 0.14f))
                                        .padding(12.dp)
                                ) {
                                    Column {
                                        Text("12-Month Impact", style = MaterialTheme.typography.labelSmall, color = PhiBlue)
                                        Text("+$curr${formatAmount(annualSave)}", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = PhiBlue)
                                    }
                                }
                            }

                            if (state.topCutTargets.isNotEmpty()) {
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    "Top targets to cut:",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                state.topCutTargets.forEach { (name, amt) ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(name, style = MaterialTheme.typography.bodySmall)
                                        Text(
                                            "$curr${formatAmount(amt)} (save $curr${formatAmount(amt * cutFraction)})",
                                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = SemanticColors.nonUseful
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // ── Actionable Improvement Plan ──────────────────────────────
                if (state.improvementTips.isNotEmpty()) {
                    item {
                        Text(
                            "How to Improve",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                    items(state.improvementTips) { tip ->
                        LiquidGlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            spec = LiquidGlassStyles.card,
                            tintColor = if (tip.isWarning) SemanticColors.warning else SemanticColors.success
                        ) { contentModifier ->
                            Column(
                                modifier = contentModifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        tip.title,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(
                                                (if (tip.isWarning) SemanticColors.warning else SemanticColors.success).copy(alpha = 0.16f)
                                            )
                                            .padding(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            tip.impact,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = if (tip.isWarning) SemanticColors.warning else SemanticColors.success
                                        )
                                    }
                                }
                                Text(
                                    tip.detail,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // ── Interactive Expense Breakdown ────────────────────────────
                if (expensePies.isNotEmpty()) {
                    item {
                        Text(
                            "Category Breakdown",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                    item {
                        LiquidGlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            spec = LiquidGlassStyles.elevated
                        ) { contentModifier ->
                            Column(
                                modifier = contentModifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                PieChart(
                                    modifier = Modifier.size(180.dp),
                                    data     = expensePies,
                                    onPieClick = { pie ->
                                        selectedCategory = if (selectedCategory == pie.label) null else pie.label
                                    },
                                    selectedScale = 1.08f,
                                    style = Pie.Style.Stroke(width = 34.dp)
                                )

                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    state.categoryBreakdown.forEach { item ->
                                        val isSel = selectedCategory == item.categoryLabel
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(
                                                    if (isSel) item.color.copy(alpha = 0.14f)
                                                    else Color.Transparent
                                                )
                                                .clickable {
                                                    selectedCategory = if (isSel) null else item.categoryLabel
                                                }
                                                .padding(horizontal = 8.dp, vertical = 6.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                    Box(Modifier.size(10.dp).clip(CircleShape).background(item.color))
                                                    Text(
                                                        "${item.categoryLabel} (${item.txCount} tx)",
                                                        style = MaterialTheme.typography.bodyMedium.copy(
                                                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium
                                                        )
                                                    )
                                                }
                                                Text(
                                                    "$curr${formatAmount(item.amount)} · ${item.percent.roundToInt()}%",
                                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                                    color = item.color
                                                )
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(5.dp)
                                                    .clip(CircleShape)
                                                    .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth((item.percent / 100.0).toFloat().coerceIn(0f, 1f))
                                                        .height(5.dp)
                                                        .clip(CircleShape)
                                                        .background(item.color)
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
        }
    }
}

@Composable
private fun AvgSummaryCard(
    title: String,
    subtitle: String,
    value: String,
    brush: Brush,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .background(brush)
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text  = title,
            style = MaterialTheme.typography.labelMedium,
            color = Color.White.copy(alpha = 0.85f)
        )
        Text(
            text  = value,
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            color = Color.White
        )
        Text(
            text  = subtitle,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.78f)
        )
    }
}

private fun PieChartData.toPie() = Pie(
    label         = label,
    data          = data,
    color         = color,
    selectedColor = color.copy(alpha = 0.8f)
)
