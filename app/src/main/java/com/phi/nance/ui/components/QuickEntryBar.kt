package com.phi.nance.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.phi.nance.domain.model.Account
import com.phi.nance.ui.theme.CarbonAccent
import com.phi.nance.ui.theme.CategoryColors
import com.phi.nance.ui.theme.PhiBlueAccent
import com.phi.nance.ui.theme.PhiBlueDeep

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuickEntryBar(
    value: String,
    onValueChange: (String) -> Unit,
    onSubmit: () -> Unit,
    modifier: Modifier = Modifier,
    error: String? = null,
    isSaving: Boolean = false,
    accounts: List<Account> = emptyList(),
    selectedAccountId: Long = 0L,
    onAccountSelected: (Long) -> Unit = {},
    onAddTransaction: (() -> Unit)? = null
) {
    val hasText = value.isNotBlank()
    val canSubmit = hasText && !isSaving
    val isImeVisible = WindowInsets.isImeVisible

    var dropdownExpanded by remember { mutableStateOf(false) }

    val borderColor by animateColorAsState(
        targetValue = when {
            error != null -> MaterialTheme.colorScheme.error
            hasText       -> MaterialTheme.colorScheme.primary
            else          -> MaterialTheme.colorScheme.outlineVariant
        },
        animationSpec = tween(200),
        label         = "quick_entry_border"
    )

    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
            AnimatedVisibility(
                visible  = (isImeVisible || dropdownExpanded) && accounts.isNotEmpty(),
                enter    = fadeIn(tween(200)) + slideInVertically(tween(220)) { it },
                exit     = fadeOut(tween(150)) + slideOutVertically(tween(170)) { it },
                modifier = Modifier
                    .align(Alignment.End)
                    .padding(bottom = 8.dp)
            ) {
                AccountPickerPill(
                    accounts          = accounts,
                    selectedAccountId = selectedAccountId,
                    expanded          = dropdownExpanded,
                    onExpandedChange  = { dropdownExpanded = it },
                    onAccountSelected = { id ->
                        onAccountSelected(id)
                        dropdownExpanded = false
                    }
                )
            }

            Surface(
                shape           = CircleShape,
                color           = MaterialTheme.colorScheme.surfaceContainerHigh,
                shadowElevation = 4.dp,
                border          = BorderStroke(1.2.dp, borderColor),
                modifier        = Modifier
                    .fillMaxWidth()
                    .height(58.dp)
            ) {
                Row(
                    modifier          = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BasicTextField(
                        value         = value,
                        onValueChange = onValueChange,
                        singleLine    = true,
                        modifier      = Modifier.weight(1f),
                        textStyle     = MaterialTheme.typography.bodyLarge.copy(
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        cursorBrush   = SolidColor(MaterialTheme.colorScheme.primary),
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Words,
                            keyboardType   = KeyboardType.Text,
                            imeAction      = ImeAction.Send
                        ),
                        keyboardActions = KeyboardActions(onSend = { onSubmit() }),
                        decorationBox  = { innerTextField ->
                            if (value.isEmpty()) {
                                Text(
                                    text  = "Quick add: 120 coffee #food",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
                                )
                            }
                            innerTextField()
                        }
                    )

                    Spacer(Modifier.width(6.dp))

                    IconButton(
                        onClick  = onSubmit,
                        enabled  = canSubmit,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(
                                if (canSubmit) Brush.horizontalGradient(listOf(PhiBlueDeep, PhiBlueAccent))
                                else Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
                            )
                    ) {
                        Icon(
                            imageVector        = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "Submit quick entry",
                            tint               = if (canSubmit) Color.White
                                                 else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f)
                        )
                    }
                }
            }

            if (error != null) {
                Text(
                    text     = error,
                    style    = MaterialTheme.typography.labelSmall,
                    color    = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(start = 18.dp, top = 5.dp)
                )
            }
        }

        AnimatedVisibility(
            visible = !isImeVisible && onAddTransaction != null,
            enter   = fadeIn(tween(200)) + expandHorizontally(tween(220)),
            exit    = fadeOut(tween(150)) + shrinkHorizontally(tween(170))
        ) {
            Surface(
                onClick         = { onAddTransaction?.invoke() },
                shape           = CircleShape,
                shadowElevation = 6.dp,
                color           = Color.Transparent,
                modifier        = Modifier
                    .padding(start = 10.dp)
                    .size(56.dp)
            ) {
                Box(
                    modifier         = Modifier
                        .background(Brush.linearGradient(listOf(PhiBlueDeep, PhiBlueAccent, CarbonAccent)))
                        .clip(CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector        = Icons.Default.Add,
                        contentDescription = "Add Transaction",
                        tint               = Color.White,
                        modifier           = Modifier.size(26.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun AccountPickerPill(
    accounts: List<Account>,
    selectedAccountId: Long,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onAccountSelected: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val selected = accounts.find { it.id == selectedAccountId } ?: accounts.firstOrNull()
    val selectedAccent = selected?.let {
        CategoryColors.getOrElse(it.colorIndex) { CategoryColors.first() }
    } ?: MaterialTheme.colorScheme.primary

    val chevronAngle by animateFloatAsState(
        targetValue   = if (expanded) 0f else 180f,
        animationSpec = tween(220),
        label         = "chevron"
    )

    Column(
        modifier            = modifier.width(IntrinsicSize.Max),
        horizontalAlignment = Alignment.End
    ) {
        AnimatedVisibility(
            visible = expanded,
            enter   = fadeIn(tween(150)) + slideInVertically(tween(190)) { it / 2 },
            exit    = fadeOut(tween(120)) + slideOutVertically(tween(150)) { it / 2 }
        ) {
            ElevatedCard(
                shape     = RoundedCornerShape(16.dp),
                elevation = CardDefaults.elevatedCardElevation(defaultElevation = 8.dp),
                modifier  = Modifier.padding(bottom = 6.dp)
            ) {
                accounts.forEachIndexed { index, account ->
                    val accent     = CategoryColors.getOrElse(account.colorIndex) { CategoryColors.first() }
                    val isSelected = account.id == selectedAccountId

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onAccountSelected(account.id) }
                            .background(
                                if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                                else Color.Transparent
                            )
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment     = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(accent)
                        )
                        Text(
                            text     = account.name,
                            style    = MaterialTheme.typography.bodySmall.copy(
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                            ),
                            color    = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        if (isSelected) {
                            Icon(
                                imageVector        = Icons.Default.Check,
                                contentDescription = null,
                                modifier           = Modifier.size(14.dp),
                                tint               = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    if (index < accounts.lastIndex) {
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 10.dp))
                    }
                }
            }
        }

        Surface(
            onClick         = { onExpandedChange(!expanded) },
            shape           = CircleShape,
            border          = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            color           = MaterialTheme.colorScheme.surfaceContainerHigh,
            shadowElevation = 3.dp,
            tonalElevation  = 0.dp
        ) {
            Row(
                modifier              = Modifier.padding(start = 12.dp, end = 10.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment     = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(selectedAccent)
                )
                Text(
                    text  = selected?.name ?: "Account",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Icon(
                    imageVector        = Icons.Default.ArrowDropDown,
                    contentDescription = "Select account",
                    tint               = MaterialTheme.colorScheme.primary,
                    modifier           = Modifier
                        .size(16.dp)
                        .graphicsLayer { rotationZ = chevronAngle }
                )
            }
        }
    }
}
