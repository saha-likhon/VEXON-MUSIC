plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
}
android {
    namespace = "com.likhon.totomusic"
    compileSdk = 35
    buildToolsVersion = "35.0.0"
    defaultConfig {
        applicationId = "com.likhon.totomusic"
        minSdk = 26
        targetSdk = 35
        versionCode = 15
        versionName = "3.0.4"
    }
    // Signing material is never committed. CI/local builds provide it via
    // environment variables (VEXON_KEYSTORE_PATH, VEXON_KEYSTORE_PASSWORD,
    // VEXON_KEY_ALIAS, VEXON_KEY_PASSWORD). Without them the build is unsigned.
    signingConfigs {
        create("vexon") {
            val ksPath = System.getenv("VEXON_KEYSTORE_PATH")
            if (ksPath != null) {
                storeFile = file(ksPath)
                storePassword = System.getenv("VEXON_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("VEXON_KEY_ALIAS") ?: "vexon"
                keyPassword = System.getenv("VEXON_KEY_PASSWORD")
            }
        }
    }
    buildTypes {
        debug { if (System.getenv("VEXON_KEYSTORE_PATH") != null) signingConfig = signingConfigs.getByName("vexon") }
        release { isMinifyEnabled = false; if (System.getenv("VEXON_KEYSTORE_PATH") != null) signingConfig = signingConfigs.getByName("vexon") }
    }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures { compose = true }
    packaging { resources { excludes += "/META-INF/{AL2.0,LGPL2.1}" } }
}
dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.8.6")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.6")
    implementation(platform("androidx.compose:compose-bom:2024.09.03"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("io.coil-kt:coil-compose:2.7.0")
    implementation("androidx.media3:media3-exoplayer:1.4.1")
    implementation("androidx.media3:media3-session:1.4.1")
    implementation("androidx.media3:media3-common:1.4.1")
    implementation("androidx.room:room-runtime:2.6.1")
    implementation("androidx.room:room-ktx:2.6.1")
    ksp("androidx.room:room-compiler:2.6.1")
    implementation("androidx.datastore:datastore-preferences:1.1.1")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")
    implementation("com.google.guava:guava:33.3.1-android")
    implementation("com.google.zxing:core:3.5.3")
    debugImplementation("androidx.compose.ui:ui-tooling")
    testImplementation("junit:junit:4.13.2")
}
