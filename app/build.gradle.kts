plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

// Semantic version: bump MAJOR / MINOR / PATCH on every commit, and versionCode with it.
val appVersion = "2.7.0"
val appVersionCode = 11

android {
    namespace = "com.arrowescape.game"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.arrowescape.game"
        minSdk = 26
        targetSdk = 34
        versionCode = appVersionCode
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
    // APK file name: ArrowEscape.v<version>.apk
    applicationVariants.all {
        outputs.all {
            (this as com.android.build.gradle.internal.api.BaseVariantOutputImpl).outputFileName =
                "ArrowEscape.v$appVersion.apk"
        }
    }

    kotlinOptions {
        jvmTarget = "17"
    }
}

dependencies {
    testImplementation("junit:junit:4.13.2")
}

tasks.withType<Test> {
    testLogging {
        showStandardStreams = true
    }
}
