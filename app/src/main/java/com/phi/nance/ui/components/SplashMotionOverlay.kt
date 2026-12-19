package com.phi.nance.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseInOutCubic
import androidx.compose.animation.core.EaseOutBack
import androidx.compose.animation.core.EaseOutQuart
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.phi.nance.ui.theme.PhiBlue
import com.phi.nance.ui.theme.PhiTeal
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * 3D motion-graphic launch animation with perspective card/coin flip,
 * orbiting glass rings, and smooth wordmark reveal.
 */
@Composable
fun SplashMotionOverlay(
    visible: Boolean,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val rotY = remember { Animatable(-180f) }
    val rotX = remember { Animatable(28f) }
    val scale = remember { Animatable(0.55f) }
    val ringSweep = remember { Animatable(0f) }
    val textAlpha = remember { Animatable(0f) }
    val textOffsetY = remember { Animatable(24f) }

    LaunchedEffect(Unit) {
        launch {
            rotY.animateTo(0f, tween(1300, easing = FastOutSlowInEasing))
        }
        launch {
            rotX.animateTo(0f, tween(1300, easing = EaseOutQuart))
        }
        launch {
            scale.animateTo(1f, tween(1150, easing = EaseOutBack))
        }
        launch {
            ringSweep.animateTo(360f, tween(1500, easing = EaseInOutCubic))
        }
        delay(2400)
        onFinished()
    }

    AnimatedVisibility(
        visible = visible,
        exit = fadeOut(tween(380)) + scaleOut(targetScale = 1.08f, animationSpec = tween(380)),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
            contentAlignment = Alignment.Center
        ) {
            // Ambient glow orbs
            Box(
                modifier = Modifier
                    .size(320.dp)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(PhiBlue.copy(alpha = 0.28f), Color.Transparent)
                        )
                    )
            )
            Box(
                modifier = Modifier
                    .size(220.dp)
                    .graphicsLayer { translationX = 70f; translationY = -70f }
                    .background(
                        Brush.radialGradient(
                            colors = listOf(PhiTeal.copy(alpha = 0.22f), Color.Transparent)
                        )
                    )
            )

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                // 3D perspective rotating glass emblem
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(144.dp)
                ) {
                    // Orbiting 3D ring
                    Canvas(
                        modifier = Modifier
                            .size(144.dp)
                            .graphicsLayer {
                                cameraDistance = 12f * density
                                rotationX = rotX.value * 1.4f
                                rotationY = -rotY.value * 0.6f
                            }
                    ) {
                        drawArc(
                            brush = Brush.sweepGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    PhiBlue,
                                    PhiTeal,
                                    Color.White.copy(alpha = 0.9f),
                                    Color.Transparent
                                )
                            ),
                            startAngle = -90f + ringSweep.value * 0.5f,
                            sweepAngle = ringSweep.value * 0.85f,
                            useCenter = false,
                            style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }

                    // 3D Flipping Liquid Glass Card/Coin
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(96.dp)
                            .graphicsLayer {
                                cameraDistance = 14f * density
                                rotationY = rotY.value
                                rotationX = rotX.value
                                scaleX = scale.value
                                scaleY = scale.value
                            }
                            .clip(RoundedCornerShape(28.dp))
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        Color(0xFF1D4ED8),
                                        PhiBlue,
                                        PhiTeal
                                    ),
                                    start = Offset.Zero,
                                    end = Offset.Infinite
                                )
                            )
                            .border(
                                width = 1.5.dp,
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        Color.White.copy(alpha = 0.75f),
                                        Color.White.copy(alpha = 0.15f)
                                    )
                                ),
                                shape = RoundedCornerShape(28.dp)
                            )
                    ) {
                        // Inner glass ring
                        Box(
                            modifier = Modifier
                                .size(62.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.14f))
                                .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "₹",
                                fontSize = 32.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }
    }
}
