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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.WorkspacePremium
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
import com.crossthreads.bible.data.model.CrossReference
import com.crossthreads.bible.data.repository.BibleRepository
import com.crossthreads.bible.data.repository.ScriptoriumBillingRepository
import com.crossthreads.bible.di.rememberAppContainer
import com.crossthreads.bible.ui.account.AccountAndFriendsSheet
import com.crossthreads.bible.ui.account.ScriptoriumPlusSheet
import com.crossthreads.bible.ui.account.SendVerseToFriendDialog
import com.crossthreads.bible.ui.theme.AntiqueGold
import com.crossthreads.bible.ui.theme.CrossThreadsMark
import com.crossthreads.bible.ui.theme.ScriptureFontFamily
import com.crossthreads.bible.ui.theme.ThemeMode
import com.crossthreads.bible.ui.theme.UiFontFamily
import com.crossthreads.bible.ui.theme.goldLeafFoilBorder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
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
        title = "Obsidian",
        containerBg = Color(0xFF0D0D10),
        gradientBrush = Brush.radialGradient(
            colors = listOf(Color(0xFF251F14), Color(0xFF0D0D10))
        ),
        frameBorder = Color(0xFFCFB53B).copy(alpha = 0.5f),
        textColor = Color(0xFFF4F0E8),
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
    SQUARE("Square (1:1)", 1f),
    PORTRAIT("Portrait (4:5)", 4f / 5f),
    STORY("Story (9:16)", 9f / 16f)
}

private enum class ShareCardLayout(val title: String) {
    SINGLE("Single Verse"),
    PAIRED_THREAD("Paired Thread")
}

