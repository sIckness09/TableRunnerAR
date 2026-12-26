plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.sickness.tablerunnerar"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.sickness.tablerunnerar"
        minSdk = 24
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"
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
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("com.google.ar:core:1.47.0")
    implementation("com.google.ar.sceneform.ux:sceneform-ux:1.17.1")
}
