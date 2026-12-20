package com.jarvis.app

import android.accessibilityservice.AccessibilityService
import android.app.ActivityManager
import android.app.AlarmManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.location.LocationManager
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.media.RingtoneManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.net.wifi.WifiManager
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.os.StatFs
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.provider.AlarmClock
import android.provider.MediaStore
import java.io.File
import java.text.Normalizer
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import org.json.JSONArray

package com.jarvis.app


// ===== मूल फ़ाइल: Commands.kt =====
// कमांड समझने के छोटे helper (बोलना या खोलना यहाँ नहीं होता, सिर्फ़ जवाब बनता है)

private val youtubeFiller = listOf(
    "गाना", "गाने", "चलाओ", "चला", "बजाओ", "लगाओ", "सुनाओ", "सुना",
    "youtube", "यूट्यूब", "पर", "पे", "play", "song", "on", "खोलो",
    "खोजो", "खोज", "सर्च", "search", "वीडियो", "के",
    "open", "jarvis", "जार्विस", "जारविस", "करो", "दो"
)

private val googleFiller = listOf(
    "google", "गूगल", "पर", "पे", "में", "खोजो", "खोज", "सर्च",
    "search", "करो", "कर", "for", "खोलो", "open", "jarvis", "जार्विस", "जारविस"
)

// यहाँ अपनी शायरी डालिए, हर एक नए "..." में
val shayariList = listOf(
    "तेरी मेहनत की चमक एक दिन आसमान छू जाएगी,\nआज की छोटी कोशिश कल बड़ी पहचान बन जाएगी।",
    "रास्ते मुश्किल हों तो हौसला कम मत करना,\nमंज़िल दूर हो तो भी चलना बंद मत करना।",
    "ख़ामोशी से मेहनत कर, शोर सफलता मचाएगी,\nतेरी लगन की रोशनी हर अँधेरा मिटाएगी।",
    "हर सुबह नया सपना, हर शाम नया हिसाब,\nखुद पर यक़ीन रख, बदल जाएगा हर ख़्वाब।",
    "दिल साफ़ रखो तो चेहरे पर नूर रहता है,\nसच्चे इंसान का अपना अलग सुरूर रहता है।",
    "वक़्त बदलता है, हालात भी बदल जाते हैं,\nजो डटे रहते हैं, उनके दिन भी सँवर जाते हैं।",
    "मुस्कान बाँटोगे तो खुशियाँ लौटकर आएँगी,\nप्यार से कही बातें दिल में जगह बनाएँगी।",
    "ना हार से डर, ना जीत का घमंड कर,\nअपने कर्म पर भरोसा रख और आगे बढ़।",
    "चाँद दूर सही, पर उसकी रोशनी पास है,\nउम्मीद ज़िंदा हो तो हर मुश्किल आसान है।",
    "कुछ सपने नींद से नहीं, मेहनत से पूरे होते हैं,\nजो खुद पर भरोसा रखते हैं, वही मशहूर होते हैं।",
    "दोस्ती वो नहीं जो हर पल साथ दिखाए,\nदोस्ती वो है जो मुश्किल में हाथ बढ़ाए।",
    "रिश्ते शब्दों से नहीं, एहसास से निभते हैं,\nसच्चे अपने दूर रहकर भी दिल में रहते हैं।",
    "माँ की दुआओं का कोई जवाब नहीं,\nउसके प्यार से बड़ा दुनिया में ख़िताब नहीं।",
    "पिता की मेहनत अक्सर ख़ामोश रहती है,\nउनकी हर चिंता में परिवार की आस रहती है।",
    "गाँव की मिट्टी में अपनापन बसा होता है,\nहर पगडंडी पर बचपन हँसता हुआ होता है।",
    "खेतों की हरियाली, हवा का प्यारा गीत,\nगाँव की सुबह लगे जैसे धरती की प्रीत।",
    "बारिश की बूँदों में यादें मुस्कुराती हैं,\nसूनी राहों पर भी खुशबुएँ छा जाती हैं।",
    "रात चाहे कितनी भी गहरी क्यों न हो,\nसुबह की किरण को आने से कौन रोक सका है।",
    "दिल की बात कहने में देर कैसी,\nसच्चे एहसासों को फिर फ़िक्र कैसी।",
    "तेरी हँसी से दिन रोशन हो जाता है,\nसूना सा मौसम भी सावन हो जाता है।",
    "नाराज़गी में भी अपनापन छुपा रहता है,\nसच्चे रिश्ते में थोड़ा मान भी रहता है।",
    "वफ़ा की राह में दिखावा नहीं चलता,\nसच्चा दिल कभी सौदा नहीं करता।",
    "किस्मत से ज़्यादा मेहनत पर भरोसा रख,\nहर नए दिन को एक नई शुरुआत रख।",
    "गिरकर उठना ही असली कमाल है,\nहौसला रखने वालों का ऊँचा ख़याल है।",
    "छोटी सी जीत को भी दिल से मनाना,\nखुद की क़द्र करना कभी मत भुलाना।",
    "सपनों को पंख दे, डर को पीछे छोड़,\nआज से बेहतर कल की तरफ़ कदम मोड़।",
    "अपनी पहचान अपने काम से बनाना,\nभीड़ में रहकर भी अलग नज़र आना।",
    "जो बीत गया उसे जाने देना सीख,\nआने वाले कल के लिए मुस्कुराना सीख।",
    "किताबों से दोस्ती, सवालों से प्यार,\nसीखते रहने वालों का खुलता संसार।",
    "ज्ञान की रोशनी बाँटने से बढ़ती है,\nअच्छी बात दिलों में जगह करती है।",
    "सच्चाई की राह कभी आसान नहीं होती,\nपर उसकी मंज़िल कभी वीरान नहीं होती।",
    "अच्छे कर्मों की खुशबू दूर तक जाती है,\nइंसान की पहचान उसके काम से आती है।",
    "अपने दिल में उम्मीद का दीप जलाए रखना,\nमुश्किल घड़ी में भी खुद को संभाले रखना।",
    "हर ठोकर ने चलना सिखाया है मुझे,\nहर मुश्किल ने और मज़बूत बनाया है मुझे।",
    "जो आज पसीना बहाता है,\nकल वही सफलता का गीत गाता है।",
    "बातों से नहीं, अपने काम से चमको,\nदूसरों को नहीं, खुद को हर रोज़ बेहतर बनाओ।",
    "सादगी में भी एक शान होती है,\nसच्चे दिल की अलग पहचान होती है।",
    "नफ़रत से किसी का भला नहीं होता,\nप्यार से बड़ा कोई सिलसिला नहीं होता।",
    "खुश रहना भी एक हुनर है,\nहर हाल में मुस्कुराना सुंदर सफ़र है।",
    "दो पल की ज़िंदगी में प्यार बाँटते चलो,\nजहाँ अँधेरा मिले वहाँ दीप जलाते चलो।",
    "मंज़िल मिले न मिले, सफ़र यादगार रखना,\nहर दिन अपने भीतर एक नया सितारा रखना।"
)

// बोले हुए शब्द एक जैसे करो: छोटे अक्षर, नुक़्ता और चंद्रबिंदु हटाओ, चिह्न हटाओ
// (ताकि "ज़िप" और "जिप", "कहाँ" और "कहां" एक ही गिने जाएँ)
fun norm(t: String): String {
    var s = Normalizer.normalize(t.lowercase(Locale.ROOT), Normalizer.Form.NFD)
    s = s.replace("़", "").replace("ँ", "ं")
    s = Normalizer.normalize(s, Normalizer.Form.NFC)
    s = s.replace(Regex("[।,.?!\"'“”‘’:;()]"), " ")
    return s.replace(Regex("\\s+"), " ").trim()
}

fun hasAny(text: String, vararg words: String): Boolean {
    return words.any { text.contains(it) }
}

// text पहले से norm() हो चुका होना चाहिए; शब्द यहीं norm होते हैं
fun has(text: String, vararg words: String): Boolean {
    return words.any { text.contains(norm(it)) }
}

fun stripWords(text: String, words: List<String>): String {
    return text.split(" ")
        .filter { it.isNotBlank() && it !in words }
        .joinToString(" ")
}

fun timeText(): String {
    return SimpleDateFormat("h:mm a", Locale.US).format(Date())
}

fun dateText(): String {
    return SimpleDateFormat("d MMMM yyyy, EEEE", Locale("hi", "IN")).format(Date())
}

// लौटाता है: (बोलने वाली लाइन, खोलने वाला link)
fun youtubeTarget(cmd: String): Pair<String, String> {
    val query = stripWords(cmd, youtubeFiller)
    return if (query.isBlank()) {
        Pair("यूट्यूब खोल रहा हूँ", "https://www.youtube.com")
    } else {
        Pair(
            "$query यूट्यूब पर खोज रहा हूँ",
            "https://www.youtube.com/results?search_query=" + Uri.encode(query)
        )
    }
}

fun googleTarget(cmd: String): Pair<String, String> {
    val query = stripWords(cmd, googleFiller)
    val wantsSearch = hasAny(cmd, "खोज", "सर्च", "search")

    return if (wantsSearch && query.isNotBlank()) {
        Pair(
            "$query गूगल पर खोज रहा हूँ",
            "https://www.google.com/search?q=" + Uri.encode(query)
        )
    } else {
        Pair("गूगल खोल रहा हूँ", "https://www.google.com")
    }
}

// बोले हुए फ़ोल्डर के नाम को Termux के लिए सुरक्षित अंग्रेज़ी नाम बनाओ
// (सिर्फ़ a-z, 0-9, _ - . रहते हैं; देवनागरी को मोटे तौर पर अंग्रेज़ी अक्षरों में बदलते हैं)
fun folderName(spoken: String): String {
    val sb = StringBuilder()
    for (ch in spoken.trim().lowercase(Locale.ROOT)) {
        val mapped = when (ch) {
            in 'a'..'z', in '0'..'9', '_', '-' -> ch.toString()
            ' ' -> "_"
            'अ' -> "a"; 'आ' -> "a"; 'इ' -> "i"; 'ई' -> "i"; 'उ' -> "u"; 'ऊ' -> "u"
            'ए' -> "e"; 'ऐ' -> "ai"; 'ओ' -> "o"; 'औ' -> "au"
            'ा' -> "a"; 'ि' -> "i"; 'ी' -> "i"; 'ु' -> "u"; 'ू' -> "u"
            'े' -> "e"; 'ै' -> "ai"; 'ो' -> "o"; 'ौ' -> "au"
            'क' -> "k"; 'ख' -> "kh"; 'ग' -> "g"; 'घ' -> "gh"; 'च' -> "ch"; 'छ' -> "chh"
            'ज' -> "j"; 'झ' -> "jh"; 'ट' -> "t"; 'ठ' -> "th"; 'ड' -> "d"; 'ढ' -> "dh"
            'ण' -> "n"; 'त' -> "t"; 'थ' -> "th"; 'द' -> "d"; 'ध' -> "dh"; 'न' -> "n"
            'प' -> "p"; 'फ' -> "f"; 'ब' -> "b"; 'भ' -> "bh"; 'म' -> "m"
            'य' -> "y"; 'र' -> "r"; 'ल' -> "l"; 'व' -> "v"; 'श' -> "sh"; 'ष' -> "sh"
            'स' -> "s"; 'ह' -> "h"
            else -> ""
        }
        sb.append(mapped)
    }
    return sb.toString().trim('_', '.', '-').take(40)
}

// ===== मूल फ़ाइल: Features.kt =====
// कमांड वाले छोटे फ़ीचर। हर फ़ंक्शन एक जवाब (बोलने वाला वाक्य) लौटाता है।
object Features {

    // बोले गए वाक्य से पहला नंबर निकालो: "5 बजे" या "पाँच बजे"
    fun number(cmd: String): Int? {
        Regex("\\d+").find(cmd)?.value?.toIntOrNull()?.let { return it }
        val words = listOf(
            "एक" to 1, "दो" to 2, "तीन" to 3, "चार" to 4, "पांच" to 5, "पाँच" to 5,
            "छह" to 6, "छः" to 6, "सात" to 7, "आठ" to 8, "नौ" to 9, "दस" to 10,
            "ग्यारह" to 11, "बारह" to 12
        )
        val parts = cmd.split(" ")
        for ((w, n) in words) if (parts.contains(w)) return n
        return null
    }

    fun volume(ctx: Context, up: Boolean): String {
        val am = ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        am.adjustStreamVolume(
            AudioManager.STREAM_MUSIC,
            if (up) AudioManager.ADJUST_RAISE else AudioManager.ADJUST_LOWER,
            AudioManager.FLAG_SHOW_UI
        )
        return if (up) "आवाज़ बढ़ा दी" else "आवाज़ कम कर दी"
    }

    fun alarm(ctx: Context, hour: Int, minute: Int): String {
        val i = Intent(AlarmClock.ACTION_SET_ALARM)
            .putExtra(AlarmClock.EXTRA_HOUR, hour)
            .putExtra(AlarmClock.EXTRA_MINUTES, minute)
            .putExtra(AlarmClock.EXTRA_SKIP_UI, true)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return try {
            ctx.startActivity(i)
            "$hour बजकर ${"%02d".format(minute)} मिनट का अलार्म लगा दिया"
        } catch (e: Exception) {
            "फ़ोन में अलार्म ऐप नहीं मिला"
        }
    }

    fun timer(ctx: Context, minutes: Int): String {
        val i = Intent(AlarmClock.ACTION_SET_TIMER)
            .putExtra(AlarmClock.EXTRA_LENGTH, minutes * 60)
            .putExtra(AlarmClock.EXTRA_SKIP_UI, true)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return try {
            ctx.startActivity(i)
            "$minutes मिनट का टाइमर लगा दिया"
        } catch (e: Exception) {
            "फ़ोन में टाइमर ऐप नहीं मिला"
        }
    }

    // नोट फ़ोन के अंदर की फ़ाइल में जुड़ता है
    fun note(ctx: Context, text: String): String {
        if (text.isBlank()) return "क्या नोट करूँ?"
        val stamp = SimpleDateFormat("dd-MM HH:mm", Locale.US).format(Date())
        File(ctx.filesDir, "notes.txt").appendText("$stamp  $text\n")
        return "नोट सेव हो गया"
    }

