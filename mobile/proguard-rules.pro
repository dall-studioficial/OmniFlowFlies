# ============================================
# ProGuard rules para OmniFlow Mobile
# ============================================

# Mantener clases de Compose y Material3
-keep class androidx.compose.** { *; }
-keep class androidx.compose.material3.** { *; }

# Mantener clases de Ktor
-keep class io.ktor.** { *; }
-keepclassmembers class io.ktor.** { *; }
-dontwarn io.ktor.**

# Netty (usado por Ktor)
-dontwarn io.netty.**
-keep class io.netty.** { *; }

# BouncyCastle (SSL - no usado pero referenciado por Netty)
-dontwarn org.bouncycastle.**

# SLF4J
-dontwarn org.slf4j.**

# BlockHound
-dontwarn reactor.blockhound.**

# Mantener ViewModels y modelos
-keep class dall.app.omniflow.** { *; }

# ZXing para QR
-keep class com.google.zxing.** { *; }

# Kotlinx Serialization
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.**
-keepclassmembers class kotlinx.serialization.json.** { *; }

# Coroutines
-dontwarn kotlinx.coroutines.**
-keep class kotlinx.coroutines.** { *; }

# Suprimir advertencias de reflexión
-dontwarn java.lang.invoke.**
-dontwarn javax.annotation.**
-dontwarn org.jetbrains.annotations.**

# Conscrypt (SSL alternativo)
-dontwarn org.conscrypt.**
