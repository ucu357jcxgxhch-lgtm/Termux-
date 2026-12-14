package com.jarvis.app

import android.content.Context
import android.content.Intent
import android.net.Uri
import java.util.Calendar
import java.util.Locale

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
