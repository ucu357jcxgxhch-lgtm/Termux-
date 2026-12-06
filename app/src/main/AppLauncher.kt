package com.jarvis.app

import android.content.Context
import android.content.Intent

// नाम बोलकर कोई भी ऐप खोलना: पहले जाने-पहचाने हिंदी नाम, फिर फ़ोन में लगे ऐप के नाम से मिलान
object AppLauncher {

    private val aliases: List<Pair<String, String>> = listOf(
        "प्ले स्टोर" to "com.android.vending",
        "प्लेस्टोर" to "com.android.vending",
        "play store" to "com.android.vending",
        "फेसबुक" to "com.facebook.katana",
        "facebook" to "com.facebook.katana",
        "व्हाट्सएप" to "com.whatsapp",
        "व्हाट्सऐप" to "com.whatsapp",
        "वाट्सएप" to "com.whatsapp",
        "whatsapp" to "com.whatsapp",
        "टेलीग्राम" to "org.telegram.messenger",
        "क्रोम" to "com.android.chrome",
        "जीमेल" to "com.google.android.gm",
        "गूगल मैप" to "com.google.android.apps.maps",
        "मैप्स" to "com.google.android.apps.maps",
        "फोटोज" to "com.google.android.apps.photos",
        "यूट्यूब म्यूजिक" to "com.google.android.apps.youtube.music",
        "ट्विटर" to "com.twitter.android",
        "स्नैपचैट" to "com.snapchat.android",
        "फोन पे" to "com.phonepe.app",
        "गूगल पे" to "com.google.android.apps.nbu.paisa.user"
    )

    private val alts: Map<String, List<String>> = mapOf(
        "com.facebook.katana" to listOf("com.facebook.lite"),
        "com.whatsapp" to listOf("com.whatsapp.w4b"),
        "com.twitter.android" to listOf("com.twitter.android.lite")
    )

    // खुल गया तो true
    fun open(ctx: Context, spoken: String): Boolean {
        val name = norm(spoken)
        if (name.isBlank()) return false

        // 1. जाने-पहचाने नाम
        for ((key, pkg) in aliases) {
            if (name.contains(norm(key))) {
                if (MediaControl.openApp(ctx, pkg)) return true
                // Lite/दूसरा संस्करण लगा हो तो वह खोलो
                for (alt in alts[pkg].orEmpty()) if (MediaControl.openApp(ctx, alt)) return true
                if (pkg == "com.android.vending") {
                    return MediaControl.openUrl(ctx, "https://play.google.com/store")
                }
            }
        }

        // 2. फ़ोन की सेटिंग
        if (name == "सेटिंग" || name == "सेटिंग्स" || name == "settings") {
            return try {
                val i = Intent(android.provider.Settings.ACTION_SETTINGS)
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                ctx.startActivity(i)
                true
            } catch (e: Exception) {
                false
            }
        }

        // 3. फ़ोन में लगे ऐप के नाम से मिलान
        try {
            val pm = ctx.packageManager
            val main = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            for (ri in pm.queryIntentActivities(main, 0)) {
                val label = norm(ri.loadLabel(pm).toString())
                if (label.length < 3) continue
                val hit = label == name || name.contains(label) || (name.length >= 3 && label.contains(name))
                if (hit && MediaControl.openApp(ctx, ri.activityInfo.packageName)) return true
            }
        } catch (e: Exception) {
        }
        return false
    }
}
