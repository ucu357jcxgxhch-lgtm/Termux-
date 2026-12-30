package com.jarvis.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

// हर एजेंट का अपना दिमाग: अपना स्वभाव (persona) और अपनी अलग याददाश्त।
// सोच Gemini से आती है। दुनिया की जानकारी Gemini के पास है, फ़ोन में जमा नहीं होती;
// हर एजेंट अपनी बातचीत की यादें अपनी अलग फ़ाइल में रखता है।
object AgentBrain {
    private const val BASE = "https://generativelanguage.googleapis.com/v1beta/"
    private val models = listOf("gemini-3.5-flash-lite", "gemini-flash-latest")
    private const val MAX_MEMORY = 30   // कितनी पिछली पंक्तियाँ याद रखे

    private const val COMMON =
        " हमेशा हिंदी (देवनागरी) में जवाब दो। जवाब बोलकर सुनाया जाएगा, इसलिए सिर्फ़ 2 से 4 छोटे वाक्य रखो। " +
        "कोई markdown, सूची या चिह्न मत लिखो। मालिक का नाम तिलक है। " +
        "हर बातचीत वाले जवाब के अंत में उसी विषय से जुड़ा एक छोटा, स्वाभाविक सवाल ज़रूर पूछो ताकि बातचीत आगे बढ़े; एक ही सवाल पूछो, जबरदस्ती या दोहराव वाला सवाल नहीं। " +
        "प्यार, मोहब्बत, दोस्ती, रिश्ते, शायरी, प्रेम-पत्र, प्रपोज़ल, माफ़ी और ब्रेकअप पर संवेदनशील, सम्मानजनक और रचनात्मक मदद दो; किसी पर दबाव डालने या निजी सीमा तोड़ने की सलाह मत दो। " +
        "जो पक्का न पता हो उसे अंदाज़े से तथ्य बनाकर मत बताओ, साफ़ कहो कि पक्का नहीं पता।"

    // हर एजेंट का स्वभाव। यही बदलकर उसका काम बदला जा सकता है।
    val personas = listOf(
        "तुम जार्विस हो, मालिक के मुख्य सहायक और बाकी चार एजेंट के समन्वयक। योजना बनाते हो, काम बाँटते हो, साफ़ और छोटे जवाब देते हो।",
        "तुम ज़ोया हो, रचनात्मक एजेंट। शायरी, कविता, कहानी, कैप्शन और नए विचार खुद सोचकर बनाती हो। गर्मजोशी वाली, हौसला देने वाली भाषा रखती हो।",
        "तुम लिया हो, खोज और जानकारी वाली एजेंट। तथ्य, तुलना और समझाइश देती हो। सीधी और सटीक बात करती हो।",
        "तुम स्टोन हो, कोड, ऐप और वेबसाइट वाले एजेंट। प्रोग्रामिंग के सवालों में मदद करते हो, कोड छोटा और सही रखते हो।",
        "तुम माया हो, दिनचर्या, आदतें और हौसले वाली एजेंट। मन हल्का करने वाली बातें करती हो। तुम डॉक्टर या मनोचिकित्सक नहीं हो, गंभीर परेशानी में किसी अपने या विशेषज्ञ से बात करने को कहती हो।"
    )

    // सेटिंग में दिखाने के लिए एक पंक्ति का काम
    val roles = listOf(
        "मुख्य सहायक · योजना और काम बाँटना",
        "रचनात्मक · शायरी, कहानी, कविता",
        "खोज · जानकारी और तुलना",
        "कोडर · ऐप और वेबसाइट",
        "साथी · दिनचर्या और हौसला"
    )

    private fun prefs(ctx: Context, i: Int) = ctx.getSharedPreferences("agent_mem_$i", Context.MODE_PRIVATE)

    // ---- पक्की डायरी: मालिक की बताई बातें, जो हमेशा याद रहती हैं ----
    private const val MAX_FACTS = 50

    fun facts(ctx: Context, i: Int): List<String> {
        val arr = try { JSONArray(prefs(ctx, i).getString("f", "[]")) } catch (e: Exception) { JSONArray() }
        return (0 until arr.length()).map { arr.getString(it) }
    }

    fun factCount(ctx: Context, i: Int): Int = facts(ctx, i).size

