package com.jarvis.app

import android.net.Uri
import java.text.Normalizer
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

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
    "शायरी 1 यहाँ लिखें",
    "शायरी 2 यहाँ लिखें"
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