@Composable
fun VerseShareCardDialog(
    verse: BibleVerse,
    connectedVerses: List<Pair<CrossReference, BibleVerse>> = emptyList(),
    initialTheme: ThemeMode = ThemeMode.DARK,
    wordsOfChristEnabled: Boolean = true,
    onNavigateToVerse: ((String, Int, Int) -> Unit)? = null,
    onDismissRequest: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val billingRepo = rememberAppContainer().billingRepository

    val anchorIsOt = remember(verse.bookId) { isOldTestament(verse.bookId) }
    val pairCandidates = remember(connectedVerses, anchorIsOt) {
        connectedVerses
            .distinctBy { it.second.canonicalKey }
            .sortedWith(
                compareByDescending<Pair<CrossReference, BibleVerse>> { isOldTestament(it.second.bookId) != anchorIsOt }
                    .thenByDescending { it.first.votes }
            )
            .take(6)
    }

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
    var selectedLayout by remember(pairCandidates) { mutableStateOf(ShareCardLayout.SINGLE) }
    var selectedPairKey by remember(pairCandidates) {
        mutableStateOf(pairCandidates.firstOrNull()?.second?.canonicalKey)
    }
    var isCopied by remember { mutableStateOf(false) }
    var hideWatermark by remember { mutableStateOf(false) }
    var showSendToFriendDialog by remember { mutableStateOf(false) }
    var showAccountSheet by remember { mutableStateOf(false) }
    var showScriptoriumPlusSheet by remember { mutableStateOf(false) }

    val activePairedVerse = remember(selectedLayout, selectedPairKey, pairCandidates) {
        if (selectedLayout == ShareCardLayout.PAIRED_THREAD) {
            pairCandidates.firstOrNull { it.second.canonicalKey == selectedPairKey }?.second
                ?: pairCandidates.firstOrNull()?.second
        } else {
            null
        }
    }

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
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        softWrap = false,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) AntiqueGold else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                // Card Layout Selector (Single vs Paired OT <-> NT Thread)
                if (pairCandidates.isNotEmpty()) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "CARD LAYOUT",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ShareCardLayout.entries.forEach { layout ->
                                val isSelected = selectedLayout == layout
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isSelected) AntiqueGold.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant,
                                    border = BorderStroke(
                                        1.dp,
                                        if (isSelected) AntiqueGold else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { selectedLayout = layout }
                                ) {
                                    Box(
                                        modifier = Modifier.padding(vertical = 8.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = layout.title,
                                            style = MaterialTheme.typography.labelMedium,
                                            maxLines = 1,
                                            softWrap = false,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelected) AntiqueGold else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        if (selectedLayout == ShareCardLayout.PAIRED_THREAD) {
                            LazyRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                items(
                                    items = pairCandidates,
                                    key = { (_, target) -> "pair_chip_${target.canonicalKey}" }
                                ) { (_, target) ->
                                    val isChipSelected = target.canonicalKey == activePairedVerse?.canonicalKey
                                    val isCrossTestament = isOldTestament(target.bookId) != anchorIsOt
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (isChipSelected) AntiqueGold.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant,
                                        border = BorderStroke(
                                            1.dp,
                                            if (isChipSelected) AntiqueGold else MaterialTheme.colorScheme.outline.copy(alpha = 0.38f)
                                        ),
                                        modifier = Modifier.clickable { selectedPairKey = target.canonicalKey }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = target.verseKey,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontSize = 10.5.sp,
                                                maxLines = 1,
                                                softWrap = false,
                                                fontWeight = if (isChipSelected) FontWeight.Bold else FontWeight.Medium,
                                                color = if (isChipSelected) AntiqueGold else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            if (isCrossTestament) {
                                                Text(
                                                    text = if (anchorIsOt) "NT" else "OT",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontSize = 8.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = AntiqueGold
                                                )
                                            }
                                        }
                                    }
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
                    val previewWidthFraction = when (selectedRatio) {
                        ShareAspectRatio.SQUARE -> 0.88f
                        ShareAspectRatio.PORTRAIT -> 0.86f
                        ShareAspectRatio.STORY -> 0.68f
                    }

                    VerseCardCanvas(
                        verse = verse,
                        pairedVerse = activePairedVerse,
                        style = selectedStyle,
                        aspectRatio = selectedRatio,
                        wordsOfChristEnabled = wordsOfChristEnabled,
                        showWatermark = !hideWatermark,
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

                // Clean Unbranded Plate Toggle (Scriptorium+ / Free during Early Access)
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, AntiqueGold.copy(alpha = if (hideWatermark) 0.6f else 0.25f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            if (hideWatermark) {
                                hideWatermark = false
                            } else if (billingRepo.hasActivePlusAccess) {
                                hideWatermark = true
                            } else {
                                showScriptoriumPlusSheet = true
                            }
                        }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.WorkspacePremium,
                                contentDescription = null,
                                tint = AntiqueGold,
                                modifier = Modifier.size(16.dp)
                            )
                            Column {
                                Text(
                                    text = "Hide CrossThreads watermark",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (!ScriptoriumBillingRepository.ENFORCE_PLUS_GATES) {
                                        "Scriptorium+ perk · Unlocked for early access"
                                    } else {
                                        "Scriptorium+ perk"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = hideWatermark,
                            onCheckedChange = { checked ->
                                if (!checked) {
                                    hideWatermark = false
                                } else if (billingRepo.hasActivePlusAccess) {
                                    hideWatermark = true
                                } else {
                                    showScriptoriumPlusSheet = true
                                }
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color(0xFF121212),
                                checkedTrackColor = AntiqueGold
                            )
                        )
                    }
                }

                // Action Buttons Row (Single-line compact fit on narrow screens)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Copy Text & Threads Button
                    OutlinedButton(
                        onClick = {
                            coroutineScope.launch {
                                val shareText = buildThreadEnrichedShareText(verse, activePairedVerse)
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                val clip = ClipData.newPlainText("Scripture Verse", shareText)
                                clipboard.setPrimaryClip(clip)
                                isCopied = true
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.6f)),
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = if (isCopied) Icons.Default.Check else Icons.Default.ContentCopy,
                            contentDescription = "Copy",
                            tint = AntiqueGold,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (isCopied) "Copied!" else "Copy",
                            fontWeight = FontWeight.Bold,
                            color = AntiqueGold,
                            fontSize = 11.sp,
                            maxLines = 1,
                            softWrap = false
                        )
                    }

                    // Share Text & Threads Button
                    OutlinedButton(
                        onClick = {
                            coroutineScope.launch {
                                val shareText = buildThreadEnrichedShareText(verse, activePairedVerse)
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
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = "Share Text",
                            tint = AntiqueGold,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Share Text",
                            fontWeight = FontWeight.Bold,
                            color = AntiqueGold,
                            fontSize = 11.sp,
                            maxLines = 1,
                            softWrap = false
                        )
                    }

                    // Primary Share Card Image Button (off-thread PNG compression)
                    Button(
                        onClick = {
                            coroutineScope.launch {
                                try {
                                    val bitmap = graphicsLayer.toImageBitmap().asAndroidBitmap()
                                    val contentUri = withContext(Dispatchers.IO) {
                                        val shareDir = File(context.cacheDir, "shared_verses").apply { mkdirs() }
                                        val suffix = activePairedVerse?.let { "_pair_${it.canonicalKey.replace(":", "_").replace(" ", "")}" }.orEmpty()
                                        val imageFile = File(
                                            shareDir,
                                            "verse_${verse.canonicalKey.replace(":", "_").replace(" ", "")}${suffix}_${System.currentTimeMillis()}.png"
                                        )
                                        FileOutputStream(imageFile).use { out ->
                                            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                                        }
                                        FileProvider.getUriForFile(
                                            context,
                                            "${context.packageName}.fileprovider",
                                            imageFile
                                        )
                                    }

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
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = "Share Card",
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Share Card",
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                // Direct In-App Send to CrossThreads Friend
                OutlinedButton(
                    onClick = { showSendToFriendDialog = true },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Default.People,
                        contentDescription = "Send to Friend",
                        tint = AntiqueGold,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Send to Friend (In-App Inbox)",
                        fontWeight = FontWeight.SemiBold,
                        color = AntiqueGold,
                        fontSize = 12.sp
                    )
                }
            }
        }
    }

    if (showSendToFriendDialog) {
        SendVerseToFriendDialog(
            verse = verse,
            onOpenAccountSheet = {
                showSendToFriendDialog = false
                showAccountSheet = true
            },
            onDismissRequest = { showSendToFriendDialog = false }
        )
    }

    if (showAccountSheet) {
        AccountAndFriendsSheet(
            initialTab = 1,
            onNavigateToVerse = { bId, ch, vNum ->
                showAccountSheet = false
                onNavigateToVerse?.invoke(bId, ch, vNum)
            },
            onOpenScriptoriumPlus = {
                showAccountSheet = false
                showScriptoriumPlusSheet = true
            },
            onDismissRequest = { showAccountSheet = false }
        )
    }

    if (showScriptoriumPlusSheet) {
        ScriptoriumPlusSheet(
            onDismissRequest = { showScriptoriumPlusSheet = false }
        )
    }
}

@Composable
fun VerseCardCanvas(
    verse: BibleVerse,
    style: ShareCardStyle,
    aspectRatio: ShareAspectRatio,
    wordsOfChristEnabled: Boolean,
    pairedVerse: BibleVerse? = null,
    showWatermark: Boolean = true,
    modifier: Modifier = Modifier
) {
    val textLength = verse.plainText.length
    val isStory = aspectRatio == ShareAspectRatio.STORY
    val isSquare = aspectRatio == ShareAspectRatio.SQUARE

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
        ShareAspectRatio.SQUARE -> when {
            textLength < 70 -> 18.sp
            textLength < 140 -> 15.sp
            textLength < 220 -> 13.sp
            else -> 11.5.sp
        }
    }

    val outerPadding = when (aspectRatio) {
        ShareAspectRatio.STORY -> PaddingValues(horizontal = 18.dp, vertical = 22.dp)
        ShareAspectRatio.PORTRAIT -> PaddingValues(horizontal = 16.dp, vertical = 16.dp)
        ShareAspectRatio.SQUARE -> PaddingValues(horizontal = 14.dp, vertical = 14.dp)
    }

    val innerPadding = when (aspectRatio) {
        ShareAspectRatio.STORY -> PaddingValues(horizontal = 12.dp, vertical = 18.dp)
        ShareAspectRatio.PORTRAIT -> PaddingValues(horizontal = 14.dp, vertical = 12.dp)
        ShareAspectRatio.SQUARE -> PaddingValues(horizontal = 12.dp, vertical = 10.dp)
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
                            .padding(top = if (isStory) 6.dp else 0.dp)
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

                    // Middle Content: Single Verse OR Paired OT <-> NT Thread
                    if (pairedVerse == null) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .padding(vertical = if (isStory) 16.dp else 8.dp),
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
                    } else {
                        val combinedLen = verse.plainText.length + pairedVerse.plainText.length
                        val pairFontSize = when (aspectRatio) {
                            ShareAspectRatio.STORY -> when {
                                combinedLen < 160 -> 14.sp
                                combinedLen < 280 -> 12.sp
                                else -> 10.5.sp
                            }
                            ShareAspectRatio.PORTRAIT -> when {
                                combinedLen < 160 -> 12.5.sp
                                combinedLen < 280 -> 11.sp
                                else -> 9.8.sp
                            }
                            ShareAspectRatio.SQUARE -> when {
                                combinedLen < 160 -> 11.2.sp
                                combinedLen < 280 -> 9.8.sp
                                else -> 8.8.sp
                            }
                        }
                        val isCrossTestament = isOldTestament(verse.bookId) != isOldTestament(pairedVerse.bookId)
                        val bridgeLabel = if (isCrossTestament) "OT ↔ NT THREAD" else "SCRIPTURE THREAD"
                        val maxPairLines = if (isSquare) 4 else 5

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .padding(vertical = if (isStory) 10.dp else 4.dp),
                            verticalArrangement = Arrangement.SpaceEvenly,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = verse.verseKey.uppercase(),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = UiFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = if (isSquare) 8.sp else 9.sp,
                                        letterSpacing = 0.8.sp
                                    ),
                                    color = style.accentColor,
                                    maxLines = 1
                                )
                                Text(
                                    text = buildCardAnnotatedText(
                                        rawText = verse.text,
                                        wordsOfChristEnabled = wordsOfChristEnabled,
                                        wordsOfChristColor = style.wordsOfChristColor,
                                        normalColor = style.textColor,
                                        fontSizeSp = pairFontSize
                                    ),
                                    textAlign = TextAlign.Center,
                                    maxLines = maxPairLines,
                                    overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontFamily = ScriptureFontFamily,
                                        fontStyle = FontStyle.Italic,
                                        lineHeight = (pairFontSize.value * 1.38f).sp
                                    )
                                )
                            }

                            // Center Golden Thread Bridge
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxWidth(0.92f)
                            ) {
                                HorizontalDivider(
                                    modifier = Modifier.weight(1f),
                                    color = style.accentColor.copy(alpha = 0.45f),
                                    thickness = 0.8.dp
                                )
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = style.accentColor.copy(alpha = 0.14f),
                                    border = BorderStroke(0.8.dp, style.accentColor.copy(alpha = 0.55f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        CrossThreadsMark(
                                            modifier = Modifier.size(9.dp),
                                            tint = style.accentColor
                                        )
                                        Text(
                                            text = bridgeLabel,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = UiFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = if (isSquare) 6.5.sp else 7.5.sp,
                                                letterSpacing = 0.7.sp
                                            ),
                                            color = style.accentColor,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                                HorizontalDivider(
                                    modifier = Modifier.weight(1f),
                                    color = style.accentColor.copy(alpha = 0.45f),
                                    thickness = 0.8.dp
                                )
                            }

                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = pairedVerse.verseKey.uppercase(),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = UiFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = if (isSquare) 8.sp else 9.sp,
                                        letterSpacing = 0.8.sp
                                    ),
                                    color = style.accentColor,
                                    maxLines = 1
                                )
                                Text(
                                    text = buildCardAnnotatedText(
                                        rawText = pairedVerse.text,
                                        wordsOfChristEnabled = wordsOfChristEnabled,
                                        wordsOfChristColor = style.wordsOfChristColor,
                                        normalColor = style.textColor,
                                        fontSizeSp = pairFontSize
                                    ),
                                    textAlign = TextAlign.Center,
                                    maxLines = maxPairLines,
                                    overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontFamily = ScriptureFontFamily,
                                        fontStyle = FontStyle.Italic,
                                        lineHeight = (pairFontSize.value * 1.38f).sp
                                    )
                                )
                            }
                        }
                    }

                    // Bottom Citation Footer
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = if (isStory) 6.dp else 0.dp)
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

                        val refText = if (pairedVerse != null) {
                            "${verse.canonicalKey} ↔ ${pairedVerse.canonicalKey} • ${verse.translation}"
                        } else {
                            "${verse.verseKey.uppercase()} • ${verse.translation}"
                        }
                        val refFontSize = when {
                            refText.length > 25 -> if (isStory || isSquare) 7.5.sp else 8.5.sp
                            refText.length > 18 -> if (isStory || isSquare) 8.5.sp else 9.5.sp
                            else -> if (isStory) 9.5.sp else 10.5.sp
                        }
                        val letterSpacing = if (isStory || isSquare) 0.25.sp else 0.6.sp
                        val gapWidth = if (isStory || isSquare) 6.dp else 10.dp

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = if (showWatermark) Arrangement.SpaceBetween else Arrangement.Center,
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
                                modifier = if (showWatermark) Modifier.weight(1f, fill = false) else Modifier
                            )

                            if (showWatermark) {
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

private suspend fun buildThreadEnrichedShareText(
    verse: BibleVerse,
    pairedVerse: BibleVerse? = null
): String {
    val cleanQuotedVerse = formatQuotedScripture(verse.plainText)
    if (pairedVerse != null) {
        val pairedQuoted = formatQuotedScripture(pairedVerse.plainText)
        val deepLinkUrl = "\n\nExplore in CrossThreads: crossthreads://verse/${verse.bookId}/${verse.chapter}/${verse.verseNumber}"
        return "$cleanQuotedVerse\n— ${verse.verseKey} (BSB)\n\n↕\n\n$pairedQuoted\n— ${pairedVerse.verseKey} (BSB)$deepLinkUrl"
    }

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
