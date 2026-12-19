package com.phi.nance.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width

import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.phi.nance.domain.model.RecurringBill
import com.phi.nance.domain.model.Transaction
import com.phi.nance.domain.model.TransactionType
import com.phi.nance.ui.theme.LiquidGlassCard
import com.phi.nance.ui.theme.LiquidGlassStyles
import com.phi.nance.ui.theme.SemanticColors
import com.phi.nance.ui.theme.Spacing
import java.util.Calendar

// ═══════════════════════════════════════════════════════════════════════════
//  CalendarView — monthly calendar with expense dots and bill markers
// ═══════════════════════════════════════════════════════════════════════════

@Composable
fun CalendarView(
    selectedDate: Long,
    onDateClick: (Long) -> Unit,
    transactions: List<Transaction>,
    bills: List<RecurringBill>,
    onMonthChange: (Long) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val cal = Calendar.getInstance()
    cal.timeInMillis = selectedDate
    val currentMonth = cal.get(Calendar.MONTH)
    val currentYear = cal.get(Calendar.YEAR)
    
    // Set to first day of month
    cal.set(Calendar.DAY_OF_MONTH, 1)
    val firstDayOfWeek = cal.get(Calendar.DAY_OF_WEEK) // 1=Sunday, 2=Monday, etc.
    val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    
    // Precompute daily expenses
    val dailyExpenses = mutableMapOf<Int, Double>()
    val dailyIncome = mutableMapOf<Int, Double>()
    
    transactions.forEach { tx ->
        val txCal = Calendar.getInstance()
        txCal.timeInMillis = tx.timestamp
        if (txCal.get(Calendar.MONTH) == currentMonth && txCal.get(Calendar.YEAR) == currentYear) {
            val day = txCal.get(Calendar.DAY_OF_MONTH)
            if (tx.type == TransactionType.EXPENSE) {
                dailyExpenses[day] = dailyExpenses.getOrDefault(day, 0.0) + tx.amount
            } else {
                dailyIncome[day] = dailyIncome.getOrDefault(day, 0.0) + tx.amount
            }
        }
    }
    
    // Precompute bills due on each day
    val billsDue = mutableMapOf<Int, List<RecurringBill>>()
    bills.forEach { bill ->
        val billCal = Calendar.getInstance()
        billCal.timeInMillis = bill.nextDueDate
        if (billCal.get(Calendar.MONTH) == currentMonth && billCal.get(Calendar.YEAR) == currentYear && bill.isActive) {
            val day = billCal.get(Calendar.DAY_OF_MONTH)
            billsDue[day] = billsDue.getOrDefault(day, emptyList()) + bill
        }
    }
    
    val monthNames = arrayOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
    
    Column(
        modifier = modifier
            .fillMaxWidth()
    ) {
        LiquidGlassCard(
            modifier = Modifier.fillMaxWidth(),
            spec = LiquidGlassStyles.sheet.copy(cornerRadius = 20.dp),
        ) {
            Column(modifier = Modifier.padding(Spacing.md)) {
                // Month header with prev/next/today controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "${monthNames[currentMonth]} $currentYear",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = { onMonthChange(System.currentTimeMillis()) }) {
                            Text("Today", style = MaterialTheme.typography.labelMedium)
                        }
                        IconButton(onClick = {
                            val prevCal = Calendar.getInstance().apply {
                                timeInMillis = selectedDate
                                add(Calendar.MONTH, -1)
                            }
                            onMonthChange(prevCal.timeInMillis)
                        }) {
                            Icon(Icons.Default.ChevronLeft, contentDescription = "Previous month")
                        }
                        IconButton(onClick = {
                            val nextCal = Calendar.getInstance().apply {
                                timeInMillis = selectedDate
                                add(Calendar.MONTH, 1)
                            }
                            onMonthChange(nextCal.timeInMillis)
                        }) {
                            Icon(Icons.Default.ChevronRight, contentDescription = "Next month")
                        }
                    }
                }
                
                Spacer(Modifier.height(16.dp))
                
                // Weekday headers
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(0.dp)
                ) {
                    listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun").forEach { day ->
                        Text(
                            day,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f, fill = true).padding(vertical = 4.dp)
                        )
                    }
                }
        
        Spacer(Modifier.height(8.dp))
        
        // Calendar grid
        Column {
            val totalCells = firstDayOfWeek - 2 + daysInMonth // Adjust for Monday=1
            val rows = (totalCells / 7) + (if (totalCells % 7 > 0) 1 else 0)
            
            var dayCounter = 1
            repeat(rows) { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(0.dp)
                ) {
                    repeat(7) { col ->
                        val cellDay: Int?
                        if (row == 0 && col < firstDayOfWeek - 1) {
                            cellDay = null // Empty cells before 1st
                        } else if (dayCounter <= daysInMonth) {
                            cellDay = dayCounter
                            dayCounter++
                        } else {
                            cellDay = null // Empty cells after month end
                        }
                        
                        Box(
                            modifier = Modifier
                                .weight(1f, fill = true)
                                .height(60.dp)
                                .fillMaxWidth()
                        ) {
                            cellDay?.let { day ->
                                val isSelected = isSameDay(selectedDate, currentYear, currentMonth, day)
                                val hasExpense = dailyExpenses.containsKey(day)
                                val hasIncome = dailyIncome.containsKey(day)
                                val dayBills = billsDue[day] ?: emptyList()
                                val hasBill = dayBills.isNotEmpty()
                                val hasOverdueBill = dayBills.any { it.isOverdue() }
                                
                                val bgColor = when {
                                    isSelected -> MaterialTheme.colorScheme.primaryContainer
                                    hasOverdueBill -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.3f)
                                    hasBill -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.3f)
                                    hasExpense && hasIncome -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.3f)
                                    hasExpense -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.15f)
                                    hasIncome -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.15f)
                                    else -> Color.Transparent
                                }
                                
                                val textColor = when {
                                    isSelected -> MaterialTheme.colorScheme.onPrimaryContainer
                                    hasOverdueBill -> MaterialTheme.colorScheme.onErrorContainer
                                    else -> MaterialTheme.colorScheme.onSurface
                                }
                                
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(4.dp)
                                        .background(bgColor, RoundedCornerShape(12.dp))
                                        .clickable { 
                                            val clickedCal = Calendar.getInstance()
                                            clickedCal.set(currentYear, currentMonth, day)
                                            onDateClick(clickedCal.timeInMillis)
                                        }
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxSize().padding(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            "$day",
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                            ),
                                            color = textColor
                                        )
                                        
                                        // Indicators row
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            if (hasIncome) {
                                                Box(
                                                    modifier = Modifier.size(6.dp).clip(CircleShape)
                                                        .background(MaterialTheme.colorScheme.tertiary)
                                                )
                                            }
                                            if (hasExpense) {
                                                Box(
                                                    modifier = Modifier.size(6.dp).clip(CircleShape)
                                                        .background(MaterialTheme.colorScheme.error)
                                                )
                                            }
                                            if (hasBill) {
                                                val billColor = if (hasOverdueBill) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.tertiary
                                                Box(
                                                    modifier = Modifier
                                                        .width(16.dp)
                                                        .height(6.dp)
                                                        .clip(RoundedCornerShape(3.dp))
                                                        .background(billColor)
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
            
            Spacer(Modifier.height(16.dp))
            
            // Legend
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                LegendItem(color = MaterialTheme.colorScheme.tertiary, label = "Income")
                LegendItem(color = MaterialTheme.colorScheme.error, label = "Expense")
                LegendItem(color = MaterialTheme.colorScheme.tertiary, label = "Bill due", isBill = true)
                LegendItem(color = MaterialTheme.colorScheme.error, label = "Overdue", isBill = true)
            }
        }
        }
    }
}

