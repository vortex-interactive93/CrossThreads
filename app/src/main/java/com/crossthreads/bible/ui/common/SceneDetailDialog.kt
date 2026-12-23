package com.crossthreads.bible.ui.common

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import com.crossthreads.bible.data.model.ScriptureScene
import com.crossthreads.bible.ui.theme.AntiqueGold
import com.crossthreads.bible.ui.theme.ScriptureFontFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

@Composable
fun SceneDetailDialog(
    scene: ScriptureScene,
    onNavigateToVerse: (String, Int, Int) -> Unit,
    onDismissRequest: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val graphicsLayer = rememberGraphicsLayer()
    val isWideSpread = rememberIsWideStudySpread()

    var isCopied by remember { mutableStateOf(false) }

    LaunchedEffect(isCopied) {
        if (isCopied) {
            delay(2000)
            isCopied = false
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
                .background(Color.Black.copy(alpha = 0.5f))
                .clickable { onDismissRequest() }
        ) {
            Surface(
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.25f)),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .fillMaxHeight(if (isWideSpread) 0.85f else 0.90f)
                    .clickable(enabled = false) {}
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .navigationBarsPadding()
                        .imePadding()
                        .padding(horizontal = 20.dp, vertical = 16.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Header Bar Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = AntiqueGold.copy(alpha = 0.18f)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.AutoAwesome,
                                            contentDescription = null,
                                            tint = AntiqueGold,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Text(
                                            text = "ILLUMINATED SCENE",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = AntiqueGold,
                                            fontSize = 10.sp
                                        )
                                    }
                                }

                                Text(
                                    text = scene.referenceLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            IconButton(onClick = onDismissRequest) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Close Scene Detail",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        if (isWideSpread) {
                            // Two-Column Layout for Tablets & Foldables (Wide Study Spread)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                // Left Column (Artwork & Share Controls)
                                Column(
                                    modifier = Modifier
                                        .weight(0.44f)
                                        .fillMaxHeight()
                                        .verticalScroll(rememberScrollState()),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .drawWithContent {
                                                graphicsLayer.record {
                                                    this@drawWithContent.drawContent()
                                                }
                                                drawContent()
                                            }
                                    ) {
                                        ScenePlateCardView(scene = scene)
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = {
                                                val clipText = "${scene.referenceLabel} — ${scene.title}\n\"${scene.bsbNote}\"\nCrossThreads • Berean Standard Bible (BSB)"
                                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                                val clip = ClipData.newPlainText("Scripture Reference", clipText)
                                                clipboard.setPrimaryClip(clip)
                                                isCopied = true
                                            },
                                            shape = RoundedCornerShape(10.dp),
                                            border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.5f)),
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = AntiqueGold),
                                            modifier = Modifier.weight(1f),
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (isCopied) Icons.Default.Check else Icons.Default.ContentCopy,
                                                contentDescription = "Copy Text",
                                                tint = AntiqueGold,
                                                modifier = Modifier.size(12.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(if (isCopied) "Copied!" else "Copy Text", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }

                                        Button(
                                            onClick = {
                                                coroutineScope.launch(Dispatchers.IO) {
                                                    try {
                                                        val bitmap = graphicsLayer.toImageBitmap().asAndroidBitmap()
                                                        val shareDir = File(context.cacheDir, "shared_scenes").apply { mkdirs() }
                                                        val imageFile = File(shareDir, "scene_${scene.id}_${System.currentTimeMillis()}.png")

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
                                                            putExtra(Intent.EXTRA_TEXT, "${scene.referenceLabel} • ${scene.title}\nCrossThreads • Berean Standard Bible (BSB)")
                                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                                        }

                                                        val chooser = Intent.createChooser(intent, "Share Illuminated Scene Plate")
                                                        context.startActivity(chooser)
                                                    } catch (e: Exception) {
                                                        e.printStackTrace()
                                                    }
                                                }
                                            },
                                            shape = RoundedCornerShape(10.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = AntiqueGold),
                                            modifier = Modifier.weight(1f),
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Share,
                                                contentDescription = "Share Plate",
                                                modifier = Modifier.size(12.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Share Plate", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }

                                // Right Column (Passage & Theological Context)
                                LazyColumn(
                                    modifier = Modifier
                                        .weight(0.56f)
                                        .fillMaxHeight(),
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                    contentPadding = PaddingValues(bottom = 24.dp)
                                ) {
                                    if (scene.bsbNote.isNotEmpty()) {
                                        item(key = "scene_bsb_note_${scene.id}") {
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(14.dp),
                                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Text(
                                                        text = "SCRIPTURE PASSAGE (${scene.referenceLabel.uppercase(Locale.US)})",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = AntiqueGold,
                                                        fontSize = 10.sp,
                                                        letterSpacing = 1.sp
                                                    )
                                                    Text(
                                                        text = "\"${scene.bsbNote}\"",
                                                        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = ScriptureFontFamily),
                                                        fontStyle = FontStyle.Italic,
                                                        color = MaterialTheme.colorScheme.onSurface,
                                                        lineHeight = 22.sp
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    item(key = "scene_summary_${scene.id}") {
                                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text(
                                                text = "HISTORICAL & THEOLOGICAL CONTEXT",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = AntiqueGold,
                                                fontSize = 10.sp,
                                                letterSpacing = 1.sp
                                            )
                                            Text(
                                                text = scene.summary,
                                                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = ScriptureFontFamily),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                lineHeight = 22.sp
                                            )
                                        }
                                    }

                                    item(key = "scene_action_${scene.id}") {
                                        Button(
                                            onClick = {
                                                onNavigateToVerse(scene.bookId, scene.chapter, scene.verseNumber)
                                                onDismissRequest()
                                            },
                                            shape = RoundedCornerShape(12.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = AntiqueGold),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.MenuBook,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Read ${scene.referenceLabel} in Reader", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                        }
                                    }
                                }
                            }
                        } else {
                            // Single-Column Layout for Portrait Phone
                            LazyColumn(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                contentPadding = PaddingValues(bottom = 24.dp)
                            ) {
                                item(key = "scene_artwork_card_${scene.id}") {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .drawWithContent {
                                                    graphicsLayer.record {
                                                        this@drawWithContent.drawContent()
                                                    }
                                                    drawContent()
                                                }
                                        ) {
                                            ScenePlateCardView(scene = scene)
                                        }

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            OutlinedButton(
                                                onClick = {
                                                    val clipText = "${scene.referenceLabel} — ${scene.title}\n\"${scene.bsbNote}\"\nCrossThreads • Berean Standard Bible (BSB)"
                                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                                    val clip = ClipData.newPlainText("Scripture Reference", clipText)
                                                    clipboard.setPrimaryClip(clip)
                                                    isCopied = true
                                                },
                                                shape = RoundedCornerShape(10.dp),
                                                border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.5f)),
                                                colors = ButtonDefaults.outlinedButtonColors(contentColor = AntiqueGold),
                                                modifier = Modifier.weight(1f),
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                            ) {
                                                Icon(
                                                    imageVector = if (isCopied) Icons.Default.Check else Icons.Default.ContentCopy,
                                                    contentDescription = "Copy Text",
                                                    tint = AntiqueGold,
                                                    modifier = Modifier.size(12.dp)
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(if (isCopied) "Copied!" else "Copy Text", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                            }

                                            Button(
                                                onClick = {
                                                    coroutineScope.launch(Dispatchers.IO) {
                                                        try {
                                                            val bitmap = graphicsLayer.toImageBitmap().asAndroidBitmap()
                                                            val shareDir = File(context.cacheDir, "shared_scenes").apply { mkdirs() }
                                                            val imageFile = File(shareDir, "scene_${scene.id}_${System.currentTimeMillis()}.png")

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
                                                                putExtra(Intent.EXTRA_TEXT, "${scene.referenceLabel} • ${scene.title}\nCrossThreads • Berean Standard Bible (BSB)")
                                                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                                            }

                                                            val chooser = Intent.createChooser(intent, "Share Illuminated Scene Plate")
                                                            context.startActivity(chooser)
                                                        } catch (e: Exception) {
                                                            e.printStackTrace()
                                                        }
                                                    }
                                                },
                                                shape = RoundedCornerShape(10.dp),
                                                colors = ButtonDefaults.buttonColors(containerColor = AntiqueGold),
                                                modifier = Modifier.weight(1f),
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Share,
                                                    contentDescription = "Share Plate",
                                                    modifier = Modifier.size(12.dp)
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Share Plate", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }

                                if (scene.bsbNote.isNotEmpty()) {
                                    item(key = "scene_bsb_note_${scene.id}") {
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(14.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    text = "SCRIPTURE PASSAGE (${scene.referenceLabel.uppercase(Locale.US)})",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = AntiqueGold,
                                                    fontSize = 10.sp,
                                                    letterSpacing = 1.sp
                                                )
                                                Text(
                                                    text = "\"${scene.bsbNote}\"",
                                                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = ScriptureFontFamily),
                                                    fontStyle = FontStyle.Italic,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    lineHeight = 22.sp
                                                )
                                            }
                                        }
                                    }
                                }

                                item(key = "scene_summary_${scene.id}") {
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(
                                            text = "HISTORICAL & THEOLOGICAL CONTEXT",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = AntiqueGold,
                                            fontSize = 10.sp,
                                            letterSpacing = 1.sp
                                        )
                                        Text(
                                            text = scene.summary,
                                            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = ScriptureFontFamily),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            lineHeight = 22.sp
                                        )
                                    }
                                }

                                item(key = "scene_action_${scene.id}") {
                                    Button(
                                        onClick = {
                                            onNavigateToVerse(scene.bookId, scene.chapter, scene.verseNumber)
                                            onDismissRequest()
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = AntiqueGold),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.MenuBook,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Read ${scene.referenceLabel} in Reader", fontWeight = FontWeight.Bold, fontSize = 13.sp)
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
private fun ScenePlateCardView(
    scene: ScriptureScene,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.55f)),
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
                    .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
            )

            HorizontalDivider(color = AntiqueGold.copy(alpha = 0.35f), thickness = 1.dp)

            Column(
                modifier = Modifier
                    .padding(14.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = AntiqueGold.copy(alpha = 0.18f)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = AntiqueGold,
                                modifier = Modifier.size(10.dp)
                            )
                            Text(
                                text = "ILLUMINATED SCENE",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                fontSize = 9.sp,
                                color = AntiqueGold
                            )
                        }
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

                if (scene.bsbNote.isNotEmpty()) {
                    Text(
                        text = "\"${scene.bsbNote}\"",
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = ScriptureFontFamily),
                        fontStyle = FontStyle.Italic,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Text(
                        text = "CrossThreads · Berean Standard Bible (BSB)",
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 9.sp,
                        color = AntiqueGold.copy(alpha = 0.7f)
                    )
                }
            }
        }
    }
}
