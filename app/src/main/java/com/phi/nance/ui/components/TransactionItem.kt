package com.phi.nance.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.phi.nance.domain.model.Category
import com.phi.nance.domain.model.Recurrence
import com.phi.nance.domain.model.Transaction
import com.phi.nance.domain.model.TransactionType
import com.phi.nance.ui.theme.IncomeGreen
import com.phi.nance.ui.theme.IncomeGreenDark
import com.phi.nance.ui.util.DatePattern
import com.phi.nance.ui.util.formatDate
import com.phi.nance.ui.util.formatMoney

@Composable
fun TransactionItem(
    transaction: Transaction,
    currency: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {}
) {
    val category     = Category.fromSlug(transaction.category)
    val isExpense    = transaction.type == TransactionType.EXPENSE
    val isLightTheme = MaterialTheme.colorScheme.surface.luminance() > 0.5f
    val amountColor  = when {
        isExpense    -> MaterialTheme.colorScheme.error
        isLightTheme -> IncomeGreen
        else         -> IncomeGreenDark
    }
    val amountPrefix = if (isExpense) "−" else "+"
    val timeStr      = formatDate(transaction.timestamp, DatePattern.TIME)
    val cardShape    = RoundedCornerShape(18.dp)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                shape = cardShape
            )
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Soft-tinted category icon badge
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(category.tint.copy(alpha = if (isLightTheme) 0.12f else 0.18f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter            = painterResource(category.iconRes),
                contentDescription = category.label,
                tint               = category.tint,
                modifier           = Modifier.size(21.dp)
            )
        }

        Spacer(Modifier.width(14.dp))

        // Title + metadata
        Column(
            modifier            = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text     = transaction.title,
                style    = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                color    = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                verticalAlignment     = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text     = "${category.label} · $timeStr",
                    style    = MaterialTheme.typography.bodySmall,
                    color    = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (transaction.recurrence != Recurrence.NONE) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f))
                            .padding(horizontal = 6.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text  = transaction.recurrence.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
        }

        Spacer(Modifier.width(10.dp))

        // Semantic amount pill
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(amountColor.copy(alpha = if (isLightTheme) 0.10f else 0.14f))
                .padding(horizontal = 11.dp, vertical = 6.dp),
            contentAlignment = Alignment.CenterEnd
        ) {
            Text(
                text     = amountPrefix + formatMoney(transaction.amount, currency),
                style    = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                color    = amountColor,
                maxLines = 1
            )
        }
    }
}
