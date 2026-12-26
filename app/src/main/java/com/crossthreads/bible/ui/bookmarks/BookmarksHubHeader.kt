package com.crossthreads.bible.ui.bookmarks

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.SdCard
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.crossthreads.bible.data.model.HighlightColor
import com.crossthreads.bible.ui.theme.AntiqueGold

@Composable
internal fun OfflineBackupCard(
    onExportClick: () -> Unit,
    onRestoreClick: () -> Unit,
    onExportPdfClick: () -> Unit = {},
    onShareMarkdownClick: () -> Unit = {},
    onOpenCloudSyncClick: (() -> Unit)? = null
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .padding(14.dp)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.SdCard,
                    contentDescription = "Backup",
                    tint = AntiqueGold,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "OFFLINE DATA & BACKUP",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = AntiqueGold
                )
            }

            Text(
                text = "Export or restore your study notes, highlights, bookmarks, reading history, and prayer journal 100% offline.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onExportClick,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.5f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = AntiqueGold),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.Upload,
                        contentDescription = "Export",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Export Backup", fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                }

                OutlinedButton(
                    onClick = onRestoreClick,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.Download,
                        contentDescription = "Restore",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Restore Backup", fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onExportPdfClick,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.42f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = AntiqueGold),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.PictureAsPdf,
                        contentDescription = "Export PDF",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Export PDF", fontWeight = FontWeight.SemiBold, fontSize = 12.sp, maxLines = 1)
                }

                OutlinedButton(
                    onClick = onShareMarkdownClick,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.Description,
                        contentDescription = "Share Markdown",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Share Markdown", fontWeight = FontWeight.SemiBold, fontSize = 11.5.sp, maxLines = 1)
                }
            }

            if (onOpenCloudSyncClick != null) {
                OutlinedButton(
                    onClick = onOpenCloudSyncClick,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.5f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = AntiqueGold),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Default.People,
                        contentDescription = "Cloud Sync & Friends",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Cloud Sync & Friends (Optional)", fontWeight = FontWeight.SemiBold, fontSize = 12.sp, maxLines = 1)
                }
            }
        }
    }
}

@Composable
internal fun BookmarksSearchBar(
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit
) {
    OutlinedTextField(
        value = searchQuery,
        onValueChange = onSearchQueryChange,
        placeholder = { Text("Search verses, notes, journal...", fontSize = 13.sp, maxLines = 1) },
        leadingIcon = {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = "Search Hub",
                tint = AntiqueGold,
                modifier = Modifier.size(18.dp)
            )
        },
        trailingIcon = {
            if (searchQuery.isNotEmpty()) {
                IconButton(onClick = { onSearchQueryChange("") }) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Clear Search",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = AntiqueGold,
            unfocusedBorderColor = MaterialTheme.colorScheme.outline
        ),
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
internal fun BookmarksFilterBars(
    selectedFilter: String,
    onSelectFilter: (String) -> Unit,
    selectedColorFilter: HighlightColor?,
    onSelectColorFilter: (HighlightColor?) -> Unit,
    selectedJournalFilter: String,
    onSelectJournalFilter: (String) -> Unit,
    filterCounts: Map<String, Int>
) {
    val filterScrollState = rememberScrollState()
    val filters = listOf("All", "Bookmarks", "Highlights", "Notes", "Trails", "Journal", "History")

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(filterScrollState),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        filters.forEach { filterName ->
            val isSelected = selectedFilter == filterName
            val count = filterCounts[filterName] ?: 0

            FilterChip(
                selected = isSelected,
                onClick = { onSelectFilter(filterName) },
                label = { Text("$filterName ($count)", fontSize = 11.sp) },
                modifier = Modifier.height(30.dp),
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = AntiqueGold.copy(alpha = 0.2f),
                    selectedLabelColor = AntiqueGold
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = isSelected,
                    borderColor = MaterialTheme.colorScheme.outline,
                    selectedBorderColor = AntiqueGold
                )
            )
        }
    }

    if (selectedFilter == "Highlights" || selectedFilter == "All") {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val isAllColorSelected = selectedColorFilter == null
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (isAllColorSelected) AntiqueGold.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, if (isAllColorSelected) AntiqueGold else Color.Transparent),
                modifier = Modifier.clickable { onSelectColorFilter(null) }
            ) {
                Text(
                    text = "All Colors",
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.sp,
                    fontWeight = if (isAllColorSelected) FontWeight.Bold else FontWeight.Medium,
                    color = if (isAllColorSelected) AntiqueGold else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }

            HighlightColor.entries.forEach { colorEnum ->
                val isSelected = selectedColorFilter == colorEnum
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isSelected) colorEnum.composeColor.copy(alpha = 0.24f) else MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, if (isSelected) colorEnum.composeColor else Color.Transparent),
                    modifier = Modifier.clickable { onSelectColorFilter(if (isSelected) null else colorEnum) }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(colorEnum.composeColor)
                        )
                        Text(
                            text = colorEnum.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) colorEnum.composeColor else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }

    if (selectedFilter == "Journal") {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val journalSubFilters = listOf("All", "Prayers", "Reflections", "Answered")
            journalSubFilters.forEach { sub ->
                val isSelected = selectedJournalFilter == sub
                val chipBg by animateColorAsState(
                    targetValue = if (isSelected) AntiqueGold.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant,
                    label = "JournSubBg"
                )
                val chipBorder by animateColorAsState(
                    targetValue = if (isSelected) AntiqueGold else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                    label = "JournSubBorder"
                )

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = chipBg,
                    border = BorderStroke(1.dp, chipBorder),
                    modifier = Modifier.clickable { onSelectJournalFilter(sub) }
                ) {
                    Text(
                        text = sub,
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) AntiqueGold else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
internal fun ImportCommunityTrailDialog(
    shareCodeInput: String,
    onShareCodeChange: (String) -> Unit,
    onConfirmImport: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Import Community Trail",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Enter a 6-character trail share code (e.g. TRL-89A2 or SAMPLE) to import into your offline study library:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = shareCodeInput,
                    onValueChange = onShareCodeChange,
                    placeholder = { Text("e.g. TRL-89A2", fontSize = 12.sp) },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AntiqueGold,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirmImport,
                enabled = shareCodeInput.isNotBlank(),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = AntiqueGold)
            ) {
                Text("Import Trail", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    )
}
