package com.crossthreads.bible.ui.theme

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.crossthreads.bible.data.model.PerspectiveLens

/**
 * Bespoke CrossThreads brand mark: interlaced golden manuscript threads forming a subtle cross
 * meeting at a glowing central diamond intersection knot.
 */
@Composable
fun CrossThreadsMark(
    modifier: Modifier = Modifier,
    tint: Color = AntiqueGold
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val cy = h * 0.5f
        val strokeWidth = (w * 0.095f).coerceAtLeast(1.4f)
        val stroke = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)

        // Vertical weaving thread (forms vertical arm of cross)
        val verticalLeft = Path().apply {
            moveTo(cx, h * 0.08f)
            cubicTo(cx - w * 0.19f, h * 0.28f, cx + w * 0.19f, h * 0.72f, cx, h * 0.92f)
        }
        val verticalRight = Path().apply {
            moveTo(cx, h * 0.08f)
            cubicTo(cx + w * 0.19f, h * 0.28f, cx - w * 0.19f, h * 0.72f, cx, h * 0.92f)
        }

        // Horizontal weaving thread (crossbeam)
        val horizontal = Path().apply {
            moveTo(w * 0.10f, cy - h * 0.04f)
            cubicTo(w * 0.30f, cy - h * 0.18f, w * 0.70f, cy + h * 0.10f, w * 0.90f, cy - h * 0.04f)
        }

        drawPath(verticalLeft, color = tint.copy(alpha = 0.78f), style = stroke)
        drawPath(verticalRight, color = tint.copy(alpha = 0.45f), style = Stroke(width = strokeWidth * 0.7f, cap = StrokeCap.Round))
        drawPath(horizontal, color = tint, style = stroke)

        // Central diamond knot
        val r = w * 0.15f
        val diamond = Path().apply {
            moveTo(cx, cy - r)
            lineTo(cx + r, cy)
            lineTo(cx, cy + r)
            lineTo(cx - r, cy)
            close()
        }
        drawPath(diamond, color = tint)
        drawCircle(
            color = Color(0xFFF6E39A),
            radius = r * 0.32f,
            center = Offset(cx, cy)
        )
    }
}

/**
 * Editorial manuscript filigree divider placed beneath chapter headings.
 */
@Composable
fun ChapterFiligreeDivider(
    modifier: Modifier = Modifier,
    tint: Color = AntiqueGold
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val cy = h * 0.5f
        val lineStroke = (h * 0.09f).coerceAtLeast(1.1f)

        val leftBrush = Brush.horizontalGradient(
            colors = listOf(Color.Transparent, tint.copy(alpha = 0.75f)),
            startX = 0f,
            endX = cx - h * 0.65f
        )
        val rightBrush = Brush.horizontalGradient(
            colors = listOf(tint.copy(alpha = 0.75f), Color.Transparent),
            startX = cx + h * 0.65f,
            endX = w
        )

        drawLine(
            brush = leftBrush,
            start = Offset(0f, cy),
            end = Offset(cx - h * 0.6f, cy),
            strokeWidth = lineStroke,
            cap = StrokeCap.Round
        )
        drawLine(
            brush = rightBrush,
            start = Offset(cx + h * 0.6f, cy),
            end = Offset(w, cy),
            strokeWidth = lineStroke,
            cap = StrokeCap.Round
        )

        // Small flanking dots
        drawCircle(color = tint.copy(alpha = 0.75f), radius = lineStroke * 1.4f, center = Offset(cx - h * 0.9f, cy))
        drawCircle(color = tint.copy(alpha = 0.75f), radius = lineStroke * 1.4f, center = Offset(cx + h * 0.9f, cy))

        // Central diamond ornament
        val dr = h * 0.36f
        val diamond = Path().apply {
            moveTo(cx, cy - dr)
            lineTo(cx + dr * 1.2f, cy)
            lineTo(cx, cy + dr)
            lineTo(cx - dr * 1.2f, cy)
            close()
        }
        drawPath(diamond, color = tint)
    }
}

/**
 * Unique gold-on-obsidian vector medallion for each of the 10 [PerspectiveLens] topics so no two
 * lenses share duplicate placeholder thumbnails.
 */
