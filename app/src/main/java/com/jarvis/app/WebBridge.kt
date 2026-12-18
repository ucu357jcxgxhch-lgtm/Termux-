package com.jarvis.app

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import android.util.Base64
import android.webkit.JavascriptInterface
import androidx.core.content.FileProvider
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// वेब पन्ने से फ़ोन के काम: window.Android.<नाम>() से बुलाए जाते हैं
class WebBridge(private val a: MainActivity) {

    private val ctx: Context get() = a

    private fun ui(f: () -> Unit) = a.runOnUiThread { f() }

    private fun granted(p: String) = a.checkSelfPermission(p) == PackageManager.PERMISSION_GRANTED

    // ---- हालत ----

    @JavascriptInterface
    fun getState(): String {
        val j = JSONObject()
        try {
            val pi = a.packageManager.getPackageInfo(a.packageName, 0)
            @Suppress("DEPRECATION")
            val code = if (Build.VERSION.SDK_INT >= 28) pi.longVersionCode else pi.versionCode.toLong()
            j.put("version", pi.versionName)
            j.put("build", code)
            j.put(
                "installed",
                SimpleDateFormat("d MMM yyyy, h:mm a", Locale("hi", "IN")).format(Date(pi.lastUpdateTime))
            )
        } catch (e: Exception) {
        }
        j.put("webVersion", WebSync.currentVersion(a))
        j.put("online", online())
        j.put("running", JarvisBus.running)
        j.put("mode", JarvisBus.curMode.name)
        j.put("status", JarvisBus.curStatus)
        j.put("lastError", JarvisBus.lastError)
        j.put("date", dateText())
        j.put("time", timeText())

        val perms = JSONObject()
        perms.put("mic", granted(Manifest.permission.RECORD_AUDIO))
        perms.put("camera", granted(Manifest.permission.CAMERA))
        perms.put("contacts", granted(Manifest.permission.READ_CONTACTS))
        perms.put("phone", granted(Manifest.permission.CALL_PHONE))
        perms.put(
            "notif",
            Build.VERSION.SDK_INT < 33 || granted(Manifest.permission.POST_NOTIFICATIONS)
        )
        perms.put("overlay", Settings.canDrawOverlays(a))
        perms.put("access", JarvisAccess.instance != null)
        perms.put("notifAccess", notificationAccessEnabled())
        perms.put("termux", TermuxRunner.installed(a) && TermuxRunner.hasPermission(a))
        perms.put("termuxInstalled", TermuxRunner.installed(a))
        perms.put("battery", batteryOk())
        j.put("perms", perms)

        val s = JSONObject()
        s.put("groqSet", AppSettings.groqKey.isNotBlank())
        s.put("geminiSet", AppSettings.geminiKey.isNotBlank())
        s.put("githubSet", AppSettings.githubToken.isNotBlank())
        s.put("alwaysOn", AppSettings.alwaysOn)
        s.put("onlineVoice", AppSettings.onlineVoice)
        s.put("voiceLock", AppSettings.voiceLock)
        s.put("edgeLight", AppSettings.edgeLight)
        s.put("sceneConsent", AppSettings.sceneConsent)
        s.put("voiceThreshold", AppSettings.voiceThreshold)
        s.put("faceThreshold", AppSettings.faceThreshold)
        s.put("volume", AppSettings.volume)
        s.put("avatar", AppSettings.avatar)
        s.put("termuxDir", AppSettings.termuxDir)
        s.put("ownerVoice", AppSettings.ownerVoice != null)
        s.put("ownerFace", AppSettings.ownerFace != null)
        s.put("memoryCount", AppSettings.memory().size)
        s.put("onboarded", AppSettings.onboarded)
        j.put("settings", s)

        val m = JSONObject()
        m.put("vosk", JarvisBus.voskReady)
        m.put("spk", JarvisBus.spkReady)
        m.put("face", JarvisBus.faceReady)
        j.put("models", m)
        return j.toString()
    }

    private fun online(): Boolean {
        return try {
            val cm = a.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
            val caps = cm.getNetworkCapabilities(cm.activeNetwork)
            caps != null && caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        } catch (e: Exception) {
            false
        }
    }

    private fun notificationAccessEnabled(): Boolean {
        return try {
            val enabled = Settings.Secure.getString(a.contentResolver, "enabled_notification_listeners") ?: return false
            enabled.split(":").any { it.contains(a.packageName) }
        } catch (e: Exception) {
            false
        }
    }

private fun batteryOk(): Boolean {
        return try {
            (a.getSystemService(Context.POWER_SERVICE) as PowerManager).isIgnoringBatteryOptimizations(a.packageName)
        } catch (e: Exception) {
            false
        }
    }

    @JavascriptInterface
    fun getHistory(): String {
        val arr = JSONArray()
        for (l in AppSettings.history()) arr.put(l)
        return arr.toString()
    }

    @JavascriptInterface
    fun getMemory(): String {
        val arr = JSONArray()
        for (l in AppSettings.memory()) arr.put(l)
        return arr.toString()
    }

