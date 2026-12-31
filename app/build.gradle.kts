import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
    id("com.google.dagger.hilt.android")
    id("org.jetbrains.kotlin.plugin.serialization")
    id("com.google.gms.google-services")
}

// Release signing credentials are read from keystore.properties (git-ignored) or, for CI, from
// the matching environment variables. They used to be hardcoded in this tracked build file,
// which published the upload-key password to anyone with repository access.
val keystorePropsFile = rootProject.file("keystore.properties")
val keystoreProps = Properties().apply {
    if (keystorePropsFile.exists()) keystorePropsFile.inputStream().use { load(it) }
}

fun signingValue(key: String, env: String): String? =
    keystoreProps.getProperty(key) ?: System.getenv(env)

val releaseStoreFile = signingValue("storeFile", "MOMENTUM_STORE_FILE") ?: "../momentum-release.jks"
val releaseStorePassword = signingValue("storePassword", "MOMENTUM_STORE_PASSWORD")
val releaseKeyAlias = signingValue("keyAlias", "MOMENTUM_KEY_ALIAS") ?: "momentum"
val releaseKeyPassword = signingValue("keyPassword", "MOMENTUM_KEY_PASSWORD")
val canSignRelease = releaseStorePassword != null &&
    releaseKeyPassword != null &&
    rootProject.file(releaseStoreFile).exists()

android {
    namespace = "com.momentum.app"
    compileSdk = 36
    ndkVersion = "30.0.14904198"

    signingConfigs {
        if (canSignRelease) {
            create("release") {
                storeFile = rootProject.file(releaseStoreFile)
                storePassword = releaseStorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
            }
        }
    }

    defaultConfig {
        applicationId = "com.momentum.goals"
        minSdk = 26
        targetSdk = 36
        versionCode = 14
        versionName = "1.3.2"
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            // Absent credentials leaves the build unsigned rather than failing configuration,
            // so a fresh clone can still run `assembleDebug` and the unit tests.
            signingConfig = if (canSignRelease) signingConfigs.getByName("release") else null
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            ndk { debugSymbolLevel = "FULL" }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    // Problems that existed when lint was added to CI. New ones fail the build; delete entries
    // from the file as they are fixed.
    lint {
        baseline = file("lint-baseline.xml")
    }

    packaging {
        resources {
            excludes += setOf(
                "META-INF/DEPENDENCIES",
                "META-INF/LICENSE",
                "META-INF/LICENSE.txt",
                "META-INF/NOTICE",
                "META-INF/NOTICE.txt",
            )
        }
    }
}

// Export Room schemas so migrations are validated against the real schema and can be tested.
ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    // Compose
    val composeBom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(composeBom)
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.ui:ui-tooling-preview")
    debugImplementation("androidx.compose.ui:ui-tooling")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")

    // Charts
    implementation("com.patrykandpatrick.vico:compose-m3:2.0.1")

    // Navigation
    implementation("androidx.navigation:navigation-compose:2.8.5")
    implementation("androidx.hilt:hilt-navigation-compose:1.2.0")

    // Room
    implementation("androidx.room:room-runtime:2.6.1")
    implementation("androidx.room:room-ktx:2.6.1")
    ksp("androidx.room:room-compiler:2.6.1")

    // Hilt
    implementation("com.google.dagger:hilt-android:2.54")
    ksp("com.google.dagger:hilt-compiler:2.54")

    // Coroutines
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")

    // Material Icons Extended
    implementation("androidx.compose.material:material-icons-extended")
    // Feather (MIT): the line icons of the classic look
    implementation("br.com.devsrsouza.compose.icons:feather:1.1.1")


    // WorkManager (for notifications)
    implementation("androidx.work:work-runtime-ktx:2.10.0")
    implementation("androidx.hilt:hilt-work:1.2.0")
    ksp("androidx.hilt:hilt-compiler:1.2.0")

    // JSON serialization (for export/import)
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.3")

    // Glance (home screen widget)
    implementation("androidx.glance:glance-appwidget:1.1.1")
    implementation("androidx.glance:glance-material3:1.1.1")

    // Splash screen
    implementation("androidx.core:core-splashscreen:1.0.1")

    // Google Sign-In
    implementation("com.google.android.gms:play-services-auth:21.0.0")
    // Google Drive API
    implementation("com.google.api-client:google-api-client-android:2.2.0")
    implementation("com.google.apis:google-api-services-drive:v3-rev20231128-2.0.0")
    implementation("com.google.http-client:google-http-client-gson:1.43.3")
    // Gson for JSON serialization
    implementation("com.google.code.gson:gson:2.10.1")

    // Firebase Analytics
    implementation(platform("com.google.firebase:firebase-bom:33.7.0"))
    implementation("com.google.firebase:firebase-analytics")

    // Testing
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.9.0")
    testImplementation("androidx.room:room-testing:2.6.1")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.test:runner:1.6.2")
    androidTestImplementation("androidx.room:room-testing:2.6.1")
}
