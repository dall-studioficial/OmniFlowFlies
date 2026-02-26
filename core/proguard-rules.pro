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

# ===== KTOR =====
# Ktor usa reflection, por lo que es necesario mantener ciertas clases.
-keep class io.ktor.client.engine.cio.** { *; }
-keep class io.ktor.client.engine.okhttp.** { *; }
-keep class io.ktor.client.plugins.contentnegotiation.** { *; }
-keep class io.ktor.serialization.kotlinx.json.** { *; }
-keep class kotlinx.serialization.json.** { *; }
-keep class kotlinx.serialization.internal.** { *; }

# ===== TIMBER =====
# Mantener el árbol de Timber en builds de release si se usa uno personalizado.
-keep class dall.app.omniflow.core.logging.CrashlyticsTree { *; }
-keep class timber.log.Timber$Tree { *; }
-keep class timber.log.Timber$DebugTree { *; }
