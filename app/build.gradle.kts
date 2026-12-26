plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.eggfine.xgo"
    defaultConfig {
        applicationId = "com.eggfine.xgo"
        minSdk = 33
        targetSdk = 37
        versionCode = 22
        versionName = "Canary 0.6.0"
    }
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    androidResources {
        // Library-only translations must not take precedence over a supported fallback language.
        localeFilters += listOf("en", "zh", "zh-rCN", "ja", "ko", "de", "fr", "ar")
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    packaging.resources.merges += "META-INF/xposed/*"
    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }
}
dependencies {
    implementation("com.eggfine.shadow:shadow-ui:0.4.1")
    implementation(platform("androidx.compose:compose-bom:2026.11.01"))
    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.11.1")
    compileOnly("io.github.libxposed:api:102.0.0")
    implementation("io.github.libxposed:service:102.0.0")
    implementation("androidx.core:core-ktx:1.19.1")
    implementation("com.google.code.gson:gson:2.11.0")
    constraints {
        implementation("androidx.annotation:annotation:1.10.0")
        implementation("androidx.tracing:tracing:1.2.0")
        implementation("androidx.navigationevent:navigationevent:1.2.0")
    }
    testImplementation("junit:junit:4.13.2")
}
