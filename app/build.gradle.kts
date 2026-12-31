plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.compiler)
    id("com.google.gms.google-services")
}

android {
    namespace = "com.convertly.app"

    compileSdk {
        version = release(37) { 
            minorApiLevel = 1
        }
    }

    defaultConfig {
        applicationId = "com.convertly.app"
        minSdk = 26
        targetSdk = 37

        val buildNumber = System.getenv("GITHUB_RUN_NUMBER")
            ?.toIntOrNull() ?: 0

        versionCode = buildNumber + 1
        versionName = "3.0.2"

        testInstrumentationRunner =
            "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true

            proguardFiles(
                getDefaultProguardFile(
                    "proguard-android-optimize.txt"
                ),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation("com.google.android.gms:play-services-base:18.11.1")
    implementation("com.google.android.gms:play-services-mlkit-subject-segmentation:16.0.0-beta1")
    val bom = platform(libs.compose.bom)

    implementation(bom)
    implementation(libs.compose.ui)
    implementation(libs.compose.material3)
    implementation(libs.compose.preview)
    implementation(libs.activity.compose)
    implementation("androidx.fragment:fragment:1.9.2")
    implementation(libs.core.ktx)
    implementation(libs.core.splashscreen)
    implementation(libs.lifecycle.viewmodel)
    implementation(libs.lifecycle.runtime)
    implementation(libs.navigation.compose)
    implementation(libs.datastore)
    implementation(libs.pdfbox)

    debugImplementation(libs.compose.tooling)
    debugImplementation(libs.compose.test.manifest)

    testImplementation(libs.junit)

    androidTestImplementation(bom)
    androidTestImplementation(libs.compose.test)

    // Firebase App Distribution
    implementation(
        "com.google.firebase:firebase-appdistribution-api:16.0.0-beta21"
    )

    // In-app updates for debug builds 
    debugImplementation(
        "com.google.firebase:firebase-appdistribution:16.0.0-beta21"
    )
}
