package com.jarvis.app

import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

// Gemini: (1) जवाब को आवाज़ में बदलना (TTS)  (2) फोटो देखकर बताना
// Google अपने नाम और तरीके बदलता रहता है, इसलिए हर काम के लिए दो तरीके आज़माए जाते हैं।
object GeminiClient {

    class Audio(val pcm: ByteArray, val rate: Int)
    class TtsResult(val audio: Audio?, val error: String?)
    class TextResult(val text: String?, val error: String?)

    private const val BASE = "https://generativelanguage.googleapis.com/v1beta/"
    private const val VOICE = "Kore"

    // जो तरीका आख़िरी बार चला, अगली बार वही पहले
    @Volatile private var ttsMode = 1

    // जिन मॉडल नामों पर Google ने 404 दिया (बंद हो चुके)
    private val deadModels: MutableSet<String> = java.util.concurrent.ConcurrentHashMap.newKeySet()

    // ---- आवाज़ ----

    fun tts(key: String, text: String): TtsResult {
        if (key.isBlank()) return TtsResult(null, "Gemini की चाबी खाली है")

        val order = if (ttsMode == 1) listOf(1, 2) else listOf(2, 1)
        val errors = ArrayList<String>()

        for (mode in order) {
            val r = if (mode == 1) ttsInteractions(key, text) else ttsGenerate(key, text)
            if (r.audio != null) {
                ttsMode = mode
                return r
            }
            errors.add(r.error ?: "अज्ञात गड़बड़")
        }
        return TtsResult(null, errors.joinToString(" | "))
    }

    // तरीका 1: नया "interactions" रास्ता
    private fun ttsInteractions(key: String, text: String): TtsResult {
        return try {
            val body = JSONObject()
                .put("model", "gemini-3.8-flash-tts")
                .put(
                    "input", JSONArray().put(
                        JSONObject()
                            .put("type", "user_input")
                            .put(
                                "content", JSONArray().put(
                                    JSONObject().put("type", "text").put("text", text)
                                )
                            )
                    )
                )
                .put("response_format", JSONObject().put("type", "audio"))
                .put(
                    "generation_config", JSONObject().put(
                        "speech_config", JSONArray().put(JSONObject().put("voice", VOICE))
                    )
                )

            val (code, resp) = post(BASE + "interactions", key, body.toString(), 7000)
            if (code !in 200..299) return TtsResult(null, "Gemini(1) HTTP $code: " + shortError(resp))

            val steps = JSONObject(resp).optJSONArray("steps")
            var data: String? = null
            if (steps != null) {
                for (i in 0 until steps.length()) {
                    val step = steps.optJSONObject(i) ?: continue
                    if (step.optString("type") != "model_output") continue
                    val content = step.optJSONArray("content") ?: continue
                    for (j in 0 until content.length()) {
                        val c = content.optJSONObject(j) ?: continue
                        if (c.optString("type") == "audio") data = c.optString("data", "")
                    }
                }
            }
            if (data.isNullOrEmpty()) return TtsResult(null, "Gemini(1): जवाब में आवाज़ नहीं थी")
            decodeAudio(Base64.decode(data, Base64.DEFAULT), 24000)
        } catch (e: Exception) {
            TtsResult(null, "Gemini(1): " + (e.message ?: e.javaClass.simpleName))
        }
    }

    // तरीका 2: पुराना "generateContent" रास्ता
    private fun ttsGenerate(key: String, text: String): TtsResult {
        return try {
            val body = JSONObject()
                .put(
                    "contents", JSONArray().put(
                        JSONObject().put("parts", JSONArray().put(JSONObject().put("text", text)))
                    )
                )
                .put(
                    "generationConfig", JSONObject()
                        .put("responseModalities", JSONArray().put("AUDIO"))
                        .put(
                            "speechConfig", JSONObject().put(
                                "voiceConfig", JSONObject().put(
                                    "prebuiltVoiceConfig", JSONObject().put("voiceName", VOICE)
                                )
                            )
                        )
                )

            val url = BASE + "models/gemini-2.5-pro-preview-tts:generateContent"
            val (code, resp) = post(url, key, body.toString(), 9000)
            if (code !in 200..299) return TtsResult(null, "Gemini(2) HTTP $code: " + shortError(resp))

            val parts = JSONObject(resp)
                .optJSONArray("candidates")?.optJSONObject(0)
                ?.optJSONObject("content")?.optJSONArray("parts")
            var data: String? = null
            var rate = 24000
            if (parts != null) {
                for (i in 0 until parts.length()) {
                    val part = parts.optJSONObject(i) ?: continue
                    val inline = part.optJSONObject("inlineData") ?: part.optJSONObject("inline_data")
                    if (inline != null) {
                        data = inline.optString("data", "")
                        val mime = inline.optString("mimeType", inline.optString("mime_type", ""))
                        val m = Regex("rate=(\\d+)").find(mime)
                        if (m != null) rate = m.groupValues[1].toInt()
                    }
                }
            }
            if (data.isNullOrEmpty()) return TtsResult(null, "Gemini(2): जवाब में आवाज़ नहीं थी")
            decodeAudio(Base64.decode(data, Base64.DEFAULT), rate)
        } catch (e: Exception) {
            TtsResult(null, "Gemini(2): " + (e.message ?: e.javaClass.simpleName))
        }
    }

