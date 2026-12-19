package com.phi.nance.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.phi.nance.domain.model.Account
import com.phi.nance.domain.model.Category
import com.phi.nance.domain.model.Transaction
import com.phi.nance.domain.model.TransactionType
import com.phi.nance.ui.components.ledger.sketchCard
import com.phi.nance.ui.screens.home.formatSignedMoney
import com.phi.nance.ui.screens.home.signedAmount
import com.phi.nance.ui.theme.Ledger

private const val INCOME_TAG = "income"

/**
 * One-line entry such as "Coffee 120 #food". While typing it shows what will be saved and
 * offers the tags, so the syntax does not have to be remembered.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuickEntryBar(
    value: String,
    onValueChange: (String) -> Unit,
    onSubmit: () -> Unit,
    currency: String,
    onAddTransaction: () -> Unit,
    modifier: Modifier = Modifier,
    preview: Transaction? = null,
    error: String? = null,
    isSaving: Boolean = false,
    accounts: List<Account> = emptyList(),
    selectedAccountId: Long = 0L,
    onAccountSelected: (Long) -> Unit = {}
) {
    val colors  = Ledger.colors
    val hasText = value.isNotBlank()
    var accountMenuOpen by remember { mutableStateOf(false) }
    // Opening the menu can hide the keyboard, so it must not hide the helpers with it
    val showHelpers = WindowInsets.isImeVisible || accountMenuOpen || hasText

    Column(modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
        AnimatedVisibility(visible = showHelpers) {
            Column {
                EntryStatus(preview, error, currency)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TagRow(
                        onTag    = { tag -> onValueChange(withTag(value, tag)) },
                        modifier = Modifier.weight(1f)
                    )
                    if (accounts.isNotEmpty()) {
                        AccountMenu(
                            accounts          = accounts,
                            selectedAccountId = selectedAccountId,
                            expanded          = accountMenuOpen,
                            onExpandedChange  = { accountMenuOpen = it },
                            onAccountSelected = onAccountSelected
                        )
                    }
                }
            }
        }

        Row(
            verticalAlignment     = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            EntryField(
                value         = value,
                onValueChange = onValueChange,
                onSubmit      = onSubmit,
                isError       = error != null,
                modifier      = Modifier.weight(1f)
            )
            // One button: send what is typed, or open the full form when nothing is
            if (hasText) {
                SquareButton(Icons.AutoMirrored.Filled.ArrowForward, "Save entry", onSubmit, enabled = !isSaving)
            } else {
                SquareButton(Icons.Default.Add, "Add transaction with details", onAddTransaction)
            }
        }
    }
}

@Composable
private fun EntryField(
    value: String,
    onValueChange: (String) -> Unit,
    onSubmit: () -> Unit,
    isError: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = Ledger.colors
    val style  = MaterialTheme.typography.bodyLarge

    // [value] comes back a moment after it is typed. Until then the field keeps its own text, or
    // fast typing would lose letters. Other changes (a tag, clearing) move the cursor to the end.
    var field by remember { mutableStateOf(TextFieldValue(value)) }
    var awaiting by remember { mutableStateOf<String?>(null) }
    if (value == awaiting) awaiting = null
    if (awaiting == null && field.text != value) field = TextFieldValue(value, TextRange(value.length))

    BasicTextField(
        value           = field,
        onValueChange   = {
            if (it.text != field.text) awaiting = it.text
            field = it
            onValueChange(it.text)
        },
        singleLine      = true,
        textStyle       = style.copy(color = colors.ink),
        cursorBrush     = SolidColor(colors.accent),
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Sentences,
            keyboardType   = KeyboardType.Text,
            imeAction      = ImeAction.Send
        ),
        keyboardActions = KeyboardActions(onSend = { onSubmit() }),
        modifier        = modifier.semantics { contentDescription = "Quick entry" },
        decorationBox   = { innerTextField ->
            Box(
                modifier = Modifier
                    .heightIn(min = 56.dp)
                    .sketchCard(
                        fill   = colors.sheet,
                        stroke = if (isError) colors.danger else colors.ink,
                        corner = 16.dp,
                        seed   = 31
                    )
                    .padding(horizontal = 18.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                if (value.isEmpty()) {
                    Text("Coffee 120 #food", style = style, color = colors.inkMuted)
                }
                innerTextField()
            }
        }
    )
}

@Composable
private fun SquareButton(icon: ImageVector, label: String, onClick: () -> Unit, enabled: Boolean = true) {
    val colors = Ledger.colors
    Box(
        modifier = Modifier
            .size(56.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (enabled) colors.accent else colors.inkMuted)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = label, tint = colors.onAccent)
    }
}

/** The error if there is one, otherwise how the text will be saved. */
@Composable
private fun EntryStatus(preview: Transaction?, error: String?, currency: String) {
    val text = when {
        error != null   -> error
        preview != null -> listOf(
            formatSignedMoney(preview.signedAmount, currency),
            preview.title,
            if (preview.type == TransactionType.INCOME) "Income" else Category.fromSlug(preview.category).label
        ).joinToString(" · ")
        else            -> "Type a name and an amount"
    }
    Text(
        text     = text,
        style    = MaterialTheme.typography.bodyMedium,
        color    = if (error != null) Ledger.colors.danger else Ledger.colors.ink,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp)
            .semantics { if (error != null) liveRegion = LiveRegionMode.Polite }
    )
}

@Composable
private fun TagRow(onTag: (String) -> Unit, modifier: Modifier = Modifier) {
    val colors = Ledger.colors
    val tags   = remember { Category.all.map { it.name.lowercase() } + INCOME_TAG }
    LazyRow(modifier, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        items(tags) { tag ->
            Box(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clickable(role = Role.Button, onClick = { onTag(tag) }),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text     = "#$tag",
                    style    = MaterialTheme.typography.bodyMedium,
                    color    = colors.ink,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(colors.highlight)
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }
    }
}

/** Puts [tag] at the end of [text], replacing a tag that is already there. */
internal fun withTag(text: String, tag: String): String {
    val words = text.split(" ").filter { it.isNotBlank() && !it.startsWith("#") }
    return (words + "#$tag").joinToString(" ")
}

@Composable
private fun AccountMenu(
    accounts: List<Account>,
    selectedAccountId: Long,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onAccountSelected: (Long) -> Unit
) {
    val colors   = Ledger.colors
    val selected = accounts.find { it.id == selectedAccountId } ?: accounts.first()

    Box(Modifier.padding(start = 8.dp)) {
        Row(
            modifier = Modifier
                .heightIn(min = 48.dp)
                .clickable(role = Role.DropdownList, onClickLabel = "Choose account") { onExpandedChange(true) }
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text  = selected.name,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.accent,
                maxLines = 1
            )
            Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = colors.accent)
        }
        DropdownMenu(
            expanded         = expanded,
            onDismissRequest = { onExpandedChange(false) },
            containerColor   = colors.sheet
        ) {
            accounts.forEach { account ->
                DropdownMenuItem(
                    text         = { Text(account.name) },
                    trailingIcon = if (account.id == selected.id) {
                        { Icon(Icons.Default.Check, contentDescription = "Selected") }
                    } else {
                        null
                    },
                    onClick = {
                        onAccountSelected(account.id)
                        onExpandedChange(false)
                    }
                )
            }
        }
    }
}
