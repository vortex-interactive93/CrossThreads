package com.crossthreads.bible.ui.insights

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.crossthreads.bible.data.model.InsightCategory
import com.crossthreads.bible.data.model.ScriptureScene
import com.crossthreads.bible.data.model.TriviaSessionState
import com.crossthreads.bible.di.rememberAppContainer
import com.crossthreads.bible.ui.common.SceneDetailDialog
import com.crossthreads.bible.ui.theme.AntiqueGold

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScriptureInsightsScreen(
    triviaState: TriviaSessionState = TriviaSessionState(),
    activeInsightsMode: Int = 0,
    showModeToggle: Boolean = true,
    onInsightsModeChange: (Int) -> Unit = {},
    onTriviaStateChange: (TriviaSessionState) -> Unit = {},
    onNavigateToVerseFromTrivia: (String, Int, Int, Int) -> Unit = { _, _, _, _ -> },
    onNavigateToVerse: (String, Int, Int) -> Unit,
    onOpenThread: (String, Int, Int, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val repo = rememberAppContainer().scriptureInsightsRepository

    var selectedCategory by remember { mutableStateOf(triviaState.category) }
    var activeGameMode by remember { mutableIntStateOf(0) } // 0 = Trivia, 1 = Connect Thread, 2 = Who Said It?
    var refreshTrigger by remember { mutableIntStateOf(0) }
    var selectedSceneForDetail by remember { mutableStateOf<ScriptureScene?>(null) }

    LaunchedEffect(activeInsightsMode) {
        if (activeInsightsMode == 1 && selectedCategory == InsightCategory.VISUAL_SCENES) {
            selectedCategory = InsightCategory.ALL
            val newQuestions = repo.generateTriviaRound(InsightCategory.ALL, 5)
            onTriviaStateChange(
                TriviaSessionState(
                    category = InsightCategory.ALL,
                    roundQuestions = newQuestions,
                    currentQuestionIndex = 0,
                    selectedOptionIndex = null,
                    isAnswerSubmitted = false,
                    roundCorrectCount = 0,
                    isRoundComplete = false
                )
            )
        }
    }

    val filteredInsights = remember(selectedCategory, refreshTrigger) {
        repo.getDidYouKnowCards(selectedCategory)
    }
    val readCount = remember(refreshTrigger) { repo.getReadInsightsCount() }
    val completedTriviaCount = remember(refreshTrigger) { repo.getCompletedTriviaCount() }
    val correctTriviaCount = remember(refreshTrigger) { repo.getCorrectTriviaCount() }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (showModeToggle) {
            InsightsModeToggle(
                activeInsightsMode = activeInsightsMode,
                onInsightsModeChange = onInsightsModeChange
            )
        }

        if (activeInsightsMode == 1) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val gameModes = listOf(
                    Triple(0, "Trivia (${repo.allTrivia.size})", "gm_trivia"),
                    Triple(1, "Connect Thread", "gm_thread"),
                    Triple(2, "Who Said It?", "gm_who")
                )
                gameModes.forEach { (idx, label, _) ->
                    val isSelected = activeGameMode == idx
                    Surface(
                        onClick = { activeGameMode = idx },
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) AntiqueGold.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, if (isSelected) AntiqueGold else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) AntiqueGold else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            modifier = Modifier
                                .padding(horizontal = 6.dp, vertical = 8.dp)
                                .fillMaxWidth(),
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                }
            }
        }

        if (activeInsightsMode == 0 || activeGameMode == 0) {
            val visibleCategories = remember(activeInsightsMode) {
                if (activeInsightsMode == 1) {
                    InsightCategory.entries.filter { it != InsightCategory.VISUAL_SCENES }
                } else {
                    InsightCategory.entries.toList()
                }
            }
            InsightsCategoryChips(
                categories = visibleCategories,
                selectedCategory = selectedCategory,
                onSelectCategory = { category ->
                    if (selectedCategory != category) {
                        selectedCategory = category
                        val newQuestions = repo.generateTriviaRound(category, 5)
                        onTriviaStateChange(
                            TriviaSessionState(
                                category = category,
                                roundQuestions = newQuestions,
                                currentQuestionIndex = 0,
                                selectedOptionIndex = null,
                                isAnswerSubmitted = false,
                                roundCorrectCount = 0,
                                isRoundComplete = false
                            )
                        )
                    }
                }
            )
        }

        if (activeInsightsMode == 0) {
            if (selectedCategory == InsightCategory.VISUAL_SCENES) {
                VisualScenesList(
                    onNavigateToVerse = onNavigateToVerse,
                    onSelectScene = { selectedSceneForDetail = it },
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f)
                )
            } else {
                InsightDeckList(
                    cards = filteredInsights,
                    totalInsightsCount = repo.allInsights.size,
                    readCount = readCount,
                    isInsightRead = { cardId -> repo.isInsightRead(cardId) },
                    refreshTrigger = refreshTrigger,
                    onMarkReadAndNavigate = { card ->
                        repo.markInsightRead(card.id)
                        refreshTrigger++
                        onNavigateToVerse(card.bookId, card.chapter, card.verseNumber)
                    },
                    onMarkReadAndOpenThread = { card ->
                        repo.markInsightRead(card.id)
                        refreshTrigger++
                        onOpenThread(card.bookId, card.chapter, card.verseNumber, card.anchorCanonicalKey)
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f)
                )
            }
        } else {
            when (activeGameMode) {
                1 -> ConnectTheThreadGameView(onNavigateToVerse = onNavigateToVerse)
                2 -> WhoSaidItGameView(onNavigateToVerse = onNavigateToVerse)
                else -> TriviaRoundView(
                    category = selectedCategory,
                    repo = repo,
                    triviaState = triviaState,
                    completedCount = completedTriviaCount,
                    correctCount = correctTriviaCount,
                    onTriviaStateChange = onTriviaStateChange,
                    onNavigateToVerseFromTrivia = onNavigateToVerseFromTrivia,
                    onRefreshStats = { refreshTrigger++ }
                )
            }
        }

        if (selectedSceneForDetail != null) {
            SceneDetailDialog(
                scene = selectedSceneForDetail!!,
                onNavigateToVerse = onNavigateToVerse,
                onDismissRequest = { selectedSceneForDetail = null }
            )
        }
    }
}

