package com.phi.nance.ui.screens.calendar

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.phi.nance.ui.theme.PhiTeal
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.phi.nance.R
import com.phi.nance.domain.model.RecurringBill
import com.phi.nance.domain.model.Transaction
import com.phi.nance.domain.model.TransactionType
import com.phi.nance.ui.components.CalendarView
import com.phi.nance.ui.components.DayDetailView
import com.phi.nance.ui.components.SummaryCard
import com.phi.nance.ui.theme.PhiBlue
import com.phi.nance.ui.theme.PhiBlueAccent
import com.phi.nance.ui.theme.PhiShimmer
import org.koin.androidx.compose.koinViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarScreen(
    onNavigateBack: () -> Unit = {},
    viewModel: CalendarViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle(initialValue = CalendarUiState())
    var showDayDetail by remember { mutableStateOf(false) }
    var detailDate by remember { mutableStateOf(uiState.selectedDate) }
    
    val screenAlpha = remember { Animatable(0f) }
    LaunchedEffect(Unit) { screenAlpha.animateTo(1f, tween(350)) }
    
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .graphicsLayer { alpha = screenAlpha.value }
    ) {
        // Ambient Liquid Glass orbs
        Box(
            modifier = Modifier
                .size(260.dp)
                .align(Alignment.TopStart)
                .background(Brush.radialGradient(listOf(PhiBlue.copy(alpha = 0.25f), Color.Transparent)))
        )
        Box(
            modifier = Modifier
                .size(240.dp)
                .align(Alignment.BottomEnd)
                .background(Brush.radialGradient(listOf(PhiTeal.copy(alpha = 0.20f), Color.Transparent)))
        )

        Column(modifier = Modifier.fillMaxSize()) {
            // Top App Bar
            TopAppBar(
                title = {
                    Text(
                        if (showDayDetail) SimpleDateFormat("EEE, d MMM yyyy", Locale.getDefault()).format(Date(detailDate))
                        else "Calendar",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                    )
                },
                navigationIcon = {
                    IconButton(onClick = {
                        if (showDayDetail) showDayDetail = false else onNavigateBack()
                    }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent
                )
            )
            
            // Calendar content
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp)
            ) {
                if (showDayDetail) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        TextButton(onClick = { showDayDetail = false }) {
                            Text("← Back to Month")
                        }
                        DayDetailView(
                            date = detailDate,
                            transactions = uiState.transactions,
                            bills = uiState.bills,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                } else {
                    CalendarView(
                        selectedDate = uiState.selectedDate,
                        onDateClick = { date ->
                            detailDate = date
                            showDayDetail = true
                        },
                        onMonthChange = { newDate ->
                            viewModel.selectDate(newDate)
                        },
                        transactions = uiState.transactions,
                        bills = uiState.bills,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }
}