package com.phi.nance

import android.graphics.Color
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.phi.nance.data.datastore.ThemeMode
import com.phi.nance.domain.usecase.ProcessRecurringTransactionsUseCase
import com.phi.nance.ui.navigation.NavGraph
import com.phi.nance.ui.screens.settings.SettingsViewModel
import com.phi.nance.ui.theme.PhiNanceTheme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.koin.android.ext.android.inject
import org.koin.androidx.compose.koinViewModel

class MainActivity : ComponentActivity() {

    private val processRecurringTransactions: ProcessRecurringTransactionsUseCase by inject()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val settingsViewModel: SettingsViewModel = koinViewModel()
            val uiState by settingsViewModel.uiState.collectAsStateWithLifecycle()
            val isDark = when (uiState.themeMode) {
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
            }
            // Match the status bar icons to the theme chosen in Settings, not only the system one
            LaunchedEffect(isDark) {
                val barStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { isDark }
                enableEdgeToEdge(statusBarStyle = barStyle, navigationBarStyle = barStyle)
            }
            PhiNanceTheme(darkTheme = isDark) {
                NavGraph()
            }
        }
    }

    override fun onStart() {
        super.onStart()
        // Run recurring generation on every foreground entry; the Room transaction is idempotent,
        // so failures can safely be retried on the next launch without creating duplicates.
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                processRecurringTransactions()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Failed to process recurring transactions; will retry on next launch", e)
            }
        }
    }

    private companion object {
        const val TAG = "MainActivity"
    }
}
