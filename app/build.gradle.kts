plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    id("org.jetbrains.kotlin.kapt")
}

android {
    namespace = "com.example.gps_practica"
    compileSdk = 36 // API stabil

    defaultConfig {
        applicationId = "com.example.gps_practica"
        minSdk = 24
        targetSdk = 36 // API stabil
        versionCode = 1
        versionName = "1.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    kotlinOptions {
        jvmTarget = "11"
    }
    composeOptions {
        kotlinCompilerExtensionVersion = "1.5.11"
    }

    buildFeatures {
        compose = true
    }

}


dependencies {
    // --- Compose Core ---
    implementation ("androidx.compose:compose-bom:2025.01.00")
    implementation ("androidx.compose.ui:ui")
    implementation ("androidx.compose.ui:ui-tooling-preview")
    implementation ("androidx.compose.foundation:foundation")
    implementation ("androidx.compose.material3:material3")
    implementation ("androidx.compose.runtime:runtime-saveable")
    implementation ("androidx.compose.ui:ui-viewbinding")
    debugImplementation ("androidx.compose.ui:ui-tooling")

    implementation("androidx.compose.material:material:1.5.0")
    implementation("androidx.compose.ui:ui-tooling-preview:1.5.0")

    // --- AndroidX Core & Activity ---
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)

    // --- Lifecycle + ViewModel Compose integration ---
    implementation ("androidx.lifecycle:lifecycle-runtime-compose:2.9.2")
    implementation ("androidx.lifecycle:lifecycle-viewmodel-compose:2.9.2")
    implementation ("androidx.lifecycle:lifecycle-viewmodel-ktx:2.9.2")
    implementation ("androidx.compose.runtime:runtime-livedata:1.8.3")  // versiunea Compose UI compatibilă

    // --- Accompanist Permissions ---
    implementation ("com.google.accompanist:accompanist-permissions:0.37.3")

    // --- Room ---
    implementation ("androidx.room:room-runtime:2.7.2")
    implementation ("androidx.room:room-ktx:2.7.2")
    kapt ("androidx.room:room-compiler:2.7.2")

    // --- OSM pentru hartă ---
    implementation ("org.osmdroid:osmdroid-android:6.1.20")

    // --- Preferences ---
    implementation ("androidx.preference:preference-ktx:1.2.1")


    implementation ("com.google.android.gms:play-services-location:21.3.0")

    // --- Google Maps Compose ---
    implementation ("com.google.maps.android:maps-compose:2.11.4")

    // --- Networking + JSON ---
    implementation ("com.squareup.okhttp3:okhttp:4.9.3")
    implementation ("org.json:json:20210307")

    //pentru routing
    implementation("com.squareup.okhttp3:okhttp:4.11.0")
    implementation("com.google.code.gson:gson:2.10")


    // --- Test ---
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.ui.test.junit4)
    debugImplementation(libs.androidx.ui.test.manifest)
}
