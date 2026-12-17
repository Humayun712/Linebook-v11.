plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.linebook.app"
    compileSdk = 36

    signingConfigs {
        getByName("debug") {
            // Reuse this private-project debug key so future GitHub APK builds can update each other.
            storeFile = rootProject.file("linebook-debug.keystore")
            storePassword = "android"
            keyAlias = "linebookdebug"
            keyPassword = "android"
        }
    }

    buildTypes {
        getByName("debug") {
            signingConfig = signingConfigs.getByName("debug")
        }
    }

    defaultConfig {
        applicationId = "com.linebook.app"
        minSdk = 23
        targetSdk = 35
        versionCode = 2
        versionName = "1.1"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    implementation("androidx.activity:activity-ktx:1.10.1")
    implementation("androidx.viewpager2:viewpager2:1.1.0")
    implementation("com.tom-roush:pdfbox-android:2.0.27.0")
    // Bundled Latin OCR model: available on-device without a first-use model download.
    implementation("com.google.mlkit:text-recognition:16.0.1")
}
