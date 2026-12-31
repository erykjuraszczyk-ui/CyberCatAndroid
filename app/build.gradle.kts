plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "pl.cybercat.android"
    compileSdk = 35

    defaultConfig {
        applicationId = "pl.cybercat.android"
        minSdk = 26
        // First device target: REDMAGIC 7 running Android 13 (API 33).
        targetSdk = 33
        versionCode = 12
        versionName = "1.2.0"
        testInstrumentationRunner = "android.test.InstrumentationTestRunner"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    testOptions {
        unitTests.isReturnDefaultValues = true
    }
}

dependencies {
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303")
}
