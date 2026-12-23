# Keep AndroidX Startup
-keep class androidx.startup.** { *; }

# Keep Kotlin stdlib & coroutines
-dontwarn kotlin.**
-dontwarn kotlinx.**
-keepclassmembers class ** {
    *** $VALUES;
}

# Keep CrossThreads Models, Repositories, Notifications, and Navigation
-keep class com.crossthreads.bible.data.model.** { *; }
-keep class com.crossthreads.bible.data.repository.** { *; }
-keep class com.crossthreads.bible.notifications.** { *; }
-keep class com.crossthreads.bible.widget.** { *; }
