plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.compiler)
    id("com.google.gms.google-services")
}

android {
    namespace = "com.convertly.app"
    compileSdk { version = release(37) { minorApiLevel = 1 } }

    defaultConfig {
    applicationId = "com.convertly.app"
    minSdk = 26
    targetSdk = 37

    val buildNumber = System.getenv("GITHUB_RUN_NUMBER")
        ?.toIntOrNull() ?: 0

    versionCode = buildNumber + 1
    versionName = "2.0.2"

    testInstrumentationRunner =
        "androidx.test.runner.AndroidJUnitRunner"
}

versionCode = buildNumber + 1

val majorVersion = 2
val minorVersion = 0
val patchVersion = (buildNumber - 9).coerceAtLeast(1)

versionName = "$majorVersion.$minorVersion.$patchVersion"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures { compose = true; buildConfig = true }
}

dependencies {
    val bom = platform(libs.compose.bom)
    implementation(bom)
    implementation(libs.compose.ui)
    implementation(libs.compose.material3)
    implementation(libs.compose.preview)
    implementation(libs.activity.compose)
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
    implementation("com.google.firebase:firebase-appdistribution-api:16.0.0-beta21")

    // In-app updates for testing builds only
    debugImplementation("com.google.firebase:firebase-appdistribution:16.0.0-beta21")
}
