package com.jarvis.app

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.media.RingtoneManager
import android.net.Uri
import android.net.wifi.WifiManager
import android.location.LocationManager
import android.os.BatteryManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.provider.AlarmClock
import java.io.File
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.Calendar
import java.util.Date
import java.util.Locale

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
