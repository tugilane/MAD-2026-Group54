plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.room)
}

android {
    namespace = "ee.ut.cs.mad.strideset"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "ee.ut.cs.mad.strideset"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        // Staging: the build testers install. Its own app ID, so it sits next to the production
        // app on the same phone with a separate database. Launcher name comes from src/debug/res.
        debug {
            isDebuggable = true
            applicationIdSuffix = ".staging"
            versionNameSuffix = "-staging"
        }
        // Production: the release candidate / demo build. The app is not published, so it is signed
        // with Android's debug key just to make the APK installable. A store release would need its
        // own release keystore instead.
        release {
            isDebuggable = false
            optimization { // https://developer.android.com/topic/performance/app-optimization/enable-app-optimization
                enable = true // Enables code and resource optimizations.
            }
            signingConfig = signingConfigs.getByName("debug") // https://developer.android.com/studio/publish/app-signing
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
    }
}

room {
    schemaDirectory("$projectDir/schemas")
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
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    androidTestImplementation(libs.androidx.room.testing)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.kotlinx.serialization.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