@Composable
fun PerspectiveLensEmblem(
    lens: PerspectiveLens,
    modifier: Modifier = Modifier,
    cornerRadiusDp: Int = 10
) {
    val palette = when (lens) {
        PerspectiveLens.PEACE -> Pair(Color(0xFF1A2D38), Color(0xFF8EC5D6))
        PerspectiveLens.GRIEF -> Pair(Color(0xFF282034), Color(0xFFCBB2E5))
        PerspectiveLens.WISDOM -> Pair(Color(0xFF272215), Color(0xFFE3C968))
        PerspectiveLens.GRACE -> Pair(Color(0xFF2F1D21), Color(0xFFE8A49B))
        PerspectiveLens.PERSEVERANCE -> Pair(Color(0xFF1E2920), Color(0xFFA8CF9F))
        PerspectiveLens.CHRIST -> Pair(Color(0xFF2C2312), Color(0xFFF3D97E))
        PerspectiveLens.HOPE -> Pair(Color(0xFF1C2736), Color(0xFFF0C775))
        PerspectiveLens.STRENGTH -> Pair(Color(0xFF2A1F18), Color(0xFFE5AD7B))
        PerspectiveLens.LOVE -> Pair(Color(0xFF331C23), Color(0xFFEFA5B5))
        PerspectiveLens.FAITH -> Pair(Color(0xFF1D2234), Color(0xFFE2CA78))
    }

    val shape = RoundedCornerShape(cornerRadiusDp.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(
                Brush.radialGradient(
                    colors = listOf(palette.first.copy(alpha = 0.95f), Color(0xFF101218))
                )
            )
            .border(1.dp, AntiqueGold.copy(alpha = 0.45f), shape),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .padding(4.dp)
        ) {
            val accent = palette.second
            val stroke = Stroke(width = (size.width * 0.085f).coerceAtLeast(1.4f), cap = StrokeCap.Round, join = StrokeJoin.Round)
            when (lens) {
                PerspectiveLens.PEACE -> drawPeaceWaves(accent, stroke)
                PerspectiveLens.GRIEF -> drawComfortTear(accent, stroke)
                PerspectiveLens.WISDOM -> drawWisdomCompass(accent, stroke)
                PerspectiveLens.GRACE -> drawGraceCrossRays(accent, stroke)
                PerspectiveLens.PERSEVERANCE -> drawMountainPeaks(accent, stroke)
                PerspectiveLens.CHRIST -> drawCrownAlpha(accent, stroke)
                PerspectiveLens.HOPE -> drawHopeAnchor(accent, stroke)
                PerspectiveLens.STRENGTH -> drawStrengthShield(accent, stroke)
                PerspectiveLens.LOVE -> drawLoveHeart(accent, stroke)
                PerspectiveLens.FAITH -> drawFaithStar(accent, stroke)
            }
        }
    }
}

private fun DrawScope.drawPeaceWaves(color: Color, stroke: Stroke) {
    val w = size.width; val h = size.height
    for (i in 0..2) {
        val y = h * (0.34f + i * 0.2f)
        val p = Path().apply {
            moveTo(w * 0.14f, y)
            cubicTo(w * 0.34f, y - h * 0.14f, w * 0.66f, y + h * 0.14f, w * 0.86f, y)
        }
        drawPath(p, color = color.copy(alpha = 0.65f + i * 0.15f), style = stroke)
    }
}

private fun DrawScope.drawComfortTear(color: Color, stroke: Stroke) {
    val w = size.width; val h = size.height
    val drop = Path().apply {
        moveTo(w * 0.5f, h * 0.14f)
        cubicTo(w * 0.84f, h * 0.54f, w * 0.78f, h * 0.88f, w * 0.5f, h * 0.88f)
        cubicTo(w * 0.22f, h * 0.88f, w * 0.16f, h * 0.54f, w * 0.5f, h * 0.14f)
        close()
    }
    drawPath(drop, color = color.copy(alpha = 0.22f))
    drawPath(drop, color = color, style = stroke)
    drawCircle(color = color, radius = w * 0.08f, center = Offset(w * 0.5f, h * 0.62f))
}

private fun DrawScope.drawWisdomCompass(color: Color, stroke: Stroke) {
    val cx = size.width * 0.5f; val cy = size.height * 0.5f; val r = size.minDimension * 0.38f
    drawCircle(color = color.copy(alpha = 0.75f), radius = r, center = Offset(cx, cy), style = stroke)
    val needle = Path().apply {
        moveTo(cx, cy - r * 0.88f)
        lineTo(cx + r * 0.28f, cy)
        lineTo(cx, cy + r * 0.88f)
        lineTo(cx - r * 0.28f, cy)
        close()
    }
    drawPath(needle, color = color)
}

private fun DrawScope.drawGraceCrossRays(color: Color, stroke: Stroke) {
    val w = size.width; val h = size.height; val cx = w * 0.5f; val cy = h * 0.48f
    drawLine(color, Offset(cx, h * 0.14f), Offset(cx, h * 0.86f), strokeWidth = stroke.width, cap = StrokeCap.Round)
    drawLine(color, Offset(w * 0.22f, cy), Offset(w * 0.78f, cy), strokeWidth = stroke.width, cap = StrokeCap.Round)
    drawLine(color.copy(alpha = 0.45f), Offset(w * 0.26f, h * 0.24f), Offset(w * 0.74f, h * 0.72f), strokeWidth = stroke.width * 0.6f, cap = StrokeCap.Round)
    drawLine(color.copy(alpha = 0.45f), Offset(w * 0.74f, h * 0.24f), Offset(w * 0.26f, h * 0.72f), strokeWidth = stroke.width * 0.6f, cap = StrokeCap.Round)
}

