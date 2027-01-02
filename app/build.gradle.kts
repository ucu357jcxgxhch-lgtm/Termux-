import java.net.HttpURLConnection
import java.net.URL

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

// मालिक की आवाज़ पहचानने वाली छोटी लाइब्रेरी (sherpa-onnx): बिल्ड के समय GitHub से उतरती है।
// न उतरे तो भी बिल्ड नहीं टूटता; ऐप में fallback उपलब्ध रहता है।
val sherpaVer = "2.0.3"
val sherpaAar = file("libs/sherpa-onnx-$sherpaVer.aar")
if (!sherpaAar.exists() || sherpaAar.length() < 1_000_000L) {
    try {
        sherpaAar.parentFile.mkdirs()
        val c = URL("https://github.com/k2-fsa/sherpa-onnx/releases/download/v$sherpaVer/sherpa-onnx-$sherpaVer.aar")
            .openConnection() as HttpURLConnection
        c.connectTimeout = 20000
        c.readTimeout = 60000
        c.instanceFollowRedirects = true
        c.inputStream.use { i -> sherpaAar.outputStream().use { o -> i.copyTo(o) } }
        println("SHERPA: उतर गया, " + sherpaAar.length() + " बाइट")
    } catch (e: Exception) {
        sherpaAar.delete()
        println("SHERPA: नहीं उतरा: " + e)
    }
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
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        ndk {
            abiFilters += listOf("arm64-v8a", "armeabi-v7a")
        }
    }

    testOptions {
        animationsDisabled = true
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
    if (sherpaAar.exists()) {
        implementation(files(sherpaAar))
    }

    androidTestImplementation("androidx.test:runner:1.6.2")
    androidTestImplementation("androidx.test:rules:1.6.1")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.6.1")
}