# Momentum ProGuard / R8 Rules

# Room
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-keep class com.momentum.app.data.model.** { *; }
-keep class com.momentum.app.data.dao.DailyTotal { *; }

# Hilt
-keep class dagger.hilt.** { *; }

# Kotlin Serialization
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keep,includedescriptorclasses class com.momentum.app.**$$serializer { *; }
-keepclassmembers class com.momentum.app.** {
    *** Companion;
}
-keepclasseswithmembers class com.momentum.app.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Gson serialization - keep BackupData and all fields
-keep class com.momentum.app.util.BackupData { *; }
-keep class com.momentum.app.util.ExportUtils { *; }

# Google Drive API
-keep class com.google.api.** { *; }
-keep class com.google.api.services.drive.** { *; }
-keep class com.google.api.client.** { *; }
-keep class com.google.http.** { *; }
-dontwarn com.google.api.client.extensions.android.**
-dontwarn com.google.api.client.googleapis.extensions.android.**
-dontwarn javax.naming.**
-dontwarn org.apache.http.**
-dontwarn org.ietf.jgss.**

# Glance Widget
-keep class com.momentum.app.widget.** { *; }

# WorkManager
-keep class com.momentum.app.util.ReminderWorker { *; }

# Coroutines
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}

# Enums
-keepclassmembers enum * { *; }

# Background workers are stored by class name: scheduled reminders outlive an app update, so a
# worker renamed by shrinking in one release could not be found by the next.
-keep class * extends androidx.work.ListenableWorker