    @JavascriptInterface
    fun clearHistory() = AppSettings.clearHistory()

    @JavascriptInterface
    fun clearMemory() = AppSettings.clearMemory()

    @JavascriptInterface
    fun clearAgentMemory(n: Int) {
        if (n in 1..5) { AgentBrain.clear(a, n - 1); AgentBrain.clearFacts(a, n - 1) }
    }

    @JavascriptInterface
    fun agentMemoryCount(n: Int): Int = if (n in 1..5) AgentBrain.memoryCount(a, n - 1) else 0

    @JavascriptInterface
    fun agentFactCount(n: Int): Int = if (n in 1..5) AgentBrain.factCount(a, n - 1) else 0

    // ---- सेटिंग लिखना (सिर्फ़ तय नाम) ----

    @JavascriptInterface
    fun setBool(key: String, v: Boolean) {
        when (key) {
            "onlineVoice" -> AppSettings.onlineVoice = v
            "voiceLock" -> AppSettings.voiceLock = v
            "sceneConsent" -> AppSettings.sceneConsent = v
            "onboarded" -> AppSettings.onboarded = v
            "edgeLight" -> {
                AppSettings.edgeLight = v
                JarvisService.instance?.refreshOverlay()
            }
        }
    }

    @JavascriptInterface
    fun setInt(key: String, v: Int) {
        when (key) {
            "voiceThreshold" -> AppSettings.voiceThreshold = v
            "faceThreshold" -> AppSettings.faceThreshold = v
            "volume" -> AppSettings.volume = v
        }
    }

    @JavascriptInterface
    fun setStr(key: String, v: String) {
        when (key) {
            "groqKey" -> AppSettings.groqKey = v
            "geminiKey" -> AppSettings.geminiKey = v
            "githubToken" -> AppSettings.githubToken = v
            "avatar" -> JarvisBus.setAvatar(v)
            "termuxDir" -> AppSettings.termuxDir = v
        }
    }

    @JavascriptInterface
    fun getStr(key: String): String = when (key) {
        "groqKey" -> AppSettings.groqKey
        "geminiKey" -> AppSettings.geminiKey
        "githubToken" -> AppSettings.githubToken
        else -> ""
    }

    // ---- काम ----

    @JavascriptInterface
    fun send(text: String): String {
        val s = JarvisService.instance
        if (s == null) {
            ui { a.startJarvis(true) }
            return "off"
        }
        s.typed(text)
        return "ok"
    }

    @JavascriptInterface
    fun tapMic() = ui { a.onMicTap() }

    @JavascriptInterface
    fun setListening(on: Boolean) = ui {
        if (on) {
            AppSettings.alwaysOn = true
            a.startJarvis(true)
        } else {
            a.startService(Intent(a, JarvisService::class.java).setAction(JarvisService.ACTION_STOP))
        }
    }

    @JavascriptInterface
    fun say(text: String) {
        val s = JarvisService.instance
        if (s == null) JarvisBus.setStatus("पहले सुनना चालू कीजिए") else s.say(text, false)
    }

    @JavascriptInterface
    fun learnVoice() {
        JarvisService.instance?.startVoiceEnroll() ?: JarvisBus.setStatus("पहले सुनना चालू कीजिए")
    }

    @JavascriptInterface
    fun learnFace() {
        ui {
            try {
                a.startActivity(Intent(a, CameraActivity::class.java).putExtra("mode", "enroll"))
            } catch (e: Exception) {
                JarvisBus.lastError = "कैमरा नहीं खुला"
            }
        }
    }

    @JavascriptInterface
    fun forgetVoice() {
        AppSettings.ownerVoice = null
    }

    @JavascriptInterface
    fun forgetFace() {
        AppSettings.ownerFace = null
    }

    @JavascriptInterface
    fun resetTermuxDir() {
        AppSettings.termuxDir = "~"
    }

    // ---- अनुमतियाँ और सेटिंग पन्ने ----

