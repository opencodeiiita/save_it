package com.phi.nance.ui.components.ledger

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/*
 * Hand-drawn shapes. Every wobble comes from a seeded Random, so a shape looks the same on
 * each frame and only depends on its size and seed.
 */

/** A rounded rectangle whose sides bow slightly, as if drawn without a ruler. */
fun sketchRoundRect(
    topLeft: Offset,
    size: Size,
    corner: Float,
    wobble: Float,
    seed: Int
): Path {
    val random = Random(seed)
    fun jitter() = (random.nextFloat() * 2f - 1f) * wobble

    val l = topLeft.x
    val t = topLeft.y
    val r = l + size.width
    val b = t + size.height
    val c = corner.coerceAtMost(minOf(size.width, size.height) / 2f)
    val w = size.width
    val h = size.height

    return Path().apply {
        moveTo(l + c, t)
        cubicTo(l + w * 0.35f, t + jitter(), l + w * 0.65f, t + jitter(), r - c, t)
        quadraticTo(r, t, r, t + c)
        cubicTo(r + jitter(), t + h * 0.35f, r + jitter(), t + h * 0.65f, r, b - c)
        quadraticTo(r, b, r - c, b)
        cubicTo(l + w * 0.65f, b + jitter(), l + w * 0.35f, b + jitter(), l + c, b)
        quadraticTo(l, b, l, b - c)
        cubicTo(l + jitter(), t + h * 0.65f, l + jitter(), t + h * 0.35f, l, t + c)
        quadraticTo(l, t, l + c, t)
        close()
    }
}

/** Fills a hand-drawn card and outlines it with two slightly different pen strokes. */
fun Modifier.sketchCard(
    fill: Color,
    stroke: Color,
    corner: Dp = 16.dp,
    strokeWidth: Dp = 1.6.dp,
    seed: Int = 1
): Modifier = drawWithCache {
    val inset   = 2.dp.toPx()
    val topLeft = Offset(inset, inset)
    val area    = Size(size.width - inset * 2, size.height - inset * 2)
    val wobble  = 2.dp.toPx()
    val first   = sketchRoundRect(topLeft, area, corner.toPx(), wobble, seed)
    val second  = sketchRoundRect(topLeft, area, corner.toPx(), wobble, seed + 97)
    val pen     = Stroke(strokeWidth.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
    val thinPen = Stroke(strokeWidth.toPx() * 0.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)

    onDrawBehind {
        drawPath(first, fill)
        drawPath(first, stroke, style = pen)
        drawPath(second, stroke.copy(alpha = 0.45f), style = thinPen)
    }
}

/** Circles the content with a pen. [progress] goes from 0 (nothing) to 1 (fully drawn). */
fun Modifier.penCircle(color: Color, progress: () -> Float): Modifier = drawWithCache {
    val loop    = penLoop(size)
    val measure = PathMeasure().apply { setPath(loop, forceClosed = false) }
    val pen     = Stroke(2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
    val visible = Path()

    onDrawBehind {
        val drawn = progress()
        if (drawn > 0f) {
            visible.reset()
            measure.getSegment(0f, measure.length * drawn, visible, startWithMoveTo = true)
            drawPath(visible, color, style = pen)
        }
    }
}

/** A bit more than one full turn, drifting outwards so the ends overlap like a real pen mark. */
private fun penLoop(size: Size): Path {
    val steps  = 48
    val sweep  = 2.25 * PI
    val start  = -0.8 * PI
    val center = Offset(size.width / 2f, size.height / 2f)

    return Path().apply {
        for (i in 0..steps) {
            val part  = i / steps.toFloat()
            val angle = start + sweep * part
            val drift = 0.92f + 0.08f * part
            val x = center.x + cos(angle).toFloat() * center.x * drift
            val y = center.y + sin(angle).toFloat() * center.y * drift
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
    }
}

/** A quick pen stroke under a title. */
fun Modifier.penUnderline(color: Color): Modifier = drawBehind {
    val y = size.height - 2.dp.toPx()
    val stroke = Path().apply {
        moveTo(0f, y)
        cubicTo(size.width * 0.3f, y - 4.dp.toPx(), size.width * 0.6f, y + 3.dp.toPx(), size.width, y - 2.dp.toPx())
    }
    drawPath(stroke, color, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round))
}

/**
 * One printed line of the ledger page: a rule along the bottom and a piece of the margin line
 * at [marginAt]. Stacked rows join up into a continuous page that scrolls with its content.
 */
fun Modifier.ledgerLine(rule: Color, margin: Color, marginAt: Dp): Modifier = drawBehind {
    val y = size.height - 0.5.dp.toPx()
    drawLine(rule, Offset(0f, y), Offset(size.width, y), 1.dp.toPx())
    val x = marginAt.toPx()
    drawLine(margin, Offset(x, 0f), Offset(x, size.height), 1.5.dp.toPx())
}

/** Shades a hand-drawn bar with diagonal pencil strokes. */
fun DrawScope.drawHatchedBar(topLeft: Offset, size: Size, color: Color, corner: Float, seed: Int) {
    if (size.width <= 0f || size.height <= 0f) return
    val shape = sketchRoundRect(topLeft, size, corner, 1.dp.toPx(), seed)
    val gap   = 5.dp.toPx()

    drawPath(shape, color.copy(alpha = 0.28f))
    clipPath(shape) {
        var x = topLeft.x - size.height
        while (x < topLeft.x + size.width) {
            drawLine(
                color       = color,
                start       = Offset(x, topLeft.y + size.height),
                end         = Offset(x + size.height, topLeft.y),
                strokeWidth = 1.6.dp.toPx()
            )
            x += gap
        }
    }
    drawPath(shape, color, style = Stroke(1.6.dp.toPx(), join = StrokeJoin.Round))
}
