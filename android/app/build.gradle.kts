plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.jarvis.glasses"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.jarvis.glasses"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "0.4.0"
        ndk { abiFilters += listOf("arm64-v8a") }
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
    // Bundled on-device OCR/object detection; translation packs are downloaded once per language pair.
    implementation("com.google.mlkit:text-recognition:16.0.1")
    implementation("com.google.mlkit:object-detection:17.0.2")
    implementation("com.google.mlkit:translate:17.0.3")
    implementation("ai.picovoice:porcupine-android:4.0.2")
    implementation(project(":llama"))
    implementation(project(":whisper"))
}
