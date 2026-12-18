package com.jarvis.app

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.util.Base64
import androidx.core.content.FileProvider
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

// बोलकर एंड्रॉयड ऐप बनाओ: Gemini कोड लिखता है, GitHub पर बिल्ड होता है, APK फ़ोन में उतरकर इंस्टॉल की खिड़की खुलती है।
// इंस्टॉल का आख़िरी "Install" बटन आपको खुद दबाना होगा (Android यही नियम रखता है)।
object AppBuilder {
    private const val REPO = "ucu357jcxgxhch-lgtm/Termux-"
    private const val GEMINI = "https://generativelanguage.googleapis.com/v1beta/"
    private val models = listOf("gemini-3.5-flash-lite", "gemini-flash-latest")

    private fun gh(path: String, method: String, token: String, body: String? = null): Pair<Int, String> {
        val c = URL("https://api.github.com/repos/$REPO/$path").openConnection() as HttpURLConnection
        c.requestMethod = method
        c.connectTimeout = 10000
        c.readTimeout = 30000
        c.setRequestProperty("User-Agent", "jarvis-app")
        c.setRequestProperty("Accept", "application/vnd.github+json")
        c.setRequestProperty("Authorization", "Bearer $token")
        if (body != null) {
            c.doOutput = true
            c.setRequestProperty("Content-Type", "application/json")
            c.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
        }
        val code = c.responseCode
        val txt = (if (code in 200..299) c.inputStream else c.errorStream)?.bufferedReader()?.use { it.readText() } ?: ""
        c.disconnect()
        return Pair(code, txt)
    }

    private fun githubMessage(raw: String): String {
        return try {
            JSONObject(raw).optString("message", "कारण नहीं मिला").take(180)
        } catch (_: Exception) {
            raw.take(180).ifBlank { "कारण नहीं मिला" }
        }
    }

    // सफलता पर null, विफलता पर HTTP स्थिति सहित सुरक्षित संदेश लौटाओ (टोकन कभी नहीं दिखता)।
    private fun putFile(token: String, path: String, content: String): String? {
        val b = JSONObject().put("message", "Jarvis: $path")
            .put("content", Base64.encodeToString(content.toByteArray(Charsets.UTF_8), Base64.NO_WRAP))
            .put("branch", "main")
        val ex = gh("contents/$path?ref=main", "GET", token)
        if (ex.first == 200) {
            val sha = JSONObject(ex.second).optString("sha")
            if (sha.isBlank()) return "GitHub ने फ़ाइल SHA नहीं दिया ($path)।"
            b.put("sha", sha)
        } else if (ex.first != 404) {
            return "GitHub फ़ाइल जाँच विफल (HTTP ${ex.first}): ${githubMessage(ex.second)}। टोकन में Contents पढ़ने की अनुमति जाँचिए।"
        }
        val r = gh("contents/$path", "PUT", token, b.toString())
        if (r.first !in 200..201) {
            return "GitHub पर फ़ाइल अपलोड विफल (HTTP ${r.first}): ${githubMessage(r.second)}। Fine-grained token में इस repo के लिए Contents: Read and write चाहिए।"
        }
        return null
    }

    private fun askGemini(key: String, prompt: String): String? {
        val body = JSONObject().put("contents", JSONArray().put(JSONObject().put("parts", JSONArray().put(JSONObject().put("text", prompt))))).toString()
        for (m in models) {
            try {
                val c = URL(GEMINI + "models/$m:generateContent").openConnection() as HttpURLConnection
                c.requestMethod = "POST"
                c.doOutput = true
                c.connectTimeout = 8000
                c.readTimeout = 120000
                c.setRequestProperty("Content-Type", "application/json")
                c.setRequestProperty("x-goog-api-key", key)
                c.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
                val code = c.responseCode
                val raw = (if (code in 200..299) c.inputStream else c.errorStream)?.bufferedReader()?.use { it.readText() } ?: ""
                if (code == 404) continue
                if (code !in 200..299) return null
                return JSONObject(raw).getJSONArray("candidates").getJSONObject(0)
                    .getJSONObject("content").getJSONArray("parts").getJSONObject(0).getString("text")
            } catch (e: Exception) { }
        }
        return null
    }

    private fun clean(t: String): String {
        var x = t.trim()
        if (x.startsWith("```")) x = x.substringAfter("\n")
        if (x.endsWith("```")) x = x.removeSuffix("```")
        return x.trim()
    }

    private fun manifest(pkg: String, label: String) = """<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android">
    <uses-permission android:name="android.permission.INTERNET" />
    <application android:label="$label" android:theme="@android:style/Theme.Material.Light.NoActionBar" android:allowBackup="true">
        <activity android:name=".MainActivity" android:exported="true">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>
    </application>
</manifest>
"""

    private const val SETTINGS = """pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
    }
}
rootProject.name = "genapp"
include(":app")
"""
    private const val ROOT = """plugins {
    id("com.android.application") version "8.5.2" apply false
    id("org.jetbrains.kotlin.android") version "2.0.20" apply false
}
"""
    private fun appGradle(pkg: String) = """plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}
android {
    namespace = "$pkg"
    compileSdk = 34
    defaultConfig {
        applicationId = "$pkg"
        minSdk = 26
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}
"""

