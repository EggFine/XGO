pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
    resolutionStrategy {
        eachPlugin {
            if (requested.id.id in setOf("com.android.application", "com.android.library")) {
                useModule("com.android.tools.build:gradle:9.5.2")
            }
        }
    }
    plugins {
        id("org.jetbrains.kotlin.plugin.compose") version "2.4.21"
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "XGO"
include(":app")

// Use a sibling checkout for local co-development. A recursive clone can build
// against the exact revision recorded by XGO without a published AAR.
val library = providers.gradleProperty("shadowUiPath").orNull?.let { file(it) }
    ?: file("../shadow-ui").takeIf { it.resolve("settings.gradle.kts").isFile }
    ?: file("vendor/shadow-ui")
check(library.resolve("settings.gradle.kts").isFile) {
    "Missing shadow-ui. Run git submodule update --init --recursive or set -PshadowUiPath=…"
}
includeBuild(library) {
    dependencySubstitution {
        substitute(module("com.eggfine.shadow:shadow-ui")).using(project(":"))
    }
}
