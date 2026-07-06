# ============================================
# ProGuard/R8 rules para módulo Core-Server (Ktor)
# ============================================

# Ktor 3.x and Netty
-dontwarn io.ktor.**
-keep class io.ktor.** { *; }
-keepclassmembers class io.ktor.** { *; }

-dontwarn io.netty.**
-keep class io.netty.** { *; }

# Reflection needed for Ktor plugins
-keepattributes *Annotation*, InnerClasses, Signature, Exceptions
-keepclassmembers class * {
    @io.ktor.server.application.KtorDsl <methods>;
}

# Keep the generated HTML classes if needed (though usually R8 handles it)
-keep class kotlinx.html.** { *; }
