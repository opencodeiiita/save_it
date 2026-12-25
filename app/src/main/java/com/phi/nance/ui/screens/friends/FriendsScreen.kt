package com.phi.nance.ui.screens.friends

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.People
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumTopAppBar
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.phi.nance.domain.model.Friend
import com.phi.nance.ui.util.formatAmount
import com.phi.nance.ui.theme.ExpenseRedDark
import com.phi.nance.ui.theme.GradientEnd
import com.phi.nance.ui.theme.GradientMid
import com.phi.nance.ui.theme.GradientStart
import com.phi.nance.ui.theme.IncomeGreenDark
import org.koin.androidx.compose.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FriendsScreen(
    viewModel: FriendsViewModel = koinViewModel()
) {
    val uiState       by viewModel.uiState.collectAsStateWithLifecycle()
    val sheetState    = rememberModalBottomSheetState()
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()


    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar   = {
            MediumTopAppBar(
                title  = { Text("Friends & IOUs", fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.mediumTopAppBarColors(
                    containerColor         = MaterialTheme.colorScheme.background,
                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                ),
                scrollBehavior = scrollBehavior
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = viewModel::showAddSheet,
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("Add IOU") }
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        LazyColumn(
            modifier            = Modifier.fillMaxSize().padding(padding),
            contentPadding      = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Summary hero card
            item {
                FriendsSummaryCard(
                    owedToMe = uiState.totalOwedToMe,
                    iOwe     = uiState.totalIOwe
                )
            }

            if (uiState.friends.isEmpty()) {
                item {
                    Box(
                        modifier         = Modifier.fillMaxWidth().padding(top = 48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                Icons.Default.People,
                                contentDescription = null,
                                modifier = Modifier.size(64.dp),
                                tint     = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                            )
                            Spacer(Modifier.height(12.dp))
                            Text(
                                "No IOUs yet",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Tap + Add IOU to get started",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                            )
                        }
                    }
                }
            }

            val active = uiState.friends.filter { !it.settled }
            if (active.isNotEmpty()) {
                item {
                    Text(
                        "Active",
                        style      = MaterialTheme.typography.labelLarge,
                        color      = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
                items(active, key = { it.id }) { friend ->
                    FriendCard(friend = friend, onSettle = { viewModel.settle(friend) })
                }
            }

            val settled = uiState.friends.filter { it.settled }
            if (settled.isNotEmpty()) {
                item {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Settled",
                        style      = MaterialTheme.typography.labelLarge,
                        color      = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Bold
                    )
                }
                items(settled, key = { it.id }) { friend ->
                    FriendCard(friend = friend, onSettle = null)
                }
            }
        }
    }

    if (uiState.showAddSheet) {
        ModalBottomSheet(
            onDismissRequest = viewModel::hideAddSheet,
            sheetState       = sheetState,
            dragHandle       = { BottomSheetDefaults.DragHandle() }
        ) {
            AddFriendSheet(
                state    = uiState,
                onName   = viewModel::onNameChange,
                onAmount = viewModel::onAmountChange,
                onNote   = viewModel::onNoteChange,
                onDir    = viewModel::onDirectionChange,
                onSubmit = viewModel::submitFriend,
                onCancel = viewModel::hideAddSheet
            )
        }
    }
}

@Composable
private fun FriendsSummaryCard(owedToMe: Double, iOwe: Double) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.extraLarge)
            .background(
                Brush.linearGradient(listOf(GradientStart, GradientMid, GradientEnd))
            )
            .padding(24.dp)
    ) {
        Row(
            modifier              = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            SummaryPill(label = "Owed to me", amount = owedToMe, positive = true)
            SummaryPill(label = "I owe",      amount = iOwe,     positive = false)
        }
    }
}

@Composable
private fun SummaryPill(label: String, amount: Double, positive: Boolean) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = Color.White.copy(alpha = 0.7f)
        )
        Spacer(Modifier.height(4.dp))
        Text(
            formatAmount(amount),
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            // Use semantic dark-theme-safe tokens instead of hardcoded pastels
            color = if (positive) IncomeGreenDark else ExpenseRedDark
        )
    }
}

