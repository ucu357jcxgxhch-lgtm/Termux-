package com.jarvis.app

// पाँच एजेंट: नंबर 1 से 5 तक। नाम यहीं बदलिए।
object Agents {
    data class Agent(val num: Int, val name: String)

    val list = listOf(
        Agent(1, "जार्विस"),
        Agent(2, "ज़ोया"),
        Agent(3, "लिया"),
        Agent(4, "स्टोन"),
        Agent(5, "माया")
    )

    // एजेंट खोलो: वेब पेज में उसका इंटरफ़ेस पूरी स्क्रीन पर आएगा
    fun open(s: JarvisService, index: Int) {
        val a = list[index]
        JarvisBus.jsRunner?.invoke("kxOpen(${a.num})")
        s.say("${a.name} का इंटरफ़ेस खुल गया", true)
    }

    // सब एजेंट बुलाने पर जवाब
    fun callAll(): String {
        return list.joinToString(". ") { "${it.name} हाज़िर" } + ". सब एजेंट तैयार हैं"
    }

    // 1 से 5 के बाहर का नंबर
    fun missing(): String = "इतने एजेंट नहीं हैं, एक से पाँच तक बोलिए"
}
