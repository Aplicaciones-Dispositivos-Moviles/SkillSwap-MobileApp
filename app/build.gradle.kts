plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.google.services)
}

android {
    namespace = "com.innovify.skillswap"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.innovify.skillswap"
        minSdk = 29
        targetSdk = 37
        versionCode = 6
        versionName = "1.6"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            optimization {
                enable = true // la plantilla traía true: R8 puede romper Gson/beans en release
                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
    }
    // en-US (res/values, default) and es-419 (res/values-b+es+419). The generated locale config lets the
    // Student pick the app language in the Android 13+ settings.
    androidResources {
        generateLocaleConfig = true
    }
}

dependencies {

    implementation("com.squareup.retrofit2:retrofit:2.11.0")
    implementation("com.squareup.retrofit2:converter-gson:2.11.0")

    implementation("androidx.navigation:navigation-compose:2.9.8")

    // Íconos (Icons.Filled.*). La versión la pone el BOM
    implementation("androidx.compose.material:material-icons-core")

    // OCR on-device (ML Kit, modelo de texto latino incluido en la app)
    implementation("com.google.mlkit:text-recognition:16.0.1")

    // Notificaciones push (FCM). La versión de firebase-messaging la pone el BoM
    implementation(platform("com.google.firebase:firebase-bom:34.0.0"))
    implementation("com.google.firebase:firebase-messaging")

    // Acceso con huella o rostro (BiometricPrompt)
    implementation("androidx.biometric:biometric:1.1.0")


    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}