@Composable
private fun LegendItem(color: Color, label: String, isBill: Boolean = false) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(if (isBill) 16.dp else 10.dp)
                .height(10.dp)
                .clip(if (isBill) RoundedCornerShape(4.dp) else CircleShape)
                .background(color)
        )
        Spacer(Modifier.width(4.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun DayDetailView(
    date: Long,
    transactions: List<Transaction>,
    bills: List<RecurringBill>,
    modifier: Modifier = Modifier
) {
    val cal = Calendar.getInstance()
    cal.timeInMillis = date
    
    val dayTransactions = transactions.filter { tx ->
        val txCal = Calendar.getInstance()
        txCal.timeInMillis = tx.timestamp
        txCal.get(Calendar.YEAR) == cal.get(Calendar.YEAR) &&
        txCal.get(Calendar.DAY_OF_YEAR) == cal.get(Calendar.DAY_OF_YEAR)
    }
    
    val dayBills = bills.filter { bill ->
        val billCal = Calendar.getInstance()
        billCal.timeInMillis = bill.nextDueDate
        billCal.get(Calendar.YEAR) == cal.get(Calendar.YEAR) &&
        billCal.get(Calendar.DAY_OF_YEAR) == cal.get(Calendar.DAY_OF_YEAR) &&
        bill.isActive
    }
    
    val totalExpense = dayTransactions.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount }
    val totalIncome = dayTransactions.filter { it.type == TransactionType.INCOME }.sumOf { it.amount }
    val totalBills = dayBills.sumOf { it.amount }
    
    Column(modifier = modifier.fillMaxWidth()) {
        // Summary cards
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SummaryCard("Income", formatAmount(totalIncome), MaterialTheme.colorScheme.tertiary, "+")
            SummaryCard("Expenses", formatAmount(totalExpense), MaterialTheme.colorScheme.error, "-")
            if (dayBills.isNotEmpty()) {
                SummaryCard("Bills", formatAmount(totalBills), MaterialTheme.colorScheme.primary, "💳")
            }
        }
        
        Spacer(Modifier.height(16.dp))
        
        // Bills due
        if (dayBills.isNotEmpty()) {
            Text("Bills Due", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            Spacer(Modifier.height(8.dp))
            LazyColumn {
                items(dayBills) { bill ->
                    BillListItem(bill = bill)
                }
            }
        }
        
        // Transactions
        if (dayTransactions.isNotEmpty()) {
            Spacer(Modifier.height(16.dp))
            Text("Transactions", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            Spacer(Modifier.height(8.dp))
            LazyColumn {
                items(dayTransactions) { tx ->
                    TransactionListItem(transaction = tx)
                }
            }
        }
    }
}

@Composable
private fun SummaryCard(label: String, amount: String, color: Color, prefix: String) {
    LiquidGlassCard(
        modifier = Modifier.fillMaxWidth(),
        spec = LiquidGlassStyles.card.copy(tintColor = color),
    ) {
        Column(
            modifier = Modifier.padding(Spacing.md),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = color)
            Spacer(Modifier.height(4.dp))
            Text("$prefix$amount", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = color)
        }
    }
}

@Composable
private fun BillListItem(bill: RecurringBill) {
    val isOverdue = bill.isOverdue()
    val daysLeft = bill.daysUntilDue()
    
    LiquidGlassCard(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        spec = LiquidGlassStyles.card.copy(
            tintColor = if (isOverdue) SemanticColors.error else Color.Unspecified,
            backgroundOpacity = if (isOverdue) 0.25f else 0.12f
        ),
    ) {
        Row(
            modifier = Modifier.padding(Spacing.md),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(bill.category.icon, style = MaterialTheme.typography.bodyLarge)
                    Spacer(Modifier.width(8.dp))
                    Text(bill.name, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium))
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    if (isOverdue) "OVERDUE by ${-daysLeft} days" else "Due in $daysLeft days",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isOverdue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                "₹${formatAmountLocal(bill.amount)}",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = if (isOverdue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun TransactionListItem(transaction: Transaction) {
    val isExpense = transaction.type == TransactionType.EXPENSE
    
    LiquidGlassCard(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        spec = LiquidGlassStyles.card.copy(
            tintColor = if (isExpense) SemanticColors.error else SemanticColors.success,
            backgroundOpacity = 0.12f
        ),
    ) {
        Row(
            modifier = Modifier.padding(Spacing.md),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(transaction.title, style = MaterialTheme.typography.bodyMedium)
                Text(
                    transaction.category,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                "${if (isExpense) "-" else "+"}₹${formatAmountLocal(transaction.amount)}",
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = if (isExpense) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.tertiary
                )
            )
        }
    }
}

private fun formatAmountLocal(value: Double): String {
    return if (value % 1.0 == 0.0) value.toLong().toString() else "%.2f".format(value)
}

private fun isSameDay(timestamp: Long, year: Int, month: Int, day: Int): Boolean {
    val cal = Calendar.getInstance()
    cal.timeInMillis = timestamp
    return cal.get(Calendar.YEAR) == year && cal.get(Calendar.MONTH) == month && cal.get(Calendar.DAY_OF_MONTH) == day
}