package com.jarvis.app

import android.content.Context
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

// स्क्रीनें (docs/ के पन्ने) GitHub Pages से लाकर फ़ोन में रखना।
// docs/version.json में v बढ़ाओ और files में सूची रखो, ऐप खोलते ही नया पहुँच जाएगा।
object WebSync {

    const val BASE = "https://ucu357jcxgxhch-lgtm.github.io/Termux-/"

    fun dir(ctx: Context) = File(ctx.filesDir, "web")

    private fun bundledVersion(ctx: Context): Int {
        return try {
            JSONObject(ctx.assets.open("version.json").bufferedReader().use { it.readText() }).optInt("v", 0)
        } catch (e: Exception) {
            0
        }
    }

    fun cachedVersion(ctx: Context): Int {
        return try {
            JSONObject(File(dir(ctx), "version.json").readText()).optInt("v", 0)
        } catch (e: Exception) {
            0
        }
    }

    fun currentVersion(ctx: Context): Int = maxOf(bundledVersion(ctx), cachedVersion(ctx))

    // कौन सा पन्ना खोलना है
    fun pageUrl(ctx: Context): String {
        val ok = File(dir(ctx), "index.html").exists() && cachedVersion(ctx) >= bundledVersion(ctx)
        return if (ok) "file://" + File(dir(ctx), "index.html").absolutePath
        else "file:///android_asset/index.html"
    }

    private fun get(path: String): ByteArray? {
        return try {
            val c = URL(BASE + path + (if (path.contains("?")) "&" else "?") + "t=" + System.currentTimeMillis())
                .openConnection() as HttpURLConnection
            c.connectTimeout = 6000
            c.readTimeout = 10000
            c.setRequestProperty("Cache-Control", "no-cache")
            val data = if (c.responseCode == 200) c.inputStream.use { it.readBytes() } else null
            c.disconnect()
            data
        } catch (e: Exception) {
            null
        }
    }

    // नया मिला तो true; बैकग्राउंड थ्रेड से बुलाओ
    fun sync(ctx: Context): Boolean {
        val vj = get("version.json") ?: return false
        return try {
            val j = JSONObject(String(vj, Charsets.UTF_8))
            val remote = j.optInt("v", 0)
            if (remote <= currentVersion(ctx)) return false

            val files = j.optJSONArray("files") ?: return false
            val tmp = File(ctx.filesDir, "web_new")
            tmp.deleteRecursively()
            tmp.mkdirs()
            for (i in 0 until files.length()) {
                val name = files.getString(i)
                if (name.contains("..") || name.startsWith("/")) continue
                val bytes = get(name) ?: run { tmp.deleteRecursively(); return false }
                val out = File(tmp, name)
                out.parentFile?.mkdirs()
                out.writeBytes(bytes)
            }
            File(tmp, "version.json").writeBytes(vj)

            val old = File(ctx.filesDir, "web_old")
            old.deleteRecursively()
            val cur = dir(ctx)
            if (cur.exists()) cur.renameTo(old)
            tmp.renameTo(cur)
            old.deleteRecursively()
            true
        } catch (e: Exception) {
            JarvisBus.lastError = "स्क्रीन अपडेट नहीं हो पाई: " + (e.message ?: "")
            false
        }
    }
}
