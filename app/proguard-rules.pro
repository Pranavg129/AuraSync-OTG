# AuraSync OTG - ProGuard / R8 Rules
# Developed by Pranav Goyal

# Keep libaums USB mass storage classes
-keep class me.jahnen.libaums.** { *; }
-dontwarn me.jahnen.libaums.**

# Keep Room entities & generated classes
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-dontwarn androidx.room.paging.**

# Keep Kotlin Coroutines
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
