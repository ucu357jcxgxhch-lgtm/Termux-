package com.jarvis.app

import android.accessibilityservice.AccessibilityService
import android.app.ActivityManager
import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.provider.AlarmClock
import android.provider.MediaStore
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

// बहुत सारे छोटे कमांड एक जगह। हर Cmd: बोलने के शब्द + जो काम करे + जवाब का वाक्य।
// नया कमांड जोड़ना हो तो नीचे की सूची में एक लाइन बढ़ा दीजिए।
object ProCommands {

    private class Cmd(val words: List<String>, val run: (Context, String) -> String)

    // ---------- मददगार ----------
    private fun launch(ctx: Context, i: Intent, ok: String): String {
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return try {
            ctx.startActivity(i)
            ok
        } catch (e: Exception) {
            "यह इस फ़ोन में नहीं मिला"
        }
    }

    private fun setting(action: String, ok: String, vararg words: String) =
        Cmd(words.toList()) { c, _ -> launch(c, Intent(action), ok) }

    private fun category(cat: String, ok: String, vararg words: String) =
        Cmd(words.toList()) { c, _ ->
            launch(c, Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, cat), ok)
        }

    private fun intent(i: () -> Intent, ok: String, vararg words: String) =
        Cmd(words.toList()) { c, _ -> launch(c, i(), ok) }

    private fun reply(text: String, vararg words: String) =
        Cmd(words.toList()) { _, _ -> text }

    private fun anyOf(vararg lines: String, words: List<String>) =
        Cmd(words) { _, _ -> lines.random() }

    private fun global(action: Int, ok: String, vararg words: String) =
        Cmd(words.toList()) { _, _ ->
            val acc = JarvisAccess.instance
            if (acc == null) "पहले एक्सेसिबिलिटी चालू कीजिए"
            else if (acc.performGlobalAction(action)) ok
            else "यह नहीं हो पाया"
        }

    private fun audio(ctx: Context) = ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    private fun web(url: String, ok: String, ctx: Context): String =
        launch(ctx, Intent(Intent.ACTION_VIEW, Uri.parse(url)), ok)

    // बोला हुआ वाक्य norm हो चुका होता है, इसलिए हटाने वाले शब्द भी norm करके मिलाते हैं
    private fun rest(cmd: String, drop: List<String>) = stripWords(cmd, drop.map { norm(it) }).trim()

    private val fillers = listOf(
        "जार्विस", "jarvis", "मुझे", "मेरे", "लिए", "का", "की", "के", "को", "में", "पर", "पे",
        "है", "हैं", "दो", "करो", "कर", "बताओ", "बताइए", "दिखाओ", "खोजो", "खोज", "सर्च", "search", "ज़रा"
    )

    // ---------- सारे कमांड ----------
    private val all: List<Cmd> = listOf(

        // --- फ़ोन की सेटिंग वाली स्क्रीन (24) ---
        setting("android.settings.AIRPLANE_MODE_SETTINGS", "एयरप्लेन मोड की सेटिंग खोल दी", "एयरप्लेन मोड", "फ्लाइट मोड", "हवाई जहाज मोड"),
        setting("android.settings.LOCATION_SOURCE_SETTINGS", "लोकेशन की सेटिंग खोल दी", "लोकेशन सेटिंग", "जीपीएस चालू", "लोकेशन चालू करो"),
        setting("android.settings.NFC_SETTINGS", "एनएफसी की सेटिंग खोल दी", "एनएफसी", "nfc"),
        setting("android.settings.DISPLAY_SETTINGS", "डिस्प्ले की सेटिंग खोल दी", "डिस्प्ले सेटिंग", "स्क्रीन सेटिंग", "ब्राइटनेस", "चमक की सेटिंग"),
        setting("android.settings.SOUND_SETTINGS", "साउंड की सेटिंग खोल दी", "साउंड सेटिंग", "आवाज़ की सेटिंग", "रिंगटोन सेटिंग"),
        setting("android.settings.BATTERY_SAVER_SETTINGS", "बैटरी सेवर की सेटिंग खोल दी", "बैटरी सेवर", "बैटरी सेटिंग"),
        setting("android.settings.INTERNAL_STORAGE_SETTINGS", "स्टोरेज की सेटिंग खोल दी", "स्टोरेज सेटिंग", "मेमोरी सेटिंग"),
        setting("android.settings.APPLICATION_SETTINGS", "ऐप्स की सूची खोल दी", "ऐप सेटिंग", "ऐप्स की सूची", "सब ऐप दिखाओ"),
        setting("android.settings.ACCESSIBILITY_SETTINGS", "एक्सेसिबिलिटी की सेटिंग खोल दी", "एक्सेसिबिलिटी सेटिंग", "एक्सेसिबिलिटी खोलो"),
        setting("android.settings.APPLICATION_DEVELOPMENT_SETTINGS", "डेवलपर ऑप्शन खोल दिए", "डेवलपर ऑप्शन", "डेवलपर सेटिंग"),
        setting("android.settings.DATE_SETTINGS", "तारीख और समय की सेटिंग खोल दी", "तारीख की सेटिंग", "समय की सेटिंग", "डेट सेटिंग"),
        setting("android.settings.LOCALE_SETTINGS", "भाषा की सेटिंग खोल दी", "भाषा की सेटिंग", "भाषा बदलो"),
        setting("android.settings.INPUT_METHOD_SETTINGS", "कीबोर्ड की सेटिंग खोल दी", "कीबोर्ड सेटिंग"),
        setting("android.settings.PRIVACY_SETTINGS", "प्राइवेसी की सेटिंग खोल दी", "प्राइवेसी सेटिंग", "गोपनीयता सेटिंग"),
        setting("android.settings.SECURITY_SETTINGS", "सिक्योरिटी की सेटिंग खोल दी", "सिक्योरिटी सेटिंग", "सुरक्षा सेटिंग"),
        setting("android.settings.VPN_SETTINGS", "वीपीएन की सेटिंग खोल दी", "वीपीएन", "vpn"),
        setting("android.settings.CAST_SETTINGS", "कास्ट की सेटिंग खोल दी", "कास्ट सेटिंग", "स्क्रीन कास्ट"),
        setting("android.settings.DATA_USAGE_SETTINGS", "डेटा इस्तेमाल खोल दिया", "डेटा यूसेज", "डेटा कितना खर्च", "डेटा इस्तेमाल"),
        setting("android.settings.SYNC_SETTINGS", "सिंक की सेटिंग खोल दी", "सिंक सेटिंग"),
        setting("android.settings.MANAGE_DEFAULT_APPS_SETTINGS", "डिफ़ॉल्ट ऐप की सेटिंग खोल दी", "डिफ़ॉल्ट ऐप", "डिफॉल्ट ऐप"),
        setting("android.settings.ZEN_MODE_PRIORITY_SETTINGS", "डिस्टर्ब न करें की सेटिंग खोल दी", "डोंट डिस्टर्ब", "डिस्टर्ब मत करो", "डिस्टर्ब न करें"),
        setting("android.settings.DEVICE_INFO_SETTINGS", "फ़ोन की जानकारी खोल दी", "फ़ोन के बारे में", "फोन के बारे में", "फ़ोन की जानकारी"),
        setting("android.settings.DATA_ROAMING_SETTINGS", "मोबाइल नेटवर्क की सेटिंग खोल दी", "मोबाइल डेटा सेटिंग", "मोबाइल नेटवर्क", "सिम सेटिंग"),
        Cmd(listOf("हॉटस्पॉट", "हॉट स्पॉट", "hotspot")) { c, _ ->
            val i = Intent().setClassName("com.android.settings", "com.android.settings.TetherSettings")
            val r = launch(c, i, "हॉटस्पॉट की सेटिंग खोल दी")
            if (r == "यह इस फ़ोन में नहीं मिला") launch(c, Intent("android.settings.WIRELESS_SETTINGS"), "नेटवर्क की सेटिंग खोल दी") else r
        },
        Cmd(listOf("इस ऐप की जानकारी", "जार्विस की जानकारी", "जार्विस की अनुमति", "अनुमतियाँ दिखाओ")) { c, _ ->
            launch(c, Intent("android.settings.APPLICATION_DETAILS_SETTINGS", Uri.parse("package:" + c.packageName)), "जार्विस की अनुमतियाँ खोल दीं")
        },

        // --- ऐप खोलना (14) ---
        intent({ Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA) }, "कैमरा खोल दिया", "कैमरा खोलो", "कैमरा चालू करो", "कैमरा ऑन"),
        intent({ Intent(MediaStore.INTENT_ACTION_VIDEO_CAMERA) }, "वीडियो कैमरा खोल दिया", "वीडियो रिकॉर्ड करो", "वीडियो बनाओ", "वीडियो कैमरा"),
        category(Intent.CATEGORY_APP_GALLERY, "गैलरी खोल दी", "गैलरी खोलो", "गैलरी दिखाओ", "फोटो देखो", "फ़ोटो देखो"),
        category(Intent.CATEGORY_APP_CONTACTS, "संपर्क खोल दिए", "कॉन्टैक्ट खोलो", "संपर्क खोलो", "कांटेक्ट खोलो"),
        category(Intent.CATEGORY_APP_MESSAGING, "मैसेज ऐप खोल दिया", "मैसेज खोलो", "संदेश खोलो", "एसएमएस खोलो"),
        category(Intent.CATEGORY_APP_CALCULATOR, "कैलकुलेटर खोल दिया", "कैलकुलेटर खोलो", "कैल्कुलेटर खोलो"),
        category(Intent.CATEGORY_APP_CALENDAR, "कैलेंडर खोल दिया", "कैलेंडर खोलो", "कैलेंडर दिखाओ"),
        category(Intent.CATEGORY_APP_BROWSER, "ब्राउज़र खोल दिया", "ब्राउज़र खोलो", "ब्राउजर खोलो"),
        category(Intent.CATEGORY_APP_EMAIL, "ईमेल ऐप खोल दिया", "ईमेल खोलो", "मेल खोलो"),
        category(Intent.CATEGORY_APP_MUSIC, "म्यूज़िक ऐप खोल दिया", "म्यूज़िक ऐप खोलो", "म्यूजिक ऐप खोलो", "गाने वाला ऐप"),
        category(Intent.CATEGORY_APP_MAPS, "मैप्स खोल दिया", "मैप्स खोलो", "नक्शा खोलो"),
        intent({ Intent("android.intent.action.VIEW_DOWNLOADS") }, "डाउनलोड खोल दिए", "डाउनलोड खोलो", "डाउनलोड दिखाओ"),
        intent({ Intent(AlarmClock.ACTION_SHOW_ALARMS) }, "घड़ी और अलार्म खोल दिए", "घड़ी खोलो", "अलार्म दिखाओ", "सब अलार्म"),
        intent({ Intent(Intent.ACTION_DIAL) }, "डायलर खोल दिया", "डायलर खोलो", "नंबर डायल करना है", "कीपैड खोलो"),

        // --- फ़ोन के बारे में बताना (13) ---
        Cmd(listOf("बैटरी कितनी", "बैटरी कितना", "बैटरी कितने", "चार्जिंग कितनी", "बैटरी बताओ")) { c, _ ->
            val bm = c.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
            val pct = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
            val st = c.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
                ?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
            val chg = st == BatteryManager.BATTERY_STATUS_CHARGING || st == BatteryManager.BATTERY_STATUS_FULL
            "बैटरी $pct प्रतिशत है" + if (chg) ", और चार्ज हो रही है" else ""
        },
        Cmd(listOf("स्टोरेज कितना", "जगह कितनी बची", "मेमोरी कितनी बची", "स्टोरेज बचा")) { _, _ ->
            val st = StatFs(Environment.getDataDirectory().path)
            val free = st.availableBytes / 1_000_000_000.0
            val tot = st.totalBytes / 1_000_000_000.0
            "%.1f जीबी खाली है, कुल %.0f जीबी में से".format(Locale.US, free, tot)
        },
        Cmd(listOf("रैम कितनी", "रैम खाली", "रैम बची")) { c, _ ->
            val am = c.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
            val mi = ActivityManager.MemoryInfo()
            am.getMemoryInfo(mi)
            "रैम %.1f जीबी खाली है, कुल %.1f जीबी".format(Locale.US, mi.availMem / 1e9, mi.totalMem / 1e9)
        },
        Cmd(listOf("फ़ोन का मॉडल", "फोन का मॉडल", "कौन सा फ़ोन है", "कौन सा फोन है")) { _, _ ->
            "यह " + Build.MANUFACTURER + " का " + Build.MODEL + " है"
        },
        Cmd(listOf("एंड्रॉयड वर्ज़न", "एंड्रॉइड वर्जन", "एंड्रॉयड कौन सा", "एंड्रॉइड कौन सा")) { _, _ ->
            "एंड्रॉयड " + Build.VERSION.RELEASE + " है"
        },
        Cmd(listOf("सिक्योरिटी पैच", "सुरक्षा पैच")) { _, _ ->
            "सिक्योरिटी पैच " + Build.VERSION.SECURITY_PATCH + " का है"
        },
        Cmd(listOf("इंटरनेट चालू है", "नेट चल रहा", "इंटरनेट चल रहा", "नेट है क्या")) { c, _ ->
            try {
                val cm = c.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
                val cap = cm.getNetworkCapabilities(cm.activeNetwork)
                when {
                    cap == null -> "इंटरनेट बंद है"
                    cap.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "वाईफ़ाई से इंटरनेट चल रहा है"
                    cap.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "मोबाइल डेटा से इंटरनेट चल रहा है"
                    else -> "इंटरनेट चल रहा है"
                }
            } catch (e: Exception) {
                "इंटरनेट की जाँच नहीं हो पाई"
            }
        },
        Cmd(listOf("अगला अलार्म", "अलार्म कब है", "अलार्म कितने बजे")) { c, _ ->
            val am = c.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val next = am.nextAlarmClock
            if (next == null) "कोई अलार्म लगा नहीं है"
            else "अगला अलार्म " + SimpleDateFormat("HH बजकर mm मिनट पर", Locale.US).format(Date(next.triggerTime))
        },
        Cmd(listOf("आवाज़ कितनी है", "वॉल्यूम कितना है", "आवाज कितनी है")) { c, _ ->
            val a = audio(c)
            val v = a.getStreamVolume(AudioManager.STREAM_MUSIC)
            val m = a.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
            "आवाज़ $m में से $v है"
        },
        Cmd(listOf("टाइम ज़ोन", "टाइम जोन", "कौन सा समय क्षेत्र")) { _, _ ->
            "टाइम ज़ोन " + TimeZone.getDefault().id + " है"
        },
        Cmd(listOf("फ़ोन की भाषा", "फोन की भाषा", "कौन सी भाषा है")) { _, _ ->
            "फ़ोन की भाषा " + Locale.getDefault().displayLanguage + " है"
        },
        Cmd(listOf("फ़ोन का नाम", "फोन का नाम क्या")) { c, _ ->
            val n = android.provider.Settings.Global.getString(c.contentResolver, "device_name") ?: Build.MODEL
            "फ़ोन का नाम $n है"
        },
        Cmd(listOf("स्क्रीन की चमक कितनी", "ब्राइटनेस कितनी")) { c, _ ->
            val b = android.provider.Settings.System.getInt(c.contentResolver, android.provider.Settings.System.SCREEN_BRIGHTNESS, -1)
            if (b < 0) "चमक का पता नहीं चला" else "चमक " + (b * 100 / 255) + " प्रतिशत है"
        },

        // --- स्क्रीन के बटन (7), एक्सेसिबिलिटी चाहिए ---
        global(AccessibilityService.GLOBAL_ACTION_BACK, "पीछे आ गया", "पीछे जाओ", "वापस जाओ", "बैक करो"),
        global(AccessibilityService.GLOBAL_ACTION_HOME, "होम पर आ गया", "होम पर जाओ", "होम स्क्रीन पर आओ"),
        global(AccessibilityService.GLOBAL_ACTION_RECENTS, "हाल के ऐप खोल दिए", "हाल के ऐप", "रीसेंट ऐप", "सब ऐप दिखाओ ज़रा"),
        global(AccessibilityService.GLOBAL_ACTION_NOTIFICATIONS, "नोटिफिकेशन खोल दिए", "नोटिफिकेशन खोलो", "सूचनाएँ खोलो", "नोटिफिकेशन दिखाओ"),
        global(AccessibilityService.GLOBAL_ACTION_QUICK_SETTINGS, "क्विक सेटिंग खोल दी", "क्विक सेटिंग", "ऊपर का पैनल खोलो"),
        global(AccessibilityService.GLOBAL_ACTION_POWER_DIALOG, "पावर मेन्यू खोल दिया", "पावर मेन्यू", "पावर बटन दबाओ", "बंद करने का मेन्यू"),
        Cmd(listOf("स्क्रीन लॉक करो", "फ़ोन लॉक करो", "फोन लॉक करो", "स्क्रीन बंद करो")) { _, _ ->
            val acc = JarvisAccess.instance
            if (acc == null) "पहले एक्सेसिबिलिटी चालू कीजिए"
            else if (Build.VERSION.SDK_INT >= 28 && acc.performGlobalAction(AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN)) "स्क्रीन लॉक कर दी"
            else "लॉक नहीं हो पाई"
        },

        // --- आवाज़ (6) ---
        Cmd(listOf("म्यूट करो", "आवाज़ बंद करो", "आवाज बंद करो", "चुप हो जाओ फ़ोन")) { c, _ ->
            audio(c).adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_MUTE, AudioManager.FLAG_SHOW_UI)
            "आवाज़ म्यूट कर दी"
        },
        Cmd(listOf("अनम्यूट करो", "आवाज़ चालू करो", "आवाज चालू करो")) { c, _ ->
            audio(c).adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_UNMUTE, AudioManager.FLAG_SHOW_UI)
            "आवाज़ चालू कर दी"
        },
        Cmd(listOf("आवाज़ फुल", "आवाज़ पूरी", "आवाज पूरी", "वॉल्यूम फुल", "वॉल्यूम मैक्स")) { c, _ ->
            val a = audio(c)
            a.setStreamVolume(AudioManager.STREAM_MUSIC, a.getStreamMaxVolume(AudioManager.STREAM_MUSIC), AudioManager.FLAG_SHOW_UI)
            "आवाज़ पूरी कर दी"
        },
        Cmd(listOf("आवाज़ आधी", "आवाज आधी", "वॉल्यूम आधा")) { c, _ ->
            val a = audio(c)
            a.setStreamVolume(AudioManager.STREAM_MUSIC, a.getStreamMaxVolume(AudioManager.STREAM_MUSIC) / 2, AudioManager.FLAG_SHOW_UI)
            "आवाज़ आधी कर दी"
        },
        Cmd(listOf("वाइब्रेशन मोड", "वाइब्रेट मोड", "कंपन मोड")) { c, _ ->
            try {
                audio(c).ringerMode = AudioManager.RINGER_MODE_VIBRATE
                "फ़ोन वाइब्रेशन पर कर दिया"
            } catch (e: Exception) {
                "वाइब्रेशन मोड नहीं लगा, अनुमति देखिए"
            }
        },
        Cmd(listOf("घंटी चालू", "रिंगर चालू", "रिंग मोड", "नॉर्मल मोड")) { c, _ ->
            try {
                audio(c).ringerMode = AudioManager.RINGER_MODE_NORMAL
                "घंटी चालू कर दी"
            } catch (e: Exception) {
                "घंटी चालू नहीं हो पाई"
            }
        },

        // --- खोजना और रास्ता (10) ---
        Cmd(listOf("रास्ता बताओ", "रास्ता दिखाओ", "का रास्ता", "नेविगेट करो", "नेविगेशन")) { c, cmd ->
            val place = rest(cmd, fillers + listOf("रास्ता", "नेविगेट", "नेविगेशन", "जाना", "तक", "चलो"))
            if (place.isBlank()) "कहाँ का रास्ता बताऊँ?"
            else launch(c, Intent(Intent.ACTION_VIEW, Uri.parse("google.navigation:q=" + Uri.encode(place))), "$place का रास्ता खोल दिया")
        },
        Cmd(listOf("नक्शे में", "मैप में", "गूगल मैप पर", "आस पास")) { c, cmd ->
            val place = rest(cmd, fillers + listOf("नक्शे", "मैप", "गूगल", "आस", "पास", "आसपास", "ढूँढो", "ढूंढो"))
            if (place.isBlank()) "क्या ढूँढूँ?"
            else launch(c, Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=" + Uri.encode(place))), "$place नक्शे पर दिखा रहा हूँ")
        },
        Cmd(listOf("विकिपीडिया")) { c, cmd ->
            val q = rest(cmd, fillers + listOf("विकिपीडिया"))
            if (q.isBlank()) "क्या खोजूँ?" else web("https://hi.wikipedia.org/w/index.php?search=" + Uri.encode(q), "$q विकिपीडिया पर खोल दिया", c)
        },
        Cmd(listOf("अनुवाद", "ट्रांसलेट", "अंग्रेज़ी में बोलो", "अंग्रेजी में बताओ")) { c, cmd ->
            val q = rest(cmd, fillers + listOf("अनुवाद", "ट्रांसलेट", "अंग्रेज़ी", "अंग्रेजी", "बोलो"))
            if (q.isBlank()) "क्या अनुवाद करूँ?" else web("https://translate.google.com/?sl=auto&tl=en&text=" + Uri.encode(q), "अनुवाद खोल दिया", c)
        },
        Cmd(listOf("अमेज़न पर", "अमेजन पर", "अमेज़न में")) { c, cmd ->
            val q = rest(cmd, fillers + listOf("अमेज़न", "अमेजन"))
            if (q.isBlank()) "अमेज़न पर क्या खोजूँ?" else web("https://www.amazon.in/s?k=" + Uri.encode(q), "$q अमेज़न पर खोज रहा हूँ", c)
        },
        Cmd(listOf("फ्लिपकार्ट पर खोज", "फ्लिपकार्ट में खोज", "फ्लिपकार्ट पर दिखाओ")) { c, cmd ->
            val q = rest(cmd, fillers + listOf("फ्लिपकार्ट"))
            if (q.isBlank()) "फ्लिपकार्ट पर क्या खोजूँ?" else web("https://www.flipkart.com/search?q=" + Uri.encode(q), "$q फ्लिपकार्ट पर खोज रहा हूँ", c)
        },
        Cmd(listOf("मौसम कैसा", "आज का मौसम", "मौसम बताओ", "बारिश होगी")) { c, cmd ->
            val place = rest(cmd, fillers + listOf("मौसम", "कैसा", "आज", "बारिश", "होगी", "यहाँ", "यहां"))
            web("https://www.google.com/search?q=" + Uri.encode("मौसम $place"), "मौसम खोल दिया", c)
        },
        Cmd(listOf("क्रिकेट स्कोर", "मैच का स्कोर", "स्कोर बताओ")) { c, _ ->
            web("https://www.google.com/search?q=" + Uri.encode("cricket score"), "क्रिकेट स्कोर खोल दिया", c)
        },
        Cmd(listOf("समाचार सुनाओ", "न्यूज़ दिखाओ", "आज की खबर", "ताज़ा खबर", "न्यूज खोलो")) { c, _ ->
            web("https://news.google.com/?hl=hi&gl=IN&ceid=IN:hi", "आज की ख़बरें खोल दीं", c)
        },
        Cmd(listOf("सोने का भाव", "चाँदी का भाव", "चांदी का भाव")) { c, cmd ->
            val q = if (cmd.contains("सोने")) "gold rate today India" else "silver rate today India"
            web("https://www.google.com/search?q=" + Uri.encode(q), "भाव खोल दिया", c)
        },

        // --- नंबर डायल (1) ---
        Cmd(listOf("नंबर डायल करो", "डायल करो")) { c, cmd ->
            val digits = cmd.filter { it.isDigit() }
            if (digits.length < 3) "पूरा नंबर बोलिए"
            else launch(c, Intent(Intent.ACTION_DIAL, Uri.parse("tel:$digits")), "$digits डायल पर लगा दिया, हरा बटन आप दबाइए")
        },

        // --- बातचीत और मनोरंजन (14) ---
        reply("मैं जार्विस हूँ, आपका अपना असिस्टेंट। आप बोलिए, मैं करता हूँ", "तुम कौन हो", "अपना परिचय दो", "आप कौन हो"),
        reply("आपका स्वागत है मालिक", "धन्यवाद", "शुक्रिया", "थैंक यू"),
        reply("शुभ प्रभात मालिक, आज का दिन शानदार हो", "शुभ प्रभात", "गुड मॉर्निंग", "सुप्रभात"),
        reply("शुभ रात्रि मालिक, अच्छे से सोइए", "शुभ रात्रि", "गुड नाइट"),
        reply("मैं बिल्कुल ठीक हूँ, आप बताइए", "कैसे हो", "क्या हाल है", "कैसा है"),
        reply("आप तो कमाल हैं मालिक, आज भी सबसे आगे", "मेरी तारीफ़ करो", "तारीफ करो"),
        reply("मैं सुन रहा हूँ मालिक। मन भारी हो तो किसी अपने से बात कर लीजिए, और ज़रूरत हो तो चौदह चार चार सोलह पर बात हो सकती है", "मैं उदास हूँ", "मन ठीक नहीं", "मन उदास है", "अकेला लग रहा"),
        anyOf(
            "टीचर ने पूछा, सबसे तेज़ चीज़ क्या है? बच्चे ने कहा, छुट्टी की घंटी।",
            "मरीज़ ने डॉक्टर से कहा, भूलने की बीमारी है। डॉक्टर बोले, कब से? मरीज़ बोला, क्या कब से?",
            "दोस्त बोला, तुम्हारा मोबाइल बहुत धीमा है। मैंने कहा, इसे आराम से चलने की आदत है।",
            "अलार्म ने कहा, उठ जाओ। मैंने कहा, पाँच मिनट और।",
            "वाईफ़ाई का पासवर्ड पूछा तो बोले, पहले पूरा घर घूमकर आओ।",
            "एक दोस्त बोला, मैं कल से जल्दी उठूँगा। अगली सुबह नौ बजे फ़ोन आया, अभी निकला।",
            words = listOf("जोक सुनाओ", "चुटकुला", "कोई मज़ाक", "हँसाओ")
        ),
        anyOf(
            "कोशिश करने वालों की कभी हार नहीं होती।",
            "आज का छोटा कदम कल की बड़ी मंज़िल है।",
            "जो डर के आगे चल पड़ा, जीत उसी की हुई।",
            "मेहनत का फल देर से सही, पर मीठा ज़रूर मिलता है।",
            "गिरकर उठना ही असली जीत है।",
            "आपने जो ठान लिया, वह आप कर सकते हैं।",
            words = listOf("प्रेरणा दो", "मोटिवेशन", "हिम्मत दो", "कोई अच्छी बात")
        ),
        Cmd(listOf("सिक्का उछालो", "टॉस करो")) { _, _ -> if ((0..1).random() == 0) "चित आया" else "पट आया" },
        Cmd(listOf("पासा फेंको", "डाइस रोल")) { _, _ -> "पासे पर " + (1..6).random() + " आया" },
        Cmd(listOf("कोई नंबर बताओ", "रैंडम नंबर", "कोई संख्या बताओ")) { _, _ -> "नंबर " + (1..100).random() + " है" },
        Cmd(listOf("आज कौन सी तारीख", "आज की तारीख क्या")) { _, _ ->
            SimpleDateFormat("d MMMM yyyy", Locale("hi", "IN")).format(Date())
        },
        Cmd(listOf("साल कौन सा चल रहा", "कौन सा साल है")) { _, _ ->
            "यह साल " + SimpleDateFormat("yyyy", Locale.US).format(Date()) + " है"
        }
    )

    // कोई कमांड मिला तो बोलकर true लौटाता है
    fun handle(ctx: Context, s: JarvisService, cmd: String): Boolean {
        for (c in all) {
            if (has(cmd, *c.words.toTypedArray())) {
                val r = try {
                    c.run(ctx, cmd)
                } catch (e: Exception) {
                    "यह काम नहीं हो पाया"
                }
                s.say(r, true)
                return true
            }
        }
        return false
    }

    // कुल कितने कमांड हैं
    fun count(): Int = all.size
}
