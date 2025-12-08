# ProGuard rules para OmniFlow Wear

# Mantener clases de Compose
-keep class androidx.compose.** { *; }

# Mantener clases de Wear Compose
-keep class androidx.wear.** { *; }
-keep class com.google.android.horologist.** { *; }

# Mantener clases de Ktor (vienen del core)
-keep class io.ktor.** { *; }
-keepclassmembers class io.ktor.** { *; }

# Mantener ViewModels y modelos
-keep class dall.app.omniflow.** { *; }
