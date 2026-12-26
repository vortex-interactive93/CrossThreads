package com.crossthreads.bible.ui.reader

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.ViewColumn
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.crossthreads.bible.data.model.BibleVerse
import com.crossthreads.bible.data.model.CrossReference
import com.crossthreads.bible.data.repository.ThreadConnectionClassifier
import com.crossthreads.bible.data.repository.ThreadConnectionType
import com.crossthreads.bible.ui.theme.AntiqueGold
import com.crossthreads.bible.ui.theme.ScriptureFontFamily
import com.crossthreads.bible.ui.theme.ThemeMode
import java.util.Locale

private val OT_BOOK_IDS = setOf(
    "GEN", "EXO", "LEV", "NUM", "DEU", "JOS", "JDG", "RUT", "1SA", "2SA",
    "1KI", "2KI", "1CH", "2CH", "EZR", "NEH", "EST", "JOB", "PSA", "PRO",
    "ECC", "SNG", "ISA", "JER", "LAM", "EZK", "EZE", "DAN", "HOS", "JOL", "AMO",
    "OBA", "JON", "JNH", "MIC", "NAM", "HAB", "ZEP", "HAG", "ZEC", "MAL"
)

internal fun isOldTestament(bookId: String): Boolean {
    return OT_BOOK_IDS.contains(bookId.uppercase(Locale.US))
}

internal fun getThreadRelationshipBadge(
    originBookId: String,
    targetBookId: String,
    votes: Int
): Pair<String, Boolean> {
    val originOt = isOldTestament(originBookId)
    val targetOt = isOldTestament(targetBookId)

    val label = when {
        originOt && !targetOt -> "NT Fulfillment"
        !originOt && targetOt -> "OT Shadow"
        originOt && targetOt -> "OT Parallel"
        else -> "NT Parallel"
    }

    val isKeyThread = votes >= 100
    val fullLabel = if (isKeyThread) "$label · Key Thread" else label
    return Pair(fullLabel, isKeyThread)
}

@Composable
internal fun ThreadTestamentFilterRow(
    connectedVerses: List<Pair<CrossReference, BibleVerse>>,
    selectedThreadTestament: String,
    onSelectTestament: (String) -> Unit
) {
    val otCount = remember(connectedVerses) { connectedVerses.count { isOldTestament(it.second.bookId) } }
    val ntCount = remember(connectedVerses) { connectedVerses.count { !isOldTestament(it.second.bookId) } }

    val testaments = listOf(
        Triple("ALL", "All", connectedVerses.size),
        Triple("OT", "Old Testament", otCount),
        Triple("NT", "New Testament", ntCount)
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        testaments.forEach { (code, label, count) ->
            val isSelected = selectedThreadTestament == code
            val chipBg by animateColorAsState(
                targetValue = if (isSelected) AntiqueGold.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant,
                label = "ThChipBg"
            )
            val chipBorder by animateColorAsState(
                targetValue = if (isSelected) AntiqueGold else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                label = "ThChipBorder"
            )

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = chipBg,
                border = BorderStroke(1.dp, chipBorder),
                modifier = Modifier
                    .weight(1f)
                    .clickable { onSelectTestament(code) }
            ) {
                Box(
                    modifier = Modifier.padding(vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "$label ($count)",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        fontSize = 10.5.sp,
                        color = if (isSelected) AntiqueGold else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
internal fun CrossReferenceCard(
    originBookId: String,
    ref: CrossReference,
    targetVerse: BibleVerse,
    currentTheme: ThemeMode,
    wordsOfChristEnabled: Boolean,
    originCanonicalKey: String = originBookId,
    originPlainText: String = "",
    onJumpToVerse: () -> Unit,
    onOpenSideBySide: (() -> Unit)? = null
) {
    val wordsOfChristColor = getWordsOfChristColor(currentTheme)
    val classification = remember(originCanonicalKey, targetVerse.canonicalKey, ref.votes, originPlainText, targetVerse.plainText) {
        ThreadConnectionClassifier.classify(
            originCanonicalKey = originCanonicalKey,
            targetCanonicalKey = targetVerse.canonicalKey,
            votes = ref.votes,
            originText = originPlainText,
            targetText = targetVerse.plainText
        )
    }
    val badgeLabel = classification.label
    val isKeyThread = classification.isProminent

    val badgeBgColor = when (classification.type) {
        ThreadConnectionType.DIRECT_QUOTE -> AntiqueGold.copy(alpha = 0.28f)
        ThreadConnectionType.ALLUSION_ECHO,
        ThreadConnectionType.GOSPEL_PARALLEL -> AntiqueGold.copy(alpha = 0.20f)
        ThreadConnectionType.TESTAMENT_PARALLEL -> AntiqueGold.copy(alpha = 0.14f)
        ThreadConnectionType.THEMATIC -> MaterialTheme.colorScheme.surfaceVariant
    }
    val badgeBorderColor = when (classification.type) {
        ThreadConnectionType.DIRECT_QUOTE -> AntiqueGold
        ThreadConnectionType.ALLUSION_ECHO,
        ThreadConnectionType.GOSPEL_PARALLEL -> AntiqueGold.copy(alpha = 0.6f)
        ThreadConnectionType.TESTAMENT_PARALLEL -> AntiqueGold.copy(alpha = 0.38f)
        ThreadConnectionType.THEMATIC -> MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
    }
    val badgeTextColor = if (classification.type == ThreadConnectionType.THEMATIC) {
        MaterialTheme.colorScheme.onSurfaceVariant
    } else if (isKeyThread) {
        AntiqueGold
    } else {
        MaterialTheme.colorScheme.onSurface
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        tonalElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = targetVerse.verseKey,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = AntiqueGold
                )

                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = badgeBgColor,
                    border = BorderStroke(1.dp, badgeBorderColor)
                ) {
                    Text(
                        text = badgeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (isKeyThread) FontWeight.Bold else FontWeight.SemiBold,
                        color = badgeTextColor,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.5.dp)
                    )
                }
            }

            Text(
                text = buildWordsOfChristAnnotatedText(
                    rawText = targetVerse.text,
                    wordsOfChristEnabled = wordsOfChristEnabled,
                    wordsOfChristColor = wordsOfChristColor,
                    normalColor = MaterialTheme.colorScheme.onSurface
                ),
                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = ScriptureFontFamily),
                color = MaterialTheme.colorScheme.onSurface
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (onOpenSideBySide != null) {
                    OutlinedButton(
                        onClick = onOpenSideBySide,
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.45f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = AntiqueGold)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ViewColumn,
                            contentDescription = "Open Side by Side",
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("Split", maxLines = 1)
                    }
                }

                OutlinedButton(
                    onClick = onJumpToVerse,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.5f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = AntiqueGold)
                ) {
                    Icon(
                        imageVector = Icons.Default.Explore,
                        contentDescription = "Jump to Verse",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Jump to Verse", maxLines = 1)
                }
            }
        }
    }
}
