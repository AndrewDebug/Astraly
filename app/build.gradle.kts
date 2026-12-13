plugins {
    alias(libs.plugins.android)
    alias(libs.plugins.kotlin)
    alias(libs.plugins.compose)
}

android {
    namespace = "com.astraly.music"
    compileSdk = 36
    defaultConfig {
        applicationId = "com.astraly.music"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "0.0.1"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    compileOptions {
        isCoreLibraryDesugaringEnabled = true
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}
kotlin { jvmToolchain(17) }

dependencies {
    implementation(libs.activity)
    implementation(libs.material)
    implementation(libs.icons)
    implementation(libs.navigation)
    implementation(libs.runtime)
    implementation(libs.viewmodel)
    implementation(libs.datastore)
    implementation(libs.exo)
    implementation(libs.session)
    implementation(libs.coil)
    implementation(libs.okhttp)
    implementation(libs.newpipe)
    coreLibraryDesugaring(libs.desugar)
    implementation(libs.coroutines)
    testImplementation(libs.junit)
    testImplementation(libs.json)
    androidTestImplementation(libs.androidTestCore)
    androidTestImplementation(libs.androidTestRunner)
    androidTestImplementation(libs.junit)
}
