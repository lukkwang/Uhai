plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "com.aivisionapp.uhai"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.aivisionapp.uhai"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            optimization {
                enable = true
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

    androidResources {
        generateLocaleConfig = true
    }
}

dependencies {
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

    implementation("androidx.compose.material:material-icons-extended")

    // implementation("androidx.core:core-splashscreen:1.2.0")

    // viewModel
    val viewModelVersion = "2.6.2"
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:${viewModelVersion}")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:${viewModelVersion}")

    // CameraX core library
    val cameraxVersion = "1.4.2"
    implementation("androidx.camera:camera-core:${cameraxVersion}")
    implementation("androidx.camera:camera-camera2:${cameraxVersion}")
    implementation("androidx.camera:camera-lifecycle:${cameraxVersion}")
    implementation("androidx.camera.viewfinder:viewfinder-compose:${cameraxVersion}")
    implementation("androidx.camera:camera-compose:1.6.2")

    // Retrofit (HTTP)
    implementation("com.squareup.retrofit2:retrofit:2.11.0")
    // Retrofit (OkhttpCllient)
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    // Kotlinx Serialization JSON
    implementation("com.squareup.retrofit2:converter-kotlinx-serialization:2.11.0")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.3")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-core:1.7.3")
    // OkHttp Logging Interceptor for network request/respose log
    implementation("com.squareup.okhttp3:logging-interceptor:4.12.0")

    // datastore (for settings)
    implementation("androidx.datastore:datastore-preferences:1.3.0")
}