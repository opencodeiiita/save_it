package com.phi.nance.ui.theme

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.RoundedCornerShape

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// ════════════════════════════════════════════════════════════════════════════
//  LIQUID GLASS DESIGN SYSTEM — Premium glass morphism with liquid physics
// ═══════════════════════════════════════════════════════════════════════════

/**
 * Glass elevation levels for layered depth
 */
object GlassElevation {
    val level0 = 0.dp        // Base surface
    val level1 = 2.dp        // Subtle glass card
    val level2 = 6.dp        // Raised glass
    val level3 = 12.dp       // Floating glass sheet
    val level4 = 20.dp       // Modal glass
    val level5 = 32.dp       // Hero glass element
}

/**
 * Glass blur intensities
 */
object GlassBlur {
    val subtle = 8.dp        // Barely visible blur
    val standard = 16.dp     // Standard glass blur
    val strong = 24.dp       // Heavy frosted glass
    val intense = 40.dp      // Almost opaque frosted
}

/**
 * Glass border intensities
 */
object GlassBorder {
    val hairline = 0.5.dp    // Barely visible
    val thin = 1.dp          // Subtle edge
    val standard = 1.5.dp    // Standard glass edge
    val thick = 2.dp         // Prominent edge
}

/**
 * Glass opacity levels for backgrounds
 */
object GlassOpacity {
    val subtle = 0.06f       // 6% - whisper
    val light = 0.10f        // 10% - veil
    val standard = 0.15f     // 15% - frosted
    val medium = 0.20f       // 20% - glass
    val strong = 0.30f       // 30% - heavy glass
    val intense = 0.45f      // 45% - near solid
}

/**
 * Liquid glass surface specification
 */
data class LiquidGlassSpec(
    val elevation: Dp = GlassElevation.level2,
    val blur: Dp = GlassBlur.standard,
    val borderWidth: Dp = GlassBorder.standard,
    val backgroundOpacity: Float = GlassOpacity.standard,
    val borderOpacity: Float = 0.18f,
    val cornerRadius: Dp = 16.dp,
    val shimmerEnabled: Boolean = true,
    val refractionEnabled: Boolean = true,
    val tintColor: Color = Color.Unspecified
)

/**
 * Predefined glass styles for consistent usage
 */
object LiquidGlassStyles {
    // Ultra-subtle background glass
    val whisper = LiquidGlassSpec(
        elevation = GlassElevation.level0,
        blur = GlassBlur.subtle,
        borderWidth = GlassBorder.hairline,
        backgroundOpacity = GlassOpacity.subtle,
        borderOpacity = 0.08f,
        shimmerEnabled = false,
        refractionEnabled = false,
    )

    // Standard glass card
    val card = LiquidGlassSpec(
        elevation = GlassElevation.level1,
        blur = GlassBlur.standard,
        borderWidth = GlassBorder.thin,
        backgroundOpacity = GlassOpacity.light,
        borderOpacity = 0.12f,
        cornerRadius = 16.dp,
    )

    // Elevated glass card with shimmer
    val elevated = LiquidGlassSpec(
        elevation = GlassElevation.level2,
        blur = GlassBlur.standard,
        borderWidth = GlassBorder.standard,
        backgroundOpacity = GlassOpacity.standard,
        borderOpacity = 0.18f,
        cornerRadius = 24.dp,
    )

    // Floating glass sheet (bottom sheets, modals)
    val sheet = LiquidGlassSpec(
        elevation = GlassElevation.level3,
        blur = GlassBlur.strong,
        borderWidth = GlassBorder.standard,
        backgroundOpacity = GlassOpacity.medium,
        borderOpacity = 0.22f,
        cornerRadius = 32.dp,
    )

    // Modal glass overlay
    val modal = LiquidGlassSpec(
        elevation = GlassElevation.level4,
        blur = GlassBlur.intense,
        borderWidth = GlassBorder.thick,
        backgroundOpacity = GlassOpacity.strong,
        borderOpacity = 0.28f,
        cornerRadius = 32.dp,
    )

    // Hero glass element (balance card, featured content)
    val hero = LiquidGlassSpec(
        elevation = GlassElevation.level5,
        blur = GlassBlur.strong,
        borderWidth = GlassBorder.thick,
        backgroundOpacity = GlassOpacity.intense,
        borderOpacity = 0.35f,
        cornerRadius = 32.dp,
    )

    // Navigation bar glass
    val navigation = LiquidGlassSpec(
        elevation = GlassElevation.level3,
        blur = GlassBlur.strong,
        borderWidth = GlassBorder.thin,
        backgroundOpacity = 0.24f,
        borderOpacity = 0.28f,
        cornerRadius = 32.dp,
        shimmerEnabled = false,
    )

