import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

// Semantic version: bump MAJOR / MINOR / PATCH on every commit, and versionCode with it.
val appVersion = "3.9.0"
val appVersionCode = 24

// The release key lives outside the project, so it can't end up on GitHub. See "Release signing" in the README.
val signingDir = File(System.getProperty("user.home"), ".flyarrow")
val signing = Properties().apply {
    File(signingDir, "keystore.properties").takeIf { it.exists() }?.inputStream()?.use { load(it) }
}
val canSign = signing.containsKey("storeFile")

// Google's public test IDs. They only show test ads and earn nothing.
val testAdApp = "ca-app-pub-3940256099942544~3347511713"
val testAdUnit = "ca-app-pub-3940256099942544/5224354917"
val testBreakUnit = "ca-app-pub-3940256099942544/1033173712"
// The real IDs come from gradle.properties. Without them release builds show test ads too.
val adApp = providers.gradleProperty("admobAppId").orNull?.takeIf { it.isNotBlank() } ?: testAdApp
val adUnit = providers.gradleProperty("admobRewardedId").orNull?.takeIf { it.isNotBlank() } ?: testAdUnit
val breakUnit = providers.gradleProperty("admobInterstitialId").orNull?.takeIf { it.isNotBlank() } ?: testBreakUnit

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
        manifestPlaceholders["adApp"] = testAdApp
        resValue("string", "ad_unit", testAdUnit)
        resValue("string", "break_ad_unit", testBreakUnit)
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
            manifestPlaceholders["adApp"] = adApp
            resValue("string", "ad_unit", adUnit)
            resValue("string", "break_ad_unit", breakUnit)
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

}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    // For the ads: one for a new life and one between games. The consent form comes with it.
    implementation("com.google.android.gms:play-services-ads:25.6.0")
    implementation("com.google.android.ump:user-messaging-platform:4.0.0")
    testImplementation("junit:junit:4.13.2")
}

tasks.withType<Test> {
    testLogging {
        showStandardStreams = true
    }
}
