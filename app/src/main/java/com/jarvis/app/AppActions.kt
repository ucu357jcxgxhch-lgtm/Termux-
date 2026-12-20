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

    // यूट्यूब में खोजो, फिर पहला नतीजा दबाओ
    fun ytPlay(ctx: Context, s: JarvisService, query: String) {
        if (query.isBlank()) {
            s.say("कौन सा गाना चलाऊँ?", true)
            return
        }
        // कलाकार का नाम अकेला हो तो खोज को गानों तक सीमित करो।
        val searchQuery = if (query.split(" ").size <= 2) "$query songs" else query
        val (_, url) = youtubeTarget(searchQuery)
        s.say("ठीक है, $searchQuery यूट्यूब पर खोजकर पहला नतीजा खोलने की कोशिश करता हूँ", true)
        try {
            val i = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            i.setPackage(MediaControl.YOUTUBE)
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            ctx.startActivity(i)
        } catch (e: Exception) {
            MediaControl.openUrl(ctx, url)
        }
        s.unloadSoon()
        // YouTube को नतीजे लोड करने का समय दो; धीमे नेटवर्क पर दोबारा कोशिश करो।
        fun tryOpenFirstResult(attempt: Int) {
            later(if (attempt == 0) 5500 else 2500) {
                val acc = JarvisAccess.instance
                if (acc == null) {
                    s.say("YouTube की खोज खुल गई है। पहला गाना अपने आप चुनने के लिए Jarvis की Accessibility चालू कीजिए।", true)
                } else if (acc.clickText(query) || acc.clickText(searchQuery)) {
                    s.say("मिलता-जुलता गाना खोल दिया।", true)
                } else if (attempt < 2) {
                    tryOpenFirstResult(attempt + 1)
                } else {
                    s.say("YouTube पर खोज खुल गई है, लेकिन पहला गाना नहीं दबा पाया। सूची में गाने पर एक बार दबाइए।", true)
                }
            }
        }
        tryOpenFirstResult(0)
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

    // फ्लिपकार्ट में चीज़ खोजो, पहली चुनो, कार्ट में डालो। ऑर्डर अलग से पक्का होगा।
    fun flipkartCart(ctx: Context, s: JarvisService, item: String) {
        if (item.isBlank()) {
            s.say("कौन सी चीज़ मँगाऊँ?", true)
            return
        }
        if (JarvisAccess.instance == null) {
            s.say("पहले एक्सेसिबिलिटी चालू कीजिए", true)
            return
        }
        if (!MediaControl.openApp(ctx, FLIPKART)) {
            s.say("फ्लिपकार्ट ऐप इस फ़ोन में नहीं मिला", true)
            return
        }
        s.say("ठीक है, फ्लिपकार्ट पर $item खोज रहा हूँ", true)
        s.unloadSoon()
        later(4000) { JarvisAccess.instance?.clickDesc("Search") }
        later(5500) { JarvisAccess.instance?.typeText(item) }
        later(6500) { JarvisAccess.instance?.pressEnter() }
        later(10000) {
            val acc = JarvisAccess.instance ?: return@later
            if (!acc.clickText(item)) {
                s.say("नतीजा नहीं दबा पाया, खुद चुनिए", true)
                return@later
            }
        }
        later(14000) {
            val acc = JarvisAccess.instance ?: return@later
            if (acc.clickText("Add to cart") || acc.clickText("ADD TO CART")) {
                orderUntil = System.currentTimeMillis() + 180_000
                s.say("कार्ट में डाल दिया। सामान, कीमत और पता जाँचिए। अंतिम Place Order बटन आप खुद दबाएँ।", true)
            } else {
                s.say("कार्ट का बटन नहीं मिला, खुद देखिए", true)
            }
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