    // स्क्रीनशॉट: एक्सेसिबिलिटी चालू होनी चाहिए (Android 9 या नया)
    fun screenshot(): String {
        val acc = JarvisAccess.instance ?: return "पहले एक्सेसिबिलिटी चालू कीजिए"
        if (Build.VERSION.SDK_INT < 28) return "यह फ़ोन स्क्रीनशॉट का रास्ता नहीं देता"
        return if (acc.performGlobalAction(AccessibilityService.GLOBAL_ACTION_TAKE_SCREENSHOT))
            "स्क्रीनशॉट ले लिया"
        else "स्क्रीनशॉट नहीं हो पाया"
    }

    // गैलरी की सबसे नई फ़ोटो
    fun latestPhoto(ctx: Context): Uri? {
        return try {
            ctx.contentResolver.query(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                arrayOf(MediaStore.Images.Media._ID),
                null, null,
                MediaStore.Images.Media.DATE_ADDED + " DESC"
            )?.use { c ->
                if (c.moveToFirst()) Uri.withAppendedPath(
                    MediaStore.Images.Media.EXTERNAL_CONTENT_URI, c.getLong(0).toString()
                ) else null
            }
        } catch (e: Exception) {
            null
        }
    }

    // फ़ोटो को किसी ऐप के शेयर में भेजो। पोस्ट का आखिरी बटन आप खुद दबाएँगे।
    fun sharePhoto(ctx: Context, pkg: String, label: String): String {
        val uri = latestPhoto(ctx) ?: return "कोई फ़ोटो नहीं मिली, गैलरी की अनुमति देखिए"
        val i = Intent(Intent.ACTION_SEND)
            .setType("image/*")
            .putExtra(Intent.EXTRA_STREAM, uri)
            .setPackage(pkg)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        return try {
            ctx.startActivity(i)
            "$label में फ़ोटो खोल दी, आखिरी बटन आप दबाइए"
        } catch (e: Exception) {
            "$label ऐप नहीं मिला"
        }
    }
}

// ===== मूल फ़ाइल: ProCommands.kt =====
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

// ===== मूल फ़ाइल: ProCommands2.kt =====
// दूसरा बैच: 55 और कमांड। जोड़ना हो तो नीचे की सूची में एक लाइन बढ़ाइए।
object ProCommands2 {

    private class Cmd(val words: List<String>, val run: (Context, String) -> String)

    private fun launch(ctx: Context, i: Intent, ok: String): String {
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return try {
            ctx.startActivity(i)
            ok
        } catch (e: Exception) {
            "यह इस फ़ोन में नहीं मिला"
        }
    }

    private fun rest(cmd: String, drop: List<String>) = stripWords(cmd, (fillers + drop).map { norm(it) }).trim()

    private val fillers = listOf(
        "जार्विस", "jarvis", "मुझे", "मेरे", "लिए", "का", "की", "के", "को", "में", "पर", "पे", "है", "हैं",
        "दो", "करो", "कर", "बताओ", "बताइए", "दिखाओ", "खोजो", "खोज", "सर्च", "search", "ज़रा"
    )

    private fun panel(action: String, ok: String, vararg words: String) =
        Cmd(words.toList()) { c, _ -> launch(c, Intent(action), ok) }

    // सवाल वाली खोज: बाकी बचे शब्दों से गूगल का पता बनता है
    private fun ask(build: (String) -> String, blank: String, ok: String, drop: List<String>, vararg words: String) =
        Cmd(words.toList()) { c, cmd ->
            val q = rest(cmd, drop)
            if (q.isBlank()) blank
            else launch(c, Intent(Intent.ACTION_VIEW, Uri.parse(build(Uri.encode(q)))), ok)
        }

    private fun fixed(url: String, ok: String, vararg words: String) =
        Cmd(words.toList()) { c, _ -> launch(c, Intent(Intent.ACTION_VIEW, Uri.parse(url)), ok) }

    // नज़दीकी जगह: नक्शे पर आस-पास की खोज
    private fun nearby(query: String, ok: String, vararg words: String) =
        Cmd(words.toList()) { c, _ ->
            launch(c, Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=" + Uri.encode(query))), ok)
        }

    private fun hindiDate(cal: Calendar, pattern: String): String =
        SimpleDateFormat(pattern, Locale("hi", "IN")).format(cal.time)

    private fun batteryIntent(c: Context): Intent? =
        c.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))

    private val all: List<Cmd> = listOf(

        // --- जानकारी (16) ---
        Cmd(listOf("कितनी देर से चालू", "कब से चालू है", "अपटाइम")) { _, _ ->
            val m = SystemClock.elapsedRealtime() / 60000
            "फ़ोन " + (m / 60) + " घंटे " + (m % 60) + " मिनट से चालू है"
        },
        Cmd(listOf("आज कौन सा दिन", "आज कौन सा वार", "आज का दिन क्या")) { _, _ ->
            "आज " + hindiDate(Calendar.getInstance(), "EEEE") + " है"
        },
        Cmd(listOf("कौन सा महीना", "यह कौन सा महीना")) { _, _ ->
            "यह " + hindiDate(Calendar.getInstance(), "MMMM") + " का महीना है"
        },
        Cmd(listOf("कल कौन सा दिन", "कल की तारीख")) { _, _ ->
            val cal = Calendar.getInstance(); cal.add(Calendar.DAY_OF_MONTH, 1)
            "कल " + hindiDate(cal, "EEEE, d MMMM") + " है"
        },
        Cmd(listOf("परसों कौन सा दिन", "परसों की तारीख")) { _, _ ->
            val cal = Calendar.getInstance(); cal.add(Calendar.DAY_OF_MONTH, 2)
            "परसों " + hindiDate(cal, "EEEE, d MMMM") + " है"
        },
        Cmd(listOf("नए साल में कितने दिन", "नया साल कब आएगा", "नए साल में कितना समय")) { _, _ ->
            val today = LocalDate.now()
            val ny = LocalDate.of(today.year + 1, 1, 1)
            "नए साल में " + ChronoUnit.DAYS.between(today, ny) + " दिन बाकी हैं"
        },
        Cmd(listOf("दिन है या रात", "रात है या दिन")) { _, _ ->
            val h = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
            if (h in 6..17) "अभी दिन है" else "अभी रात है"
        },
        Cmd(listOf("बैटरी का तापमान", "फ़ोन गरम है", "बैटरी गरम", "फोन गरम है")) { c, _ ->
            val t = (batteryIntent(c)?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, -1) ?: -1) / 10.0
            if (t < 0) "तापमान का पता नहीं चला"
            else "बैटरी का तापमान %.1f डिग्री है".format(Locale.US, t) + if (t >= 40) ", थोड़ा गरम है, फ़ोन को आराम दीजिए" else ""
        },
        Cmd(listOf("बैटरी की सेहत", "बैटरी ठीक है")) { c, _ ->
            when (batteryIntent(c)?.getIntExtra(BatteryManager.EXTRA_HEALTH, -1)) {
                BatteryManager.BATTERY_HEALTH_GOOD -> "बैटरी की सेहत अच्छी है"
                BatteryManager.BATTERY_HEALTH_OVERHEAT -> "बैटरी ज़्यादा गरम है"
                BatteryManager.BATTERY_HEALTH_DEAD -> "बैटरी खराब हो चुकी है"
                BatteryManager.BATTERY_HEALTH_COLD -> "बैटरी बहुत ठंडी है"
                else -> "बैटरी की सेहत का पता नहीं चला"
            }
        },
        Cmd(listOf("चार्जर लगा है", "चार्जिंग पर है")) { c, _ ->
            val p = batteryIntent(c)?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0
            if (p != 0) "हाँ, चार्जर लगा है" else "नहीं, चार्जर नहीं लगा"
        },
        Cmd(listOf("हेडफ़ोन लगा है", "इयरफोन लगा है", "हेडफोन लगा है")) { c, _ ->
            val am = c.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            val types = listOf(
                AudioDeviceInfo.TYPE_WIRED_HEADPHONES, AudioDeviceInfo.TYPE_WIRED_HEADSET,
                AudioDeviceInfo.TYPE_BLUETOOTH_A2DP, AudioDeviceInfo.TYPE_USB_HEADSET
            )
            val on = am.getDevices(AudioManager.GET_DEVICES_OUTPUTS).any { it.type in types }
            if (on) "हाँ, हेडफ़ोन जुड़ा है" else "नहीं, हेडफ़ोन नहीं जुड़ा"
        },
        Cmd(listOf("वाईफ़ाई चालू है", "वाईफाई चालू है क्या")) { c, _ ->
            val w = c.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
            if (w.isWifiEnabled) "हाँ, वाईफ़ाई चालू है" else "नहीं, वाईफ़ाई बंद है"
        },
        Cmd(listOf("जीपीएस चालू है", "लोकेशन चालू है क्या")) { c, _ ->
            val l = c.getSystemService(Context.LOCATION_SERVICE) as LocationManager
            if (l.isProviderEnabled(LocationManager.GPS_PROVIDER)) "हाँ, जीपीएस चालू है" else "नहीं, जीपीएस बंद है"
        },
        Cmd(listOf("स्क्रीन का साइज़", "रेज़ोल्यूशन कितना", "स्क्रीन रेज़ोल्यूशन")) { c, _ ->
            val d = c.resources.displayMetrics
            "स्क्रीन " + d.widthPixels + " गुणा " + d.heightPixels + " पिक्सल की है"
        },
        Cmd(listOf("प्रोसेसर कितने कोर", "सीपीयू कितने कोर", "कितने कोर")) { _, _ ->
            "प्रोसेसर में " + Runtime.getRuntime().availableProcessors() + " कोर हैं"
        },
        Cmd(listOf("प्रोसेसर कौन सा", "चिपसेट कौन सा", "हार्डवेयर कौन सा")) { _, _ ->
            "हार्डवेयर " + Build.HARDWARE + ", बोर्ड " + Build.BOARD + " है"
        },

        // --- काम (17) ---
        Cmd(listOf("वाइब्रेट करो", "फ़ोन हिलाओ", "कंपन करो")) { c, _ ->
            val v = c.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            v.vibrate(VibrationEffect.createOneShot(600, VibrationEffect.DEFAULT_AMPLITUDE))
            "फ़ोन हिला दिया"
        },
        Cmd(listOf("क्लिपबोर्ड में कॉपी", "कॉपी करो")) { c, cmd ->
            val t = rest(cmd, listOf("क्लिपबोर्ड", "कॉपी", "यह", "ये"))
            if (t.isBlank()) "क्या कॉपी करूँ?"
            else {
                val cm = c.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(ClipData.newPlainText("jarvis", t))
                "कॉपी कर लिया"
            }
        },
        Cmd(listOf("क्लिपबोर्ड में क्या है", "क्लिपबोर्ड पढ़ो")) { c, _ ->
            val cm = c.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            val t = cm.primaryClip?.getItemAt(0)?.text?.toString()
            if (t.isNullOrBlank()) "क्लिपबोर्ड खाली है, या फ़ोन ने पढ़ने नहीं दिया" else "क्लिपबोर्ड में लिखा है: $t"
        },
        Cmd(listOf("टाइमर दिखाओ", "सब टाइमर")) { c, _ ->
            launch(c, Intent(AlarmClock.ACTION_SHOW_TIMERS), "टाइमर दिखा दिए")
        },
        Cmd(listOf("अलार्म बंद करो", "अलार्म रद्द करो")) { c, _ ->
            val i = Intent(AlarmClock.ACTION_DISMISS_ALARM)
                .putExtra(AlarmClock.EXTRA_ALARM_SEARCH_MODE, AlarmClock.ALARM_SEARCH_MODE_NEXT)
            launch(c, i, "अगला अलार्म बंद कर दिया")
        },
        Cmd(listOf("स्नूज़ करो", "अलार्म स्नूज़", "थोड़ी देर और सोने दो")) { c, _ ->
            launch(c, Intent(AlarmClock.ACTION_SNOOZE_ALARM), "अलार्म को थोड़ी देर टाल दिया")
        },
        Cmd(listOf("नोट पढ़ो", "आखिरी नोट", "मेरे नोट सुनाओ")) { c, _ ->
            val f = File(c.filesDir, "notes.txt")
            if (!f.exists() || f.readText().isBlank()) "कोई नोट सेव नहीं है"
            else "आखिरी नोट: " + f.readLines().filter { it.isNotBlank() }.takeLast(3).joinToString(". ")
        },
        Cmd(listOf("सारे नोट मिटाओ", "नोट साफ़ करो", "सब नोट हटाओ")) { c, _ ->
            File(c.filesDir, "notes.txt").delete()
            "सारे नोट मिटा दिए"
        },
        Cmd(listOf("शेयर करो", "यह लिखकर भेजो")) { c, cmd ->
            val t = rest(cmd, listOf("शेयर", "लिखकर", "भेजो", "यह", "ये"))
            if (t.isBlank()) "क्या शेयर करूँ?"
            else {
                val i = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, t)
                launch(c, Intent.createChooser(i, "भेजें"), "शेयर खोल दिया")
            }
        },
        Cmd(listOf("ईमेल भेजो", "मेल भेजो", "ईमेल लिखो")) { c, cmd ->
            val t = rest(cmd, listOf("ईमेल", "मेल", "भेजो", "लिखो"))
            val i = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:")).putExtra(Intent.EXTRA_TEXT, t)
            launch(c, i, "ईमेल लिखने की जगह खोल दी, भेजने का बटन आप दबाइए")
        },
        Cmd(listOf("एसएमएस भेजो", "संदेश भेजो", "टेक्स्ट भेजो")) { c, cmd ->
            val digits = cmd.filter { it.isDigit() }
            val body = if (cmd.contains("संदेश", true) && cmd.indexOf("संदेश") < cmd.length - 6)
                cmd.substringAfterLast("संदेश").trim()
            else if (cmd.contains("मैसेज")) cmd.substringAfterLast("मैसेज").trim() else ""
            if (digits.length < 3) "किस नंबर पर भेजूँ? पूरा नंबर बोलिए"
            else {
                val i = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$digits")).putExtra("sms_body", body)
                launch(c, i, "$digits पर संदेश खोल दिया, भेजने का बटन आप दबाइए")
            }
        },
        Cmd(listOf("कॉल लॉग", "कॉल हिस्ट्री", "पिछले कॉल दिखाओ")) { c, _ ->
            launch(c, Intent(Intent.ACTION_VIEW).setType("vnd.android.cursor.dir/calls"), "कॉल की सूची खोल दी")
        },
        Cmd(listOf("वॉइस रिकॉर्डर", "आवाज़ रिकॉर्ड करो")) { c, _ ->
            launch(c, Intent("android.provider.MediaStore.RECORD_SOUND"), "रिकॉर्डर खोल दिया")
        },
        panel("android.settings.panel.action.INTERNET_CONNECTIVITY", "इंटरनेट का पैनल खोल दिया", "इंटरनेट पैनल"),
        panel("android.settings.panel.action.VOLUME", "आवाज़ का पैनल खोल दिया", "वॉल्यूम पैनल", "आवाज़ का पैनल"),
        Cmd(listOf("फ़ोन कहाँ है", "फ़ोन बजाओ", "फोन बजाओ")) { c, _ ->
            val r = RingtoneManager.getRingtone(c, RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE))
            r.play()
            Handler(Looper.getMainLooper()).postDelayed({ r.stop() }, 4000)
            "फ़ोन बजा रहा हूँ"
        },

        // --- इंटरनेट पर खोज (13) ---
        ask({ "https://www.google.com/search?q=$it%20meaning%20in%20hindi" }, "किस शब्द का मतलब?", "मतलब खोल दिया",
            listOf("शब्द", "मतलब", "क्या"), "शब्द का मतलब", "का मतलब क्या", "मतलब बताओ"),
        ask({ "https://www.google.com/search?q=train%20running%20status%20$it" }, "कौन सी ट्रेन?", "ट्रेन की स्थिति खोल दी",
            listOf("ट्रेन", "स्टेटस", "कहाँ", "पहुँची", "नंबर"), "ट्रेन का स्टेटस", "ट्रेन कहाँ पहुँची", "ट्रेन स्टेटस"),
        fixed("https://www.google.com/search?q=petrol%20diesel%20price%20today%20India", "पेट्रोल डीज़ल का भाव खोल दिया", "पेट्रोल का भाव", "डीज़ल का भाव", "पेट्रोल कितने का"),
        fixed("https://www.google.com/search?q=dollar%20to%20rupee", "डॉलर का भाव खोल दिया", "डॉलर का भाव", "डॉलर कितने का", "डॉलर कितने रुपये"),
        fixed("https://www.google.com/search?q=sensex%20nifty%20today", "सेंसेक्स और निफ्टी खोल दिए", "सेंसेक्स", "निफ्टी", "शेयर बाज़ार"),
        fixed("https://www.google.com/search?q=aaj%20ka%20rashifal", "आज का राशिफल खोल दिया", "आज का राशिफल", "राशिफल"),
        fixed("https://www.google.com/search?q=aaj%20ka%20panchang", "आज का पंचांग खोल दिया", "आज का पंचांग", "आज की तिथि"),
        fixed("https://www.google.com/search?q=namaz%20time%20today", "नमाज़ का समय खोल दिया", "नमाज़ का समय", "नमाज का वक्त"),
        ask({ "https://www.google.com/search?q=$it%20recipe%20in%20hindi" }, "कौन सी रेसिपी?", "रेसिपी खोल दी",
            listOf("रेसिपी", "कैसे", "बनाते", "बनाएँ"), "रेसिपी बताओ", "कैसे बनाते हैं", "की रेसिपी"),
        ask({ "https://www.google.com/search?tbm=isch&q=$it" }, "किसकी तस्वीरें खोजूँ?", "तस्वीरें खोल दीं",
            listOf("इमेज", "तस्वीरें", "तस्वीर", "फोटो", "इंटरनेट"), "इमेज में खोजो", "तस्वीरें खोजो", "इंटरनेट पर फोटो"),
        ask({ "https://translate.google.com/?sl=auto&tl=hi&text=$it" }, "क्या हिंदी में बदलूँ?", "हिंदी अनुवाद खोल दिया",
            listOf("हिंदी", "अनुवाद", "ट्रांसलेट"), "हिंदी में अनुवाद", "हिंदी में ट्रांसलेट"),
        fixed("https://www.google.com/search?q=today%20weather", "आज का मौसम खोल दिया", "आज का तापमान", "कितनी गर्मी है", "कितनी ठंड है"),
        fixed("https://www.google.com/search?q=gold%20silver%20price", "सोना चाँदी का भाव खोल दिया", "सोना चाँदी भाव"),

        // --- आस-पास की जगह (10) ---
        nearby("hospital", "आस-पास के अस्पताल दिखा रहा हूँ", "नज़दीकी अस्पताल", "पास का अस्पताल", "आस पास अस्पताल"),
        nearby("petrol pump", "आस-पास के पेट्रोल पंप दिखा रहा हूँ", "नज़दीकी पेट्रोल पंप", "पास का पेट्रोल पंप"),
        nearby("ATM", "आस-पास के एटीएम दिखा रहा हूँ", "नज़दीकी एटीएम", "पास का एटीएम"),
        nearby("hotel", "आस-पास के होटल दिखा रहा हूँ", "नज़दीकी होटल", "पास का होटल"),
        nearby("restaurant", "आस-पास के रेस्टोरेंट दिखा रहा हूँ", "नज़दीकी रेस्टोरेंट", "पास का रेस्टोरेंट", "पास में खाना"),
        nearby("pharmacy", "आस-पास की दवा की दुकान दिखा रहा हूँ", "नज़दीकी दवाखाना", "नज़दीकी मेडिकल", "पास की दवा की दुकान"),
        nearby("police station", "आस-पास के थाने दिखा रहा हूँ", "नज़दीकी पुलिस स्टेशन", "पास का थाना"),
        nearby("bank", "आस-पास के बैंक दिखा रहा हूँ", "नज़दीकी बैंक", "पास का बैंक"),
        nearby("parking", "आस-पास की पार्किंग दिखा रहा हूँ", "नज़दीकी पार्किंग", "पास में पार्किंग"),
        nearby("temple", "आस-पास के मंदिर दिखा रहा हूँ", "नज़दीकी मंदिर", "पास का मंदिर")
    )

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

    fun count(): Int = all.size
}

