package com.crossthreads.bible.ui.reader

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import com.crossthreads.bible.data.model.BibleVerse
import com.crossthreads.bible.data.repository.BibleRepository
import com.crossthreads.bible.ui.theme.AntiqueGold
import com.crossthreads.bible.ui.theme.CrossThreadsMark
import com.crossthreads.bible.ui.theme.ScriptureFontFamily
import com.crossthreads.bible.ui.theme.ThemeMode
import com.crossthreads.bible.ui.theme.UiFontFamily
import com.crossthreads.bible.ui.theme.goldLeafFoilBorder
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream

enum class ShareCardStyle(
    val title: String,
    val containerBg: Color,
    val gradientBrush: Brush,
    val frameBorder: Color,
    val textColor: Color,
    val accentColor: Color,
    val wordsOfChristColor: Color
) {
    MIDNIGHT_GOLD(
        title = "Midnight",
        containerBg = Color(0xFF12141A),
        gradientBrush = Brush.radialGradient(
            colors = listOf(Color(0xFF2A2318), Color(0xFF12141A))
        ),
        frameBorder = Color(0xFFCFB53B).copy(alpha = 0.5f),
        textColor = Color(0xFFE6E1D6),
        accentColor = Color(0xFFCFB53B),
        wordsOfChristColor = Color(0xFFE06C65)
    ),
    WARM_PARCHMENT(
        title = "Parchment",
        containerBg = Color(0xFFFAF6EE),
        gradientBrush = Brush.radialGradient(
            colors = listOf(Color(0xFFFAF6EE), Color(0xFFEDE4D3))
        ),
        frameBorder = Color(0xFFC8B896),
        textColor = Color(0xFF2C2416),
        accentColor = Color(0xFF8C6D3B),
        wordsOfChristColor = Color(0xFF9E1B1B)
    ),
    SEPIA_SCRIPTORIUM(
        title = "Sepia",
        containerBg = Color(0xFFF2E6D0),
        gradientBrush = Brush.radialGradient(
            colors = listOf(Color(0xFFF2E6D0), Color(0xFFE2D1B3))
        ),
        frameBorder = Color(0xFF8F321E).copy(alpha = 0.4f),
        textColor = Color(0xFF2A1C14),
        accentColor = Color(0xFF8F321E),
        wordsOfChristColor = Color(0xFF8F321E)
    )
}

enum class ShareAspectRatio(
    val title: String,
    val ratio: Float
) {
    PORTRAIT("Portrait (4:5)", 4f / 5f),
    STORY("Story (9:16)", 9f / 16f)
}

