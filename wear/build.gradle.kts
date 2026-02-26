plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "dall.app.omniflow.wear"
    compileSdk = 36

    defaultConfig {
        applicationId = "dall.app.omniflow"
        minSdk = 30 // Wear OS 3.0+
        targetSdk = 35
        versionCode = 1
        versionName = "1.0.0"

        // Solo incluye librerías para procesadores de Relojes reales.
        ndk {
            //noinspection ChromeOsAbiSupport
            abiFilters += listOf("armeabi-v7a", "arm64-v8a")
        }
    }

    buildTypes {
        debug {
            // Debug sin minificación (R8 no funciona bien en debug)
            isMinifyEnabled = false
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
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
        buildConfig = true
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
                "META-INF/NOTICE.txt",
                "META-INF/*.kotlin_module",
                "kotlin/**",
                "DebugProbesKt.bin"
            )
        }
    }
}

dependencies {
    // ===== MÓDULO CORE =====
    implementation(project(":core"))

    // ===== INICIALIZADOR DE TIMBER =====
    implementation(libs.androidx.startup)

    // ===== CORE ANDROID (mínimo) =====
    implementation(libs.androidx.core.ktx)

    // ===== LIFECYCLE MÍNIMO (sin extras de Compose) =====
    implementation(libs.bundles.lifecycle.minimal)
    implementation(libs.androidx.activity.compose)

    // ===== COMPOSE PARA WEAR (bundle optimizado) =====
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.bundles.compose.wear)

    // ===== COIL PARA IMÁGENES =====
    implementation(libs.coil.compose)
    implementation(libs.coil.gif)

    // ===== DEBUG (solo en debug) =====
    debugImplementation(libs.androidx.compose.ui.tooling)
}
