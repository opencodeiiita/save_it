package com.phi.nance.ui.components

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.phi.nance.domain.model.Account
import com.phi.nance.ui.theme.CategoryColors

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

    // Lifted here so AnimatedVisibility stays open while the dropdown is shown
    // even after tapping the pill collapses the keyboard.
    var dropdownExpanded by remember { mutableStateOf(false) }

    val borderColor = when {
        error != null -> MaterialTheme.colorScheme.error
        hasText       -> MaterialTheme.colorScheme.primary
        else          -> MaterialTheme.colorScheme.outlineVariant
    }

    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
        AnimatedVisibility(
            visible  = (isImeVisible || hasText || dropdownExpanded) && accounts.isNotEmpty(),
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

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                .border(1.dp, borderColor, CircleShape)
                .padding(start = 18.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BasicTextField(
                value         = value,
                onValueChange = onValueChange,
                singleLine    = true,
                modifier      = Modifier.weight(1f).heightIn(min = 48.dp).semantics {
                    contentDescription = "Quick entry, description and amount"
                },
                textStyle     = MaterialTheme.typography.bodyLarge.copy(
                    color = MaterialTheme.colorScheme.onSurface
                ),
                cursorBrush   = SolidColor(MaterialTheme.colorScheme.primary),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    keyboardType = KeyboardType.Text,
                    imeAction    = ImeAction.Send
                ),
                keyboardActions = KeyboardActions(onSend = { if (canSubmit) onSubmit() }),
                decorationBox  = { innerTextField ->
                    Box(contentAlignment = Alignment.CenterStart) {
                        if (value.isEmpty()) {
                            Text(
                                "e.g. Coffee 120",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        innerTextField()
                    }
                }
            )

            Spacer(Modifier.width(8.dp))

            if (hasText) {
                IconButton(
                    onClick = onSubmit,
                    enabled = canSubmit,
                    modifier = Modifier.background(MaterialTheme.colorScheme.primary, CircleShape)
                ) {
                    Icon(
                        Icons.Default.Check,
                        contentDescription = if (isSaving) "Saving transaction" else "Save quick entry",
                        tint = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }
        }

        if (error != null) {
            Text(
                text     = error,
                style    = MaterialTheme.typography.labelSmall,
                color    = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(start = 20.dp, top = 4.dp)
                    .semantics { liveRegion = LiveRegionMode.Polite }
            )
        }
        }  // closes Column

        AnimatedVisibility(
            visible = !isImeVisible && onAddTransaction != null,
            enter   = fadeIn(tween(200)) + expandHorizontally(tween(220)),
            exit    = fadeOut(tween(150)) + shrinkHorizontally(tween(170))
        ) {
            IconButton(
                onClick  = { onAddTransaction?.invoke() },
                modifier = Modifier
                    .padding(start = 10.dp)
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(Brush.horizontalGradient(listOf(Color(0xFF1556BB), Color(0xFF0C418F))))
            ) {
                Icon(
                    imageVector        = Icons.Default.Add,
                    contentDescription = "Open transaction form",
                    tint               = Color.White
                )
            }
        }
    }  // closes Row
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

    // 180f = ▲ (closed, list will appear above) → 0f = ▼ (open)
    val chevronAngle by animateFloatAsState(
        targetValue   = if (expanded) 0f else 180f,
        animationSpec = tween(220),
        label         = "chevron"
    )

    Column(
        modifier            = modifier.width(IntrinsicSize.Max),
        horizontalAlignment = Alignment.End
    ) {
        // Dropdown card — above the pill, in-tree so it survives keyboard dismissal
        AnimatedVisibility(
            visible = expanded,
            enter   = fadeIn(tween(150)) + slideInVertically(tween(190)) { it / 2 },
            exit    = fadeOut(tween(120)) + slideOutVertically(tween(150)) { it / 2 }
        ) {
            ElevatedCard(
                modifier  = Modifier.heightIn(max = 168.dp).verticalScroll(rememberScrollState()),
                shape     = RoundedCornerShape(16.dp),
                elevation = CardDefaults.elevatedCardElevation(defaultElevation = 8.dp),
            ) {
                accounts.forEachIndexed { index, account ->
                    val accent     = CategoryColors.getOrElse(account.colorIndex) { CategoryColors.first() }
                    val isSelected = account.id == selected?.id

                    Row(
                        modifier = Modifier
                            .fillMaxWidth().heightIn(min = 48.dp)
                            .selectable(selected = isSelected) { onAccountSelected(account.id) }
                            .background(
                                if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                                else Color.Transparent
                            )
                            .padding(horizontal = 16.dp, vertical = 13.dp),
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
                            style    = MaterialTheme.typography.bodySmall,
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

        // Pill button — toggles the card
        Surface(
            onClick         = { onExpandedChange(!expanded) },
            shape           = CircleShape,
            border          = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            color           = MaterialTheme.colorScheme.surfaceContainerHigh,
            shadowElevation = 2.dp,
            tonalElevation  = 0.dp
        ) {
            Row(
                modifier              = Modifier.padding(start = 16.dp, end = 12.dp, top = 10.dp, bottom = 10.dp),
                verticalAlignment     = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text  = selected?.name ?: "Account",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Icon(
                    imageVector        = Icons.Default.ArrowDropDown,
                    contentDescription = null,
                    tint               = MaterialTheme.colorScheme.primary,
                    modifier           = Modifier
                        .size(14.dp)
                        .graphicsLayer { rotationZ = chevronAngle }
                )
            }
        }
    }
}
