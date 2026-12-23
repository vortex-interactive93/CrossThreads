package com.crossthreads.bible.notifications

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.crossthreads.bible.MainActivity
import com.crossthreads.bible.R
import com.crossthreads.bible.data.repository.ReadingPlanRepository

class DailyReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val repo = ReadingPlanRepository(context)
        if (!repo.isReminderEnabled) return

        val activePlan = repo.getActivePlan()
        val completedDays = repo.getCompletedDayNumbers(activePlan.id)

        // Find first uncompleted day, or day 1 if all complete
        val todayDay = activePlan.days.firstOrNull { !completedDays.contains(it.dayNumber) }
            ?: activePlan.days.firstOrNull()
            ?: return

        val mainIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("extra_book_id", todayDay.primaryPassage.bookId)
            putExtra("extra_chapter", todayDay.primaryPassage.chapter)
            todayDay.primaryPassage.startVerse?.let { putExtra("extra_verse", it) }
            putExtra("extra_open_plan", true)
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            2001,
            mainIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val contentTitle = "CrossThreads Daily Scripture"
        val contentText = "Day ${todayDay.dayNumber}: ${todayDay.title}"

        val builder = NotificationCompat.Builder(context, DailyReminderScheduler.CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(contentTitle)
            .setContentText(contentText)
            .setStyle(NotificationCompat.BigTextStyle().bigText("$contentText\n${todayDay.bridgeSummary}"))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)

        try {
            val notificationManager =
                context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.notify(3001, builder.build())
        } catch (_: Exception) {}

        // Re-schedule for next day
        DailyReminderScheduler.scheduleDailyReminder(context)
    }
}
