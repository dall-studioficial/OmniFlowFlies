# ProGuard rules para módulo Core de OmniFlow Files

# Mantener clases de Ktor Server
-keep class io.ktor.** { *; }
-keepclassmembers class io.ktor.** { *; }

# Mantener clases de serialización
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** { *** Companion; }
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Mantener modelos de datos
-keep class dall.app.omniflow.core.model.** { *; }
