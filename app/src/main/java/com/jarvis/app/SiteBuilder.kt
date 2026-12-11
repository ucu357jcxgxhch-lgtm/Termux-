package com.jarvis.app

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

// Gemini से एक पूरी HTML वेबसाइट बनवाकर फ़ोन में सेव करता है और खोलता है।
object SiteBuilder {
    private const val BASE = "https://generativelanguage.googleapis.com/v1beta/"
    private val models = listOf("gemini-3.5-flash-lite", "gemini-flash-latest")

    // लौटाता है: (सेव हुई फ़ाइल, या error संदेश)
    fun build(ctx: Context, key: String, idea: String): Pair<File?, String?> {
        if (key.isBlank()) return Pair(null, "Gemini की चाबी खाली है")
        val prompt = "एक पूरी, एक ही फ़ाइल वाली HTML वेबसाइट बनाओ। विषय: $idea\n" +
            "नियम: सिर्फ़ HTML कोड लिखो, <!doctype html> से शुरू करो। CSS और JavaScript उसी फ़ाइल के अंदर रखो। " +
            "कोई बाहरी लाइब्रेरी, फ़ॉन्ट या इमेज लिंक मत डालो। पेज मोबाइल पर ठीक दिखे। भाषा हिंदी रखो। " +
            "कोई समझाइश या ``` चिह्न मत लिखो।"
        val body = JSONObject().put(
            "contents",
            JSONArray().put(JSONObject().put("parts", JSONArray().put(JSONObject().put("text", prompt))))
        ).toString()

        for (model in models) {
            try {
                val conn = URL(BASE + "models/$model:generateContent").openConnection() as HttpURLConnection
                conn.requestMethod = "POST"
                conn.doOutput = true
                conn.connectTimeout = 6000
                conn.readTimeout = 90000
                conn.setRequestProperty("Content-Type", "application/json")
                conn.setRequestProperty("x-goog-api-key", key)
                conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
                val code = conn.responseCode
                val stream = if (code in 200..299) conn.inputStream else conn.errorStream
                val text = stream?.bufferedReader()?.use { it.readText() } ?: ""
                if (code == 404) continue
                if (code !in 200..299) return Pair(null, "Gemini ने मना किया ($code)")

                val out = JSONObject(text).getJSONArray("candidates").getJSONObject(0)
                    .getJSONObject("content").getJSONArray("parts").getJSONObject(0).getString("text")
                val dir = File(ctx.filesDir, "sites").apply { mkdirs() }
                val f = File(dir, "site-" + System.currentTimeMillis() + ".html")
                f.writeText(clean(out), Charsets.UTF_8)
                return Pair(f, null)
            } catch (e: Exception) {
                // अगला मॉडल आज़माओ
            }
        }
        return Pair(null, "वेबसाइट नहीं बन पाई, थोड़ी देर बाद कोशिश कीजिए")
    }

    // Gemini के जवाब से ``` वगैरह हटाओ
    private fun clean(raw: String): String {
        var t = raw.trim()
            .removePrefix("```html").removePrefix("```")
            .removeSuffix("```").trim()
        val i = t.indexOf("<!doctype", ignoreCase = true)
        if (i > 0) t = t.substring(i)
        return t
    }

    // सेव हुई वेबसाइट को फ़ोन के ब्राउज़र में खोलो
    fun open(ctx: Context, f: File) {
        val uri = FileProvider.getUriForFile(ctx, "com.jarvis.app.fp", f)
        val i = Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, "text/html")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        ctx.startActivity(i)
    }
}
