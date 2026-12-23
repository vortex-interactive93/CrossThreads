package com.crossthreads.bible.ui.insights

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.crossthreads.bible.data.model.DidYouKnowCard
import com.crossthreads.bible.data.model.ScriptureScene
import com.crossthreads.bible.data.model.ScriptureScenesCatalog
import com.crossthreads.bible.ui.common.rememberIsWideStudySpread
import com.crossthreads.bible.ui.common.scriptoriumScrollStabilizer
import com.crossthreads.bible.ui.theme.AntiqueGold
import com.crossthreads.bible.ui.theme.CrossThreadsMark
import com.crossthreads.bible.ui.theme.ScriptureFontFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun VisualScenesList(
    onNavigateToVerse: (String, Int, Int) -> Unit,
    onSelectScene: (ScriptureScene) -> Unit,
    modifier: Modifier = Modifier
) {
    val isWideSpread = rememberIsWideStudySpread()

    LazyColumn(
        modifier = modifier.scriptoriumScrollStabilizer(),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "visual_scenes_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "ILLUMINATED SCRIPTURE SCENES (${ScriptureScenesCatalog.allScenes.size})",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (isWideSpread) {
            val rows = ScriptureScenesCatalog.allScenes.chunked(2)
            items(rows, key = { row -> "visual_row_${row.first().id}" }) { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    row.forEach { scene ->
                        VisualSceneCard(
                            scene = scene,
                            onNavigateToVerse = onNavigateToVerse,
                            onSelectScene = onSelectScene,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (row.size == 1) Spacer(modifier = Modifier.weight(1f))
                }
            }
        } else {
            items(ScriptureScenesCatalog.allScenes, key = { "visual_scene_${it.id}" }) { scene ->
                VisualSceneCard(
                    scene = scene,
                    onNavigateToVerse = onNavigateToVerse,
                    onSelectScene = onSelectScene
                )
            }
        }
    }
}

@Composable
private fun VisualSceneCard(
    scene: ScriptureScene,
    onNavigateToVerse: (String, Int, Int) -> Unit,
    onSelectScene: (ScriptureScene) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = { onSelectScene(scene) },
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.45f)),
        tonalElevation = 3.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Image(
                painter = painterResource(scene.drawableRes),
                contentDescription = scene.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(4f / 3f)
                    .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp))
            )

            HorizontalDivider(
                color = AntiqueGold.copy(alpha = 0.35f),
                thickness = 1.dp
            )

            Column(
                modifier = Modifier
                    .padding(18.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = AntiqueGold.copy(alpha = 0.18f)
                    ) {
                        Text(
                            text = "ILLUMINATED SCENE",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            fontSize = 9.sp,
                            color = AntiqueGold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }

                    Text(
                        text = scene.referenceLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Text(
                    text = scene.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = ScriptureFontFamily),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Text(
                    text = scene.summary,
                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = ScriptureFontFamily),
                    fontStyle = FontStyle.Italic,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 22.sp
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = { onNavigateToVerse(scene.bookId, scene.chapter, scene.verseNumber) },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.5f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = AntiqueGold),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.MenuBook,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Read in Context", fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    }

                    Button(
                        onClick = { onSelectScene(scene) },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AntiqueGold),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lightbulb,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Explore Scene", fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun InsightDeckList(
    cards: List<DidYouKnowCard>,
    totalInsightsCount: Int,
    readCount: Int,
    isInsightRead: (String) -> Boolean,
    refreshTrigger: Int,
    onMarkReadAndNavigate: (DidYouKnowCard) -> Unit,
    onMarkReadAndOpenThread: (DidYouKnowCard) -> Unit,
    modifier: Modifier = Modifier
) {
    val isWideSpread = rememberIsWideStudySpread()

    LazyColumn(
        modifier = modifier.scriptoriumScrollStabilizer(),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "insights_stats_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "INSIGHTS EXPLORED ($readCount / $totalInsightsCount)",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (isWideSpread) {
            val rows = cards.chunked(2)
            items(rows, key = { row -> "insight_row_${row.first().id}" }) { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    row.forEach { card ->
                        InsightCard(
                            card = card,
                            isInsightRead = isInsightRead,
                            refreshTrigger = refreshTrigger,
                            onMarkReadAndNavigate = onMarkReadAndNavigate,
                            onMarkReadAndOpenThread = onMarkReadAndOpenThread,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (row.size == 1) Spacer(modifier = Modifier.weight(1f))
                }
            }
        } else {
            items(cards, key = { "insight_card_${it.id}" }) { card ->
                InsightCard(
                    card = card,
                    isInsightRead = isInsightRead,
                    refreshTrigger = refreshTrigger,
                    onMarkReadAndNavigate = onMarkReadAndNavigate,
                    onMarkReadAndOpenThread = onMarkReadAndOpenThread
                )
            }
        }
    }
}

@Composable
private fun InsightCard(
    card: DidYouKnowCard,
    isInsightRead: (String) -> Boolean,
    refreshTrigger: Int,
    onMarkReadAndNavigate: (DidYouKnowCard) -> Unit,
    onMarkReadAndOpenThread: (DidYouKnowCard) -> Unit,
    modifier: Modifier = Modifier
) {
    val isExplored = remember(card.id, refreshTrigger) { isInsightRead(card.id) }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.45f)),
        tonalElevation = 3.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            val imageResId = card.imageResId
            if (imageResId != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(4f / 3f)
                        .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp))
                ) {
                    Image(
                        painter = painterResource(imageResId),
                        contentDescription = card.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                HorizontalDivider(
                    color = AntiqueGold.copy(alpha = 0.35f),
                    thickness = 1.dp
                )
            }

            Column(
                modifier = Modifier
                    .padding(18.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = AntiqueGold.copy(alpha = 0.18f)
                    ) {
                        Text(
                            text = card.category.title.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            fontSize = 9.sp,
                            color = AntiqueGold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (isExplored) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = AntiqueGold.copy(alpha = 0.18f),
                                border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.4f))
                            ) {
                                Text(
                                    text = "EXPLORED",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 9.sp,
                                    color = AntiqueGold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }

                        Text(
                            text = card.scriptureReference,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Text(
                    text = card.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = ScriptureFontFamily),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Text(
                    text = card.factSummary,
                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = ScriptureFontFamily),
                    fontStyle = FontStyle.Italic,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 22.sp
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = { onMarkReadAndNavigate(card) },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.5f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = AntiqueGold),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.MenuBook,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Read Context", fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    }

                    Button(
                        onClick = { onMarkReadAndOpenThread(card) },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AntiqueGold),
                        modifier = Modifier.weight(1f)
                    ) {
                        CrossThreadsMark(
                            modifier = Modifier.size(14.dp),
                            tint = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Explore Threads", fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                }
            }
        }
    }
}
