plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

android {
    // NAMESPACE único para este módulo
    namespace = "dall.app.omniflow.tv"
    compileSdk = 36

    defaultConfig {
        // APPLICATION ID IDÉNTICO - misma ficha en Play Store
        applicationId = "dall.app.omniflow"
        minSdk = 26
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

    // ===== COMPOSE FOR TV (EXCLUSIVO) =====
    // Librerías específicas para navegación con D-Pad y control remoto
    implementation(libs.bundles.compose.tv)

    // Material3 también se usa en TV para algunos componentes base
    implementation(libs.androidx.compose.material3)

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
