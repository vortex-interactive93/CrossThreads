package com.crossthreads.bible.ui.reader

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.ViewColumn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.crossthreads.bible.data.model.BibleVerse
import com.crossthreads.bible.data.model.CrossReference
import com.crossthreads.bible.data.repository.ThreadConnectionClassifier
import com.crossthreads.bible.data.repository.ThreadConnectionType
import com.crossthreads.bible.ui.theme.AntiqueGold
import com.crossthreads.bible.ui.theme.ScriptureFontFamily
import com.crossthreads.bible.ui.theme.goldLeafFoilBorder
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

private val OtThreadColor = Color(0xFFD98A4E)
private val NtThreadColor = Color(0xFFCFB53B)
private val HighlightThreadColor = Color(0xFFF6E39A)

private data class GraphNode(
    val ref: CrossReference,
    val verse: BibleVerse,
    val isOldTestament: Boolean,
    val isKeyThread: Boolean,
    val position: Offset
)

/**
 * Interactive Cross-Thread Constellation / Arc Map showing the anchor verse at center with curved
 * cubic Bézier threads radiating out to Old Testament shadows (left) and New Testament parallels (right).
 */
@Composable
internal fun CrossThreadGraphCard(
    anchorVerse: BibleVerse,
    connectedVerses: List<Pair<CrossReference, BibleVerse>>,
    onJumpToVerse: (String, Int, Int, String) -> Unit,
    onOpenSideBySide: ((String, Int, Int) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val displayedPairs = remember(connectedVerses) {
        val sorted = connectedVerses.sortedByDescending { it.first.votes }
        val ot = sorted.filter { isOldTestament(it.second.bookId) }.take(5)
        val nt = sorted.filter { !isOldTestament(it.second.bookId) }.take(5)
        (ot + nt).take(10)
    }

    var selectedCanonicalKey by remember(anchorVerse.canonicalKey, displayedPairs) {
        mutableStateOf(displayedPairs.firstOrNull()?.second?.canonicalKey)
    }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    val textMeasurer = rememberTextMeasurer()
    val haptic = LocalHapticFeedback.current

    val drawProgress = remember(anchorVerse.canonicalKey) { Animatable(0f) }
    LaunchedEffect(anchorVerse.canonicalKey) {
        drawProgress.snapTo(0f)
        drawProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing)
        )
    }

    val transition = rememberInfiniteTransition(label = "ThreadMapPulse")
    val pulseProgress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ThreadPulseProgress"
    )

    val cardShape = RoundedCornerShape(16.dp)
    val nodes = remember(displayedPairs, canvasSize) {
        computeGraphNodes(displayedPairs, canvasSize)
    }

    val selectedNode = nodes.firstOrNull { it.verse.canonicalKey == selectedCanonicalKey } ?: nodes.firstOrNull()

    Surface(
        shape = cardShape,
        color = Color(0xFF0D0D10),
        modifier = modifier
            .fillMaxWidth()
            .goldLeafFoilBorder(shape = cardShape, borderWidth = 1.dp, alpha = 0.72f)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Legend Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LegendDot(color = OtThreadColor, label = "OT Shadows")
                    LegendDot(color = NtThreadColor, label = "NT Threads")
                }
                Text(
                    text = "Tap a node",
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.sp,
                    color = Color(0xFF9EA3B0)
                )
            }

            // Interactive Constellation Canvas with clamped Canvas-drawn labels
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(238.dp)
                    .padding(horizontal = 6.dp)
                    .onSizeChanged { canvasSize = it }
                    .pointerInput(nodes) {
                        detectTapGestures { tapOffset ->
                            val hit = nodes.minByOrNull { node ->
                                hypot(tapOffset.x - node.position.x, tapOffset.y - node.position.y)
                            }
                            if (hit != null && hypot(tapOffset.x - hit.position.x, tapOffset.y - hit.position.y) <= 70f) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                selectedCanonicalKey = hit.verse.canonicalKey
                            }
                        }
                    }
            ) {
                val center = Offset(size.width * 0.5f, size.height * 0.5f)
                val edgePad = 6.dp.toPx()

                // Subtle celestial rings
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(AntiqueGold.copy(alpha = 0.14f), Color.Transparent),
                        center = center,
                        radius = size.minDimension * 0.50f
                    ),
                    center = center,
                    radius = size.minDimension * 0.50f
                )
                drawCircle(
                    color = AntiqueGold.copy(alpha = 0.10f),
                    radius = size.minDimension * 0.40f,
                    center = center,
                    style = Stroke(width = 1.dp.toPx())
                )

                val sweepFraction = drawProgress.value
                val nodeReveal = ((sweepFraction - 0.50f) / 0.50f).coerceIn(0f, 1f)

                // Draw curved Bézier threads sweeping outward + traveling light bead
                nodes.forEachIndexed { index, node ->
                    val isSelected = node.verse.canonicalKey == selectedNode?.verse?.canonicalKey
                    val threadColor = if (node.isOldTestament) OtThreadColor else NtThreadColor
                    val controlX = (center.x + node.position.x) * 0.5f
                    val controlY = center.y + (node.position.y - center.y) * 0.18f + (if (index % 2 == 0) -18f else 18f)
                    val p1 = Offset(controlX, controlY)

                    val path = buildPartialQuadraticPath(center, p1, node.position, sweepFraction)

                    if (node.isKeyThread || isSelected) {
                        drawPath(
                            path = path,
                            color = (if (isSelected) HighlightThreadColor else threadColor).copy(alpha = 0.22f),
                            style = Stroke(width = if (isSelected) 7.dp.toPx() else 5.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }

                    drawPath(
                        path = path,
                        color = if (isSelected) HighlightThreadColor else threadColor.copy(alpha = if (node.isKeyThread) 0.85f else 0.55f),
                        style = Stroke(
                            width = when {
                                isSelected -> 2.4.dp.toPx()
                                node.isKeyThread -> 1.8.dp.toPx()
                                else -> 1.15.dp.toPx()
                            },
                            cap = StrokeCap.Round
                        )
                    )

                    if (nodeReveal > 0f) {
                        val t = ((pulseProgress + index * 0.14f) % 1f)
                        val pulsePos = evalQuadraticBezier(center, p1, node.position, t)
                        drawCircle(
                            color = HighlightThreadColor.copy(alpha = (if (isSelected) 0.95f else 0.55f) * nodeReveal),
                            radius = (if (isSelected) 3.4.dp.toPx() else 2.2.dp.toPx()) * (0.4f + 0.6f * nodeReveal),
                            center = pulsePos
                        )
                    }
                }

                // Draw satellite verse nodes fading/scaling in as threads arrive
                if (nodeReveal > 0f) {
                    nodes.forEach { node ->
                        val isSelected = node.verse.canonicalKey == selectedNode?.verse?.canonicalKey
                        val nodeColor = if (node.isOldTestament) OtThreadColor else NtThreadColor
                        val baseRadius = when {
                            isSelected -> 9.5.dp.toPx()
                            node.isKeyThread -> 7.dp.toPx()
                            else -> 5.5.dp.toPx()
                        } * (0.35f + 0.65f * nodeReveal)

                        if (isSelected) {
                            drawCircle(
                                color = HighlightThreadColor.copy(alpha = 0.25f * nodeReveal),
                                radius = baseRadius + 6.dp.toPx(),
                                center = node.position
                            )
                        }
                        drawCircle(
                            color = Color(0xFF141416).copy(alpha = nodeReveal),
                            radius = baseRadius + 1.5.dp.toPx(),
                            center = node.position
                        )
                        drawCircle(
                            color = (if (isSelected) HighlightThreadColor else nodeColor).copy(alpha = nodeReveal),
                            radius = baseRadius,
                            center = node.position
                        )
                    }
                }

                // Draw glowing central anchor node
                drawCircle(color = AntiqueGold.copy(alpha = 0.22f), radius = 21.dp.toPx(), center = center)
                drawCircle(color = Color(0xFF19181B), radius = 14.dp.toPx(), center = center)
                drawCircle(
                    color = AntiqueGold,
                    radius = 14.dp.toPx(),
                    center = center,
                    style = Stroke(width = 2.dp.toPx())
                )
                drawCircle(color = HighlightThreadColor, radius = 4.dp.toPx(), center = center)

                // Draw anchor label cleanly centered below hub
                val anchorLayout = textMeasurer.measure(
                    text = anchorVerse.canonicalKey,
                    style = TextStyle(
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = HighlightThreadColor
                    )
                )
                val anchorPadX = 5.dp.toPx()
                val anchorPadY = 2.dp.toPx()
                val anchorLeft = (center.x - anchorLayout.size.width / 2f).coerceIn(edgePad, (size.width - anchorLayout.size.width - edgePad).coerceAtLeast(edgePad))
                val anchorTop = center.y + 18.dp.toPx()
                drawRoundRect(
                    color = Color(0xCC0D0D10),
                    topLeft = Offset(anchorLeft - anchorPadX, anchorTop - anchorPadY),
                    size = Size(anchorLayout.size.width + anchorPadX * 2, anchorLayout.size.height + anchorPadY * 2),
                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                )
                drawText(anchorLayout, topLeft = Offset(anchorLeft, anchorTop))

                // Draw satellite labels centered on node, placed above upper-arc nodes and below lower-arc nodes, clamped to canvas
                if (nodeReveal > 0.05f) {
                    val padX = 4.dp.toPx()
                    val padY = 1.5.dp.toPx()
                    nodes.forEach { node ->
                        val isSelected = node.verse.canonicalKey == selectedNode?.verse?.canonicalKey
                        val layout = textMeasurer.measure(
                            text = node.verse.canonicalKey,
                            style = TextStyle(
                                fontSize = if (isSelected) 9.sp else 8.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = (if (isSelected) HighlightThreadColor else Color(0xFFDAD4C8)).copy(alpha = nodeReveal)
                            )
                        )
                        val placeAbove = node.position.y < center.y - 6.dp.toPx()
                        val desiredX = node.position.x - layout.size.width / 2f
                        val clampedX = desiredX.coerceIn(
                            edgePad + padX,
                            (size.width - layout.size.width - edgePad - padX).coerceAtLeast(edgePad + padX)
                        )
                        val desiredY = if (placeAbove) {
                            node.position.y - 12.dp.toPx() - layout.size.height
                        } else {
                            node.position.y + 11.dp.toPx()
                        }
                        val clampedY = desiredY.coerceIn(
                            edgePad + padY,
                            (size.height - layout.size.height - edgePad - padY).coerceAtLeast(edgePad + padY)
                        )

                        drawRoundRect(
                            color = (if (isSelected) Color(0xE618171A) else Color(0xCC0D0D10)).copy(alpha = 0.85f * nodeReveal),
                            topLeft = Offset(clampedX - padX, clampedY - padY),
                            size = Size(layout.size.width + padX * 2, layout.size.height + padY * 2),
                            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                        )
                        drawText(layout, topLeft = Offset(clampedX, clampedY))
                    }
                }
            }

            // Selected Node Preview Panel
            if (selectedNode != null) {
                val classification = ThreadConnectionClassifier.classify(
                    originCanonicalKey = anchorVerse.canonicalKey,
                    targetCanonicalKey = selectedNode.verse.canonicalKey,
                    votes = selectedNode.ref.votes,
                    originText = anchorVerse.plainText,
                    targetText = selectedNode.verse.plainText
                )
                val badgeLabel = classification.label
                val badgeAccentColor = when (classification.type) {
                    ThreadConnectionType.DIRECT_QUOTE -> AntiqueGold
                    else -> if (selectedNode.isOldTestament) OtThreadColor else NtThreadColor
                }
                Surface(
                    shape = RoundedCornerShape(bottomStart = 16.dp, bottomEnd = 16.dp),
                    color = Color(0xFF151417),
                    border = BorderStroke(0.5.dp, AntiqueGold.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = selectedNode.verse.verseKey,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = AntiqueGold
                            )
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = badgeAccentColor.copy(alpha = if (classification.type == ThreadConnectionType.DIRECT_QUOTE) 0.28f else 0.18f),
                                border = if (classification.type == ThreadConnectionType.DIRECT_QUOTE) {
                                    BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.75f))
                                } else null
                            ) {
                                Text(
                                    text = badgeLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selectedNode.isOldTestament && classification.type != ThreadConnectionType.DIRECT_QUOTE) OtThreadColor else HighlightThreadColor,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }

                        Text(
                            text = "“${selectedNode.verse.plainText}”",
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = ScriptureFontFamily),
                            fontStyle = FontStyle.Italic,
                            color = Color(0xFFE6E1D6),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    onJumpToVerse(
                                        selectedNode.verse.bookId,
                                        selectedNode.verse.chapter,
                                        selectedNode.verse.verseNumber,
                                        selectedNode.verse.bookName
                                    )
                                },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = AntiqueGold),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Explore,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Jump to ${selectedNode.verse.verseKey}",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            if (onOpenSideBySide != null) {
                                OutlinedButton(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onOpenSideBySide(
                                            selectedNode.verse.bookId,
                                            selectedNode.verse.chapter,
                                            selectedNode.verse.verseNumber
                                        )
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.65f)),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = AntiqueGold)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ViewColumn,
                                        contentDescription = "Open Side by Side",
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Split", fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontSize = 10.sp,
            color = Color(0xFFC5CAD6)
        )
    }
}

