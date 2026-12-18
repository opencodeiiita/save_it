package com.phi.nance.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

// ── Dark scheme: deep slate-navy + Phi-blue accents ───────────────────────────
private val DarkColorScheme = darkColorScheme(
    primary                = CarbonAccent,
    onPrimary              = Color(0xFF003258),
    primaryContainer       = LedgerNavyInset,
    onPrimaryContainer     = PhiBlueLight,
    secondary              = PhiBlueLight,
    onSecondary            = Color(0xFF003258),
    secondaryContainer     = SlateInsetDark,
    onSecondaryContainer   = PhiShimmer,
    tertiary               = PhiShimmer,
    onTertiary             = Color(0xFF00344A),
    tertiaryContainer      = Color(0xFF0A2840),
    onTertiaryContainer    = PhiBlueLight,
    error                  = ExpenseRedDark,
    onError                = Color(0xFF690005),
    errorContainer         = ExpenseRedBgDark,
    onErrorContainer       = ExpenseRedDark,
    background             = SlateBgDark,
    onBackground           = Color(0xFFF1F5F9),
    surface                = SlateCardDark,
    onSurface              = Color(0xFFF1F5F9),
    surfaceVariant         = SlateInsetDark,
    onSurfaceVariant       = Color(0xFF9FB0C7),
    outline                = SlateBorderDark,
    outlineVariant         = Color(0xFF1E2B42),
    surfaceContainerLowest = Color(0xFF070B14),
    surfaceContainerLow    = Color(0xFF0F172A),
    surfaceContainer       = SlateCardDark,
    surfaceContainerHigh   = SlateInsetDark,
    surfaceContainerHighest = CardBackground,
    inverseSurface         = Color(0xFFE2E8F0),
    inverseOnSurface       = SlateBgDark,
    inversePrimary         = LedgerCobalt,
    scrim                  = Color(0xFF000000)
)

// ── Light scheme: warm parchment + deep navy/cobalt craft ledger ──────────────
private val LightColorScheme = lightColorScheme(
    primary                = LedgerCobalt,
    onPrimary              = Color.White,
    primaryContainer       = Color(0xFFDBEAFE),
    onPrimaryContainer     = LedgerNavy,
    secondary              = LedgerNavy,
    onSecondary            = Color.White,
    secondaryContainer     = ParchmentInset,
    onSecondaryContainer   = LedgerNavy,
    tertiary               = Color(0xFF0277BD),
    onTertiary             = Color.White,
    background             = ParchmentBg,
    onBackground           = Color(0xFF0F172A),
    surface                = ParchmentCard,
    onSurface              = Color(0xFF0F172A),
    surfaceVariant         = ParchmentInset,
    onSurfaceVariant       = Color(0xFF475569),
    outline                = ParchmentBorder,
    outlineVariant         = Color(0xFFEAE4D9),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow    = ParchmentInset,
    surfaceContainer       = Color(0xFFEDE8DC),
    surfaceContainerHigh   = Color(0xFFE5DFD2),
    surfaceContainerHighest = Color(0xFFDCD5C6),
    error                  = ExpenseRed,
    onError                = Color.White,
    errorContainer         = ExpenseRedBg,
    onErrorContainer       = Color(0xFF7F1D1D),
    inverseSurface         = LedgerNavy,
    inverseOnSurface       = ParchmentBg,
    inversePrimary         = CarbonAccent
)

@Composable
fun PhiNanceTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    selectedFont: String = "default",
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else      -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography  = Typography,
        content     = content
    )
}