// ===== मूल फ़ाइल: ProCommands3.kt =====
// तीसरा बैच: 100 और कमांड (बातचीत, जानकारी, सेटिंग, साइट, खोज, हेल्पलाइन)।
// जोड़ना हो तो नीचे की सूची में एक लाइन बढ़ाइए।
object ProCommands3 {

    private class Cmd(val words: List<String>, val run: (Context, String) -> String)

    private fun launch(ctx: Context, i: Intent, ok: String): String {
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return try {
            ctx.startActivity(i)
            ok
        } catch (e: Exception) {
            "यह इस फ़ोन में नहीं मिला"
        }
    }

    private val fillers = listOf(
        "जार्विस", "jarvis", "मुझे", "मेरे", "लिए", "का", "की", "के", "को", "में", "पर", "पे", "है", "हैं",
        "दो", "करो", "कर", "बताओ", "बताइए", "दिखाओ", "खोजो", "खोज", "सर्च", "search", "ज़रा", "सुनाओ"
    )

    private fun rest(cmd: String, drop: List<String>) = stripWords(cmd, (fillers + drop).map { norm(it) }).trim()

    private fun reply(text: String, vararg words: String) = Cmd(words.toList()) { _, _ -> text }

    private fun anyOf(vararg lines: String, words: List<String>) = Cmd(words) { _, _ -> lines.random() }

    private fun st(action: String, ok: String, vararg words: String) =
        Cmd(words.toList()) { c, _ -> launch(c, Intent(action), ok) }

    private fun site(url: String, ok: String, vararg words: String) =
        Cmd(words.toList()) { c, _ -> launch(c, Intent(Intent.ACTION_VIEW, Uri.parse(url)), ok) }

    private fun dial(num: String, ok: String, vararg words: String) =
        Cmd(words.toList()) { c, _ -> launch(c, Intent(Intent.ACTION_DIAL, Uri.parse("tel:$num")), ok) }

    private fun ask(prefix: String, blank: String, ok: String, drop: List<String>, vararg words: String) =
        Cmd(words.toList()) { c, cmd ->
            val q = rest(cmd, drop)
            if (q.isBlank()) blank
            else launch(c, Intent(Intent.ACTION_VIEW, Uri.parse(prefix + Uri.encode(q))), ok)
        }

    private fun info(words: List<String>, f: (Context) -> String) = Cmd(words) { c, _ -> f(c) }

    private val days = listOf("रविवार", "सोमवार", "मंगलवार", "बुधवार", "गुरुवार", "शुक्रवार", "शनिवार")
    private val months = listOf("जनवरी", "फ़रवरी", "मार्च", "अप्रैल", "मई", "जून", "जुलाई", "अगस्त", "सितंबर", "अक्टूबर", "नवंबर", "दिसंबर")

    private fun dateText(c: Calendar) =
        days[c.get(Calendar.DAY_OF_WEEK) - 1] + ", " + c.get(Calendar.DAY_OF_MONTH) + " " + months[c.get(Calendar.MONTH)] + " " + c.get(Calendar.YEAR)

    private fun shifted(n: Int): Calendar = Calendar.getInstance().also { it.add(Calendar.DAY_OF_YEAR, n) }