    // FAB glass
    val fab = LiquidGlassSpec(
        elevation = GlassElevation.level2,
        blur = GlassBlur.standard,
        borderWidth = GlassBorder.thin,
        backgroundOpacity = GlassOpacity.standard,
        borderOpacity = 0.2f,
        cornerRadius = 999.dp,
    )

    // Pill/chip glass
    val pill = LiquidGlassSpec(
        elevation = GlassElevation.level1,
        blur = GlassBlur.subtle,
        borderWidth = GlassBorder.hairline,
        backgroundOpacity = GlassOpacity.light,
        borderOpacity = 0.1f,
        cornerRadius = 999.dp,
        shimmerEnabled = false,
    )
}

/**
 * Liquid glass card with shimmer and refraction
 */
@Composable
fun LiquidGlassCard(
    modifier: Modifier = Modifier,
    spec: LiquidGlassSpec = LiquidGlassStyles.elevated,
    tintColor: Color = Color.Unspecified,
    onClick: (() -> Unit)? = null,
    content: @Composable (Modifier) -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.97f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "glass_press_scale"
    )

    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
    val hasCustomTint = tintColor != Color.Unspecified || spec.tintColor != Color.Unspecified
    val glassSurfaceColor = when {
        tintColor != Color.Unspecified -> tintColor
        spec.tintColor != Color.Unspecified -> spec.tintColor
        isLight -> Color(0xFFF0F6FF)
        else -> Color(0xFF1E293B)
    }
    val topAlpha = when {
        isLight && hasCustomTint -> (spec.backgroundOpacity * 1.45f).coerceIn(0.16f, 0.42f)
        isLight -> 0.72f
        hasCustomTint -> (spec.backgroundOpacity * 1.35f).coerceIn(0.18f, 0.55f)
        else -> 0.54f
    }
    val bottomAlpha = when {
        isLight && hasCustomTint -> (spec.backgroundOpacity * 0.90f).coerceIn(0.08f, 0.28f)
        isLight -> 0.46f
        hasCustomTint -> (spec.backgroundOpacity * 0.85f).coerceIn(0.10f, 0.38f)
        else -> 0.32f
    }

    val shape = RoundedCornerShape(spec.cornerRadius)
    val clickableModifier = if (onClick != null) {
        modifier
            .clip(shape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
    } else {
        modifier
    }

    Box(
        modifier = clickableModifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
    ) {
        // Frosted liquid glass backdrop with diagonal refraction tint
        Box(
            modifier = Modifier
                .matchParentSize()
                .clip(shape)
                .background(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            if (isLight && !hasCustomTint) Color.White.copy(alpha = 0.82f)
                            else glassSurfaceColor.copy(alpha = topAlpha),
                            glassSurfaceColor.copy(alpha = bottomAlpha)
                        )
                    )
                )
        ) {
            if (spec.shimmerEnabled) {
                val infiniteTransition = rememberInfiniteTransition(label = "glass_shimmer")
                val shimmerProgress by infiniteTransition.animateFloat(
                    initialValue = 0f,
                    targetValue = 1f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(durationMillis = 4800, easing = LinearEasing),
                        repeatMode = RepeatMode.Restart
                    ),
                    label = "shimmer_progress"
                )
                ShimmerOverlay(
                    modifier = Modifier
                        .matchParentSize()
                        .clip(shape),
                    progress = shimmerProgress,
                    color = if (isLight) Color.White.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.12f)
                )
            }
        }

        // Specular refraction border (strong top-left glass rim + cool bottom-right tint)
        val borderWidth = if (spec.borderWidth > 0.dp) spec.borderWidth else 1.dp
        val borderStart = if (isLight) Color.White.copy(alpha = 0.95f)
                          else Color.White.copy(alpha = 0.38f)
        val borderMid = if (isLight) PhiBlue.copy(alpha = 0.22f)
                        else Color.White.copy(alpha = 0.14f)
        val borderEnd = if (isLight) PhiTeal.copy(alpha = 0.26f)
                        else PhiBlue.copy(alpha = 0.24f)
        Box(
            modifier = Modifier
                .matchParentSize()
                .clip(shape)
                .border(
                    width = borderWidth,
                    brush = Brush.linearGradient(colors = listOf(borderStart, borderMid, borderEnd)),
                    shape = shape
                )
        )

        // Content wraps its own natural size instead of forcing fillMaxSize()
        Box(
            modifier = Modifier.clip(shape)
        ) {
            content(Modifier.padding(Spacing.md))
        }
    }
}

/**
 * Shimmer overlay for liquid glass effect
 */
