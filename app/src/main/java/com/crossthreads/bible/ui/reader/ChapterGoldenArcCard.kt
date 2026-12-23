package com.crossthreads.bible.ui.reader

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.ViewColumn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.crossthreads.bible.data.repository.ChapterBookArc
import com.crossthreads.bible.ui.theme.AntiqueGold
import com.crossthreads.bible.ui.theme.UiFontFamily
import kotlin.math.abs

private val OtArcColor = Color(0xFFD98A4E)
private val NtArcColor = Color(0xFFCFB53B)
private val HighlightArcColor = Color(0xFFF6E39A)

/**
 * Collapsible Study Mode ribbon displaying a Genesis -> Revelation "Golden Arc" diagram of
 * how the current chapter connects across Scripture, with live miniature preview when collapsed.
 */
@Composable
internal fun ChapterGoldenArcCard(
    currentBookName: String,
    currentChapter: Int,
    sourceBookOrder: Int,
    arcs: List<ChapterBookArc>,
    onJumpToVerse: (String, Int, Int) -> Unit,
    onOpenSideBySide: ((String, Int, Int) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    if (arcs.isEmpty()) return

    val haptic = LocalHapticFeedback.current
    var isExpanded by remember(currentBookName, currentChapter) { mutableStateOf(false) }
    val arcsByCount = remember(arcs) { arcs.sortedByDescending { it.connectionCount } }
    var selectedBookId by remember(arcs) { mutableStateOf(arcsByCount.firstOrNull()?.targetBookId) }
    val selectedArc = arcs.firstOrNull { it.targetBookId == selectedBookId } ?: arcsByCount.firstOrNull()

    val sweepProgress = remember(currentBookName, currentChapter, isExpanded) { Animatable(if (isExpanded) 0f else 1f) }
    LaunchedEffect(isExpanded, currentBookName, currentChapter) {
        if (isExpanded) {
            sweepProgress.snapTo(0f)
            sweepProgress.animateTo(1f, animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing))
        }
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.42f)),
        tonalElevation = 1.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header Row with live miniature Golden Arc preview
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        isExpanded = !isExpanded
                    },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(
                        text = "Golden Arc · ${arcs.size} Books Connected",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = AntiqueGold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Canonical echoes from Genesis to Revelation",
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Miniature live arc preview
                if (!isExpanded) {
                    GoldenArcCanvas(
                        sourceBookOrder = sourceBookOrder,
                        arcs = arcs,
                        selectedBookId = null,
                        progress = 1f,
                        compact = true,
                        modifier = Modifier
                            .width(74.dp)
                            .height(26.dp)
                    )
                }

                Icon(
                    imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = if (isExpanded) "Collapse Golden Arc" else "Expand Golden Arc",
                    tint = AntiqueGold,
                    modifier = Modifier.size(20.dp)
                )
            }

            AnimatedVisibility(visible = isExpanded) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.28f))

                    // Interactive Full-Width Arc Diagram
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        GoldenArcCanvas(
                            sourceBookOrder = sourceBookOrder,
                            arcs = arcs,
                            selectedBookId = selectedArc?.targetBookId,
                            progress = sweepProgress.value,
                            compact = false,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(112.dp)
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            listOf("GEN", "PSA", "MAT", "REV").forEach { label ->
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = UiFontFamily),
                                    fontSize = 8.5.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                                    letterSpacing = 0.6.sp
                                )
                            }
                        }
                    }

                    // Connected Books Chip Strip (sorted by connection density)
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        contentPadding = PaddingValues(end = 4.dp)
                    ) {
                        items(
                            items = arcsByCount,
                            key = { arc -> "arc_chip_${arc.targetBookId}" }
                        ) { arc ->
                            val isSelected = arc.targetBookId == selectedArc?.targetBookId
                            val accent = if (arc.isOldTestament) OtArcColor else AntiqueGold
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (isSelected) accent.copy(alpha = 0.24f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                border = BorderStroke(
                                    1.dp,
                                    if (isSelected) accent else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                                ),
                                modifier = Modifier.clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    selectedBookId = arc.targetBookId
                                }
                            ) {
                                Text(
                                    text = "${arc.targetBookName} · ${arc.connectionCount}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 10.5.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) HighlightArcColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }

                    // Selected Book Jump Strip
                    if (selectedArc != null) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            border = BorderStroke(0.6.dp, AntiqueGold.copy(alpha = 0.3f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "v.${selectedArc.topSourceVerseNumber} → ${selectedArc.targetBookName} ${selectedArc.topTargetChapter}:${selectedArc.topTargetVerseNumber}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = AntiqueGold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${selectedArc.connectionCount} chapter thread${if (selectedArc.connectionCount == 1) "" else "s"}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontSize = 10.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    if (onOpenSideBySide != null) {
                                        OutlinedButton(
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onOpenSideBySide(
                                                    selectedArc.targetBookId,
                                                    selectedArc.topTargetChapter,
                                                    selectedArc.topTargetVerseNumber
                                                )
                                            },
                                            shape = RoundedCornerShape(8.dp),
                                            border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.6f)),
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = AntiqueGold),
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.ViewColumn,
                                                contentDescription = "Open Side by Side",
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Spacer(modifier = Modifier.width(3.dp))
                                            Text("Split", fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                        }
                                    }

                                    Button(
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onJumpToVerse(
                                                selectedArc.targetBookId,
                                                selectedArc.topTargetChapter,
                                                selectedArc.topTargetVerseNumber
                                            )
                                        },
                                        shape = RoundedCornerShape(8.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = AntiqueGold),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Explore,
                                            contentDescription = null,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Jump", fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                    }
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
private fun GoldenArcCanvas(
    sourceBookOrder: Int,
    arcs: List<ChapterBookArc>,
    selectedBookId: String?,
    progress: Float,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val padX = if (compact) 4.dp.toPx() else 10.dp.toPx()
        val usableW = (size.width - padX * 2).coerceAtLeast(1f)
        val baseY = size.height - (if (compact) 4.dp.toPx() else 8.dp.toPx())
        val maxArcH = (baseY - (if (compact) 2.dp.toPx() else 8.dp.toPx())).coerceAtLeast(4f)

        fun xForOrder(order: Int): Float =
            padX + ((order - 1).coerceIn(0, 65) / 65f) * usableW

        // OT / NT baseline split (books 1..39 OT, 40..66 NT)
        val splitX = xForOrder(39) + usableW / 130f
        drawLine(
            color = OtArcColor.copy(alpha = if (compact) 0.45f else 0.65f),
            start = Offset(padX, baseY),
            end = Offset(splitX, baseY),
            strokeWidth = if (compact) 1.dp.toPx() else 1.8.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawLine(
            color = NtArcColor.copy(alpha = if (compact) 0.45f else 0.65f),
            start = Offset(splitX, baseY),
            end = Offset(padX + usableW, baseY),
            strokeWidth = if (compact) 1.dp.toPx() else 1.8.dp.toPx(),
            cap = StrokeCap.Round
        )

        val srcX = xForOrder(sourceBookOrder)
        val t = progress.coerceIn(0f, 1f)

        // Draw non-selected arcs first, then selected arc on top
        val orderedArcs = if (selectedBookId == null) arcs else {
            arcs.sortedBy { if (it.targetBookId == selectedBookId) 1 else 0 }
        }

        orderedArcs.forEach { arc ->
            val dstX = xForOrder(arc.targetBookOrder)
            val isSelected = selectedBookId != null && arc.targetBookId == selectedBookId
            val distFrac = (abs(arc.targetBookOrder - sourceBookOrder) / 65f).coerceIn(0.10f, 1f)
            val peakY = baseY - (maxArcH * (0.28f + 0.72f * distFrac))
            val ctrl = Offset((srcX + dstX) * 0.5f, peakY)
            val p0 = Offset(srcX, baseY)
            val p2 = Offset(dstX, baseY)

            // De Casteljau prefix for smooth draw-in animation
            val q0 = Offset(p0.x + (ctrl.x - p0.x) * t, p0.y + (ctrl.y - p0.y) * t)
            val q1 = Offset(ctrl.x + (p2.x - ctrl.x) * t, ctrl.y + (p2.y - ctrl.y) * t)
            val end = Offset(q0.x + (q1.x - q0.x) * t, q0.y + (q1.y - q0.y) * t)
            val arcPath = Path().apply {
                moveTo(p0.x, p0.y)
                quadraticTo(q0.x, q0.y, end.x, end.y)
            }

            val baseColor = if (arc.isOldTestament) OtArcColor else NtArcColor
            if (isSelected) {
                drawPath(
                    path = arcPath,
                    color = HighlightArcColor.copy(alpha = 0.25f),
                    style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round)
                )
            }
            drawPath(
                path = arcPath,
                color = when {
                    isSelected -> HighlightArcColor
                    compact -> baseColor.copy(alpha = 0.65f)
                    else -> baseColor.copy(alpha = (0.30f + 0.08f * arc.connectionCount).coerceAtMost(0.78f))
                },
                style = Stroke(
                    width = when {
                        isSelected -> 2.1.dp.toPx()
                        compact -> 1.dp.toPx()
                        else -> (0.9f + 0.12f * arc.connectionCount).coerceAtMost(1.8f).dp.toPx()
                    },
                    cap = StrokeCap.Round
                )
            )

            if (!compact && t > 0.7f) {
                val alpha = ((t - 0.7f) / 0.3f).coerceIn(0f, 1f)
                drawCircle(
                    color = (if (isSelected) HighlightArcColor else baseColor).copy(alpha = alpha),
                    radius = if (isSelected) 3.8.dp.toPx() else 2.4.dp.toPx(),
                    center = p2
                )
            }
        }

        // Source anchor bead
        if (!compact) {
            drawCircle(
                color = AntiqueGold.copy(alpha = 0.28f),
                radius = 7.dp.toPx(),
                center = Offset(srcX, baseY)
            )
        }
        drawCircle(
            color = HighlightArcColor,
            radius = if (compact) 2.2.dp.toPx() else 3.6.dp.toPx(),
            center = Offset(srcX, baseY)
        )
    }
}
