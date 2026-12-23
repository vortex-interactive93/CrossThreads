package com.crossthreads.bible.ui.reader

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.crossthreads.bible.data.model.BibleVerse
import com.crossthreads.bible.data.repository.BibleTranslation
import com.crossthreads.bible.data.repository.CrisisCareMatcher
import com.crossthreads.bible.data.repository.ScriptoriumAiRepository
import com.crossthreads.bible.data.repository.ScriptoriumAiResult
import com.crossthreads.bible.data.repository.ScriptoriumQuickPrompt
import com.crossthreads.bible.ui.theme.AntiqueGold
import com.crossthreads.bible.ui.theme.ScriptureFontFamily
import com.crossthreads.bible.ui.theme.UiFontFamily
import kotlinx.coroutines.launch

/**
 * Non-bouncing Scriptorium Dialog Sheet for the AI Passage Companion ("Ask the Scriptorium").
 * Grounded strictly in the open verse, backed by the encrypted Cloudflare Worker proxy.
 */
@Composable
fun AskScriptoriumSheet(
    verse: BibleVerse,
    activeTranslation: BibleTranslation = BibleTranslation.BSB,
    onDismissRequest: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val aiRepo = remember(context) { ScriptoriumAiRepository(context) }

    var customQuestion by remember { mutableStateOf("") }
    var activePromptTitle by remember { mutableStateOf<String?>(null) }
    var isLoading by remember { mutableStateOf(false) }
    var aiResult by remember { mutableStateOf<ScriptoriumAiResult?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showCrisisBanner by remember { mutableStateOf(false) }
    var reportedCurrentAnswer by remember { mutableStateOf(false) }

    fun submitQuestion(displayTitle: String, prompt: String, modeId: String?) {
        reportedCurrentAnswer = false
        if (CrisisCareMatcher.isCrisisQuery(prompt)) {
            showCrisisBanner = true
            aiResult = null
            errorMessage = null
            return
        }
        showCrisisBanner = false
        activePromptTitle = displayTitle
        isLoading = true
        errorMessage = null
        coroutineScope.launch {
            val res = aiRepo.askPassage(
                reference = verse.verseKey,
                verseText = verse.plainText,
                translation = activeTranslation.code,
                question = prompt,
                mode = modeId
            )
            isLoading = false
            res.onSuccess { result ->
                aiResult = result
            }.onFailure { err ->
                errorMessage = err.message ?: "Unable to reach the Scriptorium companion right now."
            }
        }
    }

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.55f))
                .clickable { onDismissRequest() }
        ) {
            Surface(
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.25f)),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .fillMaxHeight(0.90f)
                    .clickable(enabled = false) {}
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Header
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 20.dp, end = 12.dp, top = 16.dp, bottom = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = AntiqueGold,
                                modifier = Modifier.size(20.dp)
                            )
                            Column {
                                Text(
                                    text = "Ask the Scriptorium",
                                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = UiFontFamily),
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${verse.verseKey} · ${activeTranslation.code} Passage Companion",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AntiqueGold.copy(alpha = 0.85f)
                                )
                            }
                        }

                        IconButton(onClick = onDismissRequest) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    HorizontalDivider(color = AntiqueGold.copy(alpha = 0.22f))

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .weight(1f),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Anchor Verse Card
                        item(key = "ask_anchor_${verse.canonicalKey}") {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = verse.verseKey,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = AntiqueGold
                                    )
                                    Text(
                                        text = verse.plainText,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontFamily = ScriptureFontFamily,
                                            fontStyle = FontStyle.Italic,
                                            lineHeight = 22.sp
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }

                        // 4 Quick-Study Presets
                        item(key = "ask_presets_row") {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "QUICK STUDY PROMPTS",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.9.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    items(
                                        items = ScriptoriumQuickPrompt.entries,
                                        key = { "ask_preset_${it.modeId}" }
                                    ) { preset ->
                                        val isActive = activePromptTitle == preset.label
                                        Surface(
                                            onClick = {
                                                if (!isLoading) {
                                                    submitQuestion(preset.label, preset.prompt, preset.modeId)
                                                }
                                            },
                                            shape = RoundedCornerShape(12.dp),
                                            color = if (isActive) AntiqueGold.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant,
                                            border = BorderStroke(
                                                1.dp,
                                                if (isActive) AntiqueGold else AntiqueGold.copy(alpha = 0.4f)
                                            )
                                        ) {
                                            Text(
                                                text = preset.label,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (isActive) AntiqueGold else MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Custom Question Input
                        item(key = "ask_custom_input") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = customQuestion,
                                    onValueChange = { if (it.length <= 300) customQuestion = it },
                                    placeholder = {
                                        Text(
                                            text = "Ask a question about this verse...",
                                            fontSize = 13.sp
                                        )
                                    },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                                    keyboardActions = KeyboardActions(
                                        onSend = {
                                            val q = customQuestion.trim()
                                            if (q.length >= 3 && !isLoading) {
                                                submitQuestion(q, q, null)
                                            }
                                        }
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = AntiqueGold,
                                        unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                                        focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                                    ),
                                    modifier = Modifier.weight(1f)
                                )

                                Button(
                                    onClick = {
                                        val q = customQuestion.trim()
                                        if (q.length >= 3 && !isLoading) {
                                            submitQuestion(q, q, null)
                                        }
                                    },
                                    enabled = customQuestion.trim().length >= 3 && !isLoading,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = AntiqueGold,
                                        contentColor = Color(0xFF0B0B0D)
                                    ),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Send,
                                        contentDescription = "Ask",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        // Crisis Care Guard
                        if (showCrisisBanner) {
                            item(key = "ask_crisis_guard") {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = Color(0xFF241616),
                                    border = BorderStroke(1.dp, Color(0xFFE06C65).copy(alpha = 0.7f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Text(
                                            text = "You Are Not Alone — Free Support Is Here",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFFF4F0E8)
                                        )
                                        Text(
                                            text = "Please reach out to someone who can walk with you right now. Call or text 988 (Suicide & Crisis Lifeline) anytime, 24/7.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color(0xFFE5E0D6)
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Button(
                                                onClick = {
                                                    try {
                                                        context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:988")))
                                                    } catch (_: Exception) {}
                                                },
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = Color(0xFFE06C65),
                                                    contentColor = Color(0xFF0B0B0D)
                                                ),
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(15.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("Call 988", fontWeight = FontWeight.Bold)
                                            }
                                            OutlinedButton(
                                                onClick = {
                                                    try {
                                                        context.startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:988")))
                                                    } catch (_: Exception) {}
                                                },
                                                border = BorderStroke(1.dp, Color(0xFFE06C65).copy(alpha = 0.7f)),
                                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFF4F0E8)),
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(Icons.Default.Sms, contentDescription = null, modifier = Modifier.size(15.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("Text 988", fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Loading Indicator
                        if (isLoading) {
                            item(key = "ask_loading_state") {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                    border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.25f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(18.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        CircularProgressIndicator(
                                            color = AntiqueGold,
                                            strokeWidth = 2.dp,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Text(
                                            text = "Exploring ${verse.verseKey}...",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        // Error Banner
                        errorMessage?.let { err ->
                            item(key = "ask_error_state") {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                    border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.4f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = err,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(14.dp)
                                    )
                                }
                            }
                        }

                        // Answer Card
                        aiResult?.let { result ->
                            item(key = "ask_answer_card") {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = AntiqueGold.copy(alpha = 0.08f),
                                    border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.45f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = activePromptTitle ?: "Study Reflection",
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = AntiqueGold,
                                                modifier = Modifier.weight(1f)
                                            )
                                            IconButton(
                                                onClick = {
                                                    val shareText = "${verse.verseKey} — ${activePromptTitle ?: "Study Note"}\n\n${result.answer}\n\n— CrossThreads Bible"
                                                    val intent = Intent(Intent.ACTION_SEND).apply {
                                                        type = "text/plain"
                                                        putExtra(Intent.EXTRA_TEXT, shareText)
                                                    }
                                                    context.startActivity(Intent.createChooser(intent, "Share Study Insight"))
                                                },
                                                modifier = Modifier.size(30.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Share,
                                                    contentDescription = "Share insight",
                                                    tint = AntiqueGold,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }

                                        Text(
                                            text = result.answer,
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontFamily = ScriptureFontFamily,
                                                lineHeight = 23.sp
                                            ),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )

                                        HorizontalDivider(color = AntiqueGold.copy(alpha = 0.18f))

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = if (result.cached) "Saved offline · Always verify with Scripture" else "AI Study Aid · Always verify with Scripture",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontSize = 10.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.weight(1f)
                                            )
                                            result.remainingToday?.let { rem ->
                                                Text(
                                                    text = "$rem left today",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontSize = 10.sp,
                                                    color = AntiqueGold.copy(alpha = 0.85f)
                                                )
                                            }
                                        }

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.End,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            if (reportedCurrentAnswer) {
                                                Text(
                                                    text = "Flagged for review — thank you for helping keep study notes accurate.",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontSize = 10.sp,
                                                    color = AntiqueGold
                                                )
                                            } else {
                                                Row(
                                                    modifier = Modifier
                                                        .clickable { reportedCurrentAnswer = true }
                                                        .padding(vertical = 2.dp, horizontal = 4.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Flag,
                                                        contentDescription = "Report inaccurate AI response",
                                                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                                                        modifier = Modifier.size(12.dp)
                                                    )
                                                    Text(
                                                        text = "Report inaccurate response",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontSize = 10.sp,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        item(key = "ask_bottom_spacer") {
                            Spacer(modifier = Modifier.height(14.dp))
                        }
                    }
                }
            }
        }
    }
}
