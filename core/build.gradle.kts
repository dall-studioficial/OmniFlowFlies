plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "dall.app.omniflow.core"
    compileSdk = 35

    defaultConfig {
        minSdk = 26 // API 26 para mejor compatibilidad con FileProvider y Foreground Service

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        consumerProguardFiles("consumer-rules.pro")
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
}

dependencies {
    // Core Android - API para exponer a módulos que consuman :core
    api(libs.androidx.core.ktx)

    // Lifecycle (para Service y ViewModel) - API porque se usa desde ViewModels de apps
    api(libs.androidx.lifecycle.runtime.ktx)
    api(libs.androidx.lifecycle.service)
    api(libs.androidx.lifecycle.viewmodel.ktx)

    // Coroutines - API porque StateFlow se expone públicamente
    api(libs.bundles.coroutines)

    // Ktor Server (HTTP Embebido) - Implementation porque es interno
    implementation(libs.bundles.ktor.server)

    // Serialization - Implementation porque es interno
    implementation(libs.kotlinx.serialization.json)

    // Testing
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
}
