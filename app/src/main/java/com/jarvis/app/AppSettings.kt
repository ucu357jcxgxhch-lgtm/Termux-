package com.jarvis.app

import android.content.Context

// सारी सेटिंग फ़ोन में सेव रहती हैं, ऐप दोबारा खोलने पर भी
object AppSettings {

    private const val FILE = "jarvis_settings"
    private const val MAX_HISTORY = 200

    private fun prefs(c: Context) = c.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun name(c: Context): String = prefs(c).getString("name", "Jarvis") ?: "Jarvis"
    fun setName(c: Context, v: String) { prefs(c).edit().putString("name", v).apply() }

    fun wakeWord(c: Context): String = prefs(c).getString("wake", "जार्विस") ?: "जार्विस"
    fun setWakeWord(c: Context, v: String) { prefs(c).edit().putString("wake", v).apply() }

    fun language(c: Context): String = prefs(c).getString("lang", "hi") ?: "hi"
    fun setLanguage(c: Context, v: String) { prefs(c).edit().putString("lang", v).apply() }

    fun theme(c: Context): String = prefs(c).getString("theme", "blue") ?: "blue"
    fun setTheme(c: Context, v: String) { prefs(c).edit().putString("theme", v).apply() }

    fun voice(c: Context): String = prefs(c).getString("voice", "") ?: ""
    fun setVoice(c: Context, v: String) { prefs(c).edit().putString("voice", v).apply() }

    fun volume(c: Context): Int = prefs(c).getInt("volume", 80)
    fun setVolume(c: Context, v: Int) { prefs(c).edit().putInt("volume", v).apply() }

    fun autoListen(c: Context): Boolean = prefs(c).getBoolean("auto", false)
    fun setAutoListen(c: Context, v: Boolean) { prefs(c).edit().putBoolean("auto", v).apply() }

    fun alwaysOn(c: Context): Boolean = prefs(c).getBoolean("always", true)
    fun setAlwaysOn(c: Context, v: Boolean) { prefs(c).edit().putBoolean("always", v).apply() }

    fun avatar(c: Context): String = prefs(c).getString("avatar", "orb") ?: "orb"
    fun setAvatar(c: Context, v: String) { prefs(c).edit().putString("avatar", v).apply() }

    fun groqKey(c: Context): String = prefs(c).getString("groq", "") ?: ""
    fun setGroqKey(c: Context, v: String) { prefs(c).edit().putString("groq", v).apply() }

    fun geminiKey(c: Context): String = prefs(c).getString("gemini", "") ?: ""
    fun setGeminiKey(c: Context, v: String) { prefs(c).edit().putString("gemini", v).apply() }

    fun history(c: Context): List<String> {
        val raw = prefs(c).getString("history", "") ?: ""
        return if (raw.isEmpty()) emptyList() else raw.split("\n")
    }

    fun addHistory(c: Context, line: String) {
        val all = (history(c) + line).takeLast(MAX_HISTORY)
        prefs(c).edit().putString("history", all.joinToString("\n")).apply()
    }

    fun clearHistory(c: Context) { prefs(c).edit().remove("history").apply() }

    // थीम के रंग: [बैकग्राउंड, मुख्य चमक, टेक्स्ट]
    fun colorsOf(theme: String): IntArray = when (theme) {
        "dark" -> intArrayOf(0xFF000000.toInt(), 0xFF9E9E9E.toInt(), 0xFFFFFFFF.toInt())
        "neon" -> intArrayOf(0xFF030303.toInt(), 0xFF39FF14.toInt(), 0xFFB6FF9A.toInt())
        else -> intArrayOf(0xFF03101F.toInt(), 0xFF2FA8FF.toInt(), 0xFFBFE6FF.toInt())
    }

    fun palette(c: Context): IntArray = colorsOf(theme(c))
}
