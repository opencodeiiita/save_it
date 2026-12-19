package com.phi.nance.ui.theme

import androidx.compose.ui.graphics.Color

// ════════════════════════════════════════════════════════════════════════════
//  BRAND PALETTE — Phi Blue family with depth
// ════════════════════════════════════════════════════════════════════════════

// Primary brand blue
val PhiBlue50   = Color(0xFFEFF6FF)
val PhiBlue100  = Color(0xFFDBEAFE)
val PhiBlue200  = Color(0xFFBFDBFE)
val PhiBlue300  = Color(0xFF93C5FD)
val PhiBlue400  = Color(0xFF60A5FA)
val PhiBlue500  = Color(0xFF3B82F6)   // Primary
val PhiBlue600  = Color(0xFF2563EB)
val PhiBlue700  = Color(0xFF1D4ED8)
val PhiBlue800  = Color(0xFF1E40AF)
val PhiBlue900  = Color(0xFF1E3A8A)
val PhiBlue950  = Color(0xFF172554)

// Accent teal (for success, positive actions)
val PhiTeal50   = Color(0xFFF0FDFA)
val PhiTeal100  = Color(0xFFCCFBF1)
val PhiTeal200  = Color(0xFF99F6E4)
val PhiTeal300  = Color(0xFF5EEAD4)
val PhiTeal400  = Color(0xFF2DD4BF)
val PhiTeal500  = Color(0xFF14B8A6)   // Accent
val PhiTeal600  = Color(0xFF0D9488)
val PhiTeal700  = Color(0xFF0F766E)
val PhiTeal800  = Color(0xFF115E59)
val PhiTeal900  = Color(0xFF134E4A)

// Warm amber (for warnings, savings potential)
val PhiAmber50   = Color(0xFFFFFBE6)
val PhiAmber100  = Color(0xFFFEF3C7)
val PhiAmber200  = Color(0xFFFDE68A)
val PhiAmber300  = Color(0xFFFCD34D)
val PhiAmber400  = Color(0xFFFBBF24)
val PhiAmber500  = Color(0xFFF59E0B)   // Warning/amber
val PhiAmber600  = Color(0xFFD97706)
val PhiAmber700  = Color(0xFFB45309)
val PhiAmber800  = Color(0xFF92400E)
val PhiAmber900  = Color(0xFF78350F)

// Coral/red (for expenses, critical)
val PhiCoral50   = Color(0xFFFEF2F2)
val PhiCoral100  = Color(0xFFFEE2E2)
val PhiCoral200  = Color(0xFFFCBDC1)
val PhiCoral300  = Color(0xFFFCA5A5)
val PhiCoral400  = Color(0xFFF87171)
val PhiCoral500  = Color(0xFFEF4444)   // Error/expense
val PhiCoral600  = Color(0xFFDC2626)
val PhiCoral700  = Color(0xFFB91C1C)
val PhiCoral800  = Color(0xFF991B1B)
val PhiCoral900  = Color(0xFF7F1D1D)

// Neutral slate (for text, surfaces)
val PhiSlate50   = Color(0xFFF8FAFC)
val PhiSlate100  = Color(0xFFF1F5F9)
val PhiSlate200  = Color(0xFFE2E8F0)
val PhiSlate300  = Color(0xFFCBD5E1)
val PhiSlate400  = Color(0xFF94A3B8)
val PhiSlate500  = Color(0xFF64748B)
val PhiSlate600  = Color(0xFF475569)
val PhiSlate700  = Color(0xFF334155)
val PhiSlate800  = Color(0xFF1E293B)
val PhiSlate900  = Color(0xFF0F172A)
val PhiSlate950  = Color(0xFF020617)

// ═════════════════════════════════════════════════════════════════════════════
//  SEMANTIC ALIASES — used throughout the app
// ════════════════════════════════════════════════════════════════════════════

// Primary brand
val PhiBlue        = PhiBlue500
val PhiBlueLight   = PhiBlue300
val PhiBlueAccent  = PhiBlue600
val PhiBlueDeep    = PhiBlue700
val PhiBlueContainer = PhiBlue100
val PhiBlueSurface = PhiBlue50

// Accent
val PhiTeal        = PhiTeal500
val PhiTealLight   = PhiTeal300
val PhiTealAccent  = PhiTeal600
val PhiTealContainer = PhiTeal100

// Warning/Savings
val PhiAmber       = PhiAmber500
val PhiAmberLight  = PhiAmber300
val PhiAmberAccent = PhiAmber600
val PhiAmberContainer = PhiAmber100

// Error/Expense
val PhiCoral       = PhiCoral500
val PhiCoralLight  = PhiCoral300
val PhiCoralAccent = PhiCoral600
val PhiCoralContainer = PhiCoral100

// Neutrals
val PhiSlate       = PhiSlate500
val PhiSlateLight  = PhiSlate300
val PhiSlateDark   = PhiSlate700

// Shimmer/Highlight
val PhiShimmer     = PhiBlue200

// Legacy aliases (for backward compatibility)
val DeepBlack       = PhiSlate950
val CardBlack       = PhiSlate900
val CardBackground  = PhiSlate800
val CarbonAccent    = PhiBlue400
val IncomeGreen     = PhiTeal600
val ExpenseRed      = PhiCoral600
val IncomeGreenDark = PhiTeal300
val ExpenseRedDark  = PhiCoral300

val GradientStart   = PhiBlue400
val GradientMid     = PhiBlue600
val GradientEnd     = PhiBlue800

val CategoryColors = listOf(
    PhiBlue500,     // 0 - primary
    PhiTeal500,     // 1 - teal
    PhiCoral500,    // 2 - coral
    PhiAmber500,    // 3 - amber
    Color(0xFF8B5CF6), // 4 - violet
    PhiTeal600,     // 5 - teal dark
    PhiBlue700,     // 6 - blue dark
    Color(0xFF78716C), // 7 - stone
)