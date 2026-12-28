plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "id.lokana.mobile"
    compileSdk = 35

    defaultConfig {
        applicationId = "id.lokana.mobile"
        minSdk = 24
        targetSdk = 35
        versionCode = 7
        versionName = "0.3.4"
    }

    androidResources {
        // UI text is Indonesian with English library fallbacks; every
        // other locale's library strings only bloat resources.arsc.
        localeFilters += listOf("id", "en")
    }

    packaging {
        resources {
            // Library licence/version marker files are not read at
            // runtime; keep them out of the APK.
            excludes += setOf(
                "META-INF/**/LICENSE.txt",
                "META-INF/**/NOTICE.txt",
                "META-INF/*.version",
                "kotlin-tooling-metadata.json",
            )
        }
    }

    signingConfigs {
        getByName("debug") {
            // CI restores the stable debug keystore (secret) to the
            // project root so every build signs with the same key and
            // updates install over the previous version. Local builds
            // without that file keep the default ~/.android key.
            val ciKeystore = rootProject.file("debug.keystore")
            if (ciKeystore.exists()) {
                storeFile = ciKeystore
                storePassword = "android"
                keyAlias = "androiddebugkey"
                keyPassword = "android"
            }
        }
    }

    buildTypes {
        release {
            // Optimized test build: R8 + resource shrinking, signed
            // with the debug key so Papah can install it directly.
            // A Play/store build would swap in a real release key.
            isMinifyEnabled = true
            isShrinkResources = true
            signingConfig = signingConfigs.getByName("debug")
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlin {
        compilerOptions {
            jvmTarget = org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17
        }
    }

    buildFeatures {
        buildConfig = true
        compose = true
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.ktx)
    implementation(libs.androidx.lifecycle.process)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.datastore.preferences)

    testImplementation(libs.junit)
}
