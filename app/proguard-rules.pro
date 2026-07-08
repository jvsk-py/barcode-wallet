# Keep ZXing — needed at runtime for code generation
-keep class com.google.zxing.** { *; }

# Keep ML Kit — reflection used internally
-keep class com.google.mlkit.** { *; }
-keep class com.google.android.gms.** { *; }

# Room — keep generated implementations
-keep class * extends androidx.room.RoomDatabase
-dontwarn androidx.room.**

# Kotlin coroutines
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}

# General Android
-keepattributes *Annotation*
-keepattributes SourceFile,LineNumberTable
