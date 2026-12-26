package com.crossthreads.bible.ui.common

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.ViewColumn
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.crossthreads.bible.ui.theme.AntiqueGold
import com.crossthreads.bible.ui.theme.ScriptureFontFamily
import com.crossthreads.bible.ui.theme.UiFontFamily

enum class GuideSection(
    val key: String,
    val label: String,
    val headline: String,
    val intro: String
) {
    HOME(
        key = "home",
        label = "Home",
        headline = "Your Daily Starting Point",
        intro = "Everything you need for quiet reading, listening, and tracking your journey starts right here."
    ),
    READER(
        key = "reader",
        label = "Reader",
        headline = "Read, Listen & Tap Any Verse",
        intro = "This is where CrossThreads shines—every verse opens deep study tools, cross-references, and live audio highlighting."
    ),
    SEARCH(
        key = "search",
        label = "Search",
        headline = "Find Verses, Topics & Roots",
        intro = "Search exact references, everyday feelings, or original Greek and Hebrew words—100% offline."
    ),
    EXPLORE(
        key = "explore",
        label = "Explore",
        headline = "Plans, Guides, Insights & Games",
        intro = "Build a lasting habit with guided studies, biblical encouragement, artwork insights, and Scripture games."
    ),
    SAVED(
        key = "saved",
        label = "Saved",
        headline = "Your Private Study Notebook",
        intro = "Keep your bookmarks, highlights, notes, prayers, and reading trails safe on your device."
    )
}

data class GuideStep(
    val id: String,
    val icon: ImageVector,
    val title: String,
    val description: String
)

