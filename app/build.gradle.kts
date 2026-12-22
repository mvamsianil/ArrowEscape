plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

// Semantic version: bump MAJOR / MINOR / PATCH on every commit, and versionCode with it.
val appVersion = "3.0.1"
val appVersionCode = 13

android {
    namespace = "com.flyarrow.game"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.flyarrow.game"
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
    // APK file name: FlyArrow.v<version>.apk
    applicationVariants.all {
        outputs.all {
            (this as com.android.build.gradle.internal.api.BaseVariantOutputImpl).outputFileName =
                "FlyArrow.v$appVersion.apk"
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
