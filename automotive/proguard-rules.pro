# ProGuard rules para OmniFlow Automotive

# Mantener clases de Compose y Material3
-keep class androidx.compose.** { *; }
-keep class androidx.compose.material3.** { *; }

# Mantener clases de Car App (si se usa)
-keep class androidx.car.app.** { *; }

# Mantener clases de Ktor (vienen del core)
-keep class io.ktor.** { *; }
-keepclassmembers class io.ktor.** { *; }

# Mantener ViewModels y modelos
-keep class dall.app.omniflow.** { *; }

# ZXing para QR
-keep class com.google.zxing.** { *; }
