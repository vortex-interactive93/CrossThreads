package com.crossthreads.bible.ui.account

import android.app.Activity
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WorkspacePremium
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.crossthreads.bible.data.repository.EntitlementTier
import com.crossthreads.bible.data.repository.ScriptoriumBillingRepository
import com.crossthreads.bible.data.repository.ScriptoriumPlanSku
import com.crossthreads.bible.di.rememberAppContainer
import com.crossthreads.bible.ui.common.rememberIsWideStudySpread
import com.crossthreads.bible.ui.theme.AntiqueGold
import com.crossthreads.bible.ui.theme.ScriptureFontFamily
import com.crossthreads.bible.ui.theme.UiFontFamily

private data class PlusPerk(
    val id: String,
    val icon: ImageVector,
    val title: String,
    val detail: String
)

private val SCRIPTORIUM_PLUS_PERKS = listOf(
    PlusPerk(
        id = "ai",
        icon = Icons.Default.AutoAwesome,
        title = "Higher Ask the Scriptorium AI Limits",
        detail = "Generous daily passage reflections & chapter outlines (helps cover AI API costs)."
    ),
    PlusPerk(
        id = "sync",
        icon = Icons.Default.CloudDone,
        title = "Cross-Device Cloud Sync & Friends",
        detail = "Sync bookmarks, notes, prayers & trails across Android and upcoming iOS."
    ),
    PlusPerk(
        id = "offline_audio",
        icon = Icons.Default.Download,
        title = "Offline Full-Book Studio Audio",
        detail = "Download entire Barry Hays narrated books for flights, commutes & retreats."
    ),
    PlusPerk(
        id = "exports",
        icon = Icons.Default.Palette,
        title = "Clean Unbranded Share Plates & PDF",
        detail = "Hide the watermark on exported verse art cards and print PDF study notebooks."
    )
)

/**
 * Non-bouncing Scriptorium Dialog Sheet presenting optional Scriptorium+ plans
 * ($29.99/yr, $4.99/mo, and $49.99 Founding Patron Lifetime) backed by Google Play Billing.
 */
