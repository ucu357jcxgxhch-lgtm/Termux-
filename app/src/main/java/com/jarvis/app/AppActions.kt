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

    // यूट्यूब में खोजो, पहला उपयुक्त नतीजा खोलो, Play भेजो और player state जाँचो।
    // YouTube UI बदलने या Accessibility बंद होने पर सफलता का झूठा दावा नहीं किया जाता।
    fun ytPlay(ctx: Context, s: JarvisService, query: String) {
        if (query.isBlank()) {
            s.say("कौन सा गाना चलाऊँ?", true)
            return
        }
        val searchQuery = if (query.split(" ").size <= 2) "$query songs" else query
        val (_, url) = youtubeTarget(searchQuery)
        s.say("ठीक है, $searchQuery खोजकर गाना चलाने की कोशिश कर रहा हूँ", true)
        try {
            val i = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            i.setPackage(MediaControl.YOUTUBE)
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            ctx.startActivity(i)
        } catch (e: Exception) {
            if (!MediaControl.openUrl(ctx, url)) {
                s.say("YouTube नहीं खुला", true)
                return
            }
        }
        s.unloadSoon()
        later(6000) {
            val acc = JarvisAccess.instance
            if (acc == null) {
                s.say("YouTube खुल गया, लेकिन गाना चलने की जाँच के लिए Accessibility चालू कीजिए", true)
                return@later
            }
            val bridge = OpenRingMayaBridge(acc)
            val screen = bridge.visibleText()
            if (!screen.contains(query, true) && !screen.contains(searchQuery, true)) {
                s.say("YouTube के खोज नतीजे नहीं दिखे। फोन पर YouTube स्क्रीन जाँचिए।", true)
                return@later
            }

            // पहले खोजे गए शीर्षक/नतीजे को खोलें; उसके बाद media-session Play भेजें।
            val opened = bridge.clickText(query) || bridge.clickText(searchQuery)
            if (!opened) {
                s.say("गाने का नतीजा मिला, लेकिन उसे खोलने वाला बटन नहीं मिला। फोन पर पहला गाना चुनिए।", true)
                return@later
            }
            later(1800) {
                MediaControl.play(ctx)
                later(1800) {
                    val playerText = JarvisAccess.instance?.let { OpenRingMayaBridge(it).visibleText() }.orEmpty()
                    val playingUi = playerText.contains("Pause", true) ||
                        playerText.contains("पॉज़", true) ||
                        playerText.contains("रोकें", true) ||
                        playerText.contains("वीडियो रोकें", true)
                    if (playingUi) {
                        s.say("गाना चल रहा है।", true)
                        JarvisBus.log("जाँच: YouTube player में Pause नियंत्रण मिला")
                    } else {
                        s.say("गाना खोल दिया और Play कमांड भेजी, लेकिन चलने की पुष्टि नहीं मिली। इंटरनेट, आवाज़ और YouTube player जाँचिए।", true)
                        JarvisBus.log("जाँच: YouTube playback की पुष्टि नहीं हुई")
                    }
                }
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
        if (!MediaControl.openApp(ctx, MediaControl.INSTAGRAM)) {
            s.say("इंस्टाग्राम नहीं खुला", true)
            return
        }
        s.unloadSoon()
        later(3500) {
            val acc = JarvisAccess.instance
            if (acc == null) {
                s.say("Accessibility चालू नहीं है, इसलिए खोज पूरी नहीं कर पाया", true)
                return@later
            }
            val job = MayaJobExecutor(acc) { status -> JarvisBus.setStatus(status) }
            val steps = listOf(
                MayaJobExecutor.Step("Instagram खोज खोलना",
                    { it.clickText("Search") || it.clickText("खोज") },
                    { it.visibleText().let { text -> text.contains("Search", true) || text.contains("खोज", true) || text.contains("Explore", true) } }),
                MayaJobExecutor.Step("खोज में लिखना",
                    { it.typeFocused(query) },
                    { it.visibleText().contains(query, true) }),
                MayaJobExecutor.Step("खोज चलाना",
                    { acc.pressEnter() },
                    { it.visibleText().contains(query, true) })
            )
            if (!job.start(steps) { state, message ->
                s.say(if (state == MayaJobExecutor.State.COMPLETED) "Instagram पर खोज पूरी हुई।" else message, true)
            }) s.say("माया का दूसरा काम अभी चल रहा है", true)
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
