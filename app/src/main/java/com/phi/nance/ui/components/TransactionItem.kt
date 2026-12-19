package com.phi.nance.ui.components

import androidx.compose.foundation.background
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.phi.nance.domain.model.Category
import com.phi.nance.domain.model.ExpenseCategory
import com.phi.nance.domain.model.Transaction
import com.phi.nance.domain.model.TransactionType
import com.phi.nance.ui.components.ExpenseCategoryBadge
import com.phi.nance.ui.theme.CardBlack
import com.phi.nance.ui.theme.IncomeGreenDark
import com.phi.nance.ui.theme.PhiBlue
import com.phi.nance.ui.theme.PhiBlueDeep
import com.phi.nance.ui.theme.PhiBlueLight
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun TransactionItem(
    transaction: Transaction,
    currency: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {},
    expenseCategory: ExpenseCategory? = null,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerLow
) {
    val category     = Category.fromSlug(transaction.category)
    val isExpense    = transaction.type == TransactionType.EXPENSE
    val amountColor  = if (isExpense) MaterialTheme.colorScheme.error else IncomeGreenDark
    val amountPrefix = if (isExpense) "−" else "+"
    val timeStr      = SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(transaction.timestamp))

    Row(
        modifier          = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(containerColor)
            .clickable { onClick() }
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter           = painterResource(category.iconRes),
            contentDescription = category.label,
            tint              = PhiBlue,
            modifier          = Modifier.size(20.dp)
        )

        Spacer(Modifier.width(16.dp))

        // Title + subtitle
        Column(
            modifier            = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text       = transaction.title,
                    style      = MaterialTheme.typography.bodyLarge,
                    color      = MaterialTheme.colorScheme.onSurface,
                    maxLines   = 1,
                    overflow   = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                // Expense category badge
                expenseCategory?.let { cat ->
                    if (cat.classification != com.phi.nance.domain.model.Classification.NEUTRAL) {
                        ExpenseCategoryBadge(category = cat)
                    }
                }
            }
            Spacer(Modifier.height(2.dp))
            Text(
                text  = "${category.label} · $timeStr",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(Modifier.width(12.dp))

        // Amount — right-aligned
        Column(
            horizontalAlignment = Alignment.End,
            modifier = Modifier
                .background(amountColor.copy(0.1f), CircleShape)
                .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Text(
                text       = "$amountPrefix$currency${formatAmount(transaction.amount)}",
                style      = MaterialTheme.typography.bodySmall,
                color      = amountColor
            )
        }
    }
}

fun formatAmount(amount: Double): String =
    if (amount % 1.0 == 0.0) amount.toLong().toString()
    else "%.2f".format(amount)
