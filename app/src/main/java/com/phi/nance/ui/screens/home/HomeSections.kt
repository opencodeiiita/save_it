package com.phi.nance.ui.screens.home

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.phi.nance.R
import com.phi.nance.domain.model.Account
import com.phi.nance.domain.model.sumOfAmounts
import com.phi.nance.ui.components.ledger.drawHatchedBar
import com.phi.nance.ui.components.ledger.penCircle
import com.phi.nance.ui.components.ledger.penUnderline
import com.phi.nance.ui.components.ledger.sketchCard
import com.phi.nance.ui.components.ledger.sketchRoundRect
import com.phi.nance.ui.theme.HandwrittenFont
import com.phi.nance.ui.theme.Ledger
import com.phi.nance.ui.util.DatePattern
import com.phi.nance.ui.util.formatDate
import java.text.SimpleDateFormat
import java.util.Date
import kotlin.math.abs
import kotlin.math.roundToLong

private val ScreenPadding = 16.dp

internal val HandTitle = TextStyle(fontFamily = HandwrittenFont, fontSize = 22.sp, lineHeight = 28.sp)
internal val HandBody  = TextStyle(fontFamily = HandwrittenFont, fontSize = 19.sp, lineHeight = 24.sp)

// ── Header ────────────────────────────────────────────────────────────────────

@Composable
internal fun HomeHeader(onSearch: () -> Unit, onSettings: () -> Unit) {
    val colors = Ledger.colors
    val locale = LocalLocale.current.platformLocale
    val date   = remember(locale) { formatDate(System.currentTimeMillis(), DatePattern.FULL_WEEKDAY_DAY_MONTH, locale) }

    Row(
        modifier          = Modifier.fillMaxWidth().padding(start = ScreenPadding, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text     = "save_it",
                style    = HandTitle.copy(fontSize = 36.sp, lineHeight = 42.sp),
                color    = colors.ink,
                modifier = Modifier.penUnderline(colors.accent).semantics { heading() }
            )
            Text(
                text     = date,
                style    = MaterialTheme.typography.bodyMedium,
                color    = colors.inkMuted,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
        IconButton(onClick = onSearch) {
            Icon(
                imageVector        = Icons.Outlined.Search,
                contentDescription = "Search transactions",
                tint               = colors.ink
            )
        }
        IconButton(onClick = onSettings) {
            Icon(
                painter            = painterResource(R.drawable.settings),
                contentDescription = "Settings",
                tint               = colors.ink
            )
        }
    }
}

// ── Accounts ──────────────────────────────────────────────────────────────────

@Composable
internal fun AccountTabs(
    accounts: List<Account>,
    selectedAccountId: Long,
    onSelect: (Long) -> Unit,
    onAddAccount: () -> Unit
) {
    LazyRow(
        modifier              = Modifier.fillMaxWidth().padding(top = 12.dp).selectableGroup(),
        contentPadding        = PaddingValues(horizontal = ScreenPadding),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item(key = "all") {
            AccountTab("All", selected = selectedAccountId == 0L, seed = 0) { onSelect(0L) }
        }
        items(accounts, key = { it.id }) { account ->
            AccountTab(
                name     = account.name,
                selected = selectedAccountId == account.id,
                seed     = account.id.toInt()
            ) { onSelect(account.id) }
        }
        item(key = "new") {
            Box(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(role = Role.Button, onClick = onAddAccount)
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("+ New", style = HandBody, color = Ledger.colors.accent)
            }
        }
    }
}

@Composable
private fun AccountTab(name: String, selected: Boolean, seed: Int, onClick: () -> Unit) {
    val colors = Ledger.colors
    Box(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .selectable(selected = selected, role = Role.Tab, onClick = onClick)
            .sketchCard(
                fill        = if (selected) colors.highlight else colors.paper,
                stroke      = if (selected) colors.accent else colors.inkMuted,
                corner      = 12.dp,
                strokeWidth = if (selected) 2.dp else 1.dp,
                seed        = seed
            )
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(name, style = HandBody, color = colors.ink, maxLines = 1)
    }
}

// ── Spending card ─────────────────────────────────────────────────────────────

@Composable
internal fun SpendingCard(
    uiState: HomeUiState,
    period: SpendingPeriod,
    onPeriodChange: (SpendingPeriod) -> Unit,
    onSelectAccount: (Long) -> Unit,
    onSetLimit: () -> Unit
) {
    val colors   = Ledger.colors
    val currency = uiState.preferences.currency
    val totals   = uiState.totalsFor(period)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = ScreenPadding, vertical = 12.dp)
            .swipeBetweenAccounts(uiState.accounts, uiState.selectedAccountId, onSelectAccount)
            .sketchCard(fill = colors.sheet, stroke = colors.ink, corner = 20.dp, seed = 7)
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        PeriodPicker(period, onPeriodChange)

        Text(
            text     = "Spent ${period.phrase}",
            style    = MaterialTheme.typography.bodyMedium,
            color    = colors.inkMuted,
            modifier = Modifier.padding(top = 4.dp)
        )
        CountingAmount(totals.spent, currency)

        Row(
            modifier              = Modifier.fillMaxWidth().padding(top = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Figure("Income", formatCurrency(totals.income, currency), colors.income, Modifier.weight(1f))
            Figure("Net", formatSignedMoney(totals.net, currency), colors.ink, Modifier.weight(1f))
            Figure("Balance", formatCurrency(uiState.balance, currency), colors.ink, Modifier.weight(1f))
        }

        Spacer(Modifier.height(12.dp))
        BudgetSection(uiState.budgetFor(period), period, currency, onSetLimit)
    }
}