@Composable
private fun FriendCard(friend: Friend, onSettle: (() -> Unit)?) {
    val owes = friend.amountOwed > 0
    ElevatedCard(
        modifier  = Modifier.fillMaxWidth().animateContentSize(),
        shape     = MaterialTheme.shapes.large,
        colors    = CardDefaults.elevatedCardColors(
            containerColor = if (friend.settled)
                MaterialTheme.colorScheme.surfaceContainerLow
            else
                MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.elevatedCardElevation(
            defaultElevation = if (friend.settled) 0.dp else 1.dp
        )
    ) {
        Row(
            modifier          = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Avatar with tonal container
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(
                        when {
                            friend.settled -> MaterialTheme.colorScheme.surfaceContainerHigh
                            owes           -> MaterialTheme.colorScheme.primaryContainer
                            else           -> MaterialTheme.colorScheme.tertiaryContainer
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    friend.name.first().uppercaseChar().toString(),
                    style = MaterialTheme.typography.titleLarge,
                    color = when {
                        friend.settled -> MaterialTheme.colorScheme.onSurfaceVariant
                        owes           -> MaterialTheme.colorScheme.onPrimaryContainer
                        else           -> MaterialTheme.colorScheme.onTertiaryContainer
                    }
                )
            }

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    friend.name,
                    style      = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    when {
                        friend.settled -> "Settled"
                        owes           -> "Owes you"
                        else           -> "You owe"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (friend.note.isNotBlank()) {
                    Text(
                        friend.note,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                    )
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    formatAmount(Math.abs(friend.amountOwed)),
                    style      = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color      = when {
                        friend.settled -> MaterialTheme.colorScheme.onSurfaceVariant
                        owes           -> MaterialTheme.colorScheme.primary
                        else           -> MaterialTheme.colorScheme.error
                    }
                )
                if (onSettle != null) {
                    TextButton(
                        onClick        = onSettle,
                        modifier       = Modifier.height(28.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                    ) {
                        Icon(Icons.Default.Check, null, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Settle", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}

@Composable
private fun AddFriendSheet(
    state: FriendsUiState,
    onName: (String) -> Unit,
    onAmount: (String) -> Unit,
    onNote: (String) -> Unit,
    onDir: (Boolean) -> Unit,
    onSubmit: () -> Unit,
    onCancel: () -> Unit
) {
    Column(
        modifier            = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("New IOU", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)

        // Direction chips
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = state.addTheyOweMe,
                onClick  = { onDir(true) },
                label    = { Text("They owe me") }
            )
            FilterChip(
                selected = !state.addTheyOweMe,
                onClick  = { onDir(false) },
                label    = { Text("I owe them") }
            )
        }

        OutlinedTextField(
            value         = state.addName,
            onValueChange = onName,
            label         = { Text("Friend's name") },
            shape         = MaterialTheme.shapes.large,
            modifier      = Modifier.fillMaxWidth(),
            singleLine    = true,
            isError       = state.addError?.contains("Name") == true
        )

        OutlinedTextField(
            value           = state.addAmount,
            onValueChange   = onAmount,
            label           = { Text("Amount") },
            shape           = MaterialTheme.shapes.large,
            modifier        = Modifier.fillMaxWidth(),
            singleLine      = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            isError         = state.addError?.contains("amount") == true,
            supportingText  = state.addError?.let { { Text(it) } }
        )

        OutlinedTextField(
            value         = state.addNote,
            onValueChange = onNote,
            label         = { Text("Note (optional)") },
            shape         = MaterialTheme.shapes.large,
            modifier      = Modifier.fillMaxWidth(),
            singleLine    = true
        )

        Row(
            modifier              = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment     = Alignment.CenterVertically
        ) {
            TextButton(onClick = onCancel) { Text("Cancel") }
            Spacer(Modifier.width(8.dp))
            Button(onClick = onSubmit, shape = MaterialTheme.shapes.large) {
                Text("Save")
            }
        }

        Spacer(Modifier.height(16.dp))
    }
}