@Composable
private fun InsightsModeToggle(
    activeInsightsMode: Int,
    onInsightsModeChange: (Int) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            val isDeckMode = activeInsightsMode == 0
            val deckBg by animateColorAsState(
                targetValue = if (isDeckMode) AntiqueGold.copy(alpha = 0.22f) else Color.Transparent,
                label = "DeckBg"
            )
            val deckText by animateColorAsState(
                targetValue = if (isDeckMode) AntiqueGold else MaterialTheme.colorScheme.onSurfaceVariant,
                label = "DeckText"
            )

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = deckBg,
                border = BorderStroke(1.dp, if (isDeckMode) AntiqueGold else Color.Transparent),
                modifier = Modifier
                    .weight(1f)
                    .clickable { onInsightsModeChange(0) }
            ) {
                Row(
                    modifier = Modifier.padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Lightbulb,
                        contentDescription = null,
                        tint = deckText,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Did You Know?",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = deckText
                    )
                }
            }

            val isTriviaMode = activeInsightsMode == 1
            val triviaBg by animateColorAsState(
                targetValue = if (isTriviaMode) AntiqueGold.copy(alpha = 0.22f) else Color.Transparent,
                label = "TriviaBg"
            )
            val triviaText by animateColorAsState(
                targetValue = if (isTriviaMode) AntiqueGold else MaterialTheme.colorScheme.onSurfaceVariant,
                label = "TriviaText"
            )

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = triviaBg,
                border = BorderStroke(1.dp, if (isTriviaMode) AntiqueGold else Color.Transparent),
                modifier = Modifier
                    .weight(1f)
                    .clickable { onInsightsModeChange(1) }
            ) {
                Row(
                    modifier = Modifier.padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Psychology,
                        contentDescription = null,
                        tint = triviaText,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Scripture Trivia",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = triviaText
                    )
                }
            }
        }
    }
}

@Composable
private fun InsightsCategoryChips(
    categories: List<InsightCategory>,
    selectedCategory: InsightCategory,
    onSelectCategory: (InsightCategory) -> Unit
) {
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(end = 16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        items(categories, key = { "insight_cat_${it.name}" }) { category ->
            val isSelected = selectedCategory == category
            val chipBg by animateColorAsState(
                targetValue = if (isSelected) AntiqueGold.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant,
                label = "ChipBg"
            )
            val chipBorder by animateColorAsState(
                targetValue = if (isSelected) AntiqueGold else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                label = "ChipBorder"
            )
            val chipText by animateColorAsState(
                targetValue = if (isSelected) AntiqueGold else MaterialTheme.colorScheme.onSurfaceVariant,
                label = "ChipText"
            )

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = chipBg,
                border = BorderStroke(1.dp, chipBorder),
                modifier = Modifier.clickable { onSelectCategory(category) }
            ) {
                Text(
                    text = category.title,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    color = chipText,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        }
    }
}