@Composable
private fun PeriodPicker(selected: SpendingPeriod, onSelect: (SpendingPeriod) -> Unit) {
    val colors = Ledger.colors
    // Pulled left so the words, not their pen circles, line up with the text below
    Row(Modifier.offset(x = (-14).dp).selectableGroup()) {
        SpendingPeriod.entries.forEach { period ->
            val isSelected = period == selected
            val drawn by animateFloatAsState(
                targetValue   = if (isSelected) 1f else 0f,
                animationSpec = tween(if (isSelected) 450 else 120, easing = FastOutSlowInEasing),
                label         = "pen_circle"
            )
            Box(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .selectable(
                        selected          = isSelected,
                        interactionSource = remember { MutableInteractionSource() },
                        indication        = null,
                        role              = Role.Tab,
                        onClick           = { onSelect(period) }
                    )
                    .padding(vertical = 4.dp)
                    .penCircle(colors.accent) { drawn }
                    .padding(horizontal = 18.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text  = period.label,
                    style = HandBody,
                    color = if (isSelected) colors.ink else colors.inkMuted
                )
            }
        }
    }
}

/** Counts up to [amount] in whole units, then settles on the exact value. */
@Composable
private fun CountingAmount(amount: Double, currency: String) {
    // Amounts saved before the input limits existed may not be finite, and those can't be animated
    val target = if (amount.isFinite()) amount.toFloat() else 0f
    val animated by animateFloatAsState(target, tween(600, easing = FastOutSlowInEasing), label = "spent")
    val shown  = if (animated == target) amount else animated.roundToLong().toDouble()
    val spoken = formatCurrency(amount, currency)

    Text(
        text     = formatCurrency(shown, currency),
        style    = TextStyle(fontFamily = HandwrittenFont),
        color    = Ledger.colors.ink,
        maxLines = 1,
        autoSize = TextAutoSize.StepBased(minFontSize = 28.sp, maxFontSize = 54.sp),
        modifier = Modifier
            .fillMaxWidth()
            .clearAndSetSemantics { contentDescription = spoken }
    )
}

@Composable
private fun Figure(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Column(modifier.semantics(mergeDescendants = true) {}) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = Ledger.colors.inkMuted, maxLines = 1)
        Text(
            text     = value,
            style    = TextStyle(fontFamily = HandwrittenFont),
            color    = color,
            maxLines = 1,
            autoSize = TextAutoSize.StepBased(minFontSize = 13.sp, maxFontSize = 22.sp)
        )
    }
}

