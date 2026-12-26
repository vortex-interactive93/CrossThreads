# Keep AndroidX Startup
-keep class androidx.startup.** { *; }

# Keep Kotlin stdlib & coroutines
-dontwarn kotlin.**
-dontwarn kotlinx.**
-keepclassmembers class ** {
    *** $VALUES;
}

# Keep CrossThreads Models, Repositories, Services, Notifications, and Widgets
-keep class com.crossthreads.bible.data.model.** { *; }
-keep class com.crossthreads.bible.data.repository.** { *; }
-keep class com.crossthreads.bible.notifications.** { *; }
-keep class com.crossthreads.bible.widget.** { *; }
-keep class com.crossthreads.bible.ui.reader.BibleAudioPlaybackService { *; }
-keep class com.android.billingclient.** { *; }
