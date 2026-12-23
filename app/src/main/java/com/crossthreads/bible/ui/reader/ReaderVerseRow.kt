package com.crossthreads.bible.ui.reader

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.crossthreads.bible.data.model.BibleVerse
import com.crossthreads.bible.data.model.VerseAnnotation
import com.crossthreads.bible.data.repository.LineSpacingMode
import com.crossthreads.bible.ui.theme.AntiqueGold
import com.crossthreads.bible.ui.theme.CrossThreadsMark
import com.crossthreads.bible.ui.theme.ScriptureFontFamily
import com.crossthreads.bible.ui.theme.ThemeMode
import com.crossthreads.bible.ui.theme.UiFontFamily
import com.crossthreads.bible.ui.theme.spokenVerseHalo

private val WORDS_OF_CHRIST_REGEX = Regex("""<wj>(.*?)</wj>""")

internal fun getWordsOfChristColor(themeMode: ThemeMode): Color {
    return when (themeMode) {
        ThemeMode.DARK -> Color(0xFFE06C65) // Warm coral-crimson for Midnight & Gold
        ThemeMode.LIGHT -> Color(0xFF9E1B1B) // Deep rubric crimson for Parchment
        ThemeMode.SEPIA -> Color(0xFF8F321E) // Warm oxblood / burnt rust for Sepia
    }
}

@Composable
internal fun VerseRow(
    verse: BibleVerse,
    fontSizeSp: Float,
    currentTheme: ThemeMode,
    wordsOfChristEnabled: Boolean,
    hasCrossReferences: Boolean,
    hasStudyNote: Boolean = false,
    cleanReaderMode: Boolean = false,
    lineSpacingMode: LineSpacingMode = LineSpacingMode.COMFORTABLE,
    useSerifScripture: Boolean = true,
    showVerseNumbers: Boolean = true,
    isSelected: Boolean,
    isPulseTarget: Boolean,
    pulseAlphaValue: Float,
    isSpokenTarget: Boolean = false,
    annotation: VerseAnnotation? = null,
    onClick: () -> Unit
) {
    val highlightColor = annotation?.highlightColor

    val targetBackgroundColor = when {
        isPulseTarget -> AntiqueGold.copy(alpha = pulseAlphaValue)
        isSpokenTarget -> AntiqueGold.copy(alpha = 0.22f)
        highlightColor != null -> highlightColor.composeColor.copy(alpha = if (isSelected) 0.28f else 0.18f)
        isSelected -> AntiqueGold.copy(alpha = 0.15f)
        else -> Color.Transparent
    }

    val targetBorderColor = when {
        isPulseTarget -> AntiqueGold.copy(alpha = (pulseAlphaValue * 2f).coerceAtMost(0.7f))
        isSpokenTarget -> AntiqueGold.copy(alpha = 0.5f)
        highlightColor != null -> highlightColor.composeColor.copy(alpha = if (isSelected) 0.85f else 0.55f)
        isSelected -> AntiqueGold.copy(alpha = 0.4f)
        else -> Color.Transparent
    }

    val animatedBackgroundColor by animateColorAsState(
        targetValue = targetBackgroundColor,
        animationSpec = tween(280, easing = LinearOutSlowInEasing),
        label = "VerseBackgroundColor"
    )

    val animatedBorderColor by animateColorAsState(
        targetValue = targetBorderColor,
        animationSpec = tween(280, easing = LinearOutSlowInEasing),
        label = "VerseBorderColor"
    )

    val borderStroke = if (animatedBorderColor != Color.Transparent) {
        BorderStroke(1.dp, animatedBorderColor)
    } else null

    val rowShape = RoundedCornerShape(12.dp)
    Surface(
        onClick = onClick,
        shape = rowShape,
        color = animatedBackgroundColor,
        border = borderStroke,
        modifier = Modifier
            .fillMaxWidth()
            .spokenVerseHalo(isActive = isSpokenTarget, shape = rowShape)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.Top
        ) {
            val wordsOfChristColor = getWordsOfChristColor(currentTheme)
            val scriptureFont = if (useSerifScripture) ScriptureFontFamily else UiFontFamily

            val annotatedText = buildAnnotatedString {
                if (showVerseNumbers) {
                    withStyle(
                        style = SpanStyle(
                            color = AntiqueGold,
                            fontWeight = FontWeight.Bold,
                            fontFamily = UiFontFamily,
                            fontSize = (fontSizeSp * 0.85f).sp
                        )
                    ) {
                        append("${verse.verseNumber}  ")
                    }
                }

                if (wordsOfChristEnabled && verse.text.contains("<wj>")) {
                    var lastEnd = 0
                    for (match in WORDS_OF_CHRIST_REGEX.findAll(verse.text)) {
                        val start = match.range.first
                        val end = match.range.last + 1
                        val spokenText = match.groupValues[1]

                        if (start > lastEnd) {
                            val normalText = verse.text.substring(lastEnd, start)
                            withStyle(
                                style = SpanStyle(
                                    color = MaterialTheme.colorScheme.onBackground,
                                    fontFamily = scriptureFont,
                                    fontSize = fontSizeSp.sp
                                )
                            ) {
                                append(normalText)
                            }
                        }

                        withStyle(
                            style = SpanStyle(
                                color = wordsOfChristColor,
                                fontFamily = scriptureFont,
                                fontSize = fontSizeSp.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        ) {
                            append(spokenText)
                        }
                        lastEnd = end
                    }

                    if (lastEnd < verse.text.length) {
                        val normalText = verse.text.substring(lastEnd)
                        withStyle(
                            style = SpanStyle(
                                color = MaterialTheme.colorScheme.onBackground,
                                fontFamily = scriptureFont,
                                fontSize = fontSizeSp.sp
                            )
                        ) {
                            append(normalText)
                        }
                    }
                } else {
                    val cleanText = verse.plainText
                    withStyle(
                        style = SpanStyle(
                            color = MaterialTheme.colorScheme.onBackground,
                            fontFamily = scriptureFont,
                            fontSize = fontSizeSp.sp
                        )
                    ) {
                        append(cleanText)
                    }
                }
            }

            Text(
                text = annotatedText,
                style = TextStyle(
                    lineHeight = (fontSizeSp * lineSpacingMode.multiplier).sp
                ),
                modifier = Modifier.weight(1f)
            )

            if (!cleanReaderMode && (hasStudyNote || !annotation?.noteText.isNullOrEmpty() || hasCrossReferences)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (hasStudyNote) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = AntiqueGold.copy(alpha = 0.22f),
                            border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.45f)),
                            modifier = Modifier.padding(top = 4.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.School,
                                    contentDescription = "Study Note",
                                    tint = AntiqueGold,
                                    modifier = Modifier.size(11.dp)
                                )
                                Text(
                                    text = "Study",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = AntiqueGold
                                )
                            }
                        }
                    }

                    if (!annotation?.noteText.isNullOrEmpty()) {
                        Box(
                            modifier = Modifier
                                .padding(top = 4.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(AntiqueGold.copy(alpha = 0.18f))
                                .padding(horizontal = 6.dp, vertical = 3.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.EditNote,
                                contentDescription = "Personal Study Note",
                                tint = AntiqueGold,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }

                    if (hasCrossReferences) {
                        Box(
                            modifier = Modifier
                                .padding(top = 4.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(AntiqueGold.copy(alpha = 0.18f))
                                .padding(horizontal = 6.dp, vertical = 3.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CrossThreadsMark(
                                modifier = Modifier.size(13.dp),
                                tint = AntiqueGold
                            )
                        }
                    }
                }
            }
        }
    }
}