    // बनाओ और इंस्टॉल की खिड़की खोलो। progress में बोलने लायक छोटी बातें भेजी जाती हैं।
    fun build(ctx: Context, idea: String, say: (String) -> Unit): String? {
        val gem = AppSettings.geminiKey
        val tok = AppSettings.githubToken
        if (tok.isBlank()) return "पहले सेटिंग में GitHub टोकन डालिए"
        if (gem.isBlank()) return "Gemini की चाबी खाली है"

        val id = "a" + (System.currentTimeMillis() / 1000)
        val pkg = "com.jarvis.gen.$id"
        val prompt = "एक एंड्रॉयड ऐप की सिर्फ़ एक Kotlin फ़ाइल MainActivity.kt लिखो। ऐप का विचार: $idea\n" +
            "नियम: पहली लाइन `package $pkg` हो। क्लास `class MainActivity : android.app.Activity()` हो (AppCompat/Compose/AndroidX नहीं)। " +
            "पूरा UI कोड से बनाओ (LinearLayout, TextView, Button, EditText, ListView वगैरह), XML या resources मत मानो। " +
            "कोई बाहरी लाइब्रेरी नहीं। सिर्फ़ Android SDK और Kotlin की मानक लाइब्रेरी। इंटरनेट चाहिए तो HttpURLConnection थ्रेड में चलाओ। " +
            "ऐप के लेबल और टेक्स्ट हिंदी में रखो। कोड सीधा कंपाइल होना चाहिए। सिर्फ़ कोड लिखो, कोई समझाइश या ``` मत लिखो।"
        say("कोड लिख रहा हूँ")
        val code = askGemini(gem, prompt)?.let { clean(it) } ?: return "Gemini से कोड नहीं मिला, थोड़ी देर बाद कोशिश कीजिए"
        if (!code.contains("class MainActivity")) return "कोड ठीक नहीं बना, फिर से बोलिए"
        val fixed = if (code.lineSequence().firstOrNull { it.isNotBlank() }?.trim()?.startsWith("package ") == true)
            code.lines().toMutableList().also { l ->
                val i = l.indexOfFirst { it.isNotBlank() }
                l[i] = "package $pkg"
            }.joinToString("\n")
        else "package $pkg\n\n$code"

        say("GitHub पर भेज रहा हूँ")
        val base = "generated/$id"
        val files = listOf(
            "$base/settings.gradle.kts" to SETTINGS,
            "$base/build.gradle.kts" to ROOT,
            "$base/gradle.properties" to "android.useAndroidX=true\n",
            "$base/app/build.gradle.kts" to appGradle(pkg),
            "$base/app/src/main/AndroidManifest.xml" to manifest(pkg, "Jarvis ऐप"),
            "$base/app/src/main/java/${pkg.replace('.', '/')}/MainActivity.kt" to fixed
        )
        try {
            for ((p, c) in files) {
                val uploadError = putFile(tok, p, c)
                if (uploadError != null) return uploadError
            }
            val d = gh("actions/workflows/build-app.yml/dispatches", "POST", tok,
                JSONObject().put("ref", "main").put("inputs", JSONObject().put("dir", id)).toString())
            if (d.first != 204) {
                return "GitHub Actions शुरू नहीं हुआ (HTTP ${d.first}): ${githubMessage(d.second)}। टोकन में इस repo के लिए Actions: Read and write और Contents: Read and write दें।"
            }
            say("बिल्ड चल रहा है, कुछ मिनट लगेंगे")

            var url: String? = null
            for (n in 1..40) {
                Thread.sleep(15000)
                val r = gh("releases/tags/gen-$id", "GET", tok)
                if (r.first == 200) {
                    val a = JSONObject(r.second).optJSONArray("assets")
                    if (a != null && a.length() > 0) { url = a.getJSONObject(0).optString("url"); break }
                }
                if (n == 16) say("अभी बिल्ड चल रहा है")
            }
            if (url == null) return "बिल्ड पूरा नहीं हुआ या टूट गया। GitHub के Actions में देखिए"

            say("ऐप उतार रहा हूँ")
            val dir = File(ctx.cacheDir, "apk").apply { mkdirs() }
            val f = File(dir, "gen.apk")
            val c = URL(url).openConnection() as HttpURLConnection
            c.instanceFollowRedirects = true
            c.setRequestProperty("Accept", "application/octet-stream")
            c.setRequestProperty("Authorization", "Bearer $tok")
            c.setRequestProperty("User-Agent", "jarvis-app")
            c.connectTimeout = 10000
            c.readTimeout = 60000
            if (c.responseCode !in 200..299) return "APK उतरा नहीं (${c.responseCode})"
            c.inputStream.use { i -> f.outputStream().use { o -> i.copyTo(o) } }
            c.disconnect()

            if (Build.VERSION.SDK_INT >= 26 && !ctx.packageManager.canRequestPackageInstalls()) {
                ctx.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + ctx.packageName)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                return "ऐप बन गया। इंस्टॉल की अनुमति दीजिए, फिर दोबारा बोलिए"
            }
            val uri = FileProvider.getUriForFile(ctx, ctx.packageName + ".fp", f)
            ctx.startActivity(Intent(Intent.ACTION_VIEW)
                .setDataAndType(uri, "application/vnd.android.package-archive")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK))
            return null
        } catch (e: Exception) {
            return "ऐप बनाने में दिक्कत: " + (e.message ?: "")
        }
    }
}
