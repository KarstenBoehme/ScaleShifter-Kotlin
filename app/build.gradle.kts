plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.scaleshifter.kotlin"
    compileSdk = 35
    defaultConfig {
        applicationId = "com.scaleshifter.kotlin"
        minSdk = 23
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    androidResources { noCompress += "mid" }
}

dependencies { testImplementation("junit:junit:4.13.2") }
