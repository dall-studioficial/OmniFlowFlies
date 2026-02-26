plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "dall.app.omniflow.tv"
    compileSdk = 36

    defaultConfig {
        applicationId = "dall.app.omniflow"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        // ✅ Define qué arquitecturas de CPU soportar
        ndk {
            // "armeabi-v7a": OBLIGATORIO para el 90% de las Android TV (son 32 bits).
            // "arm64-v8a":   Para TVs modernas de gama alta y celulares.
            // "x86", "x86_64": Para que siga funcionando en tu Emulador.
            abiFilters += listOf("armeabi-v7a", "arm64-v8a", "x86", "x86_64")
        }
    }

    buildTypes {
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
                "META-INF/NOTICE.txt"
            )
        }
    }
}

dependencies {
    // ===== MÓDULO CORE =====
    implementation(project(":core"))
    implementation(project(":core-server"))

    // ===== INICIALIZADOR DE TIMBER =====
    implementation(libs.androidx.startup)

    // ===== CORE ANDROID =====
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)

    // ===== LIFECYCLE COMPLETO =====
    implementation(libs.bundles.lifecycle.full)
    implementation(libs.androidx.activity.compose)

    // ===== COMPOSE PARA TV =====
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.bundles.compose.tv)

    // ===== ICONOS EXTENDIDOS (necesarios para iconos de archivos) =====
    implementation(libs.androidx.compose.material.icons.extended)

    // ===== QR CODE GENERATOR =====
    implementation(libs.zxing.core)

    // ===== DEBUG =====
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)

    // ===== TESTING =====
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)

    // ===== COIL (IMÁGENES Y GIFS) =====
    implementation(libs.coil.compose)
    implementation(libs.coil.gif)
}
