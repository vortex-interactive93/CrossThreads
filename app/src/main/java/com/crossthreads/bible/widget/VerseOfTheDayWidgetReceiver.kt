package com.crossthreads.bible.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.util.TypedValue
import android.widget.RemoteViews
import com.crossthreads.bible.MainActivity
import com.crossthreads.bible.R
import com.crossthreads.bible.data.repository.ReaderPreferences
import com.crossthreads.bible.ui.theme.ThemeMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class VerseOfTheDayWidgetReceiver : AppWidgetProvider() {

    companion object {
        const val ACTION_REFRESH_WIDGET = "com.crossthreads.bible.ACTION_REFRESH_WIDGET"

        const val EXTRA_BOOK_ID = "extra_book_id"
        const val EXTRA_CHAPTER = "extra_chapter"
        const val EXTRA_VERSE_NUMBER = "extra_verse_number"
        const val EXTRA_OPEN_THREADS = "extra_open_threads"
        const val EXTRA_OPEN_QUIET_TIME = "extra_open_quiet_time"

        fun updateAllWidgets(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, VerseOfTheDayWidgetReceiver::class.java))
            if (ids.isNotEmpty()) {
                val provider = VerseOfTheDayWidgetReceiver()
                provider.onUpdate(context, manager, ids)
            }
            val intent = Intent(context, VerseOfTheDayWidgetReceiver::class.java).apply {
                action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
            }
            context.sendBroadcast(intent)

            // Update Continue Reading Widgets as well
            ContinueReadingWidgetReceiver.updateAllWidgets(context)
        }

        fun updateSingleWidget(context: Context, widgetId: Int) {
            if (widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                val manager = AppWidgetManager.getInstance(context)
                val provider = VerseOfTheDayWidgetReceiver()
                provider.onUpdate(context, manager, intArrayOf(widgetId))

                val intent = Intent(context, VerseOfTheDayWidgetReceiver::class.java).apply {
                    action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, intArrayOf(widgetId))
                }
                context.sendBroadcast(intent)
            } else {
                updateAllWidgets(context)
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_REFRESH_WIDGET) {
            DailyVerseProvider.cycleNextVerse(context)
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, VerseOfTheDayWidgetReceiver::class.java))
            onUpdate(context, manager, ids)
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
        val minHeight = newOptions.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 110)
        val maxLines = when {
            minHeight >= 250 -> 10
            minHeight >= 170 -> 6
            else -> 4
        }
        val textSizeSp = when {
            minHeight >= 250 -> 17f
            minHeight >= 170 -> 16f
            else -> 15f
        }

        val views = RemoteViews(context.packageName, R.layout.widget_verse_of_the_day)
        views.setInt(R.id.widget_verse_text, "setMaxLines", maxLines)
        views.setTextViewTextSize(R.id.widget_verse_text, TypedValue.COMPLEX_UNIT_SP, textSizeSp)
        appWidgetManager.partiallyUpdateAppWidget(appWidgetId, views)
    }

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        if (appWidgetIds.isEmpty()) return
        val pendingResult = goAsync()

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val dailyVerse = DailyVerseProvider.getDailyVerse(context)
                val prefs = ReaderPreferences(context)

                for (widgetId in appWidgetIds) {
                    val views = RemoteViews(context.packageName, R.layout.widget_verse_of_the_day)

                    val widgetThemeOption = WidgetConfigActivity.getSavedWidgetTheme(context, widgetId)
                    val effectiveTheme = when (widgetThemeOption) {
                        "MIDNIGHT" -> ThemeMode.DARK
                        "PARCHMENT" -> ThemeMode.LIGHT
                        "SEPIA" -> ThemeMode.SEPIA
                        else -> prefs.themeMode
                    }

                    // Multi-Theme Bespoke Drawables & Colors
                    val (bgDrawable, pillDrawable, textColor, refColor, headerColor) = when (effectiveTheme) {
                        ThemeMode.LIGHT -> Quint(
                            R.drawable.widget_bg_light,
                            R.drawable.widget_thread_pill_light,
                            Color.parseColor("#2A241E"),
                            Color.parseColor("#9E8022"),
                            Color.parseColor("#9E8022")
                        )
                        ThemeMode.SEPIA -> Quint(
                            R.drawable.widget_bg_sepia,
                            R.drawable.widget_thread_pill_sepia,
                            Color.parseColor("#3A2E20"),
                            Color.parseColor("#B8962A"),
                            Color.parseColor("#B8962A")
                        )
                        else -> Quint(
                            R.drawable.widget_bg_dark,
                            R.drawable.widget_thread_pill_dark,
                            Color.parseColor("#F2EDE4"),
                            Color.parseColor("#CFB53B"),
                            Color.parseColor("#CFB53B")
                        )
                    }

                    views.setInt(R.id.widget_container, "setBackgroundResource", bgDrawable)
                    views.setInt(R.id.widget_thread_pill, "setBackgroundResource", pillDrawable)
                    views.setInt(R.id.widget_quiet_time_pill, "setBackgroundResource", pillDrawable)
                    views.setTextColor(R.id.widget_header_title, headerColor)
                    views.setTextColor(R.id.widget_verse_text, textColor)
                    views.setTextColor(R.id.widget_verse_ref, refColor)
                    views.setTextColor(R.id.widget_thread_pill, refColor)
                    views.setTextColor(R.id.widget_quiet_time_pill, refColor)

                    views.setTextViewText(R.id.widget_verse_text, "“${dailyVerse.verseText}”")
                    views.setTextViewText(
                        R.id.widget_verse_ref,
                        "${dailyVerse.bookName} ${dailyVerse.chapter}:${dailyVerse.verseNumber} · BSB"
                    )

                    if (dailyVerse.pairedRefLabel != null) {
                        val threadText = if (dailyVerse.threadCount > 0) {
                            "↔ ${dailyVerse.pairedRefLabel}  ·  ${dailyVerse.threadCount} Threads →"
                        } else {
                            "↔ ${dailyVerse.pairedRefLabel}  ·  Explore Threads →"
                        }
                        views.setTextViewText(R.id.widget_thread_pill, threadText)
                        views.setViewVisibility(R.id.widget_thread_pill, android.view.View.VISIBLE)
                    } else {
                        views.setTextViewText(R.id.widget_thread_pill, "↔ Explore Scripture Threads →")
                        views.setViewVisibility(R.id.widget_thread_pill, android.view.View.VISIBLE)
                    }

                    // Intent for Refresh Button
                    val refreshIntent = Intent(context, VerseOfTheDayWidgetReceiver::class.java).apply {
                        action = ACTION_REFRESH_WIDGET
                    }
                    val refreshPending = PendingIntent.getBroadcast(
                        context,
                        101,
                        refreshIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    views.setOnClickPendingIntent(R.id.widget_btn_refresh, refreshPending)

                    // Deep-link intent for Verse Body & Reference (opens Reader)
                    val openVerseIntent = Intent(context, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                        putExtra(EXTRA_BOOK_ID, dailyVerse.bookId)
                        putExtra(EXTRA_CHAPTER, dailyVerse.chapter)
                        putExtra(EXTRA_VERSE_NUMBER, dailyVerse.verseNumber)
                        putExtra(EXTRA_OPEN_THREADS, false)
                    }
                    val openVersePending = PendingIntent.getActivity(
                        context,
                        widgetId * 10 + 1,
                        openVerseIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    views.setOnClickPendingIntent(R.id.widget_verse_text, openVersePending)
                    views.setOnClickPendingIntent(R.id.widget_verse_ref, openVersePending)
                    views.setOnClickPendingIntent(R.id.widget_container, openVersePending)

                    // Deep-link intent for Thread Footer Pill (opens Reader & Intersections Sheet)
                    val openThreadIntent = Intent(context, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                        putExtra(EXTRA_BOOK_ID, dailyVerse.bookId)
                        putExtra(EXTRA_CHAPTER, dailyVerse.chapter)
                        putExtra(EXTRA_VERSE_NUMBER, dailyVerse.verseNumber)
                        putExtra(EXTRA_OPEN_THREADS, true)
                    }
                    val openThreadPending = PendingIntent.getActivity(
                        context,
                        widgetId * 10 + 2,
                        openThreadIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    views.setOnClickPendingIntent(R.id.widget_thread_pill, openThreadPending)

                    // Direct 1-tap launch into 5-Min Daily Scriptorium Quiet Time
                    val openQuietTimeIntent = Intent(context, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                        putExtra(EXTRA_OPEN_QUIET_TIME, true)
                    }
                    val openQuietTimePending = PendingIntent.getActivity(
                        context,
                        widgetId * 10 + 3,
                        openQuietTimeIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    views.setOnClickPendingIntent(R.id.widget_quiet_time_pill, openQuietTimePending)

                    appWidgetManager.updateAppWidget(widgetId, views)
                }
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                pendingResult.finish()
            }
        }
    }

    private data class Quint<A, B, C, D, E>(
        val first: A,
        val second: B,
        val third: C,
        val fourth: D,
        val fifth: E
    )
}
