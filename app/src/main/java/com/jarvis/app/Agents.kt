package com.jarvis.app

// पाँच एजेंट: नंबर 1 से 5 तक। नाम और शायरी यहीं बदलिए।
// lines में शायरी हो तो एजेंट बुलाने पर उनमें से एक बेतरतीब सुनाई जाती है।
object Agents {
    data class Agent(val num: Int, val name: String, val lines: List<String> = emptyList())

    // जिस एजेंट से अभी बात चल रही है (-1 = कोई नहीं)
    @Volatile var active: Int = -1

    val list = listOf(
        Agent(
            1, "जार्विस", listOf(
                "मैं मशीन हूँ मालिक, पर आपका हर हुक्म दिल से निभाता हूँ।",
                "आप बस कहिए, बाक़ी सब मुझ पर छोड़ दीजिए।",
                "हर मुश्किल का हल है, बस एक आवाज़ की देर है।",
                "वफ़ादारी तारों में नहीं, इरादों में होती है।"
            )
        ),
        Agent(
            2, "ज़ोया", listOf(
                "मुस्कुराइए मालिक, आज का दिन आपका है।",
                "जो ठान लिया वो कर दिखाइए, मैं आपके साथ हूँ।",
                "चाँद भी अकेला नहीं चलता, उसके साथ तारे होते हैं।",
                "हार मत मानना मालिक, जीत थोड़ी ही दूर है।"
            )
        ),
        Agent(3, "लिया"),
        Agent(4, "स्टोन"),
        Agent(
            5, "माया", listOf(
                "हर सुबह नई शुरुआत है, आज कुछ नया कर लीजिए।",
                "जिस दिन खुद पर भरोसा हुआ, सारे रास्ते खुल गए।",
                "थोड़ा रुकिए, गहरी साँस लीजिए, फिर आगे बढ़िए।",
                "आपकी मेहनत की चमक सबको दिखाई देगी।"
            )
        )
    )

    // एजेंट खोलो: वेब पेज में उसका इंटरफ़ेस पूरी स्क्रीन पर आएगा, और शायरी हो तो सुनाएगा
    fun open(s: JarvisService, index: Int) {
        val a = list[index]
        active = index
        JarvisBus.jsRunner?.invoke("kxOpen(${a.num})")
        val line = if (a.lines.isEmpty()) "" else ". " + a.lines.random()
        s.say("${a.name} हाज़िर है$line", true)
    }

    // वाक्य में जिस एजेंट का नाम हो उसका नंबर (0 से 4), नहीं हो तो -1।
    // जार्विस का नाम हर कमांड में आता है, इसलिए उसे यहाँ नहीं गिनते।
    fun find(cmd: String): Int {
        val names = listOf(
            1 to listOf("ज़ोया", "जोया", "zoya"),
            2 to listOf("लिया", "लीया", "liya"),
            3 to listOf("स्टोन", "stone"),
            4 to listOf("माया", "maya")
        )
        for ((idx, words) in names) if (has(cmd, *words.toTypedArray())) return idx
        return -1
    }

    // कमांड में नाम वाला एजेंट, वरना जिससे बात चल रही है वह
    fun target(cmd: String): Int {
        val n = find(cmd)
        return if (n >= 0) n else active
    }

    // एजेंट से बात बंद
    fun close() {
        active = -1
        JarvisBus.jsRunner?.invoke("kxClose()")
    }

    // सब एजेंट बुलाने पर जवाब
    fun callAll(): String {
        return list.joinToString(". ") { "${it.name} हाज़िर" } + ". सब एजेंट तैयार हैं"
    }

    // 1 से 5 के बाहर का नंबर
    fun missing(): String = "इतने एजेंट नहीं हैं, एक से पाँच तक बोलिए"
}
