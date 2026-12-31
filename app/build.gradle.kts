import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    // compose
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    // room / db
    alias(libs.plugins.ksp)
}

android {
    namespace = "com.jcoronado.minimalbitcoinwidget"
    compileSdk {
        version = release(37) {
            minorApiLevel = 2
        }
    }

    defaultConfig {
        applicationId = "com.jcoronado.minimalbitcoinwidget"
        minSdk = 30
        targetSdk = 37
        // last public release version = 3.7.0 (39)
        // pending public release version = 3.8.0 (44)
        versionCode = 45
        versionName = "3.9.0-dev"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            ndk {
                debugSymbolLevel = "FULL"
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    composeOptions {
        kotlinCompilerExtensionVersion = "1.5.15"
    }

    testOptions {
        unitTests.isReturnDefaultValues = true
    }
}

kotlin {
    compilerOptions {
        jvmTarget = JvmTarget.JVM_11
    }
}

dependencies {
    // default libraries
    implementation(libs.kotlin.stdlib)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.material)
    implementation(libs.androidx.constraintlayout)
    implementation(libs.androidx.preference.ktx)
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.espresso.core)

    // added libraries
    implementation(libs.okhttp)
    implementation(libs.gson)

    // compose
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.fonts)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    debugImplementation(libs.androidx.ui.tooling)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.process)

    // compose testing
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.ui.test.junit4)
    debugImplementation(platform(libs.androidx.compose.bom))
    debugImplementation(libs.androidx.ui.test.manifest)

    // glance
    implementation(libs.androidx.glance)
    implementation(libs.androidx.glance.material3)
    implementation(libs.androidx.glance.appwidget.preview)
    implementation(libs.androidx.glance.preview)

    // navigation 3
    implementation(libs.androidx.navigation3.ui)
    implementation(libs.navigation3.runtime)
    // Explicitly pinned to 1.2.0+ because:
    // 1. navigation3:1.2.2 still transitively requests navigationevent:1.1.1, which lacks the 1.2.0
    //    fix for `IllegalStateException: This input is not added to any dispatcher` on predictive back.
    // 2. PredictiveBackTransitions.kt directly imports androidx.navigationevent.* APIs.
    // Safe to remove only once navigation3 transitively pulls navigationevent:1.2.0+ AND direct
    // androidx.navigationevent imports are no longer used.
    implementation(libs.androidx.navigationevent)
    implementation(libs.androidx.navigationevent.compose)

    // serialization
    implementation(libs.kotlinx.serialization.json)

    // work manager
    implementation(libs.androidx.work.runtime.ktx)

    // room / db
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    // play in-app review
    implementation(libs.play.review)
    implementation(libs.play.review.ktx)
}
