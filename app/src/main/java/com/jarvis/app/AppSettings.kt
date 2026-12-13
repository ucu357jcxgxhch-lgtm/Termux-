package com.jarvis.app

import android.content.Context
import android.content.SharedPreferences

// ऐप की सारी सेटिंग फ़ोन में यहीं सेव होती हैं (चाबियाँ भी, सिर्फ़ इसी फ़ोन में)
object AppSettings {

    private var sp: SharedPreferences? = null

    fun init(ctx: Context) {
        if (sp == null) {
            sp = ctx.applicationContext.getSharedPreferences("jarvis_settings", Context.MODE_PRIVATE)
        }
    }

    private fun p(): SharedPreferences {
        return sp ?: throw IllegalStateException("AppSettings.init नहीं हुआ")
    }

    private fun str(key: String, def: String): String = p().getString(key, def) ?: def
    private fun putStr(key: String, v: String) = p().edit().putString(key, v).apply()
    private fun bool(key: String, def: Boolean): Boolean = p().getBoolean(key, def)
    private fun putBool(key: String, v: Boolean) = p().edit().putBoolean(key, v).apply()
    private fun int(key: String, def: Int): Int = p().getInt(key, def)
    private fun putInt(key: String, v: Int) = p().edit().putInt(key, v).apply()

    // ---- चाबियाँ ----
    var groqKey: String
        get() = str("groq_key", "")
        set(v) = putStr("groq_key", v.trim())

    var geminiKey: String
        get() = str("gemini_key", "")
        set(v) = putStr("gemini_key", v.trim())

    var githubToken: String
        get() = str("github_token", "")
        set(v) = putStr("github_token", v.trim())

    // ---- चालू / बंद ----
    var alwaysOn: Boolean
        get() = bool("always_on", true)
        set(v) = putBool("always_on", v)

    // हल्का मोड: भारी ऑफ़लाइन मॉडल की जगह आवाज़ Groq से लिखवाओ (कहिए: "हल्का मोड चालू")
    var lightMode: Boolean
        get() = bool("light_mode", false)
        set(v) = putBool("light_mode", v)

    // कमांड तभी चले जब वाक्य में "जार्विस" बोला गया हो (बाहरी आवाज़ों से बचाव)
    var needWake: Boolean
        get() = bool("need_wake", false)
        set(v) = putBool("need_wake", v)

    var onlineVoice: Boolean
        get() = bool("online_voice", true)
        set(v) = putBool("online_voice", v)

    var voiceLock: Boolean
        get() = bool("voice_lock", true)
        set(v) = putBool("voice_lock", v)

    var edgeLight: Boolean
        get() = bool("edge_light", true)
        set(v) = putBool("edge_light", v)

    var sceneConsent: Boolean
        get() = bool("scene_consent", false)
        set(v) = putBool("scene_consent", v)

    var onboarded: Boolean
        get() = bool("onboarded", false)
        set(v) = putBool("onboarded", v)

    var overlayAsked: Boolean
        get() = bool("overlay_asked", false)
        set(v) = putBool("overlay_asked", v)

    // ---- संख्याएँ ----
    // आवाज़ मिलान: दूरी इससे कम हो तो मालिक की आवाज़ (प्रतिशत, 100 = 1.00)
    var voiceThreshold: Int
        get() = int("voice_threshold", 55)
        set(v) = putInt("voice_threshold", v.coerceIn(20, 95))

    // चेहरा मिलान: समानता इससे ज़्यादा हो तो मालिक का चेहरा (प्रतिशत)
    var faceThreshold: Int
        get() = int("face_threshold", 65)
        set(v) = putInt("face_threshold", v.coerceIn(30, 95))

    var volume: Int
        get() = int("volume", 80)
        set(v) = putInt("volume", v.coerceIn(0, 100))

    // ---- किरदार और फ़ोल्डर ----
    var avatar: String
        get() = str("avatar", "orb")
        set(v) = putStr("avatar", v)

    // Termux में अभी का फ़ोल्डर: "~" या "~/नाम"
    var termuxDir: String
        get() = str("termux_dir", "~")
        set(v) = putStr("termux_dir", v)

    // ---- मालिक की पहचान (सिर्फ़ संख्याएँ, आवाज़ या फोटो नहीं) ----
    var ownerVoice: FloatArray?
        get() = parseVec(str("owner_voice", ""))
        set(v) = putStr("owner_voice", if (v == null) "" else v.joinToString(","))

    var ownerFace: FloatArray?
        get() = parseVec(str("owner_face", ""))
        set(v) = putStr("owner_face", if (v == null) "" else v.joinToString(","))

    private fun parseVec(s: String): FloatArray? {
        if (s.isBlank()) return null
        return try {
            val parts = s.split(",")
            FloatArray(parts.size) { parts[it].toFloat() }
        } catch (e: Exception) {
            null
        }
    }

    // आवाज़ लॉक तभी काम करेगा जब चालू हो और मालिक की आवाज़ सीखी जा चुकी हो
    fun voiceLockActive(): Boolean = voiceLock && ownerVoice != null

    // ---- चैट इतिहास ----
    fun history(): List<String> {
        val s = str("history", "")
        return if (s.isEmpty()) emptyList() else s.split("\n")
    }

    @Synchronized
    fun addHistory(line: String) {
        val list = history().toMutableList()
        list.add(line.replace("\n", " "))
        while (list.size > 200) list.removeAt(0)
        putStr("history", list.joinToString("\n"))
    }

    // क्रैश के समय तुरंत (commit) लिखो, वरना प्रक्रिया मरने पर apply() छूट जाता है
    fun crashNow(line: String) {
        val list = history().toMutableList()
        list.add(line.replace("\n", " "))
        while (list.size > 200) list.removeAt(0)
        p().edit().putString("history", list.joinToString("\n")).commit()
    }

    fun clearHistory() = putStr("history", "")

    // ---- मेमोरी ("याद रखो") ----
    fun memory(): List<String> {
        val s = str("memory", "")
        return if (s.isEmpty()) emptyList() else s.split("\n")
    }

    @Synchronized
    fun addMemory(text: String) {
        val list = memory().toMutableList()
        list.add(text.replace("\n", " "))
        while (list.size > 500) list.removeAt(0)
        putStr("memory", list.joinToString("\n"))
    }

    fun clearMemory() = putStr("memory", "")
}
