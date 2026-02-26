pluginManagement {
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}
plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "OmniFlow"

// ===== MÓDULOS DE OMNIFLOW FILES =====

// Módulo Core - Lógica de negocio compartida (NO UI)
include(":core")

// Módulo Core-Server - Servidor HTTP y servicio foreground
include(":core-server")

// Módulo Mobile - UI para Teléfonos y Tablets (Material 3)
include(":mobile")

// Módulo TV - UI para Android TV (Compose for TV)
include(":tv")

// Módulo Wear - UI para Wear OS (Wear Compose)
include(":wear")

// Módulo Automotive - UI para Android Automotive OS
include(":automotive")