@Composable
fun ShimmerOverlay(
    modifier: Modifier = Modifier,
    progress: Float = 0f,
    color: Color = Color.White.copy(alpha = 0.08f),
) {
    Canvas(
        modifier = modifier,
        onDraw = {
            val width = size.width
            val height = size.height
            val shimmerWidth = width * 0.4f
            val startX = -shimmerWidth + progress * (width + shimmerWidth * 2)

            val brush = Brush.linearGradient(
                colors = listOf(
                    Color.Transparent,
                    color,
                    Color.Transparent
                ),
                start = Offset(startX, 0f),
                end = Offset(startX + shimmerWidth, height)
            )

            drawRect(
                brush = brush,
                topLeft = Offset(0f, 0f),
                size = Size(width, height)
            )
        }
    )
}

/**
 * Liquid glass navigation bar
 */
@Composable
fun LiquidGlassNavigationBar(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(80.dp)
            .padding(bottom = Spacing.md)
    ) {
        LiquidGlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .padding(horizontal = Spacing.md),
            spec = LiquidGlassStyles.navigation,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = Spacing.lg),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                content()
            }
        }
    }
}

/**
 * Liquid glass FAB with morphing capability
 */
@Composable
fun LiquidGlassFab(
    modifier: Modifier = Modifier,
    spec: LiquidGlassSpec = LiquidGlassStyles.fab,
    icon: @Composable () -> Unit,
    label: String? = null,
    expanded: Boolean = false,
    onClick: () -> Unit,
) {
    val scale = remember { mutableStateOf(1f) }

    Box(
        modifier = modifier
            .size(if (expanded) 160.dp else 56.dp)
            .graphicsLayer {
                scaleX = scale.value
                scaleY = scale.value
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                onClick = {
                    scale.value = 0.9f
                    onClick()
                    scale.value = 1f
                }
            )
    ) {
        LiquidGlassCard(
            modifier = Modifier.fillMaxSize(),
            spec = spec,
            content = { contentModifier ->
                if (expanded && label != null) {
                    Row(
                        modifier = contentModifier
                            .fillMaxSize()
                            .padding(horizontal = Spacing.lg),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .graphicsLayer { rotationZ = if (expanded) 45f else 0f }
                        ) {
                            icon()
                        }
                        Spacer(Modifier.width(Spacing.sm))
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                } else {
                    Box(
                        modifier = contentModifier
                            .fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        icon()
                    }
                }
            }
        )
    }
}

/**
 * Liquid glass pill/chip
 */
@Composable
fun LiquidGlassPill(
    modifier: Modifier = Modifier,
    spec: LiquidGlassSpec = LiquidGlassStyles.pill,
    text: String,
    icon: (@Composable () -> Unit)? = null,
    selected: Boolean = false,
    onClick: () -> Unit,
) {
    Box(
        modifier = modifier
            .height(40.dp)
            .padding(horizontal = Spacing.md)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                onClick = onClick
            )
    ) {
        LiquidGlassCard(
            modifier = Modifier.fillMaxSize(),
            spec = spec.copy(
                backgroundOpacity = if (selected) GlassOpacity.medium else spec.backgroundOpacity,
                borderOpacity = if (selected) 0.3f else spec.borderOpacity,
            ),
            tintColor = if (selected) MaterialTheme.colorScheme.primary else Color.Unspecified,
            content = { contentModifier ->
                Row(
                    modifier = contentModifier
                        .fillMaxSize()
                        .padding(horizontal = Spacing.md),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    icon?.invoke()
                    if (icon != null) Spacer(Modifier.width(Spacing.xs))
                    Text(
                        text = text,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        )
    }
}

/**
 * Liquid glass bottom sheet
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun LiquidGlassBottomSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    spec: LiquidGlassSpec = LiquidGlassStyles.sheet,
    sheetContent: @Composable () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        containerColor = Color.Transparent,
        content = {
            LiquidGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Spacing.md, vertical = Spacing.lg)
                    .navigationBarsPadding(),
                spec = spec,
                content = { contentModifier ->
                    Column(modifier = contentModifier) {
                        sheetContent()
                    }
                }
            )
        }
    )
}

/**
 * Liquid glass modal dialog
 */
@Composable
fun LiquidGlassModal(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    spec: LiquidGlassSpec = LiquidGlassStyles.modal,
    title: String? = null,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.5f))
            .clickable { onDismiss() }
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(Spacing.lg)
                .wrapContentSize(Alignment.Center)
        ) {
            LiquidGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 200.dp, max = 600.dp),
                spec = spec,
                content = { contentModifier ->
                    Column(
                        modifier = contentModifier
                            .fillMaxSize()
                            .padding(Spacing.lg),
                        verticalArrangement = Arrangement.spacedBy(Spacing.md)
                    ) {
                        title?.let {
                            Text(
                                text = it,
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        content()
                    }
                }
            )
        }
    }
}

