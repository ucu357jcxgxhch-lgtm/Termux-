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

    // किसी एक एजेंट को बुलाने पर जवाब (index 0 से 4)
    fun reply(index: Int): String {
        return "${list[index].name} हाज़िर है, बोलिए"
    }

    // सब एजेंट बुलाने पर जवाब
    fun callAll(): String {
        return list.joinToString(". ") { "${it.name} हाज़िर" } + ". सब एजेंट तैयार हैं"
    }
}
