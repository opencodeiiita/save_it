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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.filled.ArrowForward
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.phi.nance.domain.model.Account
import com.phi.nance.ui.theme.CarbonAccent
import com.phi.nance.ui.theme.CardBlack
import com.phi.nance.ui.theme.CategoryColors
import androidx.compose.ui.graphics.luminance
import com.phi.nance.ui.theme.PhiBlue
import com.phi.nance.ui.theme.PhiTeal
import com.phi.nance.ui.theme.ShimmerOverlay

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuickEntryBar(
    value: String,
    onValueChange: (String) -> Unit,
    onSubmit: () -> Unit,
    modifier: Modifier = Modifier,
    error: String? = null,
    accounts: List<Account> = emptyList(),
    selectedAccountId: Long = 0L,
    onAccountSelected: (Long) -> Unit = {},
    onAddTransaction: (() -> Unit)? = null
) {
    val hasText = value.isNotBlank()
    val isImeVisible = WindowInsets.isImeVisible

    // Lifted here so AnimatedVisibility stays open while the dropdown is shown
    // even after tapping the pill collapses the keyboard.
    var dropdownExpanded by remember { mutableStateOf(false) }

    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
    val glassPillBrush = if (isLight) {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.78f),
                Color(0xFFEFF6FF).copy(alpha = 0.52f)
            )
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                Color(0xFF1E293B).copy(alpha = 0.58f),
                Color(0xFF0F172A).copy(alpha = 0.36f)
            )
        )
    }
    val glassBorderBrush = when {
        error != null -> Brush.linearGradient(listOf(MaterialTheme.colorScheme.error, MaterialTheme.colorScheme.error))
        hasText       -> Brush.linearGradient(listOf(CarbonAccent, PhiTeal))
        isLight       -> Brush.linearGradient(listOf(Color.White.copy(alpha = 0.95f), PhiBlue.copy(alpha = 0.28f)))
        else          -> Brush.linearGradient(listOf(Color.White.copy(alpha = 0.42f), PhiBlue.copy(alpha = 0.22f)))
    }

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

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .clip(CircleShape)
                .background(glassPillBrush)
                .border(1.2.dp, glassBorderBrush, CircleShape)
        ) {
            ShimmerOverlay(
                modifier = Modifier.matchParentSize().clip(CircleShape),
                progress = 0.35f,
                color = if (isLight) Color.White.copy(alpha = 0.35f) else Color.White.copy(alpha = 0.08f)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .padding(start = 24.dp, end = 8.dp),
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
                cursorBrush   = SolidColor(CarbonAccent),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    keyboardType = KeyboardType.Text,
                    imeAction    = ImeAction.Send
                ),
                keyboardActions = KeyboardActions(onSend = { onSubmit() }),
                decorationBox  = { innerTextField ->
                    if (value.isEmpty()) {
                        Text(
                            "Coffee 120 #food",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(0.6f)
                        )
                    }
                    innerTextField()
                }
            )

            Spacer(Modifier.width(8.dp))

            IconButton(
                onClick  = onSubmit,
                enabled  = hasText,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(
                        if (hasText) Brush.horizontalGradient(listOf(PhiBlue, CarbonAccent))
                        else Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
                    )
            ) {
                Icon(
                    Icons.Default.ArrowForward,
                    contentDescription = "Add",
                    tint = if (hasText) Color.White
                    else  MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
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
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                PhiBlue.copy(alpha = 0.85f),
                                CarbonAccent.copy(alpha = 0.72f)
                            )
                        )
                    )
                    .border(
                        width = 1.2.dp,
                        brush = Brush.linearGradient(
                            colors = listOf(Color.White.copy(alpha = 0.70f), Color.White.copy(alpha = 0.18f))
                        ),
                        shape = CircleShape
                    )
            ) {
                Icon(
                    imageVector        = Icons.Default.Add,
                    contentDescription = "Add Transaction",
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

    // width(IntrinsicSize.Min) triggers a two-pass measurement:
    // Compose first queries each child's minimum intrinsic width (their natural content
    // width), takes the maximum, and uses that as the column's exact width. Children
    // measured with that exact width can no longer silently expand to screen width.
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
                shape     = RoundedCornerShape(16.dp),
                elevation = CardDefaults.elevatedCardElevation(defaultElevation = 8.dp),
            ) {
                accounts.forEachIndexed { index, account ->
                    val accent     = CategoryColors.getOrElse(account.colorIndex) { CategoryColors.first() }
                    val isSelected = account.id == selectedAccountId

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()  // fills the IntrinsicSize.Min width, not screen width
                            .clickable { onAccountSelected(account.id) }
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
            color           = MaterialTheme.colorScheme.surfaceContainerLow,
            shadowElevation = 0.dp,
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
