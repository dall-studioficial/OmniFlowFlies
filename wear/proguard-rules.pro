# ============================================
# ProGuard rules para OmniFlow Wear
# Optimizado para TAMAÑO MÍNIMO
# ============================================

# Optimizaciones agresivas
-optimizationpasses 5
-allowaccessmodification
-repackageclasses ''

# Mantener clases de Compose (solo las necesarias)
-keep class androidx.compose.runtime.** { *; }
-keep class androidx.compose.ui.** { *; }

# Mantener clases de Wear Compose
-keep class androidx.wear.compose.** { *; }

# Mantener ViewModels y modelos del core
-keep class dall.app.omniflow.core.model.** { *; }
-keep class dall.app.omniflow.core.viewmodel.** { *; }

# Mantener clases de Ktor (necesarias para el servidor)
-keep class io.ktor.** { *; }
-keepclassmembers class io.ktor.** { *; }
-dontwarn io.ktor.**

# Netty (usado por Ktor)
-dontwarn io.netty.**
-keep class io.netty.** { *; }

# Kotlinx Serialization
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.**
-keepclassmembers class kotlinx.serialization.json.** { *; }

# Eliminar logs en release
-assumenosideeffects class android.util.Log {
    public static *** d(...);
    public static *** v(...);
    public static *** i(...);
}

# Coroutines
-dontwarn kotlinx.coroutines.**
-keep class kotlinx.coroutines.** { *; }

# Suprimir advertencias de reflexión
-dontwarn java.lang.invoke.**
-dontwarn javax.annotation.**
-dontwarn org.jetbrains.annotations.**

# SLF4J (usado por Ktor/Netty)
-dontwarn org.slf4j.impl.StaticLoggerBinder

# BlockHound (no usado en producción)
-dontwarn reactor.blockhound.**
