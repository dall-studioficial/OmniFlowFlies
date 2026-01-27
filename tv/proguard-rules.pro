# ============================================
# ProGuard rules para OmniFlow TV
# ============================================

# Mantener clases de Compose
-keep class androidx.compose.** { *; }

# Mantener clases de TV Compose
-keep class androidx.tv.** { *; }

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
-keep class dall.app.omniflow.core.viewmodel.ServerViewModel { *; }

# --- REGLAS ESPECÍFICAS PARA EL SERVIDOR HTTP ---
# Evitar que se eliminen las funciones que generan el CSS y JS del servidor
-keepclassmembers class dall.app.omniflow.core.server.EmbeddedServer {
    private java.lang.String get*Styles();
    private java.lang.String get*Scripts();
}

# Mantener los nombres de los campos en los modelos para la serialización JSON (Web API)
-keepclassmembers class dall.app.omniflow.core.model.** { *; }
# -----------------------------------------------

# ZXing para QR
-keep class com.google.zxing.** { *; }

# Kotlinx Serialization
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.**
-keepclassmembers class kotlinx.serialization.json.** { *; }

# Coroutines
-dontwarn kotlinx.coroutines.**
-keep class kotlinx.coroutines.** { *; }

# Suprimir advertencias
-dontwarn java.lang.invoke.**
-dontwarn javax.annotation.**
-dontwarn org.jetbrains.annotations.**
-dontwarn org.conscrypt.**
