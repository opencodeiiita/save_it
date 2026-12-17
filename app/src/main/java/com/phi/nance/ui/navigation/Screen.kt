package com.phi.nance.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Settings
import androidx.compose.ui.graphics.vector.ImageVector
import kotlinx.serialization.Serializable

@Serializable
sealed class Screen {
    @Serializable data object Boarding       : Screen()
    @Serializable data object Home           : Screen()
    @Serializable data object Transactions   : Screen()
    @Serializable data object Analytics      : Screen()
    @Serializable data object Calendar       : Screen()
    @Serializable data object Bills          : Screen()
    @Serializable data object Friends        : Screen()
    @Serializable data object Settings       : Screen()
    @Serializable data class  AddTransaction(val transactionId: Long = -1L) : Screen()
}

data class BottomNavItem(
    val screen: Screen,
    val label: String,
    val icon: ImageVector
)

val bottomNavItems = listOf(
    BottomNavItem(Screen.Home,         "Home",    Icons.Default.Home),
    BottomNavItem(Screen.Transactions, "Log",     Icons.Default.Receipt),
    BottomNavItem(Screen.Analytics,    "Stats",   Icons.Default.Analytics),
    BottomNavItem(Screen.Calendar,     "Calendar", Icons.Default.CalendarMonth),
    BottomNavItem(Screen.Bills,        "Bills",   Icons.Default.ReceiptLong),
    BottomNavItem(Screen.Friends,      "Friends", Icons.Default.People),
    BottomNavItem(Screen.Settings,     "Settings", Icons.Default.Settings),
)
