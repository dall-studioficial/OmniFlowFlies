plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

android {
    // NAMESPACE único para este módulo
    namespace = "dall.app.omniflow.wear"
    compileSdk = 35

    defaultConfig {
        // APPLICATION ID IDÉNTICO - misma ficha en Play Store
        applicationId = "dall.app.omniflow"
        minSdk = 30 // Wear OS 3.0 mínimo para mejor compatibilidad con Wear Compose
        targetSdk = 35
        versionCode = 1
        versionName = "1.0.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
    }

    packaging {
        resources {
            excludes += setOf(
                "META-INF/INDEX.LIST",
                "META-INF/io.netty.versions.properties",
                "META-INF/DEPENDENCIES",
                "META-INF/LICENSE",
                "META-INF/LICENSE.txt",
                "META-INF/NOTICE",
                "META-INF/NOTICE.txt"
            )
        }
    }
}

dependencies {
    // ===== MÓDULO CORE =====
    implementation(project(":core"))

    // ===== CORE ANDROID =====
    implementation(libs.androidx.core.ktx)

    // ===== LIFECYCLE =====
    implementation(libs.bundles.lifecycle)
    implementation(libs.androidx.activity.compose)

    // ===== COMPOSE BASE (SOLO UI, SIN MATERIAL) =====
    // OJO: Si tu 'libs.bundles.compose.base' incluye 'material', NO LO USES.
    // Es mejor poner las piezas sueltas para estar seguros:
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)

    // ===== WEAR COMPOSE (TU NUEVO MEJOR AMIGO) =====
    // Esto reemplaza a Material 3. Aquí están los botones y textos reales del reloj.
    implementation(libs.androidx.wear.compose.material) // <--- ESTE ES TU MATERIAL
    implementation(libs.androidx.wear.compose.foundation)

    // ❌ ELIMINADO: implementation(libs.androidx.compose.material3)

    // ===== DEBUG =====
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}