private fun DrawScope.drawMountainPeaks(color: Color, stroke: Stroke) {
    val w = size.width; val h = size.height
    val ridge = Path().apply {
        moveTo(w * 0.12f, h * 0.78f)
        lineTo(w * 0.40f, h * 0.26f)
        lineTo(w * 0.58f, h * 0.56f)
        lineTo(w * 0.70f, h * 0.38f)
        lineTo(w * 0.88f, h * 0.78f)
        close()
    }
    drawPath(ridge, color = color.copy(alpha = 0.22f))
    drawPath(ridge, color = color, style = stroke)
}

private fun DrawScope.drawCrownAlpha(color: Color, stroke: Stroke) {
    val w = size.width; val h = size.height
    val crown = Path().apply {
        moveTo(w * 0.18f, h * 0.74f)
        lineTo(w * 0.14f, h * 0.34f)
        lineTo(w * 0.36f, h * 0.52f)
        lineTo(w * 0.50f, h * 0.22f)
        lineTo(w * 0.64f, h * 0.52f)
        lineTo(w * 0.86f, h * 0.34f)
        lineTo(w * 0.82f, h * 0.74f)
        close()
    }
    drawPath(crown, color = color.copy(alpha = 0.22f))
    drawPath(crown, color = color, style = stroke)
}

private fun DrawScope.drawHopeAnchor(color: Color, stroke: Stroke) {
    val w = size.width; val h = size.height; val cx = w * 0.5f
    drawCircle(color, radius = w * 0.09f, center = Offset(cx, h * 0.23f), style = stroke)
    drawLine(color, Offset(cx, h * 0.32f), Offset(cx, h * 0.82f), strokeWidth = stroke.width, cap = StrokeCap.Round)
    drawLine(color, Offset(w * 0.30f, h * 0.44f), Offset(w * 0.70f, h * 0.44f), strokeWidth = stroke.width, cap = StrokeCap.Round)
    drawArc(
        color = color,
        startAngle = 15f,
        sweepAngle = 150f,
        useCenter = false,
        topLeft = Offset(w * 0.20f, h * 0.34f),
        size = Size(w * 0.60f, h * 0.50f),
        style = stroke
    )
}

private fun DrawScope.drawStrengthShield(color: Color, stroke: Stroke) {
    val w = size.width; val h = size.height
    val shield = Path().apply {
        moveTo(w * 0.50f, h * 0.14f)
        lineTo(w * 0.82f, h * 0.28f)
        cubicTo(w * 0.82f, h * 0.62f, w * 0.66f, h * 0.78f, w * 0.50f, h * 0.88f)
        cubicTo(w * 0.34f, h * 0.78f, w * 0.18f, h * 0.62f, w * 0.18f, h * 0.28f)
        close()
    }
    drawPath(shield, color = color.copy(alpha = 0.22f))
    drawPath(shield, color = color, style = stroke)
    drawLine(color, Offset(w * 0.50f, h * 0.28f), Offset(w * 0.50f, h * 0.74f), strokeWidth = stroke.width * 0.85f, cap = StrokeCap.Round)
}

private fun DrawScope.drawLoveHeart(color: Color, stroke: Stroke) {
    val w = size.width; val h = size.height
    val heart = Path().apply {
        moveTo(w * 0.50f, h * 0.82f)
        cubicTo(w * 0.12f, h * 0.58f, w * 0.14f, h * 0.22f, w * 0.36f, h * 0.24f)
        cubicTo(w * 0.44f, h * 0.25f, w * 0.49f, h * 0.33f, w * 0.50f, h * 0.36f)
        cubicTo(w * 0.51f, h * 0.33f, w * 0.56f, h * 0.25f, w * 0.64f, h * 0.24f)
        cubicTo(w * 0.86f, h * 0.22f, w * 0.88f, h * 0.58f, w * 0.50f, h * 0.82f)
        close()
    }
    drawPath(heart, color = color.copy(alpha = 0.24f))
    drawPath(heart, color = color, style = stroke)
}

private fun DrawScope.drawFaithStar(color: Color, stroke: Stroke) {
    val cx = size.width * 0.5f; val cy = size.height * 0.5f; val r = size.minDimension * 0.38f
    val inner = r * 0.30f
    val star = Path().apply {
        moveTo(cx, cy - r)
        lineTo(cx + inner, cy - inner)
        lineTo(cx + r, cy)
        lineTo(cx + inner, cy + inner)
        lineTo(cx, cy + r)
        lineTo(cx - inner, cy + inner)
        lineTo(cx - r, cy)
        lineTo(cx - inner, cy - inner)
        close()
    }
    drawPath(star, color = color.copy(alpha = 0.26f))
    drawPath(star, color = color, style = stroke)
    drawCircle(color = Color(0xFFF6E39A), radius = inner * 0.45f, center = Offset(cx, cy))
}
