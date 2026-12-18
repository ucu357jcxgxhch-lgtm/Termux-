package com.jarvis.app

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Handler
import android.os.Looper

// दूसरे ऐप के अंदर काम: यूट्यूब गाना, इंस्टाग्राम खोज, फ्लिपकार्ट कार्ट।
// ये स्क्रीन के बटन पढ़कर दबाते हैं, इसलिए ऐप अपडेट होने पर टूट सकते हैं।
object AppActions {

    private val ui = Handler(Looper.getMainLooper())
    const val FLIPKART = "com.flipkart.android"

    // फ्लिपकार्ट में कार्ट डालने के बाद कितनी देर तक "ऑर्डर पक्का करो" मान्य है
    private var orderUntil = 0L

    private fun later(ms: Long, f: () -> Unit) {
        ui.postDelayed({ try { f() } catch (e: Exception) {} }, ms)
    }

    // YouTube search, then tap the first actual video card (not arbitrary matching text).
    fun ytPlay(ctx: Context, s: JarvisService, query: String) {
        if (query.isBlank()) {
            s.say("कौन सा गाना चलाऊँ?", true)
            return
        }
        val cleanQuery = query.trim()
            .replace(Regex("(?i)\\b(play|please|song|songs|music|youtube)\\b"), " ")
            .replace(Regex("\\s+"), " ").trim()
        val searchQuery = cleanQuery.ifBlank { query.trim() }
        val (_, url) = youtubeTarget(searchQuery)
        s.say("YouTube पर $searchQuery खोज रहा हूँ। पहला वीडियो पहचानकर चलाऊँगा।", true)
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                .setPackage(MediaControl.YOUTUBE)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            ctx.startActivity(intent)
        } catch (_: Exception) {
            if (!MediaControl.openUrl(ctx, url)) {
                s.say("YouTube नहीं खुल पाया।", true)
                return
            }
        }
        s.unloadSoon()
        later(5500) {
            val acc = JarvisAccess.instance
            if (acc == null) {
                s.say("YouTube खुल गया है, लेकिन Jarvis Accessibility बंद है। इसे चालू करें, फिर गाना बोलें।", true)
                return@later
            }
            val opened = acc.clickFirstYouTubeVideoResult()
            if (!opened) {
                s.say("पहला वीडियो साफ़ पहचान में नहीं आया। गलत वीडियो नहीं दबाया; YouTube में पहला सही गाना टैप करें।", true)
                return@later
            }
            later(900) {
                MediaControl.play(ctx)
                s.say("पहला वीडियो खोल दिया और Play कमांड भेज दी।", true)
            }
        }
    }

    // इंस्टाग्राम खोलो और वहाँ खोजो
    fun instaSearch(ctx: Context, s: JarvisService, query: String) {
        if (query.isBlank()) {
            s.say("क्या खोजूँ?", true)
            return
        }
        if (JarvisAccess.instance == null) {
            s.say("पहले एक्सेसिबिलिटी चालू कीजिए", true)
            return
        }
        s.say("ठीक है, इंस्टाग्राम पर $query खोज रहा हूँ", true)
        MediaControl.openApp(ctx, MediaControl.INSTAGRAM)
        s.unloadSoon()
        later(3500) {
            val acc = JarvisAccess.instance ?: return@later
            if (!acc.clickDesc("Search")) s.say("इंस्टाग्राम की खोज का बटन नहीं मिला", true)
        }
        later(5000) { JarvisAccess.instance?.typeText(query) }
        later(5800) { JarvisAccess.instance?.pressEnter() }
        // खोज के नतीजे में पहली आईडी/प्रोफ़ाइल खोलो
        later(8500) {
            val acc = JarvisAccess.instance ?: return@later
            if (!acc.clickText(query)) s.say("नतीजा नहीं दबा पाया, खुद चुनिए", true)
        }
    }

    // WhatsApp opens a prefilled composer; the user selects recipient and taps Send.
    fun whatsappCompose(ctx: Context, s: JarvisService, message: String) {
        if (message.isBlank()) {
            s.say("क्या संदेश भेजना है? अपना संदेश बोलिए।", true)
            return
        }
        val url = "https://api.whatsapp.com/send?text=" + Uri.encode(message)
        try {
            val i = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                .setPackage("com.whatsapp")
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            ctx.startActivity(i)
            s.unloadSoon()
            s.say("संदेश तैयार है: $message। अब WhatsApp में संपर्क चुनकर भेजने का बटन आप दबाइए।", true)
        } catch (e: Exception) {
            s.say("WhatsApp नहीं खुला। ऐप इंस्टॉल है या नहीं जाँचिए।", true)
        }
    }

    // इंस्टाग्राम में खुले वीडियो/रील पर लाइक दबाओ
    fun instaLike(s: JarvisService) {
        val acc = JarvisAccess.instance
        if (acc == null) {
            s.say("पहले एक्सेसिबिलिटी चालू कीजिए", true)
            return
        }
        s.say(if (acc.clickDesc("Like")) "लाइक कर दिया" else "लाइक का बटन नहीं मिला, पहले वीडियो खोलिए", true)
    }

    // Flipkart: search first; user selects the exact product before adding it.
    fun flipkartCart(ctx: Context, s: JarvisService, item: String) {
        if (item.isBlank()) {
            s.say("कौन सा सामान खोजूँ? नाम बताइए।", true)
            return
        }
        if (!MediaControl.openApp(ctx, FLIPKART)) {
            s.say("फ्लिपकार्ट ऐप नहीं मिला। पहले ऐप इंस्टॉल कीजिए।", true)
            return
        }
        s.say("फ्लिपकार्ट पर $item खोज रहा हूँ। सही सामान, कीमत और रेटिंग देखकर एक प्रोडक्ट खोलिए।", true)
        s.unloadSoon()
        later(3500) {
            val acc = JarvisAccess.instance
            if (acc == null || !(acc.clickDesc("Search") || acc.clickText("Search") || acc.clickText("खोज"))) {
                s.say("खोज बटन नहीं मिला। फ्लिपकार्ट में Search दबाकर सामान का नाम बोलकर फिर कोशिश करें।", true)
                return@later
            }
            later(900) {
                val a = JarvisAccess.instance
                if (a == null || !a.typeText(item)) {
                    s.say("सर्च बॉक्स में नाम नहीं लिख पाया। खुद लिखकर खोजिए।", true)
                    return@later
                }
                later(700) { JarvisAccess.instance?.pressEnter() }
            }
        }
    }

    // User explicitly selects a product first; only then try Add to Cart.
    fun flipkartAddToCart(s: JarvisService) {
        val acc = JarvisAccess.instance
        if (acc == null) {
            s.say("फ्लिपकार्ट में सामान खोलने के बाद Jarvis Accessibility चालू करें।", true)
            return
        }
        val added = acc.clickText("Add to cart") || acc.clickText("ADD TO CART") ||
            acc.clickText("कार्ट में डालें") || acc.clickText("कार्ट में जोड़ें")
        if (added) {
            orderUntil = System.currentTimeMillis() + 180_000
            s.say("सामान कार्ट में डाल दिया। अब कार्ट में मात्रा, कीमत और पता जाँचिए। अंतिम Place Order और भुगतान आप खुद पुष्टि करेंगे।", true)
        } else {
            s.say("Add to Cart बटन नहीं मिला। पहले फ्लिपकार्ट में सही प्रोडक्ट का पेज खोलिए।", true)
        }
    }

    // कार्ट डालने के 3 मिनट के अंदर ही ऑर्डर पक्का होगा
    fun confirmOrder(s: JarvisService) {
        if (System.currentTimeMillis() > orderUntil) {
            s.say("पहले कोई चीज़ कार्ट में डलवाइए, फिर बोलिए", true)
            return
        }
        orderUntil = 0L
        s.say("फ्लिपकार्ट में कार्ट खोलिए। सामान, कीमत, पता और भुगतान जाँचकर अंतिम Place Order बटन आप खुद दबाइए।", true)
    }
}
