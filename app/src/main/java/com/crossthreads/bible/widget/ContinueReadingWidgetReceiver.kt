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
import com.crossthreads.bible.data.repository.BibleRepository
import com.crossthreads.bible.data.repository.ReaderPreferences
import com.crossthreads.bible.ui.theme.ThemeMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ContinueReadingWidgetReceiver : AppWidgetProvider() {

    companion object {
        fun updateAllWidgets(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, ContinueReadingWidgetReceiver::class.java))
            if (ids.isNotEmpty()) {
                val provider = ContinueReadingWidgetReceiver()
                provider.onUpdate(context, manager, ids)
            }
            val intent = Intent(context, ContinueReadingWidgetReceiver::class.java).apply {
                action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
            }
            context.sendBroadcast(intent)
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
            minHeight >= 250 -> 6
            minHeight >= 170 -> 4
            else -> 2
        }
        val textSizeSp = when {
            minHeight >= 250 -> 14f
            minHeight >= 170 -> 13f
            else -> 12f
        }

        val views = RemoteViews(context.packageName, R.layout.widget_continue_reading)
        views.setInt(R.id.widget_continue_snippet, "setMaxLines", maxLines)
        views.setTextViewTextSize(R.id.widget_continue_snippet, TypedValue.COMPLEX_UNIT_SP, textSizeSp)
        appWidgetManager.partiallyUpdateAppWidget(appWidgetId, views)
    }

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        if (appWidgetIds.isEmpty()) return
        val pendingResult = goAsync()

        CoroutineScope(Dispatchers.IO).launch {
            try {
                BibleRepository.init(context)
                val prefs = ReaderPreferences(context)
                val lastBookId = prefs.lastBookId
                val lastChapter = prefs.lastChapter

                val books = BibleRepository.getBooks()
                val foundBook = books.firstOrNull { it.id.equals(lastBookId, ignoreCase = true) }
                val bookName = foundBook?.name ?: lastBookId

                val verses = BibleRepository.getVerses(lastBookId, lastChapter)
                val firstVerse = verses.firstOrNull()
                val verseText = firstVerse?.plainText?.replace(Regex("""\s+"""), " ")?.trim() ?: "In the beginning..."
                val verseNum = firstVerse?.verseNumber ?: 1

                for (widgetId in appWidgetIds) {
                    val views = RemoteViews(context.packageName, R.layout.widget_continue_reading)

                    val widgetThemeOption = WidgetConfigActivity.getSavedWidgetTheme(context, widgetId)
                    val effectiveTheme = when (widgetThemeOption) {
                        "MIDNIGHT" -> ThemeMode.DARK
                        "PARCHMENT" -> ThemeMode.LIGHT
                        "SEPIA" -> ThemeMode.SEPIA
                        else -> prefs.themeMode
                    }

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
                            Color.parseColor("#E6E8EC"),
                            Color.parseColor("#CFB53B"),
                            Color.parseColor("#CFB53B")
                        )
                    }

                    views.setInt(R.id.widget_continue_container, "setBackgroundResource", bgDrawable)
                    views.setInt(R.id.widget_continue_btn, "setBackgroundResource", pillDrawable)
                    views.setTextColor(R.id.widget_continue_header, headerColor)
                    views.setTextColor(R.id.widget_continue_title, refColor)
                    views.setTextColor(R.id.widget_continue_snippet, textColor)
                    views.setTextColor(R.id.widget_continue_btn, refColor)

                    views.setTextViewText(R.id.widget_continue_title, "$bookName $lastChapter")
                    views.setTextViewText(R.id.widget_continue_snippet, "“$verseText”")
                    views.setTextViewText(R.id.widget_continue_btn, "Continue Reading →")

                    // Open Reader Intent
                    val openIntent = Intent(context, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                        putExtra(VerseOfTheDayWidgetReceiver.EXTRA_BOOK_ID, lastBookId)
                        putExtra(VerseOfTheDayWidgetReceiver.EXTRA_CHAPTER, lastChapter)
                        putExtra(VerseOfTheDayWidgetReceiver.EXTRA_VERSE_NUMBER, verseNum)
                        putExtra(VerseOfTheDayWidgetReceiver.EXTRA_OPEN_THREADS, false)
                    }

                    val pendingIntent = PendingIntent.getActivity(
                        context,
                        widgetId * 20 + 1,
                        openIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )

                    views.setOnClickPendingIntent(R.id.widget_continue_container, pendingIntent)
                    views.setOnClickPendingIntent(R.id.widget_continue_title, pendingIntent)
                    views.setOnClickPendingIntent(R.id.widget_continue_snippet, pendingIntent)
                    views.setOnClickPendingIntent(R.id.widget_continue_btn, pendingIntent)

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
