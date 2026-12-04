package com.jarvis.app

import android.content.Context
import org.json.JSONObject
import java.io.File

// वेब से आने वाले नए कमांड-नियम (docs/rules.json)। फ़ाइल बदलो, ऐप में अपने आप पहुँचे।
object RemoteRules {

    class Rule(
        val any: List<String>,
        val all: List<String>,
        val say: String,
        val act: String,
        val arg: String
    )

    private var rules: List<Rule> = emptyList()
    private var stamp = -1L

    private fun read(ctx: Context): Pair<String, Long> {
        val f = File(File(ctx.filesDir, "web"), "rules.json")
        return try {
            if (f.exists()) Pair(f.readText(), f.lastModified())
            else Pair(ctx.assets.open("rules.json").bufferedReader().use { it.readText() }, 0L)
        } catch (e: Exception) {
            Pair("", 0L)
        }
    }

    private fun load(ctx: Context) {
        val (text, st) = read(ctx)
        if (st == stamp && rules.isNotEmpty()) return
        stamp = st
        val out = ArrayList<Rule>()
        try {
            val arr = JSONObject(text).optJSONArray("rules")
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    out.add(
                        Rule(
                            list(o, "any"), list(o, "all"),
                            o.optString("say", ""), o.optString("act", "none"), o.optString("arg", "")
                        )
                    )
                }
            }
        } catch (e: Exception) {
            JarvisBus.lastError = "rules.json पढ़ नहीं पाया"
        }
        rules = out
    }

    private fun list(o: JSONObject, k: String): List<String> {
        val a = o.optJSONArray(k) ?: return emptyList()
        return List(a.length()) { a.optString(it) }
    }

    fun match(ctx: Context, cmd: String): Rule? {
        load(ctx)
        return rules.firstOrNull { r ->
            (r.any.isNotEmpty() || r.all.isNotEmpty()) &&
                (r.any.isEmpty() || r.any.any { has(cmd, it) }) &&
                r.all.all { has(cmd, it) }
        }
    }
}
