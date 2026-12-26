package com.crossthreads.bible.ui.home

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.crossthreads.bible.ui.common.rememberIsWideStudySpread
import com.crossthreads.bible.ui.theme.AntiqueGold
import com.crossthreads.bible.ui.theme.CrossThreadsMark
import com.crossthreads.bible.ui.theme.ScriptureFontFamily
import com.crossthreads.bible.ui.theme.UiFontFamily

/**
 * Non-bouncing Scriptorium Dialog presenting CrossThreads mission,
 * Scripture & Audio attributions (BSB, Barry Hays, KJV, ASV, YLT),
 * AI & Privacy disclosures, and a shortcut to replay the Welcome Tour.
 */
@Composable
fun AboutScriptoriumDialog(
    onReplayWelcome: () -> Unit,
    onOpenFeatureGuide: (() -> Unit)? = null,
    onOpenAccount: (() -> Unit)? = null,
    onOpenScriptoriumPlus: (() -> Unit)? = null,
    onDismissRequest: () -> Unit
) {
    val context = LocalContext.current
    val isWideSpread = rememberIsWideStudySpread()
    val versionName = try {
        val pInfo = context.packageManager.getPackageInfo(context.packageName, 0)
        pInfo.versionName ?: "1.3.0"
    } catch (_: Exception) {
        "1.3.0"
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
                .background(Color.Black.copy(alpha = 0.58f))
                .clickable { onDismissRequest() }
        ) {
            Surface(
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.30f)),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .then(
                        if (isWideSpread) {
                            Modifier.widthIn(max = 620.dp).fillMaxWidth().fillMaxHeight(0.86f)
                        } else {
                            Modifier.fillMaxWidth().fillMaxHeight(0.88f)
                        }
                    )
                    .clickable(enabled = false) {}
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .navigationBarsPadding()
                ) {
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
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CrossThreadsMark(
                                modifier = Modifier.size(26.dp),
                                tint = AntiqueGold
                            )
                            Column {
                                Text(
                                    text = "About CrossThreads",
                                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = ScriptureFontFamily),
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Version $versionName · Core Scripture Free & Ad-Free",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AntiqueGold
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
                            .fillMaxWidth()
                            .weight(1f),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        item(key = "about_mission") {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = AntiqueGold.copy(alpha = 0.08f),
                                border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "OUR MISSION",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 1.2.sp,
                                        color = AntiqueGold
                                    )
                                    Text(
                                        text = "CrossThreads is built to help believers read, hear, and trace the unified story of Scripture—with all core Bible reading, studio audio streaming, cross-threads, and study tools 100% free and ad-free, supported optionally by Scriptorium+.",
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontFamily = ScriptureFontFamily,
                                            lineHeight = 22.sp
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }

                        item(key = "about_scripture_credits") {
                            AttributionCard(
                                icon = Icons.AutoMirrored.Filled.MenuBook,
                                title = "Scripture & Study Sources",
                                body = "• Berean Standard Bible (BSB) — Public Domain (CC0 1.0), Berean.Bible.\n" +
                                    "• King James Version (KJV), American Standard Version (ASV), and Young's Literal Translation (YLT) — Public Domain.\n" +
                                    "• Cross-references & Strong's Hebrew/Greek lexical data — Open public-domain biblical study datasets."
                            )
                        }

                        item(key = "about_audio_credits") {
                            AttributionCard(
                                icon = Icons.Default.RecordVoiceOver,
                                title = "Studio Audio Narration",
                                body = "Full Old & New Testament studio narration of the Berean Standard Bible read by Barry Hays (open-licensed BSB Audio, streamed on demand and cacheable offline per book). Verse sync timings derived from BSB-publishing/bsb-align (MIT License, Copyright (c) 2026 Lars Gson).\n• Ambient Soundscapes — Soft Rain (Liecio), Candlelit Hearth (King of the Christmas), Quiet Stream (AudioPapkin), and Peaceful Pad (Dragon Studio) via Pixabay Content License."
                            )
                        }

                        item(key = "about_ai_disclosure") {
                            AttributionCard(
                                icon = Icons.Default.AutoAwesome,
                                title = "Ask the Scriptorium (AI Study Aid)",
                                body = "• Generated on request: Study reflections and chapter outlines are created only when you ask, grounded in the passage you're reading.\n" +
                                    "• A helpful aid, not an authority: AI notes are study companions—never a replacement for Scripture, prayer, or fellowship in your local church.\n" +
                                    "• Help keep it accurate: Spot something off? Tap \"Report inaccurate response\" at the bottom of any AI note to flag it."
                            )
                        }

                        item(key = "about_privacy") {
                            AttributionCard(
                                icon = Icons.Default.PrivacyTip,
                                title = "Optional Accounts & Privacy First",
                                body = "• No login, zero ads: All core Bible reading, Cross-Threads, Dictionary, Guides, Trivia, and streaming audio work with no account required.\n" +
                                    "• Private optional accounts: If you sign in for Cloud Sync & Friends, your password is protected with one-way encryption (never readable by anyone) and you can permanently delete your account anytime in Home → Account → Delete Account.\n" +
                                    "• Minimal AI requests: When you use Ask the Scriptorium, only the selected verse and your question are sent to generate your study note."
                            )
                        }

                        if (onOpenAccount != null) {
                            item(key = "about_open_account") {
                                OutlinedButton(
                                    onClick = {
                                        onDismissRequest()
                                        onOpenAccount()
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.55f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Person,
                                        contentDescription = null,
                                        tint = AntiqueGold,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.size(8.dp))
                                    Text(
                                        text = "Account, Cloud Sync & Friends",
                                        fontFamily = UiFontFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        color = AntiqueGold
                                    )
                                }
                            }
                        }

                        if (onOpenScriptoriumPlus != null) {
                            item(key = "about_open_scriptorium_plus") {
                                OutlinedButton(
                                    onClick = {
                                        onDismissRequest()
                                        onOpenScriptoriumPlus()
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.55f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.WorkspacePremium,
                                        contentDescription = null,
                                        tint = AntiqueGold,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.size(8.dp))
                                    Text(
                                        text = "Scriptorium+ & Founding Patron",
                                        fontFamily = UiFontFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        color = AntiqueGold
                                    )
                                }
                            }
                        }

                        if (onOpenFeatureGuide != null) {
                            item(key = "about_open_feature_guide") {
                                OutlinedButton(
                                    onClick = {
                                        onDismissRequest()
                                        onOpenFeatureGuide()
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.55f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.HelpOutline,
                                        contentDescription = null,
                                        tint = AntiqueGold,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.size(8.dp))
                                    Text(
                                        text = "Interactive Feature Guide",
                                        fontFamily = UiFontFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        color = AntiqueGold
                                    )
                                }
                            }
                        }

                        item(key = "about_replay_welcome") {
                            OutlinedButton(
                                onClick = {
                                    onDismissRequest()
                                    onReplayWelcome()
                                },
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.55f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Replay,
                                    contentDescription = null,
                                    tint = AntiqueGold,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.size(8.dp))
                                Text(
                                    text = "Replay Welcome Tour",
                                    fontFamily = UiFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    color = AntiqueGold
                                )
                            }
                        }

                        item(key = "about_bottom_spacer") {
                            Spacer(modifier = Modifier.height(10.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AttributionCard(
    icon: ImageVector,
    title: String,
    body: String
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = AntiqueGold,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = UiFontFamily),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