private fun stepsForSection(section: GuideSection): List<GuideStep> = when (section) {
    GuideSection.HOME -> listOf(
        GuideStep(
            id = "continue",
            icon = Icons.AutoMirrored.Filled.MenuBook,
            title = "Continue Reading Card",
            description = "Pick up right where you left off in one tap—whether you're on your phone or unfolded foldable."
        ),
        GuideStep(
            id = "daily",
            icon = Icons.Default.Spa,
            title = "Daily Scriptorium & Heart Topics",
            description = "Tap Daily Scriptorium for a calm 5-minute stillness rhythm, or pick a topic like Peace & Anxiety for instant verses."
        ),
        GuideStep(
            id = "soundscapes",
            icon = Icons.Default.GraphicEq,
            title = "Calming Soundscapes",
            description = "Tap the sound wave icon at the top right to layer gentle rain or warm ambience while you read or listen."
        ),
        GuideStep(
            id = "atlas",
            icon = Icons.Default.AutoStories,
            title = "Bible Atlas & Chronicle",
            description = "Track how many books and chapters you've read across all 66 books—stored privately on your device."
        ),
        GuideStep(
            id = "memorize",
            icon = Icons.Default.Psychology,
            title = "Memory Studio & Quick Tiles",
            description = "Jump straight into Scripture memorization, Saved Hub, Trivia, or home-screen Widgets in one tap."
        ),
        GuideStep(
            id = "account_friends",
            icon = Icons.Default.Person,
            title = "Optional Account, Cloud Sync & Friends",
            description = "Tap the person icon at the top right to optionally back up your notes to the cloud, add friends by invite code, or share verses privately."
        )
    )

    GuideSection.READER -> listOf(
        GuideStep(
            id = "tap_verse",
            icon = Icons.Default.Hub,
            title = "Tap Any Verse to Go Deeper",
            description = "Tapping any verse opens Scripture Intersections—labeled clearly as Direct OT Quote, Allusion, Parallel, or Thematic Link—plus study notes, highlights, and personal reflections."
        ),
        GuideStep(
            id = "audio_highlight",
            icon = Icons.Default.Headphones,
            title = "Studio Audio With Live Highlighting",
            description = "Tap the headphones icon to listen to Barry Hays read the chapter. The active verse glows in gold and scrolls along automatically."
        ),
        GuideStep(
            id = "study_tools",
            icon = Icons.AutoMirrored.Filled.CompareArrows,
            title = "Plain-English Dictionary, Word Study & AI",
            description = "Tap any highlighted word chip or Dictionary to get plain-English meanings, people/places, and spoken name pronunciations—plus Strong's Greek/Hebrew roots, Compare (BSB, KJV, ASV, YLT), and Ask AI."
        ),
        GuideStep(
            id = "golden_arc",
            icon = Icons.Default.AutoAwesome,
            title = "Golden Arc & Chapter Outline",
            description = "In Study mode, expand the Golden Arc to see echoed books across the Bible, or tap Chapter Outline for a 1-tap summary."
        ),
        GuideStep(
            id = "text_controls",
            icon = Icons.Default.TextFields,
            title = "Fonts, Themes & Study/Reader Toggle",
            description = "Tap Aa to switch Obsidian, Parchment, or Sepia, resize text, or toggle Red-Letter. Switch to Reader mode for distraction-free reading."
        ),
        GuideStep(
            id = "split_view",
            icon = Icons.Default.ViewColumn,
            title = "Side-by-Side Split View (Large Screens)",
            description = "On tablets and unfolded foldables, tap the split-column icon to read two Bible passages side by side."
        )
    )

    GuideSection.SEARCH -> listOf(
        GuideStep(
            id = "ref_search",
            icon = Icons.Default.Search,
            title = "References or Keywords",
            description = "Type a reference like \"John 3:16\" or \"Ps 23\", or search phrases like \"living water\" to jump right to matching verses."
        ),
        GuideStep(
            id = "filters",
            icon = Icons.Default.Hub,
            title = "Filter by Testament or Book",
            description = "Narrow results with the All / Old Testament / New Testament pills or tap any book chip to focus on one book."
        ),
        GuideStep(
            id = "heart_guides",
            icon = Icons.Default.VolunteerActivism,
            title = "Instant \"Where to Turn\" Matches",
            description = "Searching how you feel—like anxious, lonely, or grieving—surfaces curated offline encouragement guides right above the verses."
        ),
        GuideStep(
            id = "lexicon",
            icon = Icons.Default.Translate,
            title = "Plain-English Dictionary & Lexicon",
            description = "Tap the translate icon at the top right for plain-English words, people, places, and 1-tap spoken pronunciations—or switch to 14,000+ offline Strong's Greek & Hebrew roots."
        )
    )

    GuideSection.EXPLORE -> listOf(
        GuideStep(
            id = "plans",
            icon = Icons.Default.CalendarMonth,
            title = "15 Guided Reading Plans",
            description = "Follow multi-day journeys like The Scarlet Thread, Sermon on the Mount, or Psalms for Every Season with progress tracking."
        ),
        GuideStep(
            id = "guides",
            icon = Icons.Default.VolunteerActivism,
            title = "68 \"Where to Turn\" Guides",
            description = "Browse offline Scripture guides grouped by emotions, hardships, relationships, decisions, growth, and worship."
        ),
        GuideStep(
            id = "insights",
            icon = Icons.Default.Lightbulb,
            title = "48 Illustrated Insights",
            description = "Explore rich historical details and Old-to-New Testament connections paired with bespoke oil-painting plates."
        ),
        GuideStep(
            id = "trivia_games",
            icon = Icons.Default.Psychology,
            title = "Trivia & Interactive Games",
            description = "Test yourself across 280 trivia questions, match prophecies in Connect Thread, or guess the speaker in Who Said It?"
        )
    )

    GuideSection.SAVED -> listOf(
        GuideStep(
            id = "bookmarks_notes",
            icon = Icons.Default.Bookmark,
            title = "Bookmarks, Highlights & Notes",
            description = "Everything you bookmark, highlight by color, or annotate in the Reader appears here with fast search and filters."
        ),
        GuideStep(
            id = "journal",
            icon = Icons.Default.VolunteerActivism,
            title = "Prayer & Reflection Journal",
            description = "Switch to Journal to log personal prayers, attach a verse, and mark prayers Answered to remember God's faithfulness."
        ),
        GuideStep(
            id = "trails",
            icon = Icons.Default.Hub,
            title = "Saved Study Trails & History",
            description = "Revisit multi-verse study paths you saved while following cross-threads, or check your recent reading history."
        ),
        GuideStep(
            id = "backup",
            icon = Icons.Default.Download,
            title = "Offline Backup, Cloud Sync & PDF",
            description = "Use Export Backup for a private local JSON file, Export PDF for a printable notebook, or optional Cloud Sync to move your study across devices."
        )
    )
}

/**
 * Compact, dismissible Obsidian & Gold tip banner shown on each section until dismissed
 * (and restorable anytime from the Interactive Feature Guide).
 */
