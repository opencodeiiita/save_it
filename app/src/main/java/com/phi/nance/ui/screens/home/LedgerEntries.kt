package com.phi.nance.ui.screens.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.phi.nance.domain.model.Category
import com.phi.nance.domain.model.Transaction
import com.phi.nance.domain.model.TransactionType
import com.phi.nance.ui.components.iconRes
import com.phi.nance.ui.components.ledger.ledgerLine
import com.phi.nance.ui.theme.Ledger
import com.phi.nance.ui.util.DatePattern
import com.phi.nance.ui.util.formatDate
import kotlinx.coroutines.launch

/** Icons sit left of the margin line, text starts right of it. */
private val MarginAt = 64.dp

@Composable
internal fun LedgerDayHeader(
    label: String,
    dayTotal: Double,
    currency: String,
    modifier: Modifier = Modifier
) {
    val colors = Ledger.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .ledgerLine(colors.rule, colors.margin, MarginAt)
            .padding(start = MarginAt + 12.dp, end = 16.dp, top = 20.dp, bottom = 4.dp)
            .semantics(mergeDescendants = true) { heading() },
        verticalAlignment = Alignment.Bottom
    ) {
        Text(label, style = HandTitle, color = colors.ink, modifier = Modifier.weight(1f))
        Text(
            text  = formatSignedMoney(dayTotal, currency),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.inkMuted
        )
    }
}

/** One transaction. Tap to edit, swipe left to delete (also offered as a TalkBack action). */
@Composable
internal fun LedgerEntry(
    transaction: Transaction,
    accountName: String?,
    currency: String,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = Ledger.colors
    val dismissState = rememberSwipeToDismissBoxState()
    val scope        = rememberCoroutineScope()

    SwipeToDismissBox(
        state                       = dismissState,
        modifier                    = modifier,
        enableDismissFromStartToEnd = false,
        // Slide the row back; the dialog decides whether it really goes
        onDismiss                   = {
            onDelete()
            scope.launch { dismissState.reset() }
        },
        backgroundContent           = {
            Box(
                modifier         = Modifier.fillMaxSize().background(colors.danger).padding(end = 24.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                Icon(Icons.Outlined.Delete, contentDescription = null, tint = colors.onDanger)
            }
        }
    ) {
        EntryRow(
            transaction = transaction,
            accountName = accountName,
            currency    = currency,
            modifier    = Modifier
                .background(colors.paper)
                .ledgerLine(colors.rule, colors.margin, MarginAt)
                .clickable(onClickLabel = "Edit", onClick = onEdit)
                .semantics {
                    customActions = listOf(CustomAccessibilityAction("Delete") { onDelete(); true })
                }
        )
    }
}

@Composable
private fun EntryRow(
    transaction: Transaction,
    accountName: String?,
    currency: String,
    modifier: Modifier = Modifier
) {
    val colors   = Ledger.colors
    val locale   = LocalLocale.current.platformLocale
    val category = Category.fromSlug(transaction.category)
    val isIncome = transaction.type == TransactionType.INCOME
    val time     = remember(transaction.timestamp, locale) {
        formatDate(transaction.timestamp, DatePattern.TIME, locale)
    }

    Row(
        modifier          = modifier.fillMaxWidth().heightIn(min = 64.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.width(MarginAt), contentAlignment = Alignment.Center) {
            Box(
                modifier         = Modifier.size(40.dp).clip(CircleShape).background(colors.highlight),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter            = painterResource(category.iconRes),
                    contentDescription = null,
                    tint               = colors.ink,
                    modifier           = Modifier.size(22.dp)
                )
            }
        }
        Column(Modifier.weight(1f).padding(start = 12.dp, end = 8.dp, top = 8.dp, bottom = 8.dp)) {
            Text(
                text     = transaction.title,
                style    = HandBody,
                color    = colors.ink,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text  = listOfNotNull(category.label, time, accountName).joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = colors.inkMuted
            )
        }
        Text(
            text     = formatSignedMoney(transaction.signedAmount, currency),
            style    = HandTitle,
            color    = if (isIncome) colors.income else colors.ink,
            maxLines = 1,
            modifier = Modifier.padding(end = 16.dp)
        )
    }
}