@Composable
fun VerseShareCardDialog(
    verse: BibleVerse,
    initialTheme: ThemeMode = ThemeMode.DARK,
    wordsOfChristEnabled: Boolean = true,
    onDismissRequest: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var selectedStyle by remember {
        mutableStateOf(
            when (initialTheme) {
                ThemeMode.DARK -> ShareCardStyle.MIDNIGHT_GOLD
                ThemeMode.LIGHT -> ShareCardStyle.WARM_PARCHMENT
                ThemeMode.SEPIA -> ShareCardStyle.SEPIA_SCRIPTORIUM
            }
        )
    }

    var selectedRatio by remember { mutableStateOf(ShareAspectRatio.PORTRAIT) }
    var isCopied by remember { mutableStateOf(false) }

    val graphicsLayer = rememberGraphicsLayer()

    LaunchedEffect(isCopied) {
        if (isCopied) {
            delay(2000)
            isCopied = false
        }
    }

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .wrapContentHeight()
                .padding(vertical = 16.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Header Title + Close Button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = "Share Verse Card",
                            tint = AntiqueGold
                        )
                        Text(
                            text = "Share Verse Card",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    IconButton(onClick = onDismissRequest) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                HorizontalDivider()

                // Card Style Selector Pills
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "CARD THEME",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ShareCardStyle.entries.forEach { style ->
                            val isSelected = selectedStyle == style
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSelected) AntiqueGold.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(
                                    1.dp,
                                    if (isSelected) AntiqueGold else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { selectedStyle = style }
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = style.title,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) AntiqueGold else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                // Aspect Ratio Selector Pills
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "ASPECT RATIO",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ShareAspectRatio.entries.forEach { ratio ->
                            val isSelected = selectedRatio == ratio
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSelected) AntiqueGold.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(
                                    1.dp,
                                    if (isSelected) AntiqueGold else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { selectedRatio = ratio }
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = ratio.title,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) AntiqueGold else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                // Live Editorial Verse Card Preview
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val previewWidthFraction = if (selectedRatio == ShareAspectRatio.STORY) 0.72f else 0.92f

                    VerseCardCanvas(
                        verse = verse,
                        style = selectedStyle,
                        aspectRatio = selectedRatio,
                        wordsOfChristEnabled = wordsOfChristEnabled,
                        modifier = Modifier
                            .fillMaxWidth(previewWidthFraction)
                            .drawWithContent {
                                graphicsLayer.record {
                                    this@drawWithContent.drawContent()
                                }
                                drawContent()
                            }
                    )
                }

                // Action Buttons Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Copy Text & Threads Button
                    OutlinedButton(
                        onClick = {
                            coroutineScope.launch {
                                val shareText = buildThreadEnrichedShareText(context, verse)
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                val clip = ClipData.newPlainText("Scripture Verse", shareText)
                                clipboard.setPrimaryClip(clip)
                                isCopied = true
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.6f)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = if (isCopied) Icons.Default.Check else Icons.Default.ContentCopy,
                            contentDescription = "Copy Text",
                            tint = AntiqueGold,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (isCopied) "Copied!" else "Copy Text",
                            fontWeight = FontWeight.Bold,
                            color = AntiqueGold,
                            fontSize = 11.sp
                        )
                    }

                    // Share Text & Threads Button
                    OutlinedButton(
                        onClick = {
                            coroutineScope.launch {
                                val shareText = buildThreadEnrichedShareText(context, verse)
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, shareText)
                                }
                                val chooser = Intent.createChooser(sendIntent, "Share Scripture Text")
                                context.startActivity(chooser)
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.6f)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = "Share Text",
                            tint = AntiqueGold,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Share Text",
                            fontWeight = FontWeight.Bold,
                            color = AntiqueGold,
                            fontSize = 11.sp
                        )
                    }

                    // Primary Share Card Image Button
                    Button(
                        onClick = {
                            coroutineScope.launch {
                                try {
                                    val bitmap = graphicsLayer.toImageBitmap().asAndroidBitmap()
                                    val shareDir = File(context.cacheDir, "shared_verses").apply { mkdirs() }
                                    val imageFile = File(shareDir, "verse_${verse.canonicalKey.replace(":", "_")}_${System.currentTimeMillis()}.png")

                                    FileOutputStream(imageFile).use { out ->
                                        bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                                    }

                                    val contentUri = FileProvider.getUriForFile(
                                        context,
                                        "${context.packageName}.fileprovider",
                                        imageFile
                                    )

                                    val intent = Intent(Intent.ACTION_SEND).apply {
                                        type = "image/png"
                                        putExtra(Intent.EXTRA_STREAM, contentUri)
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }

                                    val chooser = Intent.createChooser(intent, "Share Scripture Card")
                                    context.startActivity(chooser)
                                } catch (e: Exception) {
                                    e.printStackTrace()
                                }
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AntiqueGold),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = "Share Image",
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Share Card",
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun VerseCardCanvas(
    verse: BibleVerse,
    style: ShareCardStyle,
    aspectRatio: ShareAspectRatio,
    wordsOfChristEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    val textLength = verse.plainText.length

    val fontSizeSp = when (aspectRatio) {
        ShareAspectRatio.STORY -> when {
            textLength < 70 -> 21.sp
            textLength < 140 -> 17.5.sp
            textLength < 220 -> 15.sp
            else -> 13.5.sp
        }
        ShareAspectRatio.PORTRAIT -> when {
            textLength < 70 -> 19.5.sp
            textLength < 140 -> 16.sp
            textLength < 220 -> 14.sp
            else -> 12.5.sp
        }
    }

    val outerPadding = if (aspectRatio == ShareAspectRatio.STORY) {
        PaddingValues(horizontal = 18.dp, vertical = 22.dp)
    } else {
        PaddingValues(horizontal = 16.dp, vertical = 16.dp)
    }

    val innerPadding = if (aspectRatio == ShareAspectRatio.STORY) {
        PaddingValues(horizontal = 12.dp, vertical = 18.dp)
    } else {
        PaddingValues(horizontal = 14.dp, vertical = 12.dp)
    }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = style.containerBg),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
        modifier = modifier
            .aspectRatio(aspectRatio.ratio)
            .goldLeafFoilBorder(
                shape = RoundedCornerShape(20.dp),
                borderWidth = 1.4.dp,
                alpha = 0.85f,
                animated = false
            )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(style.gradientBrush)
                .padding(outerPadding)
        ) {
            // Inner Frame
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .border(1.dp, style.frameBorder.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                    .padding(innerPadding)
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Top Decorative Thread Divider
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = if (aspectRatio == ShareAspectRatio.STORY) 6.dp else 0.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth(0.65f)
                        ) {
                            HorizontalDivider(
                                modifier = Modifier.weight(1f),
                                color = style.accentColor.copy(alpha = 0.4f),
                                thickness = 1.dp
                            )
                            CrossThreadsMark(
                                modifier = Modifier.size(14.dp),
                                tint = style.accentColor
                            )
                            HorizontalDivider(
                                modifier = Modifier.weight(1f),
                                color = style.accentColor.copy(alpha = 0.4f),
                                thickness = 1.dp
                            )
                        }
                    }

                    // Middle Verse Text Body
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(vertical = if (aspectRatio == ShareAspectRatio.STORY) 16.dp else 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        val annotatedText = buildCardAnnotatedText(
                            rawText = verse.text,
                            wordsOfChristEnabled = wordsOfChristEnabled,
                            wordsOfChristColor = style.wordsOfChristColor,
                            normalColor = style.textColor,
                            fontSizeSp = fontSizeSp
                        )

                        Text(
                            text = annotatedText,
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontFamily = ScriptureFontFamily,
                                fontStyle = FontStyle.Italic,
                                lineHeight = (fontSizeSp.value * 1.52f).sp
                            )
                        )
                    }

                    // Bottom Citation Footer
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = if (aspectRatio == ShareAspectRatio.STORY) 6.dp else 0.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth(0.82f)
                        ) {
                            HorizontalDivider(
                                modifier = Modifier.weight(1f),
                                color = style.accentColor.copy(alpha = 0.4f),
                                thickness = 1.dp
                            )
                            Box(
                                modifier = Modifier
                                    .size(4.dp)
                                    .clip(CircleShape)
                                    .background(style.accentColor)
                            )
                            HorizontalDivider(
                                modifier = Modifier.weight(1f),
                                color = style.accentColor.copy(alpha = 0.4f),
                                thickness = 1.dp
                            )
                        }

                        val isStory = aspectRatio == ShareAspectRatio.STORY
                        val refText = "${verse.verseKey.uppercase()} • BSB"
                        val refFontSize = when {
                            refText.length > 25 -> if (isStory) 8.sp else 9.sp
                            refText.length > 18 -> if (isStory) 8.5.sp else 10.sp
                            else -> if (isStory) 9.5.sp else 11.sp
                        }
                        val letterSpacing = if (isStory) 0.3.sp else 0.7.sp
                        val gapWidth = if (isStory) 8.dp else 12.dp

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = refText,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = UiFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = refFontSize,
                                    letterSpacing = letterSpacing
                                ),
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                color = style.accentColor,
                                modifier = Modifier.weight(1f, fill = false)
                            )

                            Spacer(modifier = Modifier.width(gapWidth))

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                CrossThreadsMark(
                                    modifier = Modifier.size(if (isStory) 11.dp else 12.dp),
                                    tint = style.accentColor
                                )
                                Text(
                                    text = "CrossThreads",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = UiFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = if (isStory) 10.sp else 11.sp
                                    ),
                                    maxLines = 1,
                                    softWrap = false,
                                    color = style.accentColor
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun buildCardAnnotatedText(
    rawText: String,
    wordsOfChristEnabled: Boolean,
    wordsOfChristColor: Color,
    normalColor: Color,
    fontSizeSp: TextUnit
) = buildAnnotatedString {
    val cleanRaw = rawText.trim()

    if (wordsOfChristEnabled && cleanRaw.contains("<wj>")) {
        val regex = Regex("""<wj>(.*?)</wj>""")
        var lastEnd = 0
        for (match in regex.findAll(cleanRaw)) {
            val start = match.range.first
            val end = match.range.last + 1
            val spokenText = match.groupValues[1]

            if (start > lastEnd) {
                val normalText = cleanRaw.substring(lastEnd, start)
                withStyle(
                    style = SpanStyle(
                        color = normalColor,
                        fontFamily = ScriptureFontFamily,
                        fontSize = fontSizeSp
                    )
                ) {
                    append(normalText)
                }
            }

            withStyle(
                style = SpanStyle(
                    color = wordsOfChristColor,
                    fontFamily = ScriptureFontFamily,
                    fontSize = fontSizeSp,
                    fontWeight = FontWeight.SemiBold
                )
            ) {
                append(spokenText)
            }
            lastEnd = end
        }

        if (lastEnd < cleanRaw.length) {
            val normalText = cleanRaw.substring(lastEnd)
            withStyle(
                style = SpanStyle(
                    color = normalColor,
                    fontFamily = ScriptureFontFamily,
                    fontSize = fontSizeSp
                )
            ) {
                append(normalText)
            }
        }
    } else {
        val cleanText = cleanRaw.replace("<wj>", "").replace("</wj>", "")
        withStyle(
            style = SpanStyle(
                color = normalColor,
                fontFamily = ScriptureFontFamily,
                fontSize = fontSizeSp
            )
        ) {
            append(cleanText)
        }
    }
}

private suspend fun buildThreadEnrichedShareText(context: Context, verse: BibleVerse): String {
    val cleanQuotedVerse = formatQuotedScripture(verse.plainText)
    val refStr = "$cleanQuotedVerse\n— ${verse.verseKey} (BSB)"

    val connected = BibleRepository.getConnectedVerses(verse.canonicalKey)
    val threadStr = if (connected.isNotEmpty()) {
        val topRefs = connected.take(3).joinToString(", ") { "${it.second.bookName} ${it.second.chapter}:${it.second.verseNumber}" }
        "\n\nKey Threads: $topRefs"
    } else ""

    val deepLinkUrl = "\n\nRead in CrossThreads: crossthreads://verse/${verse.bookId}/${verse.chapter}/${verse.verseNumber}"

    return "$refStr$threadStr$deepLinkUrl"
}

private fun formatQuotedScripture(rawText: String): String {
    var text = rawText.trim()
    while (text.startsWith("\"") || text.startsWith("“") || text.startsWith("”")) {
        text = text.substring(1).trimStart()
    }
    while (text.endsWith("\"") || text.endsWith("“") || text.endsWith("”")) {
        text = text.substring(0, text.length - 1).trimEnd()
    }
    return "“$text”"
}