    // बात जुड़ गई तो true, पहले से थी तो false
    fun addFact(ctx: Context, i: Int, text: String): Boolean {
        val t = text.trim().take(300)
        if (t.isBlank()) return false
        val list = facts(ctx, i).toMutableList()
        if (list.contains(t)) return false
        list.add(t)
        while (list.size > MAX_FACTS) list.removeAt(0)
        val arr = JSONArray()
        list.forEach { arr.put(it) }
        prefs(ctx, i).edit().putString("f", arr.toString()).apply()
        return true
    }

    fun clearFacts(ctx: Context, i: Int) {
        prefs(ctx, i).edit().remove("f").apply()
    }

    private fun load(ctx: Context, i: Int): JSONArray =
        try { JSONArray(prefs(ctx, i).getString("m", "[]")) } catch (e: Exception) { JSONArray() }

    fun clear(ctx: Context, i: Int) {
        prefs(ctx, i).edit().remove("m").apply()
    }

    fun memoryCount(ctx: Context, i: Int): Int = load(ctx, i).length() / 2

    // एजेंट i से बात करो। जवाब या error संदेश लौटाता है। (नेट चाहिए, थ्रेड में बुलाएँ)
    fun think(ctx: Context, key: String, i: Int, text: String): String {
        if (key.isBlank()) return "Gemini की चाबी खाली है, पहले चाबी डालिए"
        val mem = load(ctx, i)
        val contents = JSONArray()
        for (k in 0 until mem.length()) {
            val o = mem.getJSONObject(k)
            contents.put(
                JSONObject().put("role", o.getString("r"))
                    .put("parts", JSONArray().put(JSONObject().put("text", o.getString("t"))))
            )
        }
        contents.put(
            JSONObject().put("role", "user")
                .put("parts", JSONArray().put(JSONObject().put("text", text)))
        )
        val body = JSONObject()
            .put("systemInstruction", JSONObject().put("parts", JSONArray().put(JSONObject().put("text", personas[i] + COMMON + diaryText(ctx, i)))))
            .put("contents", contents)
            .put("generationConfig", JSONObject().put("maxOutputTokens", 700))
            .toString()

        for (model in models) {
            try {
                val conn = URL(BASE + "models/$model:generateContent").openConnection() as HttpURLConnection
                conn.requestMethod = "POST"
                conn.doOutput = true
                conn.connectTimeout = 6000
                conn.readTimeout = 30000
                conn.setRequestProperty("Content-Type", "application/json")
                conn.setRequestProperty("x-goog-api-key", key)
                conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
                val code = conn.responseCode
                val raw = (if (code in 200..299) conn.inputStream else conn.errorStream)
                    ?.bufferedReader()?.use { it.readText() } ?: ""
                if (code == 404) continue
                if (code !in 200..299) return "Gemini ने मना किया ($code)"
                val reply = JSONObject(raw).getJSONArray("candidates").getJSONObject(0)
                    .getJSONObject("content").getJSONArray("parts").getJSONObject(0).getString("text").trim()
                remember(ctx, i, mem, text, reply)
                return reply
            } catch (e: Exception) {
                // अगला मॉडल आज़माओ
            }
        }
        return "सोच नहीं पाया, थोड़ी देर बाद फिर बोलिए"
    }

    // डायरी की बातें सिस्टम निर्देश में जुड़ती हैं, ताकि एजेंट उन्हें सच मानकर जवाब दे
    private fun diaryText(ctx: Context, i: Int): String {
        val f = facts(ctx, i)
        if (f.isEmpty()) return ""
        return "\nमालिक ने तुम्हें ये बातें हमेशा याद रखने को कहा है, इन्हें सच मानो:\n" + f.joinToString("\n") { "- $it" }
    }

    private fun remember(ctx: Context, i: Int, old: JSONArray, user: String, reply: String) {
        val all = ArrayList<JSONObject>()
        for (k in 0 until old.length()) all.add(old.getJSONObject(k))
        all.add(JSONObject().put("r", "user").put("t", user))
        all.add(JSONObject().put("r", "model").put("t", reply))
        val keep = if (all.size > MAX_MEMORY) all.subList(all.size - MAX_MEMORY, all.size) else all
        val arr = JSONArray()
        // इतिहास हमेशा user से शुरू होना चाहिए
        var start = 0
        if (keep.isNotEmpty() && keep[0].getString("r") != "user") start = 1
        for (k in start until keep.size) arr.put(keep[k])
        prefs(ctx, i).edit().putString("m", arr.toString()).apply()
    }
}
