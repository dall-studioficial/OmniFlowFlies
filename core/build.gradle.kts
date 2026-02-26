plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "dall.app.omniflow.core"
    compileSdk = 36

    defaultConfig {
        minSdk = 26 // API 26 para compatibilidad con FileProvider y Foreground Service

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        consumerProguardFiles("consumer-rules.pro")
    }

    buildFeatures {
        buildConfig = true
    }

    buildTypes {
        release {
            isMinifyEnabled = false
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
    // ===== CORE ANDROID (API - expuesto a módulos consumidores) =====
    api(libs.androidx.core.ktx)
    api(libs.androidx.startup)

    // ===== LIFECYCLE & MVVM (API - ViewModels se usan desde apps) =====
    api(libs.androidx.lifecycle.runtime.ktx)
    api(libs.androidx.lifecycle.service)
    api(libs.androidx.lifecycle.viewmodel.ktx)

    // ===== COROUTINES (API - StateFlow se expone públicamente) =====
    api(libs.bundles.coroutines)

    // ===== LOGGING (TIMBER) =====
    api(libs.timber)

    // ===== SERIALIZATION (Implementation - interno) =====
    implementation(libs.kotlinx.serialization.json)

    // ===== TESTING =====
    testImplementation(libs.junit)
    testImplementation(libs.androidx.junit)
    testImplementation(libs.robolectric)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
}
