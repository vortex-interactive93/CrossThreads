package com.crossthreads.bible.ui.insights

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.crossthreads.bible.data.model.InsightCategory
import com.crossthreads.bible.data.model.TriviaSessionState
import com.crossthreads.bible.data.repository.ScriptureInsightsRepository
import com.crossthreads.bible.ui.common.scriptoriumScrollStabilizer
import com.crossthreads.bible.ui.theme.AntiqueGold
import com.crossthreads.bible.ui.theme.ScriptureFontFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ColumnScope.TriviaRoundView(
    category: InsightCategory,
    repo: ScriptureInsightsRepository,
    triviaState: TriviaSessionState,
    completedCount: Int,
    correctCount: Int,
    onTriviaStateChange: (TriviaSessionState) -> Unit,
    onNavigateToVerseFromTrivia: (String, Int, Int, Int) -> Unit,
    onRefreshStats: () -> Unit
) {
    val roundQuestions = remember(category, triviaState.category, triviaState.roundQuestions) {
        if (triviaState.roundQuestions.isNotEmpty() && triviaState.category == category) {
            triviaState.roundQuestions
        } else {
            repo.generateTriviaRound(category, 5)
        }
    }

    val currentQuestionIndex = triviaState.currentQuestionIndex
    val selectedOptionIndex = triviaState.selectedOptionIndex
    val isAnswerSubmitted = triviaState.isAnswerSubmitted
    val roundCorrectCount = triviaState.roundCorrectCount
    val isRoundComplete = triviaState.isRoundComplete

    fun startNewRound() {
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

    LaunchedEffect(category) {
        if (triviaState.roundQuestions.isEmpty() || triviaState.category != category) {
            startNewRound()
        }
    }

    if (roundQuestions.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "No trivia questions found for this topic.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .weight(1f)
            .verticalScroll(rememberScrollState())
            .scriptoriumScrollStabilizer(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        val totalBankCount = remember(category) { repo.getTotalTriviaCount(category) }

        // Stats Banner
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "TRIVIA STATS (BANK: $totalBankCount)",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = AntiqueGold,
                    letterSpacing = 1.sp
                )

                Text(
                    text = "$completedCount Answered • $correctCount Correct",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (isRoundComplete) {
            // End of Round Celebration Screen
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.5f)),
                tonalElevation = 4.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.EmojiEvents,
                        contentDescription = "Round Complete",
                        tint = AntiqueGold,
                        modifier = Modifier.size(56.dp)
                    )

                    Text(
                        text = "5-Question Round Complete!",
                        style = MaterialTheme.typography.titleLarge.copy(fontFamily = ScriptureFontFamily),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    val percent = if (roundQuestions.isNotEmpty()) (roundCorrectCount * 100) / roundQuestions.size else 0
                    Text(
                        text = "$roundCorrectCount / ${roundQuestions.size} Correct ($percent%)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = AntiqueGold
                    )

                    Text(
                        text = when {
                            percent >= 80 -> "Outstanding Scripture knowledge! Your deep study shines brightly."
                            percent >= 60 -> "Great job! Keep exploring scripture threads and strengthening your foundations."
                            else -> "Good practice! Tap 'Read in Context' on any question to anchor your learning in the BSB text."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )

                    Button(
                        onClick = {
                            startNewRound()
                            onRefreshStats()
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AntiqueGold),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Play Another 5",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Play Another 5 Questions", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }
        } else {
            val safeIndex = currentQuestionIndex.coerceIn(0, roundQuestions.size - 1)
            val question = roundQuestions[safeIndex]

            // Question Progress Bar
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "QUESTION ${safeIndex + 1} OF ${roundQuestions.size}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = AntiqueGold,
                        letterSpacing = 1.sp
                    )

                    Text(
                        text = "Score: $roundCorrectCount",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                LinearProgressIndicator(
                    progress = { (safeIndex + 1).toFloat() / roundQuestions.size.toFloat() },
                    color = AntiqueGold,
                    trackColor = AntiqueGold.copy(alpha = 0.18f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(CircleShape)
                )
            }

            // Question Card
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                tonalElevation = 3.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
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
                                text = question.category.title.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                fontSize = 9.sp,
                                color = AntiqueGold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }

                        if (isAnswerSubmitted) {
                            Text(
                                text = question.scriptureReference,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Text(
                        text = question.question,
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = ScriptureFontFamily),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        question.options.forEachIndexed { idx, optionText ->
                            val isCorrectIndex = idx == question.correctIndex
                            val isUserSelected = selectedOptionIndex == idx

                            val optionBgColor = when {
                                !isAnswerSubmitted -> MaterialTheme.colorScheme.surfaceVariant
                                isCorrectIndex -> Color(0xFF2E7D32).copy(alpha = 0.22f)
                                isUserSelected -> Color(0xFFC62828).copy(alpha = 0.22f)
                                else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                            }

                            val optionBorderColor = when {
                                !isAnswerSubmitted -> MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                                isCorrectIndex -> Color(0xFF2E7D32)
                                isUserSelected -> Color(0xFFC62828)
                                else -> Color.Transparent
                            }

                            val optionTextColor = when {
                                !isAnswerSubmitted -> MaterialTheme.colorScheme.onSurface
                                isCorrectIndex -> Color(0xFF2E7D32)
                                isUserSelected -> Color(0xFFC62828)
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            }

                            val optionFontWeight = when {
                                !isAnswerSubmitted -> FontWeight.Normal
                                isCorrectIndex || isUserSelected -> FontWeight.Bold
                                else -> FontWeight.Normal
                            }

                            val isOptionClickable = !isAnswerSubmitted && selectedOptionIndex == null

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = optionBgColor,
                                border = BorderStroke(1.dp, optionBorderColor),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(enabled = isOptionClickable) {
                                        if (!isAnswerSubmitted && selectedOptionIndex == null) {
                                            val isCorrect = idx == question.correctIndex
                                            val newCorrectCount = roundCorrectCount + (if (isCorrect) 1 else 0)
                                            repo.recordTriviaAnswer(question.id, isCorrect)

                                            onTriviaStateChange(
                                                triviaState.copy(
                                                    category = category,
                                                    roundQuestions = roundQuestions,
                                                    currentQuestionIndex = safeIndex,
                                                    selectedOptionIndex = idx,
                                                    isAnswerSubmitted = true,
                                                    roundCorrectCount = newCorrectCount
                                                )
                                            )
                                            onRefreshStats()
                                        }
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = optionBorderColor.copy(alpha = 0.2f),
                                        modifier = Modifier.size(24.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = ('A' + idx).toString(),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = optionTextColor
                                            )
                                        }
                                    }

                                    Text(
                                        text = optionText,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = optionFontWeight,
                                        color = optionTextColor,
                                        modifier = Modifier.weight(1f)
                                    )

                                    if (isAnswerSubmitted) {
                                        if (isCorrectIndex) {
                                            Icon(
                                                imageVector = Icons.Default.CheckCircle,
                                                contentDescription = "Correct",
                                                tint = Color(0xFF2E7D32),
                                                modifier = Modifier.size(20.dp)
                                            )
                                        } else if (isUserSelected) {
                                            Icon(
                                                imageVector = Icons.Default.Close,
                                                contentDescription = "Incorrect",
                                                tint = Color(0xFFC62828),
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (isAnswerSubmitted) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                            border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Lightbulb,
                                        contentDescription = "Explanation",
                                        tint = AntiqueGold,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "EXPLANATION",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = AntiqueGold,
                                        letterSpacing = 1.sp
                                    )
                                }

                                Text(
                                    text = question.explanation,
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = ScriptureFontFamily),
                                    fontStyle = FontStyle.Italic,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = {
                                    onNavigateToVerseFromTrivia(
                                        question.bookId,
                                        question.chapter,
                                        question.verseNumber,
                                        safeIndex
                                    )
                                },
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
                                Text("Read in Context", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }

                            Button(
                                onClick = {
                                    if (safeIndex + 1 < roundQuestions.size) {
                                        onTriviaStateChange(
                                            triviaState.copy(
                                                currentQuestionIndex = safeIndex + 1,
                                                selectedOptionIndex = null,
                                                isAnswerSubmitted = false
                                            )
                                        )
                                    } else {
                                        onTriviaStateChange(
                                            triviaState.copy(
                                                isRoundComplete = true
                                            )
                                        )
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = AntiqueGold),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = if (safeIndex + 1 < roundQuestions.size) "Next Question" else "See Results",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
