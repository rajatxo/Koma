import java.util.Properties
import java.io.FileInputStream

// ─── Signing keystore (same shape as Lutea) ───
// keystore.properties + the .jks live at the repo root and are git-ignored.
// In CI they are materialised from the ICHO_* repo secrets (see
// .github/workflows/build.yml). If absent, the release build falls back to the
// debug signing config.
val keystorePropertiesFile = rootProject.file("keystore.properties")
val keystoreProperties = Properties()
if (keystorePropertiesFile.exists()) {
    keystoreProperties.load(FileInputStream(keystorePropertiesFile))
}

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.rajatxo.koma"
    compileSdk {
        version = release(37) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        applicationId = "com.rajatxo.koma"
        minSdk = 29   // Android 10+. Glasmio declares 31; guarded at runtime, see AndroidManifest.
        targetSdk = 36
        versionCode = 404
        versionName = "0.1.304"
    }

    signingConfigs {
        create("release") {
            if (keystoreProperties.isNotEmpty()) {
                storeFile = rootProject.file(keystoreProperties.getProperty("storeFile"))
                storePassword = keystoreProperties.getProperty("storePassword")
                keyAlias = keystoreProperties.getProperty("keyAlias")
                keyPassword = keystoreProperties.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-DEBUG"
        }
        release {
            versionNameSuffix = "-RELEASE"
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            // Never fall back to debug signing: a published APK must always use
            // the one release key. CI fails if the keystore secrets are missing.
            signingConfig = signingConfigs.getByName("release")
        }
    }

    buildFeatures {
        compose = true
    }

    // The track in assets/music plays through AssetFileDescriptor, so it must stay uncompressed.
    androidResources {
        noCompress += "mp3"
        // Drop Glasmio's 75 MB SF Symbols catalog: Koma uses none of its SfIcon glyphs.
        ignoreAssetsPatterns += "*.sfc"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

}

dependencies {
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation(platform("androidx.compose:compose-bom:2026.09.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation:1.12.1")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    // Temporary trial: Glasmio liquid glass (full renderer)
    implementation("io.github.neoruaa.glasmio:glasmio-ui:0.1.7")
    // Kyant liquid glass — frosted-glass nav (LuteaTabCapsule pattern)
    implementation("io.github.kyant0:backdrop:1.0.0")
    // Google sign-in through the system account picker (Credential Manager)
    implementation("androidx.credentials:credentials:1.6.0")
    implementation("androidx.credentials:credentials-play-services-auth:1.6.0")
    implementation("com.google.android.libraries.identity.googleid:googleid:1.1.1")
}
