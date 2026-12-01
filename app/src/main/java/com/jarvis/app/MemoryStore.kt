package com.jarvis.app

// "याद रखो ..." वाली बातें फ़ोन में रखना और बाद में शब्द मिलाकर लौटाना
object MemoryStore {

    private val stop = setOf(
        "क्या", "है", "हैं", "था", "थी", "थे", "मैंने", "मेरा", "मेरी", "मेरे", "कहाँ", "कहां",
        "कौन", "कब", "कैसे", "को", "का", "की", "के", "में", "से", "पर", "और", "तुम", "आप",
        "मुझे", "बताओ", "बता", "याद", "रखा", "रखो", "कि", "यह", "वह", "ये", "वो", "भी", "तो",
        "ने", "हूँ", "हो", "रखी", "रखें", "बात", "जार्विस", "jarvis",
        "what", "where", "is", "the", "a", "my", "did", "i", "me", "tell", "do", "you", "remember"
    ).map { norm(it) }.toSet()

    private fun tokens(text: String): List<String> {
        return norm(text)
            .split(Regex("[^\\p{L}\\p{M}\\p{N}]+"))
            .filter { it.isNotBlank() && it !in stop }
    }

    fun add(text: String) {
        AppSettings.addMemory(text.trim())
    }

    // सवाल से सबसे मिलती-जुलती याद की हुई बात; कुछ न मिले तो null
    fun recall(question: String): String? {
        val q = tokens(question)
        if (q.isEmpty()) return null

        var best: String? = null
        var bestScore = 0
        for (entry in AppSettings.memory()) {
            val e = tokens(entry)
            var score = 0
            for (t in q) {
                val hit = e.any {
                    it == t || (t.length >= 3 && it.length >= 3 && (it.startsWith(t) || t.startsWith(it)))
                }
                if (hit) score++
            }
            // बराबर अंक हों तो बाद की (नई) बात जीतती है
            if (score > 0 && score >= bestScore) {
                best = entry
                bestScore = score
            }
        }
        return best
    }
}
