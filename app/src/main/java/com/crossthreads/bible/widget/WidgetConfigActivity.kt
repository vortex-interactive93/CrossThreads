package com.crossthreads.bible.widget

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.crossthreads.bible.data.repository.ReaderPreferences
import com.crossthreads.bible.ui.theme.AntiqueGold
import com.crossthreads.bible.ui.theme.CrossThreadsTheme
import com.crossthreads.bible.ui.theme.ScriptureFontFamily
import com.crossthreads.bible.ui.theme.ThemeMode

private data class PreviewColors(
    val bg: Color,
    val text: Color,
    val gold: Color,
    val pillBg: Color,
    val pillBorder: Color,
    val pillText: Color
)

class WidgetConfigActivity : ComponentActivity() {

    private var appWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID

    companion object {
        private const val PREFS_NAME = "crossthreads_widget_prefs"
        private const val KEY_GLOBAL_THEME = "global_widget_theme"
        private const val KEY_PREFIX_THEME = "widget_theme_"

        fun getSavedWidgetTheme(context: Context, widgetId: Int): String {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            if (widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                val perInstance = prefs.getString("$KEY_PREFIX_THEME$widgetId", null)
                if (perInstance != null) return perInstance
            }
            return prefs.getString(KEY_GLOBAL_THEME, "FOLLOW_APP") ?: "FOLLOW_APP"
        }

        fun saveWidgetTheme(context: Context, widgetId: Int, themeOption: String) {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val editor = prefs.edit()
            editor.putString(KEY_GLOBAL_THEME, themeOption)

            val manager = AppWidgetManager.getInstance(context)
            val activeIds = manager.getAppWidgetIds(ComponentName(context, VerseOfTheDayWidgetReceiver::class.java))

            if (widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                editor.putString("$KEY_PREFIX_THEME$widgetId", themeOption)
            } else {
                for (id in activeIds) {
                    editor.putString("$KEY_PREFIX_THEME$id", themeOption)
                }
            }
            editor.apply()
        }

        fun pinWidgetToHomeScreen(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val appWidgetManager = AppWidgetManager.getInstance(context)
                val myProvider = ComponentName(context, VerseOfTheDayWidgetReceiver::class.java)
                if (appWidgetManager.isRequestPinAppWidgetSupported) {
                    val success = appWidgetManager.requestPinAppWidget(myProvider, null, null)
                    if (success) {
                        Toast.makeText(context, "Pin widget request sent to launcher!", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(context, "Pinning widgets is not supported by your launcher.", Toast.LENGTH_SHORT).show()
                    }
                } else {
                    Toast.makeText(context, "Pinning widgets is not supported by your launcher.", Toast.LENGTH_LONG).show()
                }
            } else {
                Toast.makeText(context, "Long-press your home screen and select Widgets -> CrossThreads to add.", Toast.LENGTH_LONG).show()
            }
        }
    }

    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setResult(Activity.RESULT_CANCELED)

        val extras = intent.extras
        if (extras != null) {
            appWidgetId = extras.getInt(
                AppWidgetManager.EXTRA_APPWIDGET_ID,
                AppWidgetManager.INVALID_APPWIDGET_ID
            )
        }

        val initialOption = getSavedWidgetTheme(this, appWidgetId)

