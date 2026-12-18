package com.jarvis.app

import android.os.Build

import android.accessibilityservice.AccessibilityService
import android.content.Context
import org.json.JSONArray
import java.util.Locale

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

            has(cmd, "फ्लिपकार्ट", "flipkart") && has(cmd, "कार्ट में डालो", "कार्ट में जोड़ो", "add to cart", "कार्ट जोड़ो") -> AppActions.flipkartAddToCart(s)

            has(cmd, "फ्लिपकार्ट", "flipkart") && has(cmd, "खोजो", "खोज", "सर्च", "search", "ढूँढो", "ढूंढो") -> AppActions.flipkartCart(
                ctx, s,
                stripWords(cmd, listOf("फ्लिपकार्ट", "flipkart", "पर", "पे", "में", "खोजो", "खोज", "सर्च", "search", "ढूँढो", "ढूंढो", "करो", "कर", "दो", "को"))
            )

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
