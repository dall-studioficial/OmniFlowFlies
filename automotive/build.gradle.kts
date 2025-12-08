plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

android {
    // NAMESPACE único para este módulo
    namespace = "dall.app.omniflow.automotive"
    compileSdk = 35

    defaultConfig {
        // APPLICATION ID IDÉNTICO - misma ficha en Play Store
        applicationId = "dall.app.omniflow"
        minSdk = 29 // Android 10 mínimo para Android Automotive OS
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
    implementation(libs.androidx.appcompat)

    // ===== LIFECYCLE & MVVM =====
    implementation(libs.bundles.lifecycle)
    implementation(libs.androidx.activity.compose)

    // ===== COMPOSE BASE =====
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.bundles.compose.base)

    // ===== MATERIAL 3 (Para UI de Automotive) =====
    implementation(libs.bundles.compose.mobile)

    // ===== CAR APP LIBRARY (OPCIONAL - para Car App Service) =====
    // Solo si quieres soportar Android Auto además de AAOS nativo
    // implementation(libs.androidx.car.app)

    // ===== QR CODE GENERATOR =====
    implementation(libs.zxing.core)

    // ===== DEBUG =====
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)

    // ===== TESTING =====
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
}