@Composable
fun ScriptoriumPlusSheet(
    onDismissRequest: () -> Unit
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val billingRepo = rememberAppContainer().billingRepository
    val isWideSpread = rememberIsWideStudySpread()

    val currentTier by billingRepo.entitlementTier.collectAsState()
    val formattedPrices by billingRepo.formattedPrices.collectAsState()
    val statusMessage by billingRepo.statusMessage.collectAsState()
    val isBusy by billingRepo.isBusy.collectAsState()

    var selectedSku by remember { mutableStateOf(ScriptoriumPlanSku.YEARLY) }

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
                .background(Color.Black.copy(alpha = 0.60f))
                .clickable { onDismissRequest() }
        ) {
            Surface(
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.32f)),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .then(
                        if (isWideSpread) {
                            Modifier.widthIn(max = 640.dp).fillMaxWidth().fillMaxHeight(0.90f)
                        } else {
                            Modifier.fillMaxWidth().fillMaxHeight(0.92f)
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
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(AntiqueGold.copy(alpha = 0.18f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.WorkspacePremium,
                                    contentDescription = null,
                                    tint = AntiqueGold,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = "Scriptorium+",
                                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = ScriptureFontFamily),
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Current: ${currentTier.displayLabel}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AntiqueGold
                                )
                            }
                        }

                        IconButton(onClick = onDismissRequest) {
                            Icon(Icons.Default.Close, contentDescription = "Close")
                        }
                    }

                    HorizontalDivider(color = AntiqueGold.copy(alpha = 0.22f))

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Core Free Forever Promise
                        item(key = "plus_free_promise") {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = AntiqueGold.copy(alpha = 0.08f),
                                border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "OUR PROMISE: CORE SCRIPTURE STAYS FREE",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 1.sp,
                                        color = AntiqueGold
                                    )
                                    Text(
                                        text = "All 4 Bible translations, Cross-Threads, the Golden Arc, Plain-English Dictionary, Strong's roots, 68 guides, 280 trivia & Barry Hays streaming audio remain 100% free and ad-free forever. Scriptorium+ keeps the lights on and covers AI & sync costs.",
                                        style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }

                        if (billingRepo.isFoundingReader2026) {
                            item(key = "plus_founding_reader_seal") {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                    border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.45f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Verified,
                                            contentDescription = null,
                                            tint = AntiqueGold,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = "Founding Reader · 2026 Archival Seal unlocked on this device",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }

                        // Fair Perks List
                        items(SCRIPTORIUM_PLUS_PERKS, key = { "plus_perk_${it.id}" }) { perk ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(
                                    imageVector = perk.icon,
                                    contentDescription = null,
                                    tint = AntiqueGold,
                                    modifier = Modifier.padding(top = 2.dp).size(18.dp)
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                    Text(
                                        text = perk.title,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = perk.detail,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        item(key = "plus_plans_header") {
                            Text(
                                text = if (!ScriptoriumBillingRepository.ENFORCE_PLUS_GATES) {
                                    "CHOOSE A PLAN (PREVIEW — ALL PERKS OPEN IN EARLY ACCESS)"
                                } else {
                                    "CHOOSE YOUR PLAN"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.9.sp,
                                color = AntiqueGold,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }

                        // Plan SKU Cards
                        items(ScriptoriumPlanSku.entries, key = { "plus_sku_${it.productId}" }) { sku ->
                            val isSelected = selectedSku == sku
                            val priceText = formattedPrices[sku] ?: sku.fallbackPrice
                            Surface(
                                onClick = { selectedSku = sku },
                                shape = RoundedCornerShape(16.dp),
                                color = if (isSelected) AntiqueGold.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                border = BorderStroke(
                                    width = if (isSelected) 2.dp else 1.dp,
                                    color = if (isSelected) AntiqueGold else MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        sku.badge?.let { badge ->
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = AntiqueGold.copy(alpha = 0.24f)
                                            ) {
                                                Text(
                                                    text = badge,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontSize = 9.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = AntiqueGold,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = sku.title,
                                            style = MaterialTheme.typography.titleSmall.copy(fontFamily = UiFontFamily),
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = sku.subtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    Spacer(modifier = Modifier.width(10.dp))

                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = priceText,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = AntiqueGold
                                        )
                                        if (isSelected) {
                                            Icon(
                                                imageVector = Icons.Default.CheckCircle,
                                                contentDescription = "Selected",
                                                tint = AntiqueGold,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        statusMessage?.let { msg ->
                            item(key = "plus_status_banner") {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = AntiqueGold.copy(alpha = 0.12f),
                                    border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.45f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = msg,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            }
                        }

                        item(key = "plus_cta_button") {
                            Button(
                                onClick = {
                                    if (activity != null) {
                                        billingRepo.launchPurchase(activity, selectedSku)
                                    }
                                },
                                enabled = !isBusy && currentTier != EntitlementTier.FOUNDING_PATRON,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = AntiqueGold,
                                    contentColor = Color(0xFF121212)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                            ) {
                                Text(
                                    text = if (currentTier == EntitlementTier.FOUNDING_PATRON) {
                                        "Thank You, Founding Patron"
                                    } else {
                                        "Continue with ${selectedSku.title}"
                                    },
                                    fontFamily = UiFontFamily,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        item(key = "plus_restore_row") {
                            Box(
                                modifier = Modifier.fillMaxWidth(),
                                contentAlignment = Alignment.Center
                            ) {
                                TextButton(
                                    onClick = { billingRepo.restorePurchases() },
                                    enabled = !isBusy
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Restore,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Restore Purchases",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        item(key = "plus_disclaimer") {
                            Text(
                                text = "Managed securely by Google Play. Subscriptions renew automatically unless canceled in Google Play Store → Payments & subscriptions. Not a tax-deductible charity donation.",
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 10.5.sp,
                                lineHeight = 15.sp,
                                textAlign = TextAlign.Center,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