        setContent {
            val readerPrefs = remember { ReaderPreferences(this) }
            var selectedOption by remember { mutableStateOf(initialOption) }

            CrossThreadsTheme(themeMode = readerPrefs.themeMode) {
                Scaffold(
                    topBar = {
                        TopAppBar(
                            title = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Tune,
                                        contentDescription = null,
                                        tint = AntiqueGold
                                    )
                                    Text(
                                        text = "Widget Theme Settings",
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            },
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.background
                            )
                        )
                    },
                    containerColor = MaterialTheme.colorScheme.background
                ) { innerPadding ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .padding(horizontal = 20.dp, vertical = 12.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Text(
                            text = "APPEARANCE MODE",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = AntiqueGold,
                            letterSpacing = 1.sp
                        )

                        Text(
                            text = "Choose a custom theme for this Home Screen widget instance. You can match the app theme or lock a specific look.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        // Theme Options
                        val options = listOf(
                            Triple("FOLLOW_APP", "Match App Theme", "Dynamically updates with active app theme"),
                            Triple("MIDNIGHT", "Obsidian Gold", "Obsidian black surface with bright gold accents"),
                            Triple("PARCHMENT", "Warm Parchment", "Parchment tone surface with warm gold accents"),
                            Triple("SEPIA", "Sepia Scriptorium", "Classic sepia surface with antique gold accents")
                        )

                        options.forEach { (code, title, subtitle) ->
                            val isSelected = selectedOption == code
                            val cardBg by animateColorAsState(
                                targetValue = if (isSelected) AntiqueGold.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surface,
                                label = "ConfigBg"
                            )
                            val cardBorder by animateColorAsState(
                                targetValue = if (isSelected) AntiqueGold else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                                label = "ConfigBorder"
                            )

                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = cardBg,
                                border = BorderStroke(1.dp, cardBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedOption = code }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .padding(16.dp)
                                        .fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = if (isSelected) AntiqueGold else MaterialTheme.colorScheme.surfaceVariant,
                                        border = BorderStroke(1.dp, if (isSelected) AntiqueGold else MaterialTheme.colorScheme.outline),
                                        modifier = Modifier.size(24.dp)
                                    ) {
                                        if (isSelected) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Default.Check,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.surface,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            }
                                        }
                                    }

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = title,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isSelected) AntiqueGold else MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = subtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        // Preview Card
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "WIDGET PREVIEW",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                letterSpacing = 1.sp
                            )

                            val effectiveMode = when (selectedOption) {
                                "MIDNIGHT" -> ThemeMode.DARK
                                "PARCHMENT" -> ThemeMode.LIGHT
                                "SEPIA" -> ThemeMode.SEPIA
                                else -> readerPrefs.themeMode
                            }

                            val colors = when (effectiveMode) {
                                ThemeMode.LIGHT -> PreviewColors(
                                    bg = Color(0xFFFAF6EE),
                                    text = Color(0xFF1C1917),
                                    gold = Color(0xFF8A6508),
                                    pillBg = Color(0x1FCFB53B),
                                    pillBorder = Color(0x66B8860B),
                                    pillText = Color(0xFF8A6508)
                                )
                                ThemeMode.SEPIA -> PreviewColors(
                                    bg = Color(0xFFF3E7D3),
                                    text = Color(0xFF2B2118),
                                    gold = Color(0xFFB8962A),
                                    pillBg = Color(0x1FBC962A),
                                    pillBorder = Color(0x55BC962A),
                                    pillText = Color(0xFFB8962A)
                                )
                                else -> PreviewColors(
                                    bg = Color(0xFF111013),
                                    text = Color(0xFFF5F3EE),
                                    gold = AntiqueGold,
                                    pillBg = Color(0x26CFB53B),
                                    pillBorder = Color(0x66CFB53B),
                                    pillText = AntiqueGold
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = colors.bg,
                                border = BorderStroke(1.dp, colors.gold.copy(alpha = 0.4f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "CROSSTHREADS · DAILY THREAD",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.gold,
                                        fontSize = 9.sp,
                                        letterSpacing = 1.sp
                                    )

                                    Text(
                                        text = "“Look, the Lamb of God, who takes away the sin of the world!”",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = ScriptureFontFamily),
                                        color = colors.text
                                    )

                                    Text(
                                        text = "John 1:29 · BSB",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.gold
                                    )

                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = colors.pillBg,
                                        border = BorderStroke(1.dp, colors.pillBorder)
                                    ) {
                                        Text(
                                            text = "↔ Isaiah 53:7  ·  20 Threads →",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = colors.pillText,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // Action Buttons Row (Pin Widget + Apply Theme)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = {
                                    pinWidgetToHomeScreen(this@WidgetConfigActivity)
                                },
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.6f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Widgets,
                                    contentDescription = "Add Widget",
                                    tint = AntiqueGold,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Add Widget", fontWeight = FontWeight.Bold, color = AntiqueGold, fontSize = 13.sp)
                            }

                            Button(
                                onClick = {
                                    saveWidgetTheme(this@WidgetConfigActivity, appWidgetId, selectedOption)
                                    VerseOfTheDayWidgetReceiver.updateAllWidgets(this@WidgetConfigActivity)

                                    val resultValue = Intent().apply {
                                        putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                                    }
                                    setResult(Activity.RESULT_OK, resultValue)
                                    Toast.makeText(this@WidgetConfigActivity, "Widget theme applied!", Toast.LENGTH_SHORT).show()
                                    finish()
                                },
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = AntiqueGold),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                            ) {
                                Text("Apply Theme", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}
