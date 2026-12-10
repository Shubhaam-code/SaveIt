# Keep Room entities and generated database classes
-keep class com.smartclipboard.notes.data.** { *; }
-keep class com.smartclipboard.notes.database.** { *; }

# Keep Kotlin Coroutines
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
