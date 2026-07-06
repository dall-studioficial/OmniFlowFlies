# ============================================
# ProGuard/R8 rules para módulo Core
# ============================================

# Modelos de datos (preservar nombres para serialización si no se usa @SerialName)
-keepclassmembers class dall.app.omniflow.core.model.** { *; }

# Kotlinx Serialization
-keepattributes *Annotation*, InnerClasses
-keepclassmembers class **$Companion { _serializer; }

# Timber
-keep class timber.log.Timber { *; }
-keep class timber.log.Timber$Tree { *; }

# Evitar optimizaciones agresivas en clases que usan Reflection pesadamente
-keep,allowobfuscation class dall.app.omniflow.core.viewmodel.** { *; }
