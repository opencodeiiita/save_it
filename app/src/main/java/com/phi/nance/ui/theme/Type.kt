package com.phi.nance.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// ════════════════════════════════════════════════════════════════════════════
//  FONT FAMILIES — System fonts with fallbacks
// ════════════════════════════════════════════════════════════════════════════

val PhiFontRegular = FontFamily.Default
val PhiFontDisplay = FontFamily.Default
val PhiFontMono = FontFamily.Monospace

// ════════════════════════════════════════════════════════════════════════════
//  TYPOGRAPHY SCALE — Harmonious, readable, expressive
// ════════════════════════════════════════════════════════════════════════════

val Typography = Typography(
    // Display — Hero headlines, splash screens
    displayLarge = TextStyle(
        fontFamily   = PhiFontDisplay,
        fontWeight   = FontWeight.Bold,
        fontSize     = 57.sp,
        lineHeight   = 64.sp,
        letterSpacing = (-0.25).sp
    ),
    displayMedium = TextStyle(
        fontFamily   = PhiFontDisplay,
        fontWeight   = FontWeight.Bold,
        fontSize     = 45.sp,
        lineHeight   = 52.sp,
        letterSpacing = 0.sp
    ),
    displaySmall = TextStyle(
        fontFamily   = PhiFontDisplay,
        fontWeight   = FontWeight.Bold,
        fontSize     = 36.sp,
        lineHeight   = 44.sp,
        letterSpacing = 0.sp
    ),
    
    // Headline — Screen titles, section headers
    headlineLarge = TextStyle(
        fontFamily   = PhiFontDisplay,
        fontWeight   = FontWeight.Bold,
        fontSize     = 32.sp,
        lineHeight   = 40.sp,
        letterSpacing = 0.sp
    ),
    headlineMedium = TextStyle(
        fontFamily   = PhiFontDisplay,
        fontWeight   = FontWeight.Bold,
        fontSize     = 28.sp,
        lineHeight   = 36.sp,
        letterSpacing = 0.sp
    ),
    headlineSmall = TextStyle(
        fontFamily   = PhiFontDisplay,
        fontWeight   = FontWeight.Bold,
        fontSize     = 24.sp,
        lineHeight   = 32.sp,
        letterSpacing = 0.sp
    ),
    
    // Title — Card titles, component headers
    titleLarge = TextStyle(
        fontFamily   = PhiFontRegular,
        fontWeight   = FontWeight.Medium,
        fontSize     = 22.sp,
        lineHeight   = 28.sp,
        letterSpacing = 0.sp
    ),
    titleMedium = TextStyle(
        fontFamily   = PhiFontRegular,
        fontWeight   = FontWeight.Medium,
        fontSize     = 16.sp,
        lineHeight   = 24.sp,
        letterSpacing = 0.15.sp
    ),
    titleSmall = TextStyle(
        fontFamily   = PhiFontRegular,
        fontWeight   = FontWeight.Medium,
        fontSize     = 14.sp,
        lineHeight   = 20.sp,
        letterSpacing = 0.1.sp
    ),
    
    // Label — Buttons, chips, tabs
    labelLarge = TextStyle(
        fontFamily   = PhiFontRegular,
        fontWeight   = FontWeight.Medium,
        fontSize     = 14.sp,
        lineHeight   = 20.sp,
        letterSpacing = 0.1.sp
    ),
    labelMedium = TextStyle(
        fontFamily   = PhiFontRegular,
        fontWeight   = FontWeight.Medium,
        fontSize     = 12.sp,
        lineHeight   = 16.sp,
        letterSpacing = 0.5.sp
    ),
    labelSmall = TextStyle(
        fontFamily   = PhiFontRegular,
        fontWeight   = FontWeight.Medium,
        fontSize     = 11.sp,
        lineHeight   = 16.sp,
        letterSpacing = 0.5.sp
    ),
    
    // Body — Content, descriptions
    bodyLarge = TextStyle(
        fontFamily   = PhiFontRegular,
        fontWeight   = FontWeight.Normal,
        fontSize     = 16.sp,
        lineHeight   = 24.sp,
        letterSpacing = 0.5.sp
    ),
    bodyMedium = TextStyle(
        fontFamily   = PhiFontRegular,
        fontWeight   = FontWeight.Normal,
        fontSize     = 14.sp,
        lineHeight   = 20.sp,
        letterSpacing = 0.25.sp
    ),
    bodySmall = TextStyle(
        fontFamily   = PhiFontRegular,
        fontWeight   = FontWeight.Normal,
        fontSize     = 12.sp,
        lineHeight   = 16.sp,
        letterSpacing = 0.4.sp
    )
)

// ════════════════════════════════════════════════════════════════════════════
//  CUSTOM NUMERIC STYLES — For financial data display
// ════════════════════════════════════════════════════════════════════════════

val numericLarge = TextStyle(
    fontFamily   = PhiFontMono,
    fontWeight   = FontWeight.Bold,
    fontSize     = 48.sp,
    lineHeight   = 56.sp,
    letterSpacing = (-1.0).sp
)

val numericMedium = TextStyle(
    fontFamily   = PhiFontMono,
    fontWeight   = FontWeight.Medium,
    fontSize     = 32.sp,
    lineHeight   = 40.sp,
    letterSpacing = (-0.5).sp
)

val numericSmall = TextStyle(
    fontFamily   = PhiFontMono,
    fontWeight   = FontWeight.Medium,
    fontSize     = 18.sp,
    lineHeight   = 24.sp,
    letterSpacing = 0.sp
)

val numericMicro = TextStyle(
    fontFamily   = PhiFontMono,
    fontWeight   = FontWeight.Normal,
    fontSize     = 14.sp,
    lineHeight   = 20.sp,
    letterSpacing = 0.5.sp
)