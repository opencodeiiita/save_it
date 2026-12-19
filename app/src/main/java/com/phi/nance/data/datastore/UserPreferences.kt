package com.phi.nance.data.datastore

data class UserPreferences(
    val currency: String        = "USD",
    val themeMode: ThemeMode    = ThemeMode.SYSTEM,
    val accentColor: AccentColor = AccentColor.VIOLET,
    val navHiddenMode: Boolean  = false,
    val dailyCap: Double        = 0.0,
    val yearlyCap: Double       = 0.0,
    val monthlyCap: Double      = 0.0,
    val onboardingComplete: Boolean = false
)

enum class ThemeMode(val label: String) {
    LIGHT("Light"),
    DARK("Dark"),
    SYSTEM("System Default")
}

enum class AccentColor(val label: String, val hex: Long) {
    VIOLET("Violet",   0xFF4617D4),
    TEAL("Teal",       0xFF00897B),
    CORAL("Coral",     0xFFE53935),
    AMBER("Amber",     0xFFF57C00),
    PURPLE("Purple",   0xFF8B1FA9),
    EMERALD("Emerald", 0xFF2E7D32)
}

val SUPPORTED_CURRENCIES = listOf(
    "USD", "EUR", "GBP", "INR", "JPY", "CAD", "AUD", "CHF", "CNY", "BRL"
)

fun currencySymbol(code: String): String = when (code.uppercase()) {
    "INR" -> "₹"
    "USD" -> "$"
    "EUR" -> "€"
    "GBP" -> "£"
    "JPY" -> "¥"
    "CAD" -> "CA$"
    "AUD" -> "A$"
    "CHF" -> "CHF"
    "CNY" -> "¥"
    "BRL" -> "R$"
    else  -> code
}
