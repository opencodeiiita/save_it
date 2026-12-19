package com.phi.nance.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.phi.nance.domain.model.Category
import com.phi.nance.domain.model.Transaction
import com.phi.nance.domain.model.TransactionType
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.BoxWithConstraints
import com.phi.nance.ui.theme.IncomeGreenDark
import com.phi.nance.ui.util.DatePattern
import com.phi.nance.ui.util.formatDate
import com.phi.nance.ui.util.formatMoney

@Composable
fun TransactionItem(
    transaction: Transaction,
    currency: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val category     = Category.fromSlug(transaction.category)
    val isExpense    = transaction.type == TransactionType.EXPENSE
    val colors = MaterialTheme.colorScheme
    val amountColor = when {
        isExpense -> colors.error
        colors.surface.luminance() < 0.5f -> IncomeGreenDark
        else -> Color(0xFF00654C)
    }
    val amountPrefix = if (isExpense) "−" else "+"
    val timeStr      = formatDate(transaction.timestamp, DatePattern.TIME)

    val editAction = if (onClick != null) {
        Modifier.clickable(onClickLabel = "Edit transaction", onClick = onClick)
    } else Modifier

    BoxWithConstraints(
        modifier          = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .then(editAction)
            .padding(horizontal = 14.dp, vertical = if (onClick != null) 9.dp else 14.dp)
    ) {
        val stacked = maxWidth / LocalDensity.current.fontScale < 250.dp
        val amountWidth = maxWidth * 0.46f
        val amount: @Composable (Modifier) -> Unit = { layout ->
            Text(
                text = amountPrefix + formatMoney(transaction.amount, currency),
                style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                textAlign = if (stacked) TextAlign.Start else TextAlign.End,
                fontWeight = FontWeight.SemiBold,
                color = amountColor,
                modifier = layout
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                painter           = painterResource(category.iconRes),
                contentDescription = null,
                tint              = colors.onPrimaryContainer,
                modifier          = Modifier.size(40.dp).background(colors.primaryContainer, CircleShape).padding(10.dp)
            )

            Spacer(Modifier.width(10.dp))

            Column(
                modifier            = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(if (onClick != null) 0.dp else 4.dp)
            ) {
                Text(
                    text       = transaction.title,
                    style      = MaterialTheme.typography.bodyLarge,
                    color      = MaterialTheme.colorScheme.onSurface,
                    maxLines   = 2,
                    overflow   = TextOverflow.Ellipsis
                )
                Text(
                    text  = "${category.label} · $timeStr",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = if (stacked) 2 else 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (stacked) amount(Modifier)
            }
            if (!stacked) {
                Spacer(Modifier.width(12.dp))
                amount(Modifier.widthIn(max = amountWidth))
            }
        }
    }
}