    private val all: List<Cmd> = listOf(

        // --- बातचीत (30) ---
        anyOf("हेलो मालिक, बोलिए क्या सेवा करूँ", "हाय! कैसे हैं आप?", "हेलो हेलो, मैं तैयार हूँ", words = listOf("हाय", "हेलो", "हैलो", "हेल्लो", "hello")),
        anyOf("नमस्ते मालिक, आपका दिन शुभ हो", "राम राम मालिक, कहिए", "प्रणाम मालिक, हुक्म कीजिए", words = listOf("नमस्ते", "नमस्कार", "प्रणाम", "राम राम", "सलाम")),
        anyOf("मैं बिल्कुल बढ़िया हूँ मालिक, आप कैसे हैं?", "एकदम ठीक, आपकी आवाज़ सुनकर और अच्छा लगा", "मस्त हूँ मालिक, आप बताइए", words = listOf("कैसे हो आप", "आप कैसे", "कैसे हैं आप", "कैसी हो", "कैसे हो", "क्या हाल")),
        reply("मैं एकदम ठीक हूँ मालिक, आप ठीक हैं ना?", "ठीक हो", "ठीक हैं आप", "सब ठीक", "सब बढ़िया", "तबियत कैसी"),
        reply("आपके हुक्म का इंतज़ार कर रहा था मालिक", "क्या कर रहे हो", "क्या कर रही हो", "क्या चल रहा", "क्या कर रहा है"),
        reply("मैं बिजली पीता हूँ मालिक, आप खाना खा लीजिए", "खाना खाया", "खाना खा लिया", "भूख लगी", "खाना खाओगे"),
        reply("शुभ संध्या मालिक, चाय पी लीजिए", "शुभ संध्या", "गुड इवनिंग"),
        reply("शुभ दोपहर मालिक, पानी पीते रहिए", "शुभ दोपहर", "गुड आफ्टरनून"),
        reply("ठीक है मालिक, मीठे सपने। मैं जागता रहूँगा", "सोने जा रहा", "नींद आ रही", "सो जाऊँ", "सोने जा रही"),
        anyOf("चलिए कोई गाना चलाते हैं, बस कहिए यूट्यूब पर गाना चलाओ", "ताली बजाइए और एक गिलास पानी पी लीजिए, मन हल्का होगा", "मुझसे कोई चुटकुला सुन लीजिए, कहिए चुटकुला सुनाओ", words = listOf("बोर हो रहा", "बोर हो गया", "बोरियत", "मन नहीं लग रहा")),
        anyOf(
            "एक राजा था जिसे रोज़ नया हुनर सीखना पसंद था। एक दिन उसने चींटी से सीखा कि बार-बार गिरकर भी चढ़ते रहना ही जीत है।",
            "एक गाँव में एक लड़का रोज़ दीया जलाता था। लोग हँसते थे, पर एक रात पूरा गाँव उसी की रोशनी से घर लौटा।",
            "एक बार एक पेड़ ने कहा, मैं झुकता हूँ पर टूटता नहीं। आँधी चली, और वही पेड़ खड़ा रहा।",
            words = listOf("कहानी सुनाओ", "कहानी सुना", "कोई कहानी", "स्टोरी सुनाओ")
        ),
        anyOf(
            "बताओ वह क्या है जो जितना बाँटो उतना बढ़ता है? जवाब है, ख़ुशी।",
            "बताओ वह क्या है जो चलता है पर पैर नहीं, बहता है पर पानी नहीं? जवाब है, समय।",
            "बताओ ऐसी कौन सी चीज़ है जो जितनी सुखाओ उतनी गीली होती है? जवाब है, तौलिया।",
            words = listOf("पहेली", "पहेली पूछो", "कोई पहेली")
        ),
        Cmd(listOf("शायरी सुनाओ", "कोई शायरी", "शेर सुनाओ", "शायरी बोलो")) { _, _ ->
            val pool = Agents.list.flatMap { it.lines }
            if (pool.isEmpty()) "अभी कोई शायरी नहीं है" else pool.random()
        },
        anyOf(
            "जो आज की मेहनत से डर गया, वो कल की जीत से दूर रह गया।",
            "रुकना हार नहीं है, रुककर सोचना भी रास्ते का हिस्सा है।",
            "छोटा कदम भी चलता रहे तो बड़ी दूरी तय कर लेता है।",
            "अपने आप पर भरोसा रखिए, आधी जंग वहीं जीत ली जाती है।",
            words = listOf("सुविचार", "अनमोल वचन", "प्रेरणा दो", "प्रेरणा दे", "कोई अच्छी बात")
        ),
        Cmd(listOf("सिक्का उछालो", "सिक्का उछाल", "टॉस करो", "टॉस")) { _, _ -> if ((0..1).random() == 0) "चित" else "पट" },
        Cmd(listOf("पासा फेंको", "पासा फेंक", "डाइस", "लूडो का पासा")) { _, _ -> "पासे पर " + (1..6).random() + " आया" },
        Cmd(listOf("कोई नंबर बोलो", "रैंडम नंबर", "कोई संख्या बोलो", "नंबर चुनो")) { _, _ -> "मेरा चुना हुआ नंबर है " + (1..100).random() },
        anyOf("हाँ, बिल्कुल करिए", "नहीं, अभी रुक जाइए", "मेरा मन कहता है हाँ", "एक बार और सोच लीजिए", words = listOf("हाँ या ना", "फैसला करो", "क्या करूँ बताओ", "हां या ना")),
        reply("मैं नया-नया हूँ, पर रोज़ कुछ नया सीखता हूँ", "तुम्हारी उम्र", "तुम कितने साल के", "तुम्हारी उमर"),
        reply("मुझे आपने और आपकी मेहनत ने बनाया है मालिक", "तुम्हें किसने बनाया", "तुम्हें किसने बनाया है", "किसने बनाया तुम्हें", "तुम्हारा मालिक कौन"),
        reply("मेरा नाम जार्विस है, और मेरे साथ चार और साथी हैं", "तुम्हारा नाम", "आपका नाम क्या", "तेरा नाम"),
        reply("मैं ऐप खोल सकता हूँ, कॉल लगा सकता हूँ, गाने चला सकता हूँ, अलार्म लगा सकता हूँ और बहुत कुछ। बस बोलिए", "तुम क्या कर सकते", "आप क्या कर सकते", "तुम्हारी ख़ूबियाँ", "क्या क्या कर लेते"),
        anyOf("मैं भी आपको बहुत मानता हूँ मालिक", "आपका प्यार सर आँखों पर, मैं हमेशा साथ हूँ", words = listOf("आई लव यू", "आई लव यु", "लव यू", "मैं तुमसे प्यार")),
        anyOf("लाला ला, गुनगुनाने का मन है, पर अच्छा गाना यूट्यूब पर चलवा देता हूँ", "सा रे गा मा पा, बस इतना ही आता है। गाना चलवाऊँ?", words = listOf("गाना गाओ", "कोई गाना गा", "गा के सुनाओ")),
        reply("मशीन नहीं थकती मालिक, बस आपका हुक्म चाहिए", "तुम थक गए", "थक गए क्या", "थक गया क्या"),
        reply("कोई बात नहीं मालिक, ग़लती किसी से भी हो सकती है", "माफ़ करना", "माफ करना", "सॉरी", "गलती हो गई"),
        anyOf("शुक्रिया मालिक, आपकी तारीफ़ ही मेरी कमाई है", "आप खुश तो मैं खुश", words = listOf("शाबाश", "बहुत बढ़िया", "वाह", "कमाल कर दिया", "बहुत अच्छे")),
        reply("ठीक है मालिक, चुप हो गया", "चुप हो जाओ", "चुप रहो", "शांत रहो", "चुप हो जा"),
        anyOf("अलविदा मालिक, जल्दी मिलेंगे", "फिर मिलेंगे, अपना ख़याल रखिएगा", words = listOf("अलविदा", "बाय बाय", "टाटा", "फिर मिलेंगे", "गुड बाय")),
        reply("जन्मदिन की ढेर सारी बधाई मालिक, ख़ूब ख़ुश रहिए और आगे बढ़ते रहिए", "जन्मदिन मुबारक", "हैप्पी बर्थडे", "मेरा जन्मदिन", "बर्थडे है"),
        reply("आपको और आपके परिवार को त्योहार की ढेर सारी शुभकामनाएँ", "त्योहार की बधाई", "दिवाली की बधाई", "होली की बधाई", "ईद मुबारक", "हैप्पी दिवाली", "हैप्पी होली"),
        reply("मैं यहीं हूँ मालिक, कभी भी बुला लीजिए", "तुम कहाँ हो", "कहाँ हो तुम", "सुन रहे हो", "सुन रहे हो क्या"),

        // --- जानकारी (24) ---
        info(listOf("कौन सा साल", "कौन सा साल चल रहा", "अभी कौन सा साल", "साल कौन सा")) { _ -> "अभी " + Calendar.getInstance().get(Calendar.YEAR) + " चल रहा है" },
        info(listOf("कौन सा हफ़्ता", "कौन सा सप्ताह", "सप्ताह नंबर", "हफ्ता नंबर")) { _ -> "यह साल का " + Calendar.getInstance().get(Calendar.WEEK_OF_YEAR) + " वाँ हफ़्ता है" },
        info(listOf("लीप ईयर", "लीप साल", "लीप वर्ष")) { _ ->
            val y = Calendar.getInstance().get(Calendar.YEAR)
            val leap = (y % 4 == 0 && y % 100 != 0) || y % 400 == 0
            if (leap) "$y लीप वर्ष है" else "$y लीप वर्ष नहीं है"
        },
        info(listOf("कल की तारीख", "कल कौन सा दिन", "कल कौन सी तारीख")) { _ -> "कल " + dateText(shifted(1)) + " है" },
        info(listOf("परसों की तारीख", "परसों कौन सा दिन")) { _ -> "परसों " + dateText(shifted(2)) + " है" },
        info(listOf("बीते कल की तारीख", "कल क्या तारीख थी", "कल कौन सा दिन था", "कल क्या दिन था")) { _ -> "कल " + dateText(shifted(-1)) + " था" },
        info(listOf("साल में कितने दिन बचे", "साल ख़त्म होने में", "साल खत्म होने में")) { _ ->
            val c = Calendar.getInstance()
            "इस साल में अभी " + (c.getActualMaximum(Calendar.DAY_OF_YEAR) - c.get(Calendar.DAY_OF_YEAR)) + " दिन बचे हैं"
        },
        info(listOf("महीने में कितने दिन बचे", "महीना ख़त्म होने में", "महीना खत्म होने में")) { _ ->
            val c = Calendar.getInstance()
            "इस महीने में अभी " + (c.getActualMaximum(Calendar.DAY_OF_MONTH) - c.get(Calendar.DAY_OF_MONTH)) + " दिन बचे हैं"
        },
        info(listOf("स्टोरेज कितना खाली", "जगह कितनी बची", "फ़ोन में जगह", "मेमोरी कितनी खाली")) { _ ->
            val s = android.os.StatFs(android.os.Environment.getDataDirectory().path)
            val free = s.availableBytes / (1024L * 1024L * 1024L)
            val total = s.totalBytes / (1024L * 1024L * 1024L)
            "$total जीबी में से $free जीबी खाली है"
        },
        info(listOf("रैम कितनी", "रैम कितनी खाली", "रैम खाली")) { c ->
            val am = c.getSystemService(Context.ACTIVITY_SERVICE) as android.app.ActivityManager
            val mi = android.app.ActivityManager.MemoryInfo()
            am.getMemoryInfo(mi)
            "रैम में " + (mi.availMem / (1024L * 1024L)) + " एमबी खाली है, कुल " + (mi.totalMem / (1024L * 1024L)) + " एमबी"
        },
        info(listOf("जार्विस कितनी मेमोरी", "तुम कितनी मेमोरी", "ऐप की मेमोरी")) { _ ->
            val r = Runtime.getRuntime()
            "मैं अभी " + ((r.totalMemory() - r.freeMemory()) / (1024L * 1024L)) + " एमबी इस्तेमाल कर रहा हूँ"
        },
        info(listOf("फ़ोन किस कंपनी का", "फोन किस कंपनी का", "फ़ोन का ब्रांड", "फोन का ब्रांड")) { _ -> "यह " + android.os.Build.MANUFACTURER + " का " + android.os.Build.MODEL + " है" },
        info(listOf("सिक्योरिटी पैच", "सुरक्षा पैच")) { _ -> "सिक्योरिटी पैच की तारीख है " + android.os.Build.VERSION.SECURITY_PATCH },
        info(listOf("कौन सी भाषा", "फ़ोन की भाषा", "फोन की भाषा")) { _ -> "फ़ोन की भाषा " + Locale.getDefault().displayLanguage + " है" },
        info(listOf("टाइम ज़ोन", "टाइम जोन", "कौन सा समय क्षेत्र")) { _ -> "टाइम ज़ोन " + java.util.TimeZone.getDefault().id + " है" },
        info(listOf("ब्राइटनेस कितनी", "स्क्रीन की रोशनी कितनी")) { c ->
            val v = android.provider.Settings.System.getInt(c.contentResolver, android.provider.Settings.System.SCREEN_BRIGHTNESS, -1)
            if (v < 0) "ब्राइटनेस पता नहीं चली" else "ब्राइटनेस लगभग " + (v * 100 / 255) + " प्रतिशत है"
        },
        info(listOf("वॉल्यूम कितना है", "आवाज़ कितनी है", "आवाज कितनी है")) { c ->
            val a = c.getSystemService(Context.AUDIO_SERVICE) as android.media.AudioManager
            val m = a.getStreamMaxVolume(android.media.AudioManager.STREAM_MUSIC)
            val v = a.getStreamVolume(android.media.AudioManager.STREAM_MUSIC)
            "मीडिया वॉल्यूम $m में से $v है"
        },
        info(listOf("साइलेंट है", "फ़ोन साइलेंट", "फोन साइलेंट है", "रिंगर मोड")) { c ->
            val a = c.getSystemService(Context.AUDIO_SERVICE) as android.media.AudioManager
            when (a.ringerMode) {
                android.media.AudioManager.RINGER_MODE_SILENT -> "फ़ोन साइलेंट पर है"
                android.media.AudioManager.RINGER_MODE_VIBRATE -> "फ़ोन वाइब्रेट पर है"
                else -> "फ़ोन की घंटी चालू है"
            }
        },
        info(listOf("एजेंट कौन कौन", "एजेंटों के नाम", "कितने एजेंट हैं", "कितने एजेंट")) { _ -> "मेरे साथी हैं, " + Agents.list.joinToString(", ") { it.name } },
        info(listOf("ऐप का वर्ज़न", "ऐप का वर्जन", "जार्विस का वर्ज़न", "जार्विस का वर्जन")) { c ->
            "जार्विस का वर्ज़न " + try { c.packageManager.getPackageInfo(c.packageName, 0).versionName } catch (e: Exception) { "पता नहीं" }
        },
        info(listOf("कितने कमांड", "कितने कमांड हैं", "कितनी कमांड", "कितने फीचर")) { _ ->
            "मेरे पास सौ से भी ज़्यादा कमांड हैं, कोई भी बोलकर देखिए"
        },
        info(listOf("इंटरनेट चल रहा", "नेट चल रहा", "नेट है क्या", "इंटरनेट है")) { c ->
            val cm = c.getSystemService(Context.CONNECTIVITY_SERVICE) as android.net.ConnectivityManager
            val n = cm.activeNetwork
            val cap = if (n == null) null else cm.getNetworkCapabilities(n)
            when {
                cap == null -> "इंटरनेट नहीं चल रहा"
                cap.hasTransport(android.net.NetworkCapabilities.TRANSPORT_WIFI) -> "वाई-फ़ाई से इंटरनेट चल रहा है"
                cap.hasTransport(android.net.NetworkCapabilities.TRANSPORT_CELLULAR) -> "मोबाइल डेटा से इंटरनेट चल रहा है"
                else -> "इंटरनेट चल रहा है"
            }
        },
        info(listOf("साल का कौन सा दिन", "आज साल का कौन सा दिन")) { _ -> "आज साल का " + Calendar.getInstance().get(Calendar.DAY_OF_YEAR) + " वाँ दिन है" },

        // --- सेटिंग के पन्ने (16) ---
        st("android.settings.DATA_SAVER_SETTINGS", "डेटा सेवर की सेटिंग खोल दी", "डेटा सेवर"),
        st("android.settings.VPN_SETTINGS", "वीपीएन की सेटिंग खोल दी", "वीपीएन", "vpn"),
        st("android.settings.NFC_SETTINGS", "एनएफसी की सेटिंग खोल दी", "एनएफसी", "nfc"),
        st("android.settings.CAST_SETTINGS", "कास्ट की सेटिंग खोल दी", "कास्ट सेटिंग", "स्क्रीन कास्ट", "स्क्रीन मिरर"),
        st("android.settings.MANAGE_DEFAULT_APPS_SETTINGS", "डिफ़ॉल्ट ऐप की सेटिंग खोल दी", "डिफ़ॉल्ट ऐप", "डिफॉल्ट ऐप"),
        st("android.settings.HOME_SETTINGS", "होम ऐप की सेटिंग खोल दी", "होम ऐप बदलो", "लॉन्चर बदलो"),
        st("android.settings.DATE_SETTINGS", "तारीख और समय की सेटिंग खोल दी", "तारीख की सेटिंग", "समय की सेटिंग", "तारीख बदलो", "समय बदलो"),
        st("android.settings.LOCALE_SETTINGS", "भाषा की सेटिंग खोल दी", "भाषा बदलो", "भाषा की सेटिंग"),
        st("android.settings.INPUT_METHOD_SETTINGS", "कीबोर्ड की सेटिंग खोल दी", "कीबोर्ड बदलो", "कीबोर्ड की सेटिंग"),
        st("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS", "नोटिफ़िकेशन एक्सेस की सेटिंग खोल दी", "नोटिफ़िकेशन एक्सेस", "नोटिफिकेशन एक्सेस"),
        st("android.settings.USAGE_ACCESS_SETTINGS", "यूसेज एक्सेस की सेटिंग खोल दी", "यूसेज एक्सेस", "ऐप इस्तेमाल की जानकारी"),
        st("android.settings.IGNORE_BATTERY_OPTIMIZATION_SETTINGS", "बैटरी ऑप्टिमाइज़ेशन की सेटिंग खोल दी", "बैटरी ऑप्टिमाइज़", "बैटरी ऑप्टिमाइजेशन"),
        st("android.settings.MANAGE_ALL_APPLICATIONS_SETTINGS", "सारे ऐप की सूची खोल दी", "सारे ऐप दिखाओ", "सब ऐप की सूची", "ऐप की लिस्ट"),
        st("android.settings.INTERNAL_STORAGE_SETTINGS", "स्टोरेज की सेटिंग खोल दी", "स्टोरेज की सेटिंग", "स्टोरेज खोलो"),
        st("android.settings.APPLICATION_DEVELOPMENT_SETTINGS", "डेवलपर विकल्प खोल दिए", "डेवलपर विकल्प", "डेवलपर ऑप्शन", "डेवलपर मोड"),
        st("android.settings.SYNC_SETTINGS", "सिंक की सेटिंग खोल दी", "सिंक की सेटिंग", "सिंक सेटिंग"),

        // --- वेबसाइट सीधे खोलो (14) ---
        site("https://www.aajtak.in", "आज तक खोल रहा हूँ", "आज तक खोलो", "आजतक खोलो", "आज तक न्यूज़"),
        site("https://www.ndtv.in", "एनडीटीवी खोल रहा हूँ", "एनडीटीवी खोलो", "एनडीटीवी न्यूज़"),
        site("https://www.bhaskar.com", "दैनिक भास्कर खोल रहा हूँ", "दैनिक भास्कर", "भास्कर खोलो"),
        site("https://www.cricbuzz.com", "क्रिकबज़ खोल रहा हूँ", "क्रिकबज", "क्रिकबज़", "लाइव स्कोर"),
        site("https://www.amazon.in", "अमेज़न खोल रहा हूँ", "अमेज़न खोलो", "अमेजन खोलो", "अमेज़न की साइट"),
        site("https://www.flipkart.com", "फ्लिपकार्ट खोल रहा हूँ", "फ्लिपकार्ट की साइट", "फ्लिपकार्ट वेबसाइट"),
        site("https://www.meesho.com", "मीशो खोल रहा हूँ", "मीशो खोलो", "मीशो"),
        site("https://www.irctc.co.in", "आईआरसीटीसी खोल रहा हूँ", "आईआरसीटीसी", "रेलवे टिकट बुक", "टिकट बुक करो"),
        site("https://www.digilocker.gov.in", "डिजीलॉकर खोल रहा हूँ", "डिजीलॉकर", "डिजिलॉकर"),
        site("https://uidai.gov.in", "आधार की साइट खोल रहा हूँ", "आधार की साइट", "आधार अपडेट", "आधार डाउनलोड"),
        site("https://www.incometax.gov.in", "इनकम टैक्स की साइट खोल रहा हूँ", "इनकम टैक्स", "पैन कार्ड की साइट", "आईटीआर"),
        site("https://www.passportindia.gov.in", "पासपोर्ट की साइट खोल रहा हूँ", "पासपोर्ट की साइट", "पासपोर्ट बनवाना"),
        site("https://mausam.imd.gov.in", "मौसम विभाग की साइट खोल रहा हूँ", "मौसम विभाग", "आईएमडी"),
        site("https://web.umang.gov.in", "उमंग की साइट खोल रहा हूँ", "उमंग ऐप", "उमंग की साइट"),

        // --- खोज (14) ---
        ask("https://www.google.com/search?q=", "किसकी खबर बताऊँ?", "खबर खोल रहा हूँ", listOf("खबर", "ख़बर", "समाचार", "न्यूज़", "ताज़ा", "ताजा", "आज", "की"), "की खबर", "की ख़बर", "का समाचार", "की न्यूज़"),
        ask("https://www.google.com/search?q=cricket+score+", "कौन सी टीम का स्कोर?", "स्कोर खोल रहा हूँ", listOf("क्रिकेट", "स्कोर", "मैच", "का", "की"), "क्रिकेट स्कोर", "मैच का स्कोर", "लाइव मैच"),
        ask("https://hi.wikipedia.org/w/index.php?search=", "किस बारे में खोजूँ?", "विकिपीडिया पर खोज रहा हूँ", listOf("विकिपीडिया", "wikipedia", "वीकीपीडिया", "के", "बारे", "में", "पर"), "विकिपीडिया", "वीकीपीडिया"),
        ask("https://www.google.com/search?q=lyrics+", "किस गाने के बोल?", "गाने के बोल खोल रहा हूँ", listOf("गाने", "गाना", "के", "बोल", "लिरिक्स", "lyrics"), "गाने के बोल", "लिरिक्स", "गाने की लिरिक्स"),
        ask("https://www.google.com/search?q=movie+", "किस फ़िल्म की जानकारी?", "फ़िल्म की जानकारी खोल रहा हूँ", listOf("फ़िल्म", "फिल्म", "की", "जानकारी", "movie"), "फ़िल्म की जानकारी", "फिल्म की जानकारी", "फिल्म के बारे"),
        ask("https://www.google.com/search?q=calories+in+", "किस चीज़ की कैलोरी?", "कैलोरी खोज रहा हूँ", listOf("कैलोरी", "कितनी", "में", "की"), "कैलोरी"),
        ask("https://www.google.com/search?q=pincode+", "किस जगह का पिनकोड?", "पिनकोड खोज रहा हूँ", listOf("पिनकोड", "पिन", "कोड", "का", "क्या", "है"), "पिनकोड", "पिन कोड"),
        ask("https://www.google.com/search?q=ifsc+code+", "किस बैंक की ब्रांच का आईएफएससी?", "आईएफएससी खोज रहा हूँ", listOf("आईएफएससी", "ifsc", "कोड", "का"), "आईएफएससी", "ifsc"),
        ask("https://www.google.com/search?q=jobs+", "कैसी नौकरी खोजूँ?", "नौकरी खोज रहा हूँ", listOf("नौकरी", "जॉब", "सरकारी", "वैकेंसी", "की"), "नौकरी खोजो", "जॉब खोजो", "वैकेंसी", "सरकारी नौकरी"),
        ask("https://www.google.com/search?q=sarkari+yojana+", "कौन सी योजना खोजूँ?", "सरकारी योजना खोज रहा हूँ", listOf("सरकारी", "योजना", "की", "जानकारी"), "सरकारी योजना", "योजना की जानकारी"),
        ask("market://search?q=", "कौन सा ऐप खोजूँ?", "प्ले स्टोर पर खोज रहा हूँ", listOf("प्ले", "स्टोर", "पर", "ऐप", "डाउनलोड", "इंस्टॉल"), "प्ले स्टोर पर खोजो", "ऐप डाउनलोड करो", "ऐप इंस्टॉल करो"),
        ask("google.navigation:q=", "कहाँ का रास्ता चाहिए?", "रास्ता लगा रहा हूँ", listOf("रास्ता", "का", "तक", "चलो", "नेविगेट", "ले", "चलो"), "रास्ता बताओ", "रास्ता दिखाओ", "नेविगेट करो"),
        ask("https://www.amazon.in/s?k=", "अमेज़न पर क्या खोजूँ?", "अमेज़न पर खोज रहा हूँ", listOf("अमेज़न", "अमेजन", "पर", "खरीदो", "ढूँढो", "ढूंढो"), "अमेज़न पर खोजो", "अमेजन पर खोजो", "अमेज़न पर ढूँढो"),
        ask("https://www.flipkart.com/search?q=", "फ्लिपकार्ट पर क्या खोजूँ?", "फ्लिपकार्ट पर खोज रहा हूँ", listOf("फ्लिपकार्ट", "पर", "खरीदो", "ढूँढो", "ढूंढो"), "फ्लिपकार्ट पर खोजो", "फ्लिपकार्ट पर ढूँढो"),

        // --- हेल्पलाइन (6) ---
        dial("112", "112 डायल पर लगा दिया, हरा बटन आप दबाइए", "एक सौ बारह", "इमरजेंसी नंबर", "इमरजेंसी कॉल"),
        dial("108", "108 डायल पर लगा दिया, हरा बटन आप दबाइए", "एम्बुलेंस बुलाओ", "एंबुलेंस बुलाओ", "एम्बुलेंस का नंबर"),
        dial("100", "100 डायल पर लगा दिया, हरा बटन आप दबाइए", "पुलिस बुलाओ", "पुलिस का नंबर"),
        dial("101", "101 डायल पर लगा दिया, हरा बटन आप दबाइए", "दमकल बुलाओ", "फायर ब्रिगेड", "फ़ायर ब्रिगेड"),
        dial("1091", "1091 डायल पर लगा दिया, हरा बटन आप दबाइए", "महिला हेल्पलाइन"),
        dial("1098", "1098 डायल पर लगा दिया, हरा बटन आप दबाइए", "चाइल्ड हेल्पलाइन", "बच्चों की हेल्पलाइन")
    )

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

