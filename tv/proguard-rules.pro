# ProGuard rules para OmniFlow TV

# Mantener clases de Compose
-keep class androidx.compose.** { *; }

# Mantener clases de TV Compose
-keep class androidx.tv.** { *; }

# Mantener clases de Ktor (vienen del core)
-keep class io.ktor.** { *; }
-keepclassmembers class io.ktor.** { *; }

# Mantener ViewModels y modelos
-keep class dall.app.omniflow.** { *; }

# ZXing para QR
-keep class com.google.zxing.** { *; }
