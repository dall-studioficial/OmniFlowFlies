plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "dall.app.omniflow.mobile"
    compileSdk = 36

    defaultConfig {
        applicationId = "dall.app.omniflow"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "1.0.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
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
    // DEPENDENCIA MATERIAL AÑADIDA CORRECTAMENTE PARA LOS TEMAS
    implementation("com.google.android.material:material:1.12.0")

    // ===== LIFECYCLE COMPLETO =====
    implementation(libs.bundles.lifecycle.full)
    implementation(libs.androidx.activity.compose)

    // ===== COMPOSE PARA MOBILE (Material3 + iconos básicos) =====
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.bundles.compose.mobile)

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

    // ===== COIL PARA CARGA DE IMÁGENES =====
    implementation(libs.coil.compose)
    implementation(libs.coil.gif)
}
