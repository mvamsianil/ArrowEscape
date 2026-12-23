import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

// Semantic version: bump MAJOR / MINOR / PATCH on every commit, and versionCode with it.
val appVersion = "3.5.0"
val appVersionCode = 19

// The release key lives outside the project, so it can't end up on GitHub. See "Release signing" in the README.
val signingDir = File(System.getProperty("user.home"), ".flyarrow")
val signing = Properties().apply {
    File(signingDir, "keystore.properties").takeIf { it.exists() }?.inputStream()?.use { load(it) }
}
val canSign = signing.containsKey("storeFile")

// Names the app bundle: Skedarrow.v<version>-release.aab
base.archivesName = "Skedarrow.v$appVersion"

android {
    namespace = "com.skedarrow.game"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.skedarrow.game"
        minSdk = 26
        targetSdk = 36
        versionCode = appVersionCode
        versionName = appVersion
    }

    signingConfigs {
        if (canSign) create("release") {
            storeFile = File(signingDir, signing.getProperty("storeFile"))
            storePassword = signing.getProperty("storePassword")
            keyAlias = signing.getProperty("keyAlias")
            keyPassword = signing.getProperty("keyPassword")
        }
    }

    buildTypes {
        release {
            signingConfig = signingConfigs.findByName("release")
            isMinifyEnabled = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    // The signed release is Skedarrow.v<version>.apk. Other builds say what they are, so they can't be mixed up.
    applicationVariants.all {
        val suffix = if (buildType.name != "release") "-${buildType.name}" else if (canSign) "" else "-unsigned"
        outputs.all {
            (this as com.android.build.gradle.internal.api.BaseVariantOutputImpl).outputFileName =
                "Skedarrow.v$appVersion$suffix.apk"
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