    // WAV हो तो उसका सिर हटाओ, वरना सीधा PCM मानो
    private fun decodeAudio(bytes: ByteArray, defaultRate: Int): TtsResult {
        val wav = AudioUtil.parseWav(bytes)
        return if (wav != null) {
            TtsResult(Audio(wav.first, wav.second), null)
        } else {
            TtsResult(Audio(bytes, defaultRate), null)
        }
    }

    // ---- फोटो देखकर बताना ----

    fun describe(key: String, jpeg: ByteArray, question: String): TextResult {
        if (key.isBlank()) return TextResult(null, "Gemini की चाबी खाली है")

        val models = listOf("gemini-3.5-flash-lite", "gemini-flash-latest")
        val errors = ArrayList<String>()

        for (model in models) {
            if (model in deadModels) continue
            try {
                val body = JSONObject().put(
                    "contents", JSONArray().put(
                        JSONObject().put(
                            "parts", JSONArray()
                                .put(JSONObject().put("text", question))
                                .put(
                                    JSONObject().put(
                                        "inline_data", JSONObject()
                                            .put("mime_type", "image/jpeg")
                                            .put("data", Base64.encodeToString(jpeg, Base64.NO_WRAP))
                                    )
                                )
                        )
                    )
                )

                val (code, resp) = post(BASE + "models/$model:generateContent", key, body.toString(), 20000)
                if (code !in 200..299) {
                    if (code == 404) deadModels.add(model)   // यह नाम अब नहीं चलता, दोबारा न आज़माओ
                    errors.add("$model HTTP $code: " + shortError(resp))
                    continue
                }

                val parts = JSONObject(resp)
                    .optJSONArray("candidates")?.optJSONObject(0)
                    ?.optJSONObject("content")?.optJSONArray("parts")
                val sb = StringBuilder()
                if (parts != null) {
                    for (i in 0 until parts.length()) {
                        sb.append(parts.optJSONObject(i)?.optString("text", "") ?: "")
                    }
                }
                val text = sb.toString().trim()
                if (text.isNotEmpty()) return TextResult(text, null)
                errors.add("$model: खाली जवाब")
            } catch (e: Exception) {
                errors.add("$model: " + (e.message ?: e.javaClass.simpleName))
            }
        }
        return TextResult(null, errors.joinToString(" | "))
    }

    // ---- बोली को लिखना (Groq की जगह/मदद के लिए) ----

    fun transcribe(key: String, wav: ByteArray): TextResult {
        if (key.isBlank()) return TextResult(null, "Gemini की चाबी खाली है")

        val prompt = "इस ऑडियो में जो बोला गया है उसे हूबहू देवनागरी हिंदी में लिखो " +
            "(अंग्रेज़ी शब्द जैसे बोले गए वैसे ही)। सिर्फ़ बोली हुई बात लिखो, कोई और शब्द, समझाइश या चिह्न नहीं। " +
            "अगर कोई साफ़ बोली नहीं है तो सिर्फ़ यही लिखो: [खाली]"
        val models = listOf("gemini-3.5-flash-lite", "gemini-flash-latest")
        val errors = ArrayList<String>()

        for (model in models) {
            if (model in deadModels) continue
            try {
                val body = JSONObject().put(
                    "contents", JSONArray().put(
                        JSONObject().put(
                            "parts", JSONArray()
                                .put(JSONObject().put("text", prompt))
                                .put(
                                    JSONObject().put(
                                        "inline_data", JSONObject()
                                            .put("mime_type", "audio/wav")
                                            .put("data", Base64.encodeToString(wav, Base64.NO_WRAP))
                                    )
                                )
                        )
                    )
                )

                val (code, resp) = post(BASE + "models/$model:generateContent", key, body.toString(), 9000)
                if (code !in 200..299) {
                    if (code == 404) deadModels.add(model)   // यह नाम अब नहीं चलता, दोबारा न आज़माओ
                    errors.add("$model HTTP $code: " + shortError(resp))
                    continue
                }

                val parts = JSONObject(resp)
                    .optJSONArray("candidates")?.optJSONObject(0)
                    ?.optJSONObject("content")?.optJSONArray("parts")
                val sb = StringBuilder()
                if (parts != null) {
                    for (i in 0 until parts.length()) {
                        sb.append(parts.optJSONObject(i)?.optString("text", "") ?: "")
                    }
                }
                // खाली जवाब का मतलब: कोई साफ़ बोली नहीं मिली (गड़बड़ी नहीं)
                return TextResult(sb.toString().trim(), null)
            } catch (e: Exception) {
                errors.add("$model: " + (e.message ?: e.javaClass.simpleName))
            }
        }
        return TextResult(null, errors.joinToString(" | "))
    }

    // ---- अंदर के काम ----

    private fun post(url: String, key: String, body: String, timeoutMs: Int): Pair<Int, String> {
        val conn = URL(url).openConnection() as HttpURLConnection
        try {
            conn.requestMethod = "POST"
            conn.doOutput = true
            conn.connectTimeout = 4000
            conn.readTimeout = timeoutMs
            conn.setRequestProperty("Content-Type", "application/json")
            conn.setRequestProperty("x-goog-api-key", key)
            conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }

            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.bufferedReader()?.use { it.readText() } ?: ""
            return Pair(code, text)
        } finally {
            conn.disconnect()
        }
    }

    private fun shortError(body: String): String {
        return try {
            JSONObject(body).getJSONObject("error").optString("message", body).take(160)
        } catch (e: Exception) {
            body.take(160)
        }
    }
}