@Composable
private fun BudgetSection(
    budget: BudgetProgress?,
    period: SpendingPeriod,
    currency: String,
    onSetLimit: () -> Unit
) {
    val colors = Ledger.colors
    if (budget == null) {
        Box(
            modifier = Modifier
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(12.dp))
                .clickable(role = Role.Button, onClick = onSetLimit),
            contentAlignment = Alignment.CenterStart
        ) {
            Text("Set a spending limit for ${period.phrase}", style = HandBody, color = colors.accent)
        }
        return
    }

    val barColor = when (budget.level) {
        BudgetLevel.ON_TRACK -> colors.accent
        BudgetLevel.CLOSE    -> colors.warning
        BudgetLevel.OVER     -> colors.danger
    }
    val filled by animateFloatAsState(
        targetValue   = budget.fraction.coerceIn(0.0, 1.0).toFloat(),
        animationSpec = tween(700, easing = FastOutSlowInEasing),
        label         = "budget"
    )

    Column(Modifier.semantics(mergeDescendants = true) {}) {
        Canvas(Modifier.fillMaxWidth().height(22.dp)) {
            val inset = 1.dp.toPx()
            val area  = Size(size.width - inset * 2, size.height - inset * 2)
            val origin = Offset(inset, inset)
            val corner = area.height / 2f
            drawHatchedBar(origin, area.copy(width = area.width * filled), barColor, corner, seed = 3)
            drawPath(
                path  = sketchRoundRect(origin, area, corner, 1.dp.toPx(), seed = 4),
                color = colors.ink,
                style = Stroke(1.4.dp.toPx())
            )
        }
        Text(
            text     = budgetMessage(budget, period, currency),
            style    = HandBody,
            color    = if (budget.level == BudgetLevel.ON_TRACK) colors.ink else barColor,
            modifier = Modifier.padding(top = 6.dp)
        )
        Text(
            text  = "${(budget.fraction * 100).roundToLong()}% of the " +
                "${formatCurrency(budget.limit, currency)} limit for all accounts",
            style = MaterialTheme.typography.bodySmall,
            color = colors.inkMuted
        )
    }
}

private fun budgetMessage(budget: BudgetProgress, period: SpendingPeriod, currency: String): String {
    val left = formatCurrency(abs(budget.remaining), currency)
    if (budget.level == BudgetLevel.OVER) return "$left over the limit"
    if (period != SpendingPeriod.MONTH) return "$left left ${period.phrase}"

    val perDay = (budget.remaining / daysLeftInMonth(System.currentTimeMillis())).toLong().toDouble()
    return "$left left, about ${formatCurrency(perDay, currency)} a day"
}

/** Swiping the card moves through the accounts in the same order as the tabs. */
@Composable
private fun Modifier.swipeBetweenAccounts(
    accounts: List<Account>,
    selectedAccountId: Long,
    onSelect: (Long) -> Unit
): Modifier {
    val ids             = remember(accounts) { listOf(0L) + accounts.map { it.id } }
    val currentSelected by rememberUpdatedState(selectedAccountId)
    val currentOnSelect by rememberUpdatedState(onSelect)

    return pointerInput(ids) {
        var dragged = 0f
        detectHorizontalDragGestures(
            onDragStart = { dragged = 0f },
            onDragEnd   = {
                val step = when {
                    dragged < -64.dp.toPx() -> 1
                    dragged > 64.dp.toPx()  -> -1
                    else                    -> 0
                }
                val next = ids.getOrNull(ids.indexOf(currentSelected) + step)
                if (step != 0 && next != null) currentOnSelect(next)
            }
        ) { _, amount -> dragged += amount }
    }
}

// ── Shortcuts ─────────────────────────────────────────────────────────────────

@Composable
internal fun ShortcutRow(
    owedToMe: Double,
    iOwe: Double,
    currency: String,
    onTransactions: () -> Unit,
    onAnalytics: () -> Unit,
    onFriends: () -> Unit
) {
    val friendsNote = when {
        owedToMe > iOwe -> "Owed ${formatCurrency(owedToMe - iOwe, currency)}"
        iOwe > owedToMe -> "Owe ${formatCurrency(iOwe - owedToMe, currency)}"
        else            -> null
    }
    Row(
        modifier              = Modifier.fillMaxWidth().padding(horizontal = ScreenPadding).height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        val tile = Modifier.weight(1f).fillMaxHeight()
        Shortcut(Icons.AutoMirrored.Outlined.ReceiptLong, "History", null, 11, onTransactions, tile)
        Shortcut(Icons.Outlined.BarChart, "Stats", null, 12, onAnalytics, tile)
        Shortcut(Icons.Outlined.People, "Friends", friendsNote, 13, onFriends, tile)
    }
}

