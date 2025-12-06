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

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "OmniFlow"

// ===== MÓDULOS DE OMNIFLOW FILES =====

// Módulo Core - Lógica de negocio compartida
include(":core")

// Módulo App - Aplicación unificada para todos los dispositivos
// (Mobile, TV, Wear OS, Automotive)
include(":app")
