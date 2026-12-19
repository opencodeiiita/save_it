package com.phi.nance.ui.theme

import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// ════════════════════════════════════════════════════════════════════════════
//  SPACING SYSTEM — 4dp base unit, harmonious scale
// ════════════════════════════════════════════════════════════════════════════

object Spacing {
    val xs = 4.dp    // 1× — tight gaps, icon padding
    val sm = 8.dp    // 2× — component internal padding
    val md = 16.dp   // 4× — standard screen padding, card gaps
    val lg = 24.dp   // 6× — section gaps, card groups
    val xl = 32.dp   // 8× — major section separation
    val xxl = 48.dp  // 12× — hero sections, bottom sheet peaks
    
    // Semantic aliases
    val screenHorizontal = md
    val screenVertical = lg
    val cardPadding = md
    val cardGap = sm
    val sectionGap = lg
    val componentGap = sm
    val inlineGap = xs
}

// ════════════════════════════════════════════════════════════════════════════
//  SHAPE SYSTEM — rounded corners with personality
// ════════════════════════════════════════════════════════════════════════════

object Shapes {
    val pill = RoundedCornerShape(999.dp)       // pills, chips, FAB
    val small = RoundedCornerShape(8.dp)        // buttons, chips, small cards
    val medium = RoundedCornerShape(16.dp)      // standard cards, sheets
    val large = RoundedCornerShape(24.dp)       // hero cards, bottom sheets
    val xl = RoundedCornerShape(32.dp)          // modal sheets, hero elements
    val circle = CircleShape                    // avatars, FAB, badges
    
    // Semantic aliases
    val chip = pill
    val button = small
    val card = medium
    val heroCard = large
    val bottomSheet = xl
    val modal = xl
}

// ════════════════════════════════════════════════════════════════════════════
//  ELEVATION SYSTEM — layered depth with purpose
// ═══════════════════════════════════════════════════════════════════════════

object Elevation {
    val level0 = 0.dp        // background, flat surfaces
    val level1 = 1.dp        // cards at rest
    val level2 = 4.dp        // raised cards, hovered
    val level3 = 8.dp        // bottom sheets, dropdowns
    val level4 = 16.dp       // modals, FAB pressed
    val level5 = 24.dp       // toasts, critical overlays
    
    // Semantic
    val cardRest = level1
    val cardHover = level2
    val bottomSheet = level3
    val modal = level4
    val fab = level2
    val fabPressed = level4
}

// ════════════════════════════════════════════════════════════════════════════
//  MOTION SYSTEM — meaningful, consistent, performant
// ════════════════════════════════════════════════════════════════════════════

object Motion {
    // Durations
    val instant = 50      // micro-interactions, ripple
    val fast = 150        // button press, chip select
    val standard = 250    // standard transitions
    val medium = 350      // screen transitions, sheet expand
    val slow = 500        // hero animations, onboarding
    
    // Easings
    val easeOut = Easing { input -> input * input }
    val easeIn = Easing { input -> 1f - (1f - input) * (1f - input) }
    val easeInOut = Easing { input -> if (input < 0.5f) 2 * input * input else 1f - (-2 * input + 2) * (-2 * input + 2) / 2 }
    val easeOutExpo = Easing { input -> if (input == 1f) 1f else 1f - Math.pow(2.0, -10.0 * input.toDouble()).toFloat() }
    val easeOutBack = Easing { input -> 1f + (input - 1f) * (input - 1f) * (1.70158f + 1f) + (input - 1f) * (input - 1f) * (input - 1f) * 1.70158f }
    
    // Spring configs (using explicit values instead of constants)
    val springGentle = spring<Float>(dampingRatio = 0.9f, stiffness = 100f)
    val springPlayful = spring<Float>(dampingRatio = 0.75f, stiffness = 200f)
    val springBouncy = spring<Float>(dampingRatio = 0.5f, stiffness = 1500f)  // Approximate MediumBouncy
    val springSnappy = spring<Float>(dampingRatio = 0.85f, stiffness = 400f)
    
    // Pre-built specs
    val tapSpec = tween<Float>(fast, easing = easeOut)
    val pressSpec = tween<Float>(instant)
    val fadeSpec = tween<Float>(standard, easing = easeInOut)
    val slideUpSpec = tween<Float>(medium, easing = easeOutExpo)
    val slideDownSpec = tween<Float>(medium, easing = easeIn)
    val scaleSpec = tween<Float>(fast, easing = easeOutBack)
    val staggerDelay = 50  // ms between staggered items
}

// ════════════════════════════════════════════════════════════════════════════
//  SEMANTIC COLORS — meaningful, accessible, themable
// ════════════════════════════════════════════════════════════════════════════

object SemanticColors {
    // Status colors (work in both themes)
    val success = Color(0xFF10B981)      // emerald-500
    val successContainer = Color(0xFFD1FAE5) // emerald-100
    val onSuccess = Color(0xFF064E3B)    // emerald-900
    
    val warning = Color(0xFFF59E0B)      // amber-500
    val warningContainer = Color(0xFFFEF3C7) // amber-100
    val onWarning = Color(0xFF78350F)    // amber-900
    
    val error = Color(0xFFEF4444)        // red-500
    val errorContainer = Color(0xFFFEE2E2)  // red-100
    val onError = Color(0xFF7F1D1D)      // red-900
    
    val info = Color(0xFF3B82F6)         // blue-500
    val infoContainer = Color(0xFFDBEAFE)   // blue-100
    val onInfo = Color(0xFF1E3A5F)       // blue-900
    
    // Income/Expense (transaction specific)
    val income = Color(0xFF10B981)       // emerald-500
    val incomeContainer = Color(0xFFD1FAE5)
    val onIncome = Color(0xFF064E3B)
    
    val expense = Color(0xFFEF4444)      // red-500
    val expenseContainer = Color(0xFFFEE2E2)
    val onExpense = Color(0xFF7F1D1D)
    
    // Classification colors
    val useful = Color(0xFF10B981)       // green
    val neutral = Color(0xFF3B82F6)      // blue
    val nonUseful = Color(0xFFF59E0B)    // amber
}

// ════════════════════════════════════════════════════════════════════════════
//  BREAKPOINTS — responsive layouts
// ════════════════════════════════════════════════════════════════════════════

object Breakpoints {
    val compact = 600.dp    // phones
    val medium = 840.dp     // large phones / small tablets
    val expanded = 1200.dp  // tablets
}

// ═══════════════════════════════════════════════════════════════════════════
//  Z-INDEX — layering hierarchy
// ═══════════════════════════════════════════════════════════════════════════

object ZIndex {
    val background = 0
    val content = 10
    val card = 20
    val stickyHeader = 50
    val fab = 100
    val bottomSheet = 200
    val modal = 300
    val toast = 400
    val dropdown = 500
    val tooltip = 600
}