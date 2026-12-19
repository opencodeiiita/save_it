package com.phi.nance.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import com.phi.nance.R

/** Patrick Hand, (c) 2012 Patrick Wagesreiter, SIL Open Font License 1.1. */
val HandwrittenFont = FontFamily(Font(R.font.patrick_hand))

/**
 * Colours of the "pocket ledger" dashboard: blue ink on notebook paper in light mode,
 * a blueprint in dark mode. Text colours are checked for contrast in LedgerColorsTest.
 */
@Immutable
data class LedgerColors(
    /** The page behind everything. */
    val paper: Color,
    /** Sheets lying on the page: the summary card and the quick-entry slip. */
    val sheet: Color,
    /** Printed horizontal rules. Decorative. */
    val rule: Color,
    /** The vertical margin line. Decorative. */
    val margin: Color,
    /** Main text and pen strokes. */
    val ink: Color,
    val inkMuted: Color,
    /** Brand blue, for actions and the current selection. */
    val accent: Color,
    val onAccent: Color,
    /** Highlighter wash behind selected or tagged things. */
    val highlight: Color,
    val income: Color,
    val warning: Color,
    val danger: Color,
    val onDanger: Color
)

val NotebookColors = LedgerColors(
    paper     = Color(0xFFFBFAF4),
    sheet     = Color(0xFFFFFFFF),
    rule      = Color(0xFFD6E4F5),
    margin    = Color(0xFFF0B3B3),
    ink       = Color(0xFF14295C),
    inkMuted  = Color(0xFF4F5F84),
    accent    = PhiBlueDeep,
    onAccent  = Color.White,
    highlight = Color(0xFFD3E7FC),
    income    = Color(0xFF14704A),
    warning   = Color(0xFF8F5200),
    danger    = Color(0xFFB3261E),
    onDanger  = Color.White
)

val BlueprintColors = LedgerColors(
    paper     = Color(0xFF0A1A33),
    sheet     = Color(0xFF10264A),
    rule      = Color(0xFF17305A),
    margin    = Color(0xFF35588F),
    ink       = Color(0xFFE6F0FF),
    inkMuted  = Color(0xFFA9BEDD),
    accent    = PhiBlueLight,
    onAccent  = Color(0xFF0A1A33),
    highlight = Color(0xFF214A80),
    income    = IncomeGreenDark,
    warning   = Color(0xFFFFCC80),
    danger    = ExpenseRedDark,
    onDanger  = Color(0xFF5C0A05)
)

private val LocalLedgerColors = staticCompositionLocalOf { NotebookColors }

object Ledger {
    val colors: LedgerColors
        @Composable get() = LocalLedgerColors.current
}

/**
 * Applies the ledger look to [content] only, so other screens keep the app theme.
 * Material components (sheets, dialogs, chips) inside it pick up matching colours.
 */
@Composable
fun LedgerTheme(content: @Composable () -> Unit) {
    val base = MaterialTheme.colorScheme
    // Follow the theme the user picked in Settings, not only the system one.
    val colors = if (base.background.luminance() < 0.5f) BlueprintColors else NotebookColors

    CompositionLocalProvider(LocalLedgerColors provides colors) {
        MaterialTheme(
            colorScheme = base.withLedger(colors),
            typography  = MaterialTheme.typography,
            content     = content
        )
    }
}

private fun ColorScheme.withLedger(c: LedgerColors) = copy(
    primary                 = c.accent,
    onPrimary               = c.onAccent,
    primaryContainer        = c.highlight,
    onPrimaryContainer      = c.ink,
    secondaryContainer      = c.highlight,
    onSecondaryContainer    = c.ink,
    background              = c.paper,
    onBackground            = c.ink,
    surface                 = c.sheet,
    onSurface               = c.ink,
    onSurfaceVariant        = c.inkMuted,
    surfaceContainerLow     = c.sheet,
    surfaceContainer        = c.sheet,
    surfaceContainerHigh    = c.sheet,
    surfaceContainerHighest = c.highlight,
    outline                 = c.inkMuted,
    outlineVariant          = c.inkMuted.copy(alpha = 0.5f),
    error                   = c.danger,
    onError                 = c.onDanger,
    inverseSurface          = c.ink,
    inverseOnSurface        = c.paper
)
