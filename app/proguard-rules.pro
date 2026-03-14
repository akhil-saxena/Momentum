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

# Glance Widget
-keep class com.momentum.app.widget.** { *; }

# WorkManager
-keep class com.momentum.app.util.ReminderWorker { *; }

# Coroutines
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}

# Enums
-keepclassmembers enum * { *; }
