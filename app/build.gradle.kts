plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "dall.app.omniflow"
    compileSdk = 35

    defaultConfig {
        // UN SOLO APPLICATION ID para todas las plataformas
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

    // Excluir archivos META-INF duplicados de Netty/Ktor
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
    // Módulo Core compartido
    implementation(project(":core"))

    // Core Android
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)

    // Lifecycle & MVVM
    implementation(libs.bundles.lifecycle)
    implementation(libs.androidx.activity.compose)

    // Compose base
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.bundles.compose.base)

    // Compose Mobile (Material3)
    implementation(libs.bundles.compose.mobile)

    // Compose para TV
    implementation(libs.bundles.compose.tv)

    // Compose para Wear OS
    implementation(libs.bundles.compose.wear)

    // Coroutines
    implementation(libs.bundles.coroutines)

    // QR Code Generator
    implementation(libs.zxing.core)

    // Debug
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)

    // Testing
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
}