@Composable
fun SectionQuickTipBanner(
    title: String,
    message: String,
    onOpenGuide: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = AntiqueGold.copy(alpha = 0.09f),
        border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.42f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(AntiqueGold.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Lightbulb,
                    contentDescription = null,
                    tint = AntiqueGold,
                    modifier = Modifier.size(17.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = UiFontFamily),
                    fontWeight = FontWeight.Bold,
                    color = AntiqueGold
                )
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 16.sp),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Surface(
                onClick = onOpenGuide,
                shape = RoundedCornerShape(10.dp),
                color = AntiqueGold.copy(alpha = 0.22f),
                border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.6f))
            ) {
                Text(
                    text = "Guide",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = UiFontFamily),
                    fontWeight = FontWeight.Bold,
                    color = AntiqueGold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }

            IconButton(
                onClick = onDismiss,
                modifier = Modifier.size(28.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Dismiss tip",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(15.dp)
                )
            }
        }
    }
}

/**
 * Non-bouncing Scriptorium Dialog Sheet providing an interactive, tab-switchable
 * walkthrough for every section of CrossThreads.
 */
@Composable
fun SectionGuideSheet(
    initialSection: GuideSection,
    primaryActionLabel: String? = null,
    onPrimaryAction: (() -> Unit)? = null,
    onResetTips: (() -> Unit)? = null,
    onDismissRequest: () -> Unit
) {
    val isWideSpread = rememberIsWideStudySpread()
    var activeSection by remember(initialSection) { mutableStateOf(initialSection) }
    val steps = remember(activeSection) { stepsForSection(activeSection) }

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
                border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.28f)),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .then(
                        if (isWideSpread) {
                            Modifier
                                .widthIn(max = 640.dp)
                                .fillMaxWidth()
                                .fillMaxHeight(0.88f)
                        } else {
                            Modifier
                                .fillMaxWidth()
                                .fillMaxHeight(0.90f)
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
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(AntiqueGold.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.HelpOutline,
                                    contentDescription = null,
                                    tint = AntiqueGold,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = "Interactive Feature Guide",
                                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = ScriptureFontFamily),
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${activeSection.label} · Tap any tab to explore",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AntiqueGold
                                )
                            }
                        }

                        IconButton(onClick = onDismissRequest) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close Guide",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // Section Selector Pills
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(GuideSection.entries, key = { "guide_tab_${it.name}" }) { section ->
                            val isSelected = section == activeSection
                            Surface(
                                onClick = { activeSection = section },
                                shape = RoundedCornerShape(14.dp),
                                color = if (isSelected) AntiqueGold.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = if (isSelected) AntiqueGold else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                                )
                            ) {
                                Text(
                                    text = section.label,
                                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = UiFontFamily),
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) AntiqueGold else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }

                    HorizontalDivider(
                        color = AntiqueGold.copy(alpha = 0.22f),
                        modifier = Modifier.padding(top = 6.dp)
                    )

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item(key = "guide_intro_${activeSection.name}") {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = AntiqueGold.copy(alpha = 0.08f),
                                border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = activeSection.headline,
                                        style = MaterialTheme.typography.titleSmall.copy(fontFamily = ScriptureFontFamily),
                                        fontWeight = FontWeight.Bold,
                                        color = AntiqueGold
                                    )
                                    Text(
                                        text = activeSection.intro,
                                        style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }

                        itemsIndexed(
                            items = steps,
                            key = { _, step -> "guide_step_${activeSection.name}_${step.id}" }
                        ) { index, step ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(AntiqueGold.copy(alpha = 0.16f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = step.icon,
                                            contentDescription = null,
                                            tint = AntiqueGold,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }

                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = "${index + 1}.",
                                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = UiFontFamily),
                                                fontWeight = FontWeight.Bold,
                                                color = AntiqueGold
                                            )
                                            Text(
                                                text = step.title,
                                                style = MaterialTheme.typography.titleSmall.copy(fontFamily = UiFontFamily),
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                        Text(
                                            text = step.description,
                                            style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        if (activeSection == initialSection && primaryActionLabel != null && onPrimaryAction != null) {
                            item(key = "guide_cta_${activeSection.name}") {
                                Button(
                                    onClick = {
                                        onDismissRequest()
                                        onPrimaryAction()
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = AntiqueGold,
                                        contentColor = Color(0xFF121212)
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 4.dp)
                                ) {
                                    Text(
                                        text = primaryActionLabel,
                                        fontFamily = UiFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(vertical = 4.dp)
                                    )
                                }
                            }
                        }

                        if (onResetTips != null) {
                            item(key = "guide_reset_tips_${activeSection.name}") {
                                Box(
                                    modifier = Modifier.fillMaxWidth(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    TextButton(onClick = onResetTips) {
                                        Icon(
                                            imageVector = Icons.Default.Replay,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Show all screen tips again",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        item(key = "guide_bottom_spacer_${activeSection.name}") {
                            Spacer(modifier = Modifier.height(8.dp))
                        }
                    }
                }
            }
        }
    }
}