/**
 * Liquid glass progress ring
 */
@Composable
fun LiquidGlassProgressRing(
    modifier: Modifier = Modifier,
    progress: Float, // 0f to 1f
    spec: LiquidGlassSpec = LiquidGlassStyles.hero.copy(cornerRadius = 999.dp),
    trackColor: Color = Color.White.copy(alpha = 0.15f),
    progressColor: Color = MaterialTheme.colorScheme.primary,
    strokeWidth: Dp = 8.dp,
    content: @Composable () -> Unit = {},
) {
    Box(
        modifier = modifier
            .aspectRatio(1f)
    ) {
        LiquidGlassCard(
            modifier = Modifier.fillMaxSize(),
            spec = spec,
            content = { contentModifier ->
                Canvas(modifier = contentModifier.fillMaxSize()) {
                    val stroke = strokeWidth.toPx()
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val radius = (size.width - stroke) / 2f
                    val progressSweep: Float = 360f * progress.coerceIn(0f, 1f)

                    // Track
                    drawCircle(
                        color = trackColor,
                        center = center,
                        radius = radius,
                        style = Stroke(stroke, cap = StrokeCap.Round)
                    )

                    // Progress
                    drawArc(
                        color = progressColor,
                        startAngle = -90f,
                        sweepAngle = progressSweep,
                        useCenter = false,
                        style = Stroke(stroke, cap = StrokeCap.Round)
                    )
                }

                Box(
                    modifier = contentModifier
                        .fillMaxSize()
                        .padding(Spacing.lg),
                    contentAlignment = Alignment.Center
                ) {
                    content()
                }
            }
        )
    }
}

/**
 * Liquid glass slider for savings projection
 */
@Composable
fun LiquidGlassSlider(
    modifier: Modifier = Modifier,
    value: Float,
    onValueChange: (Float) -> Unit,
    spec: LiquidGlassSpec = LiquidGlassStyles.card,
    thumbColor: Color = MaterialTheme.colorScheme.primary,
    trackColor: Color = Color.White.copy(alpha = 0.15f),
    activeTrackColor: Color = MaterialTheme.colorScheme.primary,
    min: Float = 0f,
    max: Float = 1f,
    steps: Int = 0,
    label: @Composable (() -> Unit)? = null,
) {
    val sliderPosition = remember { mutableStateOf(value) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
    ) {
        LiquidGlassCard(
            modifier = Modifier.fillMaxSize(),
            spec = spec,
            content = { contentModifier ->
                Column(
                    modifier = contentModifier
                        .fillMaxWidth()
                        .padding(horizontal = Spacing.lg, vertical = Spacing.md)
                ) {
                    Slider(
                        modifier = Modifier.fillMaxWidth(),
                        value = sliderPosition.value,
                        onValueChange = { newValue ->
                            sliderPosition.value = newValue
                            onValueChange(newValue)
                        },
                        valueRange = min..max,
                        steps = steps,
                        colors = SliderDefaults.colors(
                            thumbColor = thumbColor,
                            activeTrackColor = activeTrackColor,
                            inactiveTrackColor = trackColor
                        ),
                    )

                    label?.let {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center
                        ) {
                            it()
                        }
                    }
                }
            }
        )
    }
}

/**
 * Liquid glass toggle switch
 */
@Composable
fun LiquidGlassToggle(
    modifier: Modifier = Modifier,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    spec: LiquidGlassSpec = LiquidGlassStyles.pill,
    enabled: Boolean = true,
    label: String? = null,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .clickable(
                enabled = enabled,
                onClick = { onCheckedChange(!checked) }
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = Spacing.md),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            label?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                )
            }

            Box(
                modifier = Modifier
                    .width(52.dp)
                    .height(28.dp)
            ) {
                LiquidGlassCard(
                    modifier = Modifier.fillMaxSize(),
                    spec = spec.copy(
                        backgroundOpacity = if (checked) GlassOpacity.medium else GlassOpacity.light,
                        borderOpacity = if (checked) 0.3f else 0.1f,
                    ),
                    tintColor = if (checked) MaterialTheme.colorScheme.primary else Color.Unspecified,
                    content = { contentModifier ->
                        Box(
                            modifier = contentModifier
                                .fillMaxSize()
                                .padding(horizontal = 2.dp),
                            contentAlignment = if (checked) Alignment.CenterEnd else Alignment.CenterStart
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                            ) {
                                LiquidGlassCard(
                                    modifier = Modifier.fillMaxSize(),
                                    spec = LiquidGlassStyles.fab.copy(cornerRadius = 999.dp),
                                    content = { it.fillMaxSize() }
                                )
                            }
                        }
                    }
                )
            }
        }
    }
}