    @JavascriptInterface
    fun askPerm(name: String) = ui {
        val list = ArrayList<String>()
        fun add(p: String) {
            if (!granted(p)) list.add(p)
        }
        when (name) {
            "mic" -> add(Manifest.permission.RECORD_AUDIO)
            "camera" -> add(Manifest.permission.CAMERA)
            "contacts" -> add(Manifest.permission.READ_CONTACTS)
            "phone" -> add(Manifest.permission.CALL_PHONE)
            "notif" -> if (Build.VERSION.SDK_INT >= 33) add(Manifest.permission.POST_NOTIFICATIONS)
            "termux" -> add(TermuxRunner.PERM)
            "all" -> {
                add(Manifest.permission.RECORD_AUDIO)
                add(Manifest.permission.CAMERA)
                add(Manifest.permission.READ_CONTACTS)
                add(Manifest.permission.CALL_PHONE)
                if (Build.VERSION.SDK_INT >= 33) add(Manifest.permission.POST_NOTIFICATIONS)
            }
            "overlay" -> open(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + a.packageName)))
            "access" -> open(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            "notif_access" -> open(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
            "battery" -> open(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
            "appinfo" -> open(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + a.packageName)))
        }
        if (list.isNotEmpty()) a.requestPermissions(list.toTypedArray(), 60)
    }

    private fun open(i: Intent) {
        try {
            a.startActivity(i)
        } catch (e: Exception) {
        }
    }

    @JavascriptInterface
    fun openLink(url: String) = ui {
        if (url.startsWith("https://")) open(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    }

    // ---- फ़ोटो (होम पर लगाने वाली) ----

    @JavascriptInterface
    fun pickPhoto() = ui { a.pickPhoto() }

    @JavascriptInterface
    fun clearPhoto() {
        File(a.filesDir, "avatar.jpg").delete()
    }

    @JavascriptInterface
    fun getPhoto(): String {
        val f = File(a.filesDir, "avatar.jpg")
        if (!f.exists()) return ""
        return "data:image/jpeg;base64," + Base64.encodeToString(f.readBytes(), Base64.NO_WRAP)
    }

    // ---- अपडेट ----

    @JavascriptInterface
    fun syncWeb() {
        Thread {
            val changed = WebSync.sync(a)
            a.js("Jarvis.onSynced(" + changed + ")")
        }.start()
    }

    @JavascriptInterface
    fun reloadPage() = ui { a.loadPage() }

    // GitHub की "latest" रिलीज़ देखो; नतीजा Jarvis.onApkInfo(json) में
    @JavascriptInterface
    fun checkApk() {
        Thread {
            val out = JSONObject()
            try {
                val c = URL("https://api.github.com/repos/ucu357jcxgxhch-lgtm/Termux-/releases/tags/latest")
                    .openConnection() as HttpURLConnection
                c.connectTimeout = 6000
                c.readTimeout = 8000
                c.setRequestProperty("User-Agent", "jarvis-app")
                if (c.responseCode == 200) {
                    val j = JSONObject(c.inputStream.bufferedReader().use { it.readText() })
                    val fmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
                    fmt.timeZone = java.util.TimeZone.getTimeZone("UTC")
                    val pub = fmt.parse(j.optString("published_at", ""))?.time ?: 0L
                    val inst = a.packageManager.getPackageInfo(a.packageName, 0).lastUpdateTime
                    val assets = j.optJSONArray("assets")
                    out.put("newer", pub > inst + 60_000)
                    out.put("when", SimpleDateFormat("d MMM, h:mm a", Locale("hi", "IN")).format(Date(pub)))
                    out.put("url", if (assets != null && assets.length() > 0) assets.getJSONObject(0).optString("browser_download_url") else "")
                } else {
                    out.put("error", "HTTP " + c.responseCode)
                }
                c.disconnect()
            } catch (e: Exception) {
                out.put("error", e.message ?: "नेट नहीं")
            }
            a.js("Jarvis.onApkInfo(" + out.toString() + ")")
        }.start()
    }

    @JavascriptInterface
    fun installApk(url: String) {
        if (!url.startsWith("https://github.com/")) return
        Thread {
            try {
                val dir = File(a.cacheDir, "apk")
                dir.mkdirs()
                val f = File(dir, "jarvis.apk")
                var c = URL(url).openConnection() as HttpURLConnection
                c.instanceFollowRedirects = true
                c.connectTimeout = 10000
                c.readTimeout = 30000
                c.inputStream.use { i -> f.outputStream().use { o -> i.copyTo(o) } }
                c.disconnect()
                ui {
                    if (Build.VERSION.SDK_INT >= 26 && !a.packageManager.canRequestPackageInstalls()) {
                        open(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + a.packageName)))
                        a.js("Jarvis.onInstall('अनुमति दीजिए, फिर दोबारा दबाइए')")
                    } else {
                        val uri = FileProvider.getUriForFile(a, a.packageName + ".fp", f)
                        val i = Intent(Intent.ACTION_VIEW)
                            .setDataAndType(uri, "application/vnd.android.package-archive")
                            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        open(i)
                        a.js("Jarvis.onInstall('इंस्टॉल की खिड़की खुल गई')")
                    }
                }
            } catch (e: Exception) {
                a.js("Jarvis.onInstall(" + JSONObject.quote("डाउनलोड नहीं हुआ: " + (e.message ?: "")) + ")")
            }
        }.start()
    }
}

// फ़ोटो को छोटा करके JPEG बनाओ (होम पर लगाने के लिए)
object PhotoUtil {
    fun shrink(src: Bitmap, maxSide: Int): Bitmap {
        val s = maxOf(src.width, src.height)
        if (s <= maxSide) return src
        val k = maxSide.toFloat() / s
        return Bitmap.createScaledBitmap(src, (src.width * k).toInt(), (src.height * k).toInt(), true)
    }

    fun toJpeg(b: Bitmap): ByteArray {
        val o = ByteArrayOutputStream()
        b.compress(Bitmap.CompressFormat.JPEG, 85, o)
        return o.toByteArray()
    }

    fun decode(ctx: Context, uri: Uri): Bitmap? {
        return try {
            ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
        } catch (e: Exception) {
            null
        }
    }
}