    fun count(): Int = all.size
}

// ===== मुख्य आवाज़ कमांड राउटर (Router.kt से सुरक्षित स्थानांतरण) =====

// जो काम बिना कुछ और सुने तुरंत हो सकते हैं
enum class Act {
    OPEN_YT, OPEN_INSTA, SONG, TIME, DATE, STOP, UPDATE, BRING_ZIP, UNZIP,
    PHOTO, WHERE, WHO, LEARN_VOICE, LEARN_FACE, LISTEN_OFF, SHAYARI, FOLDER_SHOW,
    OPEN_PLAY, OPEN_FB
}

// तय कमांड-वाक्य: इन्हीं से Vosk की "सूची" बनती है और यही तुरंत पकड़े जाते हैं
object Phrases {

    private val raw: List<Pair<Act, List<String>>> = listOf(
        Act.OPEN_YT to listOf("यूट्यूब खोलो", "यूट्यूब खोल दो", "यूट्यूब चलाओ"),
        Act.OPEN_INSTA to listOf("इंस्टाग्राम खोलो", "इंस्टा खोलो", "इंस्टाग्राम खोल दो"),
        Act.OPEN_PLAY to listOf("प्ले स्टोर खोलो", "प्ले स्टोर खोल दो"),
        Act.OPEN_FB to listOf("फेसबुक खोलो", "फेसबुक खोल दो"),
        Act.SONG to listOf("गाना चलाओ", "गाना लगाओ", "गाना बजाओ", "गाने चलाओ"),
        Act.TIME to listOf("समय बताओ", "टाइम बताओ", "अभी समय क्या है"),
        Act.DATE to listOf("तारीख बताओ", "आज की तारीख बताओ"),
        Act.STOP to listOf("चुप", "चुप हो जाओ", "रुको"),
        Act.UPDATE to listOf("पैकेज अपडेट करो", "पैकेज अपडेट कर दो"),
        Act.BRING_ZIP to listOf("ज़िप फाइल लाओ", "ज़िप फाइल फोल्डर में लाओ", "ज़िप फाइल ले आओ"),
        Act.UNZIP to listOf("ज़िप खोलो", "ज़िप फाइल खोलो"),
        Act.PHOTO to listOf("फोटो खींचो", "फोटो लो", "फोटो निकालो"),
        Act.WHERE to listOf("मैं कहाँ बैठा हूँ"),
        Act.WHO to listOf("मुझे पहचानो", "मैं कौन हूँ"),
        Act.LEARN_VOICE to listOf("मेरी आवाज़ सीखो"),
        Act.LEARN_FACE to listOf("मेरा चेहरा सीखो"),
        Act.LISTEN_OFF to listOf("सुनना बंद करो"),
        Act.SHAYARI to listOf("शायरी सुनाओ"),
        Act.FOLDER_SHOW to listOf("फोल्डर बताओ")
    )

    private val map: Map<String, Act> =
        raw.flatMap { (act, phrases) -> phrases.map { norm(it) to act } }.toMap()

    // पूरा वाक्य ठीक-ठीक मिले तभी
    fun instant(text: String): Act? = map[norm(text)]

    // Vosk को दी जाने वाली सूची (नुक़्ते वाले और बिना नुक़्ते वाले, दोनों रूप)
    fun grammarJson(): String {
        val arr = JSONArray()
        val seen = HashSet<String>()
        for ((_, phrases) in raw) {
            for (p in phrases) {
                for (v in listOf(p, norm(p))) {
                    if (seen.add(v)) arr.put(v)
                }
            }
        }
        arr.put("[unk]")
        return arr.toString()
    }
}

// कमांड को काम में बदलता है और जवाब बोलता है
class Router(private val s: JarvisService) {

    private val ctx: Context get() = s

    private val acks: Map<Act, List<String>> = mapOf(
        Act.OPEN_YT to listOf("हाँ, खोलता हूँ।", "जी, अभी खोलता हूँ।", "ठीक है, यूट्यूब आ गया।"),
        Act.OPEN_INSTA to listOf("हाँ, इंस्टाग्राम खोल रहा हूँ।", "जी, अभी खोलता हूँ।"),
        Act.SONG to listOf("ठीक है, गाना लगाता हूँ।", "जी, अभी चलाता हूँ।"),
        Act.PHOTO to listOf("ठीक है, कैमरा खोलता हूँ।", "जी, फोटो खींचते हैं।"),
        Act.WHERE to listOf("ठीक है, देखता हूँ।"),
        Act.WHO to listOf("ठीक है, देखता हूँ।"),
        Act.LEARN_FACE to listOf("ठीक है, कैमरे में सीधे देखिए।")
    )

    private fun ack(a: Act): String? = acks[a]?.random()

    // ---- तय काम ----

    fun runAct(a: Act) {
        when (a) {
            Act.OPEN_YT, Act.SONG -> {
                s.say(ack(a) ?: "ठीक है", true)
                openYoutube(youtubeTarget("").second)
            }
            Act.OPEN_INSTA -> {
                s.say(ack(a) ?: "ठीक है", true)
                openInstagram()
            }
            Act.OPEN_PLAY -> {
                s.say("ठीक है, प्ले स्टोर खोलता हूँ।", true)
                if (!AppLauncher.open(ctx, "प्ले स्टोर")) s.say("प्ले स्टोर नहीं खुला", true)
            }
            Act.OPEN_FB -> {
                s.say("ठीक है, फेसबुक खोलता हूँ।", true)
                if (!AppLauncher.open(ctx, "फेसबुक")) s.say("फेसबुक नहीं मिला", true)
            }
            Act.TIME -> s.say("अभी समय है " + timeText(), true)
            Act.DATE -> s.say("आज " + dateText() + " है", true)
            Act.STOP -> s.stopSpeaking()
            Act.SHAYARI -> s.say(RemoteRules.lines(ctx, "shayari.json", shayariList).random(), false)
            Act.LISTEN_OFF -> {
                s.say("ठीक है, अब नहीं सुनूँगा", true)
                s.stopListeningSoon()
            }
            Act.FOLDER_SHOW -> s.say("अभी का फोल्डर " + AppSettings.termuxDir + " है", true)
            Act.UPDATE -> termux(
                "update", Scripts.UPDATE, "शुरू कर दिया, थोड़ा समय लगेगा।"
            )
            Act.BRING_ZIP -> termux(
                "bring", Scripts.BRING_ZIP, "ज़िप फाइल फोल्डर में ला रहा हूँ।"
            )
            Act.UNZIP -> termux(
                "unzip", Scripts.UNZIP, "ज़िप खोल रहा हूँ।"
            )
            Act.PHOTO -> {
                s.say(ack(a) ?: "ठीक है", true)
                s.launchCamera("photo")
            }
            Act.WHERE -> {
                if (AppSettings.geminiKey.isBlank() || !AppSettings.sceneConsent) {
                    s.say(
                        "इसके लिए सेटिंग में Gemini की चाबी डालिए और फोटो भेजने की मंज़ूरी दीजिए",
                        true
                    )
                } else {
                    s.say(ack(a) ?: "ठीक है", true)
                    s.launchCamera("scene")
                }
            }
            Act.WHO -> {
                if (AppSettings.ownerFace == null) {
                    s.say("पहले अपना चेहरा सिखाइए, कहिए: मेरा चेहरा सीखो", true)
                } else {
                    s.say(ack(a) ?: "ठीक है", true)
                    s.launchCamera("verify")
                }
            }
            Act.LEARN_FACE -> {
                s.say(ack(a) ?: "ठीक है", true)
                s.launchCamera("enroll")
            }
            Act.LEARN_VOICE -> s.startVoiceEnroll()
        }
    }

