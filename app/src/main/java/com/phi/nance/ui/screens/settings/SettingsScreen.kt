package com.phi.nance.ui.screens.settings

import android.content.Intent
import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.phi.nance.data.datastore.AccentColor
import com.phi.nance.data.datastore.SUPPORTED_CURRENCIES
import com.phi.nance.data.datastore.ThemeMode
import com.phi.nance.domain.model.AmountInput
import com.phi.nance.domain.model.errorOrNull
import org.koin.androidx.compose.koinViewModel

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(viewModel: SettingsViewModel = koinViewModel()) {
    val uiState       by viewModel.uiState.collectAsStateWithLifecycle()
    val prefs         = uiState.preferences
    val context       = LocalContext.current
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val screenAlpha   = remember { Animatable(0f) }
    LaunchedEffect(Unit) { screenAlpha.animateTo(1f, tween(350)) }

    Scaffold(
        modifier = Modifier
            .nestedScroll(scrollBehavior.nestedScrollConnection)
            .graphicsLayer { alpha = screenAlpha.value },
        topBar   = {
            LargeTopAppBar(
                title  = { Text("Settings", fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.largeTopAppBarColors(
                    containerColor         = MaterialTheme.colorScheme.background,
                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                ),
                scrollBehavior = scrollBehavior
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        LazyColumn(
            modifier            = Modifier.fillMaxSize().padding(innerPadding),
            contentPadding      = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Currency
            item {
                SettingsSection(title = "Currency") {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement   = Arrangement.spacedBy(8.dp)
                    ) {
                        SUPPORTED_CURRENCIES.forEach { currency ->
                            FilterChip(
                                selected = prefs.currency == currency,
                                onClick  = { viewModel.updateCurrency(currency) },
                                label    = { Text(currency) }
                            )
                        }
                    }
                }
            }

            // Theme — each mode as a ListItem row inside the card
            item {
                SettingsSection(title = "Theme") {
                    ThemeMode.entries.forEach { mode ->
                        ListItem(
                            headlineContent = { Text(mode.label, style = MaterialTheme.typography.bodyLarge) },
                            leadingContent  = {
                                RadioButton(
                                    selected = prefs.themeMode == mode,
                                    onClick  = { viewModel.updateThemeMode(mode) }
                                )
                            },
                            modifier = Modifier.clickable { viewModel.updateThemeMode(mode) },
                            colors   = ListItemDefaults.colors(containerColor = Color.Transparent)
                        )
                    }
                }
            }

            // Accent color swatches
            item {
                SettingsSection(title = "Accent Color") {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        AccentColor.entries.forEach { accent ->
                            val selected = prefs.accentColor == accent
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(Color(accent.hex))
                                    .then(
                                        if (selected)
                                            Modifier.border(3.dp, MaterialTheme.colorScheme.outline, CircleShape)
                                        else
                                            Modifier
                                    )
                                    .clickable { viewModel.updateAccentColor(accent) }
                            )
                        }
                    }
                }
            }

            // Navigation behavior — toggle as a ListItem
            item {
                SettingsSection(title = "Navigation") {
                    ListItem(
                        headlineContent    = { Text("Hidden nav mode") },
                        supportingContent  = {
                            Text(
                                "Nav hides by default; long-press anywhere to show it for 3 s",
                                style = MaterialTheme.typography.bodySmall
                            )
                        },
                        trailingContent    = {
                            Switch(
                                checked         = prefs.navHiddenMode,
                                onCheckedChange = viewModel::updateNavHiddenMode
                            )
                        },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent)
                    )
                }
            }

            // Spending caps
            item {
                SettingsSection(title = "Spending Caps") {
                    Text(
                        "Set to 0 to disable. A warning appears at 90% of the cap.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))
                    CapField(
                        label   = "Daily cap (${prefs.currency})",
                        current = prefs.dailyCap,
                        onSave  = viewModel::updateDailyCap
                    )
                    Spacer(Modifier.height(8.dp))
                    CapField(
                        label   = "Yearly cap (${prefs.currency})",
                        current = prefs.yearlyCap,
                        onSave  = viewModel::updateYearlyCap
                    )
                    Spacer(Modifier.height(8.dp))
                    CapField(
                        label   = "Monthly cap (${prefs.currency})",
                        current = prefs.monthlyCap,
                        onSave  = viewModel::updateMonthlyCap
                    )
                }
            }

            // Notification listener
            item {
                SettingsSection(title = "Expense Detection") {
                    ListItem(
                        headlineContent   = { Text("Notification access") },
                        supportingContent = {
                            Text(
                                "Grant access to auto-detect expenses from banking apps.",
                                style = MaterialTheme.typography.bodySmall
                            )
                        },
                        trailingContent   = {
                            TextButton(
                                onClick = {
                                    context.startActivity(
                                        Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
                                    )
                                }
                            ) { Text("Open") }
                        },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent)
                    )
                }
            }

            item {
                Spacer(Modifier.height(8.dp))
                Text(
                    "Save.it v1.0",
                    style    = MaterialTheme.typography.labelSmall,
                    color    = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            item { Spacer(Modifier.height(80.dp)) }
        }
    }
}

@Composable
private fun CapField(label: String, current: Double, onSave: (Double) -> Unit) {
    var text by remember(current) {
        mutableStateOf(if (current == 0.0) "" else current.toLong().toString())
    }
    val result = AmountInput.parseOptional(text)
    val error  = result.errorOrNull()
    OutlinedTextField(
        value           = text,
        onValueChange   = { text = it },
        label           = { Text(label) },
        shape           = MaterialTheme.shapes.large,
        modifier        = Modifier.fillMaxWidth(),
        singleLine      = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        isError         = error != null,
        supportingText  = error?.let { msg -> { Text(msg) } },
        trailingIcon    = {
            TextButton(
                onClick        = { (result as? AmountInput.Result.Valid)?.let { onSave(it.amount) } },
                enabled        = error == null,
                contentPadding = PaddingValues(horizontal = 12.dp)
            ) { Text("Save") }
        }
    )
}

/**
 * Settings group card — uses ElevatedCard with surfaceContainerLow for proper
 * MD3 tonal elevation instead of a raw clipped Box with alpha-tweaked surfaceVariant.
 */
@Composable
private fun SettingsSection(title: String, content: @Composable () -> Unit) {
    ElevatedCard(
        modifier  = Modifier.fillMaxWidth(),
        shape     = MaterialTheme.shapes.extraLarge,
        colors    = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier            = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                title,
                style      = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color      = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.height(4.dp))
            content()
        }
    }
}