private fun computeGraphNodes(
    pairs: List<Pair<CrossReference, BibleVerse>>,
    size: IntSize
): List<GraphNode> {
    if (pairs.isEmpty() || size.width <= 0 || size.height <= 0) return emptyList()

    val w = size.width.toFloat()
    val h = size.height.toFloat()
    val cx = w * 0.5f
    val cy = h * 0.50f
    val rx = w * 0.34f
    val ry = h * 0.34f

    val otPairs = pairs.filter { isOldTestament(it.second.bookId) }
    val ntPairs = pairs.filter { !isOldTestament(it.second.bookId) }
    val result = mutableListOf<GraphNode>()

    otPairs.forEachIndexed { idx, (ref, verse) ->
        val angleDeg = if (otPairs.size == 1) 180.0 else 124.0 + (idx.toDouble() / (otPairs.size - 1).coerceAtLeast(1)) * 112.0
        val rad = angleDeg * PI / 180.0
        result.add(
            GraphNode(
                ref = ref,
                verse = verse,
                isOldTestament = true,
                isKeyThread = ref.votes >= 100,
                position = Offset(cx + (rx * cos(rad)).toFloat(), cy + (ry * sin(rad)).toFloat())
            )
        )
    }

    ntPairs.forEachIndexed { idx, (ref, verse) ->
        val angleDeg = if (ntPairs.size == 1) 0.0 else -56.0 + (idx.toDouble() / (ntPairs.size - 1).coerceAtLeast(1)) * 112.0
        val rad = angleDeg * PI / 180.0
        result.add(
            GraphNode(
                ref = ref,
                verse = verse,
                isOldTestament = false,
                isKeyThread = ref.votes >= 100,
                position = Offset(cx + (rx * cos(rad)).toFloat(), cy + (ry * sin(rad)).toFloat())
            )
        )
    }

    return result
}

private fun evalQuadraticBezier(p0: Offset, p1: Offset, p2: Offset, t: Float): Offset {
    val inv = 1f - t
    val x = inv * inv * p0.x + 2f * inv * t * p1.x + t * t * p2.x
    val y = inv * inv * p0.y + 2f * inv * t * p1.y + t * t * p2.y
    return Offset(x, y)
}

private fun lerpOffset(a: Offset, b: Offset, t: Float): Offset =
    Offset(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t)

/**
 * De Casteljau subdivision returning the prefix sub-curve [0..fraction] of a quadratic Bézier.
 */
private fun buildPartialQuadraticPath(p0: Offset, p1: Offset, p2: Offset, fraction: Float): Path {
    val t = fraction.coerceIn(0f, 1f)
    val q0 = lerpOffset(p0, p1, t)
    val q1 = lerpOffset(p1, p2, t)
    val end = lerpOffset(q0, q1, t)
    return Path().apply {
        moveTo(p0.x, p0.y)
        quadraticTo(q0.x, q0.y, end.x, end.y)
    }
}