@Composable
private fun Shortcut(
    icon: ImageVector,
    label: String,
    note: String?,
    seed: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = Ledger.colors
    val tile = modifier
        .heightIn(min = 56.dp)
        .clip(RoundedCornerShape(16.dp))
        .clickable(role = Role.Button, onClick = onClick)
        .sketchCard(fill = colors.sheet, stroke = colors.inkMuted, corner = 14.dp, strokeWidth = 1.2.dp, seed = seed)
        .padding(horizontal = 10.dp, vertical = 8.dp)
    val content = @Composable {
        Icon(icon, contentDescription = null, tint = colors.accent, modifier = Modifier.size(22.dp))
        Column {
            Text(label, style = HandBody, color = colors.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (note != null) {
                Text(note, style = MaterialTheme.typography.labelSmall, color = colors.inkMuted)
            }
        }
    }

    // With large text there is no room for the icon beside the label
    if (LocalDensity.current.fontScale > 1.3f) {
        Column(tile, verticalArrangement = Arrangement.spacedBy(4.dp)) { content() }
    } else {
        Row(
            modifier              = tile,
            verticalAlignment     = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) { content() }
    }
}

// ── Last seven days ───────────────────────────────────────────────────────────

@Composable
internal fun WeekCard(days: List<DaySpending>, currency: String, onClick: () -> Unit) {
    val colors  = Ledger.colors
    val locale  = LocalLocale.current.platformLocale
    val dayName = remember(locale) { SimpleDateFormat("EEE", locale) }
    val highest = days.maxOf { it.amount }
    val spoken  = days.joinToString(prefix = "Spent in the last 7 days. ") {
        "${dayName.format(Date(it.dayStart))} ${formatCurrency(it.amount, currency)}"
    }
    val grown by animateFloatAsState(
        targetValue   = if (highest > 0.0) 1f else 0f,
        animationSpec = tween(600, easing = FastOutSlowInEasing),
        label         = "bars"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = ScreenPadding, vertical = 12.dp)
            .clip(RoundedCornerShape(20.dp))
            .clickable(role = Role.Button, onClickLabel = "Open stats", onClick = onClick)
            .sketchCard(fill = colors.sheet, stroke = colors.inkMuted, corner = 18.dp, strokeWidth = 1.2.dp, seed = 21)
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .clearAndSetSemantics { contentDescription = spoken }
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Last 7 days", style = HandTitle, color = colors.ink, modifier = Modifier.weight(1f))
            Text(formatCurrency(days.sumOfAmounts { it.amount }, currency), style = HandTitle, color = colors.ink)
        }
        Row(
            modifier              = Modifier.fillMaxWidth().padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            days.forEachIndexed { index, day ->
                val isToday = index == days.lastIndex
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Canvas(Modifier.fillMaxWidth().height(52.dp)) {
                        val inset = 2.dp.toPx()
                        val share = if (highest > 0.0) (day.amount / highest).toFloat() else 0f
                        val bar   = (size.height - inset) * share * grown
                        drawHatchedBar(
                            topLeft = Offset(inset, size.height - bar),
                            size    = Size(size.width - inset * 2, bar),
                            color   = if (isToday) colors.accent else colors.inkMuted,
                            corner  = 4.dp.toPx(),
                            seed    = index
                        )
                        drawLine(
                            color       = colors.ink,
                            start       = Offset(-4.dp.toPx(), size.height),
                            end         = Offset(size.width + 4.dp.toPx(), size.height),
                            strokeWidth = 1.5.dp.toPx()
                        )
                    }
                    Text(
                        text      = dayName.format(Date(day.dayStart)),
                        style     = MaterialTheme.typography.bodySmall,
                        color     = if (isToday) colors.accent else colors.inkMuted,
                        textAlign = TextAlign.Center,
                        maxLines  = 1,
                        modifier  = Modifier.padding(top = 4.dp)
                    )
                }
            }
        }
    }
}
