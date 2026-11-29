package com.jarvis.app

import android.net.Uri
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// कमांड समझने के छोटे helper (बोलना या खोलना यहाँ नहीं होता, सिर्फ़ जवाब बनता है)

private val youtubeFiller = listOf(
    "गाना", "गाने", "चलाओ", "चला", "बजाओ", "लगाओ", "सुनाओ", "सुना",
    "youtube", "यूट्यूब", "पर", "पे", "play", "song", "on", "खोलो",
    "open", "jarvis", "जार्विस", "जारविस", "करो", "दो"
)

private val googleFiller = listOf(
    "google", "गूगल", "पर", "पे", "में", "खोजो", "खोज", "सर्च",
    "search", "करो", "कर", "for", "खोलो", "open", "jarvis", "जार्विस", "जारविस"
)

fun hasAny(text: String, vararg words: String): Boolean {
    return words.any { text.contains(it) }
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
