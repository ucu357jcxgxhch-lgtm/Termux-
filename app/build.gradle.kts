plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.jarvis.app"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.jarvis.app"
        minSdk = 26
        targetSdk = 34
        versionCode = 4
        versionName = "4.0"
    }

    // हर बिल्ड पर एक ही चाबी से दस्तख़त, ताकि नया APK पुराने के ऊपर इंस्टॉल हो
    // और सेटिंग, चाबियाँ, आवाज़/चेहरे की छाप मिटें नहीं
    signingConfigs {
        getByName("debug") {
            val ks = rootProject.file("app/debug.keystore")
            if (ks.exists()) {
                storeFile = ks
                storePassword = "android"
                keyAlias = "androiddebugkey"
                keyPassword = "android"
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
        }
    }

    // docs/ की स्क्रीनें ऐप में पहली कॉपी के तौर पर साथ जाती हैं
    sourceSets {
        getByName("main") {
            assets.srcDir(rootProject.file("docs"))
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }
}

dependencies {
    implementation("com.alphacephei:vosk-android:0.3.47")
    implementation("org.tensorflow:tensorflow-lite:2.14.0")
    implementation("androidx.core:core:1.12.0")
}