    private fun termux(label: String, script: String, startLine: String) {
        val err = TermuxRunner.run(ctx, label, script, AppSettings.termuxDir)
        if (err != null) {
            JarvisBus.lastError = err
            s.say(err, true)
        } else {
            s.say(startLine, true)
        }
    }

    // यूट्यूब ऐप में ही खोलो (खोज का पता भी साथ रहे); ऐप न हो तो ब्राउज़र में
    private fun openYoutube(url: String) {
        try {
            val i = android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url))
            i.setPackage(MediaControl.YOUTUBE)
            i.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
            ctx.startActivity(i)
            s.unloadSoon()
            MediaControl.verifyLaunch(ctx, MediaControl.YOUTUBE, i)
            return
        } catch (e: Exception) {
        }
        if (!MediaControl.openUrl(ctx, url)) s.say("यह खोल नहीं पाया", true)
    }

    private fun openInstagram() {
        if (!MediaControl.openApp(ctx, MediaControl.INSTAGRAM)) {
            if (!MediaControl.openUrl(ctx, "https://www.instagram.com")) {
                s.say("यह खोल नहीं पाया", true)
            }
        }
    }

    // ---- खुली बात (Groq / ऑफ़लाइन से आया लिखा हुआ) ----

    // वेब से आए नियम (rules.json)
    private fun runRule(r: RemoteRules.Rule) {
        if (r.say.isNotBlank()) s.say(r.say, true)
        when (r.act) {
            "open_app" -> if (!AppLauncher.open(ctx, r.arg)) s.say("वह ऐप नहीं मिला", true)
            "open_url" -> MediaControl.openUrl(ctx, r.arg)
            "youtube" -> openYoutube(youtubeTarget(r.arg).second)
            "google" -> MediaControl.openUrl(ctx, googleTarget(r.arg).second)
            "call" -> s.say(ContactCaller.call(ctx, r.arg), true)
            "avatar" -> JarvisBus.setAvatar(r.arg)
        }
    }

    private fun callByVoice(cmd: String) {
        val name = stripWords(
            cmd,
            listOf("फोन", "फ़ोन", "लगाओ", "लगा", "कॉल", "call", "करो", "कर", "दो", "को", "जी", "पर", "मुझे", "मेरे", "से", "बात")
        )
        if (name.isBlank()) {
            s.say("किसको फोन लगाऊँ?", true)
            return
        }
        s.say(ContactCaller.call(ctx, name), true)
    }

    // आवाज़ पहचान अक्सर "बुलाओ" को बलाओ/गुलाओ/बूलो लिख देती है, इन्हें सही रूप में बदलो
    private fun fixHeard(t: String): String {
        val call = setOf("बलाओ", "बुलाओ", "गुलाओ", "बूलो", "बुलो", "बलो", "बुला", "बुलाव", "बलाव", "बुलाओं", "बलाओं", "बुलाउ", "बलाउ", "बोलाओ", "बूलाओ", "वलाओ", "वलो", "गुलो", "भुलाओ", "व्लो")
        val num = setOf("नमबर", "नम्बर", "नम्मर", "नमर", "नंबर", "नम्बर", "नबर")
        val out = t.split(" ").map { w ->
            when {
                w in call -> "बुलाओ"
                w in num -> "नंबर"
                w == "माय" || w == "मया" -> "माया"
                w == "पिले" || w == "पिलेज" || w == "बिले" || w == "बिलेज" -> "प्ले"
                w == "हानी" -> "हनी"
                w == "सिंक" || w == "सिंघ" || w == "सिंग" -> "सिंह"
                w == "लुपेशन" || w == "लोकेसन" -> "लोकेशन"
                w == "जारविस" || w == "जारबिस" || w == "जार्बिस" -> "जार्विस"
                else -> w
            }
        }.joinToString(" ")
        return out.replace("जार बिस", "जार्विस").replace("जार विस", "जार्विस")
            .replace("नौ सारी", "नवसारी").replace("नव सरी", "नवसारी").replace("नवसरी", "नवसारी")
    }

    fun handleText(raw: String) {
        val cmd = fixHeard(norm(raw))
        if (cmd.isBlank()) return
        rememberPkg(cmd)

        // पूरा वाक्य तय कमांड से मिले तो वही
        val exact = Phrases.instant(cmd)
        if (exact != null) {
            runAct(exact)
            return
        }

        val rule = RemoteRules.match(ctx, cmd)

        when {
            rule != null -> runRule(rule)

            has(cmd, "ओपन", "खोलो", "खोल दो", "बुलाओ") && has(cmd, "8 वाले", "आठ वाले", "8 को", "आठ को", "8 नंबर", "आठ नंबर") -> s.say(Agents.missing(), true)
            has(cmd, "ऐप", "एप", "app", "एप्लीकेशन") && has(cmd, "बनाओ", "बना दो", "बनाना", "बनवाओ") && has(cmd, "एंड्रॉयड", "एंड्रॉइड", "android", "मोबाइल", "फ़ोन", "फोन", "नया") -> {
                val words = listOf("एंड्रॉयड", "एंड्रॉइड", "android", "ऐप", "एप", "app", "एप्लीकेशन", "बनाओ", "बना", "दो", "बनाना", "बनवाओ", "एक", "मेरा", "मेरी", "की", "के", "लिए", "नया", "मोबाइल", "jarvis", "जार्विस")
                val idea = stripWords(cmd, words).ifBlank { "एक साधारण काउंटर ऐप" }
                if (AppSettings.githubToken.isBlank()) {
                    s.say("पहले सेटिंग के कनेक्शन में GitHub टोकन डालिए", true)
                } else {
                    s.say("ठीक है, ऐप बना रहा हूँ। पाँच-दस मिनट लगेंगे", true)
                    Thread {
                        val err = AppBuilder.build(ctx, idea) { m -> s.say(m, true) }
                        if (err != null) s.say(err, true) else s.say("ऐप बन गया, इंस्टॉल की खिड़की खुल गई", true)
                    }.start()
                }
            }
            has(cmd, "वेबसाइट", "वेब साइट", "website") && has(cmd, "बनाओ", "बना दो", "बनाना", "बनवाओ") -> {
                val words = listOf("वेबसाइट", "वेब", "साइट", "बनाओ", "बना", "दो", "बनाना", "बनवाओ", "एक", "मेरी", "की", "के", "लिए", "jarvis", "जार्विस")
                val idea = stripWords(cmd, words).ifBlank { "एक साधारण परिचय पेज" }
                s.say("ठीक है, वेबसाइट बना रहा हूँ। थोड़ा समय लगेगा", true)
                Thread {
                    val (f, err) = SiteBuilder.build(ctx, AppSettings.geminiKey, idea)
                    if (f == null) {
                        s.say(err ?: "वेबसाइट नहीं बनी", true)
                    } else {
                        s.say("वेबसाइट बन गई, खोल रहा हूँ", true)
                        try { SiteBuilder.open(ctx, f) } catch (e: Exception) { s.say("खोलने में दिक्कत आई", true) }
                    }
                }.start()
            }

            has(cmd, "स्क्रीनशॉट", "स्क्रीन शॉट", "screenshot") -> s.say(Features.screenshot(), true)

            has(cmd, "आवाज़", "आवाज", "वॉल्यूम", "volume") && has(cmd, "बढ़ाओ", "बढ़ा दो", "तेज़ करो", "ज़्यादा करो") -> s.say(Features.volume(ctx, true), true)

            has(cmd, "आवाज़", "आवाज", "वॉल्यूम", "volume") && has(cmd, "घटाओ", "कम करो", "धीमी करो", "घटा दो") -> s.say(Features.volume(ctx, false), true)

            has(cmd, "अलार्म", "alarm") && has(cmd, "लगाओ", "सेट करो", "लगा दो") -> {
                val h = Features.number(cmd)
                if (h == null || h > 12) s.say("कितने बजे का अलार्म लगाऊँ?", true)
                else {
                    val hour = if (has(cmd, "शाम", "रात", "दोपहर") && h < 12) h + 12 else if (h == 12 && has(cmd, "सुबह", "रात")) 0 else h
                    s.say(Features.alarm(ctx, hour, 0), true)
                }
            }

            has(cmd, "टाइमर", "timer") && has(cmd, "लगाओ", "सेट करो", "लगा दो") -> {
                val m = Features.number(cmd)
                if (m == null) s.say("कितने मिनट का टाइमर लगाऊँ?", true)
                else s.say(Features.timer(ctx, m), true)
            }

            has(cmd, "नोट लिखो", "नोट कर लो", "नोट करो", "नोट बना") -> {
                val text = stripWords(cmd, listOf("नोट", "लिखो", "करो", "कर", "लो", "बना", "कर लो", "लिख", "दो"))
                s.say(Features.note(ctx, text), true)
            }

            has(cmd, "व्हाट्सएप", "व्हाट्सऐप", "whatsapp") && has(cmd, "भेजो", "भेज देना", "मैसेज", "संदेश") -> {
                val message = stripWords(cmd, listOf(
                    "व्हाट्सएप", "व्हाट्सऐप", "whatsapp", "पर", "पे", "मैसेज", "संदेश",
                    "भेजो", "भेज", "देना", "करो", "कर", "दो", "को", "जार्विस", "जारविस"
                ))
                AppActions.whatsappCompose(ctx, s, message)
            }

            has(cmd, "व्हाट्सएप", "व्हाट्सऐप", "whatsapp") && has(cmd, "खोलो", "खोल दो", "चालू करो") -> {
                if (!MediaControl.openApp(ctx, "com.whatsapp")) s.say("WhatsApp नहीं मिला", true)
                else s.say("WhatsApp खोल दिया", true)
            }

            has(cmd, "फ़ोटो", "फोटो", "तस्वीर") && has(cmd, "इंस्टा", "instagram") && has(cmd, "डालो", "डाल", "पोस्ट", "शेयर", "भेजो") ->
                s.say(Features.sharePhoto(ctx, "com.instagram.android", "इंस्टाग्राम"), true)

            has(cmd, "फ़ोटो", "फोटो", "तस्वीर") && has(cmd, "फेसबुक", "फ़ेसबुक", "facebook") && has(cmd, "डालो", "डाल", "पोस्ट", "शेयर", "भेजो") ->
                s.say(Features.sharePhoto(ctx, "com.facebook.katana", "फेसबुक"), true)

            has(cmd, "फ़ोटो", "फोटो", "तस्वीर") && has(cmd, "व्हाट्सएप", "व्हाट्सऐप", "whatsapp") && has(cmd, "भेजो", "शेयर") ->
                s.say(Features.sharePhoto(ctx, "com.whatsapp", "व्हाट्सएप"), true)

            has(cmd, "सब एजेंट", "सबको बुलाओ", "सब को बुलाओ", "सब लोग") -> s.say(Agents.callAll(), true)
            (has(cmd, "बुलाओ", "हाज़िर") && has(cmd, "जार्विस", "जारविस")) || (has(cmd, "ओपन", "खोलो", "खोल दो", "बुलाओ", "हाज़िर") && has(cmd, "एक को", "एक वाले", "1 को", "1 वाले", "पहला नंबर", "पहले नंबर", "नंबर 1", "नंबर एक", "1 नंबर", "एक नंबर")) -> Agents.open(s, 0)
            (has(cmd, "बुलाओ", "हाज़िर", "ओपन", "खोलो", "खोल दो", "सामने आओ") && has(cmd, "ज़ोया", "जोया", "zoya")) || (has(cmd, "ओपन", "खोलो", "खोल दो", "बुलाओ", "हाज़िर") && has(cmd, "दो को", "दो वाले", "2 को", "2 वाले", "दूसरा नंबर", "दूसरे नंबर", "नंबर 2", "नंबर दो", "2 नंबर", "दो नंबर")) -> Agents.open(s, 1)
            (has(cmd, "बुलाओ", "हाज़िर", "ओपन", "खोलो", "खोल दो", "सामने आओ") && has(cmd, "लिया", "लीया", "liya")) || (has(cmd, "ओपन", "खोलो", "खोल दो", "बुलाओ", "हाज़िर") && has(cmd, "तीन को", "तीन वाले", "3 को", "3 वाले", "तीसरा नंबर", "तीसरे नंबर", "नंबर 3", "नंबर तीन", "3 नंबर", "तीन नंबर")) -> Agents.open(s, 2)
            (has(cmd, "बुलाओ", "हाज़िर", "ओपन", "खोलो", "खोल दो", "सामने आओ") && has(cmd, "स्टोन", "stone")) || (has(cmd, "ओपन", "खोलो", "खोल दो", "बुलाओ", "हाज़िर") && has(cmd, "चार को", "चार वाले", "4 को", "4 वाले", "चौथा नंबर", "चौथे नंबर", "नंबर 4", "नंबर चार", "4 नंबर", "चार नंबर")) -> Agents.open(s, 3)
            (has(cmd, "बुलाओ", "हाज़िर", "ओपन", "खोलो", "खोल दो", "सामने आओ") && has(cmd, "माया", "maya")) || (has(cmd, "ओपन", "खोलो", "खोल दो", "बुलाओ", "हाज़िर") && has(cmd, "पांच को", "पांच वाले", "पाँच को", "पाँच वाले", "5 को", "5 वाले", "पांचवा नंबर", "पाँचवा नंबर", "पांचवें नंबर", "पाँचवें नंबर", "नंबर 5", "नंबर पांच", "नंबर पाँच", "5 नंबर", "पांच नंबर", "पाँच नंबर")) -> Agents.open(s, 4)
            has(cmd, "टॉर्च चालू", "टॉर्च ऑन", "टॉर्च जलाओ", "लाइट जलाओ", "torch on", "flashlight on") -> torch(true)

            has(cmd, "टॉर्च बंद", "टॉर्च ऑफ", "टॉर्च बुझाओ", "लाइट बंद", "torch off", "flashlight off") -> torch(false)

            has(cmd, "हेलो", "हैलो", "हाय", "नमस्ते", "नमस्कार", "प्रणाम", "राम राम", "बाबू सोना", "कैसे हो", "कैसी हो", "कैसे हैं आप") || hasWord(cmd, "hello") || hasWord(cmd, "hi") -> {
                if (has(cmd, "बाबू सोना")) s.say("जी बाबू, बोलिए", true)
                else if (!ProCommands3.handle(ctx, s, cmd)) s.say("हाँ, बोलिए", true)
            }

            has(cmd, "जार्विस शब्द बंद", "नाम बोलना ज़रूरी नहीं", "नाम बोलना जरूरी नहीं") -> {
                AppSettings.needWake = false
                s.say("ठीक है, अब नाम बोले बिना भी सुनूँगा", true)
            }

            has(cmd, "जार्विस शब्द चालू", "नाम बोलना ज़रूरी", "नाम बोलना जरूरी") -> {
                AppSettings.needWake = true
                s.say("ठीक है, अब कमांड से पहले मेरा नाम बोलिए", true)
            }

            has(cmd, "हल्का मोड चालू", "हल्का मोड ऑन") -> {
                AppSettings.lightMode = true
                s.say(
                    if (AppSettings.groqKey.isBlank()) "पहले सेटिंग में Groq की चाबी डालिए"
                    else "हल्का मोड चालू। सुनना बंद करके Jarvis फिर चालू कीजिए",
                    true
                )
            }

            has(cmd, "हल्का मोड बंद", "हल्का मोड ऑफ") -> {
                AppSettings.lightMode = false
                s.say("हल्का मोड बंद। सुनना बंद करके Jarvis फिर चालू कीजिए", true)
            }

            has(cmd, "सुनना बंद", "बातचीत बंद", "stop listening") -> runAct(Act.LISTEN_OFF)

            has(cmd, "फोन लगाओ", "फोन करो", "कॉल करो", "कॉल लगाओ", "call") -> callByVoice(cmd)

            has(cmd, "आवाज") && (has(cmd, "सीख") || has(cmd, "याद")) -> runAct(Act.LEARN_VOICE)

            has(cmd, "चेहरा") && has(cmd, "सीख") -> runAct(Act.LEARN_FACE)

            has(cmd, "ऑर्डर पक्का", "ऑर्डर कन्फर्म", "order confirm") -> AppActions.confirmOrder(s)

            has(cmd, "फ्लिपकार्ट", "flipkart") && has(cmd, "ऑर्डर", "order", "मंगाओ", "खरीद", "कार्ट") ->
                AppActions.flipkartCart(
                    ctx, s,
                    stripWords(cmd, listOf("फ्लिपकार्ट", "flipkart", "पर", "पे", "से", "ऑर्डर", "order", "करो", "कर", "दो", "बुक", "मंगाओ", "खरीद", "कार्ट", "में", "डालो", "डाल", "को", "book"))
                )

            has(cmd, "इंस्टाग्राम", "इंस्टा", "instagram") && has(cmd, "लाइक", "like", "पसंद") ->
                AppActions.instaLike(s)

            has(cmd, "इंस्टाग्राम", "इंस्टा", "instagram") && has(cmd, "सर्च", "खोज", "search") ->
                AppActions.instaSearch(
                    ctx, s,
                    stripWords(cmd, listOf("इंस्टाग्राम", "इंस्टा", "instagram", "पर", "पे", "सर्च", "खोजो", "खोज", "search", "करो", "करके", "कर", "दो", "को"))
                )

            has(cmd, "गाना", "गाने", "सॉन्ग", "song", "म्यूजिक", "music") && has(cmd, "चलाओ", "चला", "प्ले", "play", "लगाओ", "बजाओ") ->
                AppActions.ytPlay(ctx, s, stripWords(cmd, listOf("जार्विस", "जारविस", "गाना", "गाने", "सॉन्ग", "song", "म्यूजिक", "music", "चलाओ", "चला", "प्ले", "play", "लगाओ", "लगा", "बजाओ", "करो", "दो", "को", "का", "की", "पर", "पे", "टॉप", "टॉप पर", "यूट्यूब", "youtube")))

            has(cmd, "यूट्यूब", "youtube") && has(cmd, "सर्च", "खोज", "search", "ढूँढो", "ढूंढो") ->
                AppActions.ytPlay(
                    ctx,
                    s,
                    stripWords(cmd, listOf("यूट्यूब", "youtube", "पर", "पे", "सर्च", "खोजो", "खोज", "search", "करो", "करके", "कर", "दो", "को", "आईडी", "चैनल", "वीडियो", "गाना"))
                )

            has(cmd, "यूट्यूब", "youtube") && has(cmd, "गाना", "गाने", "वीडियो", "चलाओ", "प्ले", "लगाओ") &&
                !has(cmd, "खोलो", "खोल दो") ->
                AppActions.ytPlay(
                    ctx, s,
                    stripWords(cmd, listOf("यूट्यूब", "youtube", "पर", "पे", "गाना", "गाने", "वीडियो", "चलाओ", "चला", "प्ले", "play", "लगाओ", "लगा", "करो", "दो", "को", "का", "की"))
                )

            has(cmd, "एक्सेसिबिलिटी", "एक्सेसिबिलिटी सेटिंग", "accessibility") && has(cmd, "खोलो", "खोल दो", "चलो", "सेटिंग", "चालू") -> {
                s.say("एक्सेसिबिलिटी सेटिंग खोल रहा हूँ। वहाँ Jarvis सेवा चालू कीजिए।", true)
                openSettingsScreen(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS)
            }

            has(cmd, "सबसे ऊपर", "ऊपर वाला", "टॉप पर", "top of page") -> scroll(false)

            has(cmd, "लोकेशन", "लुपेशन", "मैप", "नक्शा", "रास्ता") &&
                !has(cmd, "मेरी लोकेशन", "मेरी जगह", "मैं कहाँ", "मैं कहां", "मेरा फोन कहाँ") ->
                openPlaceInMaps(cmd)

            has(cmd, "फेसबुक", "facebook") && has(cmd, "ऊपर") -> scroll(false)

            has(cmd, "फेसबुक", "facebook") && has(cmd, "नीचे") -> scroll(true)

            has(cmd, "लिखो", "टाइप करो", "type") -> typeWrite(raw)

            has(cmd, "मिटाओ", "साफ करो") && has(cmd, "लिखा", "टेक्स्ट", "लिखाई", "सब") -> clearWrite()

            has(cmd, "नीचे स्क्रॉल", "स्क्रॉल नीचे", "scroll down") -> scroll(true)

            has(cmd, "ऊपर स्क्रॉल", "स्क्रॉल ऊपर", "scroll up") -> scroll(false)

            has(cmd, "वापस जाओ", "पीछे जाओ") -> globalAct(AccessibilityService.GLOBAL_ACTION_BACK, "वापस जा रहा हूँ")

            has(cmd, "होम जाओ", "होम स्क्रीन") -> globalAct(AccessibilityService.GLOBAL_ACTION_HOME, "होम स्क्रीन पर जा रहा हूँ")

            has(cmd, "हाल के ऐप") -> globalAct(AccessibilityService.GLOBAL_ACTION_RECENTS, "हाल के ऐप खोल रहा हूँ")

            has(cmd, "बटन दबाओ", "क्लिक करो") -> clickWord(cmd)

            has(cmd, "वीडियो") && has(cmd, "चलाओ", "प्ले") -> {
                MediaControl.play(ctx)
                s.say("चला दिया", true)
            }

            has(cmd, "याद रख", "याद कर लो", "डायरी में लिख") && Agents.target(cmd) >= 0 -> {
                val who = Agents.target(cmd)
                val drop = listOf("याद", "रखो", "रख", "कर", "लो", "डायरी", "में", "लिख", "लिखो", "यह", "ये", "कि", "जार्विस", "जारविस", "ज़ोया", "जोया", "लिया", "लीया", "स्टोन", "माया", "zoya", "liya", "stone", "maya", "सुनो", "ध्यान", "से")
                val fact = stripWords(cmd, drop.map { norm(it) })
                if (fact.isBlank()) s.say("क्या याद रखूँ?", true)
                else if (AgentBrain.addFact(ctx, who, fact)) s.say(Agents.list[who].name + " ने अपनी डायरी में लिख लिया: " + fact, true)
                else s.say("यह बात पहले से लिखी है", true)
            }

            has(cmd, "डायरी सुनाओ", "डायरी पढ़ो", "क्या याद है", "तुम्हें क्या याद") && Agents.target(cmd) >= 0 -> {
                val who = Agents.target(cmd)
                val f = AgentBrain.facts(ctx, who)
                if (f.isEmpty()) s.say(Agents.list[who].name + " की डायरी खाली है", true)
                else s.say(Agents.list[who].name + " को याद है: " + f.takeLast(5).joinToString(". "), true)
            }

            has(cmd, "डायरी मिटाओ", "डायरी साफ़", "सब भूल जाओ") && Agents.target(cmd) >= 0 -> {
                val who = Agents.target(cmd)
                AgentBrain.clearFacts(ctx, who)
                s.say(Agents.list[who].name + " की डायरी मिटा दी", true)
            }

            has(cmd, "याद की हुई बातें साफ", "याद साफ", "मेमोरी साफ") -> {
                AppSettings.clearMemory()
                s.say("याद की हुई सारी बातें मिटा दीं", true)
            }

            has(cmd, "याद रख", "remember") -> remember(raw)

            has(cmd, "फोल्डर बताओ") -> runAct(Act.FOLDER_SHOW)

            has(cmd, "फोल्डर बदल", "फोल्डर में जाओ", "folder change") -> changeFolder(cmd)

            has(cmd, "पैकेज") && has(cmd, "अपडेट", "update") -> runAct(Act.UPDATE)

            has(cmd, "जिप", "zip") && has(cmd, "लाओ", "ले आओ", "लाना", "कॉपी", "लेकर आओ") ->
                runAct(Act.BRING_ZIP)

            has(cmd, "जिप", "zip") && has(cmd, "खोलो", "अनजिप", "unzip", "extract", "खोल दो") ->
                runAct(Act.UNZIP)

            has(cmd, "आवाज सीख", "आवाज सिख") -> runAct(Act.LEARN_VOICE)

            has(cmd, "चेहरा सीख", "चेहरा सिख") -> runAct(Act.LEARN_FACE)

            has(cmd, "मेरी लोकेशन", "लोकेशन बताओ", "मैं कहाँ हूँ", "मैं कहां हूं", "मेरी जगह बताओ", "where am i", "my location") -> LocationActions.tell(ctx, s)

            has(cmd, "कहां बैठा", "कहां हूं", "where am i") -> runAct(Act.WHERE)

            has(cmd, "पहचानो", "कौन हूं", "who am i") -> runAct(Act.WHO)

            has(cmd, "फोटो", "तस्वीर", "photo", "selfie", "सेल्फी") &&
                (has(cmd, "खींच", "खिंच", "निकाल", "click") || hasWord(cmd, "लो")) ->
                runAct(Act.PHOTO)

            has(cmd, "अगला", "next") -> {
                MediaControl.next(ctx)
                s.say("अगला", true)
            }

            has(cmd, "पिछला", "previous") -> {
                MediaControl.previous(ctx)
                s.say("पिछला", true)
            }

            has(cmd, "पॉज", "pause", "वीडियो रोको", "गाना रोको") -> {
                MediaControl.pause(ctx)
                s.say("रोक दिया", true)
            }

            has(cmd, "चुप", "रुको", "stop") -> runAct(Act.STOP)

            has(cmd, "प्ले स्टोर", "प्लेस्टोर", "play store", "playstore", "पिल्लई स्टोर", "प्ले स्टोर", "स्टोर", "store", "प्ले इस्टोर", "प्लै स्टोर", "प्ले स्टोन") -> runAct(Act.OPEN_PLAY)

            has(cmd, "फेसबुक", "facebook") -> runAct(Act.OPEN_FB)

            has(cmd, "अगली रील", "अगला रील", "next reel") -> scroll(true)

            has(cmd, "पिछली रील", "previous reel") -> scroll(false)

            has(cmd, "लाइक करो", "पसंद करो") -> likeIt()

            has(cmd, "इंस्टाग्राम", "इंस्टा", "instagram") -> runAct(Act.OPEN_INSTA)

            has(cmd, "गोला", "orb") -> {
                JarvisBus.setAvatar("orb")
                s.say("ठीक है, गोला", true)
            }

            has(cmd, "लड़की", "girl") -> {
                JarvisBus.setAvatar("girl")
                s.say("ठीक है, लड़की", true)
            }

            has(cmd, "लड़का", "boy") -> {
                JarvisBus.setAvatar("boy")
                s.say("ठीक है, लड़का", true)
            }

            has(cmd, "गाना", "गाने", "song", "youtube", "यूट्यूब") -> {
                val (spoken, url) = youtubeTarget(cmd)
                s.say(spoken, true)
                openYoutube(url)
            }

            has(cmd, "गूगल", "google") -> {
                val (spoken, url) = googleTarget(cmd)
                s.say(spoken, true)
                if (!MediaControl.openUrl(ctx, url)) s.say("यह खोल नहीं पाया", true)
            }

            has(cmd, "wifi", "wi-fi", "वाईफाई", "वाई फाई", "वायफाय", "वाईफ़ाई", "वाई-फाई") -> {
                s.say("Android अब ऐप को वाई-फाई खुद चालू-बंद करने नहीं देता। वाई-फाई का पैनल खोल रहा हूँ", true)
                openSettingsScreen(if (Build.VERSION.SDK_INT >= 29) "android.settings.panel.action.WIFI" else android.provider.Settings.ACTION_WIFI_SETTINGS)
            }

            has(cmd, "bluetooth", "ब्लूटूथ", "ब्लू टूथ", "बलूटूथ", "ब्लुटूथ", "बिलूत", "ब्लूतूथ") -> {
                s.say("Android अब ऐप को ब्लूटूथ खुद चालू-बंद करने नहीं देता। ब्लूटूथ की सेटिंग खोल रहा हूँ", true)
                openSettingsScreen(android.provider.Settings.ACTION_BLUETOOTH_SETTINGS)
            }

            has(cmd, "एजेंट बंद", "बातचीत बंद", "एजेंट से बात बंद", "एजेंट को जाने दो") -> {
                Agents.close()
                s.say("ठीक है, एजेंट बंद कर दिया", true)
            }

            has(cmd, "यादें मिटाओ", "याददाश्त मिटाओ", "एजेंट की याद मिटाओ") && Agents.active >= 0 -> {
                AgentBrain.clear(ctx, Agents.active)
                s.say(Agents.list[Agents.active].name + " की यादें मिटा दीं", true)
            }

            (has(cmd, "पैकेज", "package") || toolIn(cmd) != null || pkgRecent()) && has(cmd, "इंस्टॉल", "install", "इनस्टॉल") -> installPackages(cmd)

            (ProCommands.handle(ctx, s, cmd) || ProCommands2.handle(ctx, s, cmd) || ProCommands3.handle(ctx, s, cmd)) -> {
            }

            has(cmd, "खोलो", "खोल दो", "चालू करो", "open") -> openByName(cmd)

            has(cmd, "समय", "टाइम", "time", "टैम", "कितना बजा", "कितने बजे") -> runAct(Act.TIME)

            has(cmd, "तारीख", "तिथि", "date") -> runAct(Act.DATE)

            has(cmd, "शायरी", "शेर", "shayari") -> runAct(Act.SHAYARI)

            else -> fallback(raw, cmd)
        }
    }

    private fun typeWrite(raw: String) {
        val acc = JarvisAccess.instance
        if (acc == null) {
            s.say("पहले एक्सेसिबिलिटी चालू कीजिए, सेटिंग में बटन है", true)
            return
        }
        val text = stripWords(norm(raw), listOf("लिखो", "टाइप", "करो", "type", "लिख", "दो"))
        if (text.isBlank()) {
            s.say("क्या लिखूँ?", true)
            return
        }
        s.say(if (acc.typeText(text)) "लिख दिया" else "यहाँ लिखने की जगह नहीं मिली", true)
    }

    private fun clearWrite() {
        val acc = JarvisAccess.instance
        if (acc == null) {
            s.say("पहले एक्सेसिबिलिटी चालू कीजिए", true)
            return
        }
        s.say(if (acc.clearText()) "मिटा दिया" else "यहाँ लिखने की जगह नहीं मिली", true)
    }

    private fun scroll(down: Boolean) {
        val acc = JarvisAccess.instance
        if (acc == null) {
            s.say("पहले एक्सेसिबिलिटी चालू कीजिए", true)
            return
        }
        s.say(if (acc.scroll(down)) "स्क्रॉल किया" else "यहाँ स्क्रॉल नहीं हो पाया", true)
    }

    private fun globalAct(code: Int, ok: String) {
        val acc = JarvisAccess.instance
        if (acc == null) {
            s.say("पहले एक्सेसिबिलिटी चालू कीजिए", true)
            return
        }
        s.say(if (acc.performGlobalAction(code)) ok else "यह नहीं हो पाया", true)
    }

    private fun clickWord(cmd: String) {
        val acc = JarvisAccess.instance
        if (acc == null) {
            s.say("पहले एक्सेसिबिलिटी चालू कीजिए", true)
            return
        }
        val label = stripWords(cmd, listOf("बटन", "दबाओ", "दबा", "क्लिक", "करो", "click", "दो"))
        if (label.isBlank()) {
            s.say("कौन सा बटन दबाऊँ?", true)
            return
        }
        s.say(if (acc.clickText(label)) "दबा दिया" else "$label नहीं मिला", true)
    }

    private fun openByName(cmd: String) {
        val name = stripWords(
            cmd,
            listOf("खोलो", "खोल", "दो", "ऐप", "एप", "एप्प", "app", "open", "चालू", "करो", "जार्विस", "jarvis", "को")
        )
        if (name.isBlank()) {
            s.say("कौन सा ऐप खोलूँ?", true)
            return
        }
        if (AppLauncher.open(ctx, name)) s.say("खोल रहा हूँ", true) else s.say("$name नहीं मिला", true)
    }

    private fun likeIt() {
        val acc = JarvisAccess.instance
        if (acc == null) {
            s.say("पहले एक्सेसिबिलिटी चालू कीजिए", true)
            return
        }
        s.say(if (acc.clickText("Like")) "लाइक कर दिया" else "लाइक का बटन नहीं मिला", true)
    }

    // "पैकेज इंस्टॉल करो git" या "पैकेज इंस्टॉल करो पाइथन": Termux में pkg install
    private val spoken = mapOf(
            "पैठन" to "python", "पैथन" to "python", "पाइथॉन" to "python", "पायथॉन" to "python", "python" to "python", "git" to "git",
            "पाइथन" to "python", "पायथन" to "python", "गिट" to "git", "नैनो" to "nano", "वीम" to "vim",
            "कर्ल" to "curl", "वगेट" to "wget", "नोडजेएस" to "nodejs", "नोड" to "nodejs", "जावा" to "openjdk-17",
            "रूबी" to "ruby", "गो" to "golang", "रस्ट" to "rust", "एफएफएमपीईजी" to "ffmpeg", "टर्मक्स" to "termux-api",
            "टीमक्स" to "termux-api", "एसएसएच" to "openssh", "ज़िप" to "zip", "जिप" to "zip", "अनजिप" to "unzip",
            "htop" to "htop", "एचटॉप" to "htop", "टमक्स" to "tmux", "ट्मक्स" to "tmux", "क्लैंग" to "clang", "मेक" to "make"
    )

    // आख़िरी बार जो टूल का नाम बोला गया, ताकि "इसको इंस्टॉल करना है" चल सके
    private var lastPkg: String? = null
    private var lastPkgAt = 0L

    private fun rememberPkg(cmd: String) {
        val hit = toolIn(cmd) ?: return
        lastPkg = hit
        lastPkgAt = System.currentTimeMillis()
    }

    // पूरे शब्द से मिलान, ताकि "गो" जैसे छोटे नाम किसी और शब्द के अंदर न पकड़े जाएँ
    private fun toolIn(cmd: String): String? {
        val words = cmd.split(" ")
        return spoken.entries.firstOrNull { e -> words.contains(norm(e.key)) }?.value
    }

    private fun pkgRecent() = lastPkg != null && System.currentTimeMillis() - lastPkgAt < 180_000L

    private fun installPackages(cmd: String) {
        val drop = listOf("पैकेज", "package", "इंस्टॉल", "इनस्टॉल", "install", "करो", "कर", "दो", "जार्विस", "jarvis", "का", "को", "ये", "यह", "और", "भी")
        val names = stripWords(cmd, drop.map { norm(it) }).split(" ")
            .map { w -> spoken.entries.firstOrNull { norm(it.key) == w }?.value ?: w }
            .filter { it.matches(Regex("^[a-z0-9][a-z0-9+._-]{0,39}$")) }
            .distinct()
        val names2 = if (names.isEmpty() && pkgRecent()) listOf(lastPkg!!) else names
        if (names2.isEmpty()) {
            s.say("कौन सा पैकेज इंस्टॉल करूँ? उसका अंग्रेज़ी नाम बोलिए, जैसे git या python", true)
            return
        }
        val list = names2.joinToString(" ")
        termux("pkg install", "pkg install -y $list", "ठीक है, $list इंस्टॉल कर रहा हूँ")
    }

    private fun fallback(raw: String, cmd: String) {
        val answer = Calc.answer(raw.lowercase(Locale.getDefault()).trim())
        if (answer != null) {
            s.say(answer, true)
            return
        }

        val memory = MemoryStore.recall(raw)
        if (memory != null) {
            s.say("आपने बताया था: $memory", false)
            return
        }

        val ag = Agents.active
        if (ag >= 0) {
            val key = AppSettings.geminiKey
            Thread {
                s.say(AgentBrain.think(ctx, key, ag, raw), false)
            }.start()
        } else if (has(cmd, "जार्विस", "जारविस", "जार्वीस", "jarvis", "hello", "हेलो", "सुनो")) {
            s.say("हाँ हूँ", true)
        } else {
            s.say("यह कमांड अभी नहीं है", true)
        }
    }

    private fun remember(raw: String) {
        var content = raw.replace(
            Regex("याद\\s*रख\\S*|remember|जार्विस|jarvis", RegexOption.IGNORE_CASE), " "
        )
        content = content.replace(Regex("\\s+"), " ").trim()
        content = content.removePrefix("कि ").trim().trim('।', '.', ',')

        if (content.isBlank()) {
            s.say("क्या याद रखूँ?", true)
            return
        }
        MemoryStore.add(content)
        s.say("ठीक है, याद रखूँगा: $content", true)
    }

    private fun changeFolder(cmd: String) {
        val filler = setOf(
            "फोल्डर", "folder", "बदलो", "बदल", "दो", "बदलना", "change", "में", "जाओ",
            "करो", "को", "का", "नाम", "जार्विस", "jarvis"
        ).map { norm(it) }.toSet()

        val rest = cmd.split(" ").filter { it.isNotBlank() && it !in filler }.joinToString(" ")

        val dir: String = when {
            rest.isBlank() || has(rest, "होम", "home") -> "~"
            has(rest, "डाउनलोड", "download") -> "~/storage/downloads"
            else -> {
                val name = folderName(rest)
                if (name.isBlank()) {
                    s.say("फोल्डर का नाम समझ नहीं आया", true)
                    return
                }
                // फोल्डर न हो तो बना दो (सिर्फ़ बनाना, कुछ मिटाना नहीं)
                TermuxRunner.run(ctx, "mkdir", "mkdir -p \"\$HOME/$name\"", "~")
                "~/$name"
            }
        }
        AppSettings.termuxDir = dir
        s.say("फोल्डर बदल दिया: $dir", true)
    }

    private fun openPlaceInMaps(command: String) {
        val place = stripWords(norm(command), listOf(
            "लोकेशन", "location", "मैप", "map", "नक्शा", "रास्ता", "लगाओ", "लगा", "खोलो",
            "खोल", "चलो", "जाओ", "दिखाओ", "बताओ", "मुझे", "को", "का", "की", "के", "पर",
            "में", "तक", "जार्विस", "जारविस"
        )).trim()
        if (place.isBlank()) {
            s.say("किस जगह का रास्ता खोलूँ? जगह का नाम बोलिए।", true)
            return
        }
        val destination = place.replace("नौ सारी", "नवसारी")
            .replace("नव सरी", "नवसारी").replace("नवसरी", "नवसारी")
        val uri = android.net.Uri.parse("https://www.google.com/maps/dir/?api=1&destination=" + android.net.Uri.encode(destination))
        try {
            ctx.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, uri)
                .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
            s.say("$destination का रास्ता खोल रहा हूँ।", true)
        } catch (_: Exception) {
            s.say("मैप नहीं खुला। Google Maps इंस्टॉल या अपडेट कीजिए।", true)
        }
    }

    private fun openSettingsScreen(action: String) {
        try {
            val i = android.content.Intent(action)
            i.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
            ctx.startActivity(i)
        } catch (e: Exception) {
            try {
                val i = android.content.Intent(android.provider.Settings.ACTION_SETTINGS)
                i.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                ctx.startActivity(i)
            } catch (e2: Exception) {
                s.say("सेटिंग नहीं खुल पाई", true)
            }
        }
    }

    private fun torch(on: Boolean) {
        try {
            val cm = ctx.getSystemService(Context.CAMERA_SERVICE) as android.hardware.camera2.CameraManager
            var done = false
            for (id in cm.cameraIdList) {
                val ch = cm.getCameraCharacteristics(id)
                val flash = ch.get(android.hardware.camera2.CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
                val back = ch.get(android.hardware.camera2.CameraCharacteristics.LENS_FACING) ==
                    android.hardware.camera2.CameraCharacteristics.LENS_FACING_BACK
                if (flash && back) {
                    cm.setTorchMode(id, on)
                    done = true
                    break
                }
            }
            s.say(
                if (!done) "इस फ़ोन में टॉर्च नहीं मिली"
                else if (on) "टॉर्च चालू" else "टॉर्च बंद",
                true
            )
        } catch (e: Exception) {
            s.say("टॉर्च नहीं चली", true)
        }
    }

    private fun hasWord(cmd: String, w: String): Boolean {
        return cmd.split(" ").contains(norm(w))
    }

}

// Termux में चलने वाली तय स्क्रिप्टें (इनमें कुछ मिटाने वाला कमांड नहीं है)
object Scripts {

    const val UPDATE =
        "export DEBIAN_FRONTEND=noninteractive; pkg update -y && " +
            "apt-get -y -o Dpkg::Options::=--force-confnew upgrade"

    const val BRING_ZIP =
        "F=\$(ls -t \"\$HOME\"/storage/downloads/*.zip 2>/dev/null | head -n 1); " +
            "if [ -z \"\$F\" ]; then echo NOZIP; exit 3; fi; " +
            "cp -f \"\$F\" \"\$PWD\"/ && basename \"\$F\""

    const val UNZIP =
        "F=\$(ls -t *.zip 2>/dev/null | head -n 1); " +
            "if [ -z \"\$F\" ]; then echo NOZIP; exit 3; fi; " +
            "unzip -o \"\$F\" -d \"\${F%.zip}\" >/dev/null && echo \"\$F\""
}
