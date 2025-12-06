# ProGuard rules para OmniFlow Files

# Mantener clases de Compose
-keep class androidx.compose.** { *; }

# Mantener clases de TV Compose
-keep class androidx.tv.** { *; }

# Mantener clases de Wear Compose
-keep class androidx.wear.** { *; }

# Mantener clases de Ktor
-keep class io.ktor.** { *; }
-keepclassmembers class io.ktor.** { *; }

# Mantener ViewModel y modelos
-keep class dall.app.omniflow.** { *; }

# ZXing
-keep class com.google.zxing.** { *; }
