plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

val appVersion = "1.0.0"

base {
    archivesName.set("ArrowEscape-v$appVersion")
}

android {
    namespace = "com.arrowescape.game"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.arrowescape.game"
        minSdk = 26
        targetSdk = 34
        versionCode = 1
        versionName = appVersion
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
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
