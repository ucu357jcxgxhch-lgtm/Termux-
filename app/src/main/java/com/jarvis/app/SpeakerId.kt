package com.jarvis.app

import android.content.Context
import android.content.res.AssetManager
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

// मालिक की आवाज़ पहचानना: छोटा sherpa-onnx मॉडल (भारी हिंदी मॉडल से अलग, कम मेमोरी)
// लाइब्रेरी/मॉडल न मिले तो ऐप नहीं टूटता, चैट में कारण लिखा आता है।
object SpeakerId {

    private const val SR = 16000
    private val URLS = listOf(
        "https://github.com/k2-fsa/sherpa-onnx/releases/download/speaker-recongition-models/wespeaker_en_voxceleb_CAM%2B%2B.onnx",
        "https://github.com/k2-fsa/sherpa-onnx/releases/download/speaker-recongition-models/3dspeaker_speech_campplus_sv_en_voxceleb_16k.onnx"
    )

    @Volatile private var extractor: Any? = null
    private var failedAt = 0L

    // दूसरा ऐप खुलने पर मेमोरी खाली करने के लिए (अगली बार ज़रूरत पड़ने पर अपने आप फिर खुलेगा)
    @Synchronized
    fun release() {
        val ex = extractor ?: return
        extractor = null
        try { call(ex, "release") } catch (t: Throwable) {}
    }

    fun file(ctx: Context) = File(ctx.filesDir, "spk_model.onnx")

    fun hasModel(ctx: Context): Boolean = file(ctx).let { it.exists() && it.length() > 1_000_000 }

    @Synchronized
    fun prepare(ctx: Context): Boolean {
        if (extractor != null) return true
        // बार-बार फेल होकर समय न खाए
        if (failedAt != 0L && System.currentTimeMillis() - failedAt < 60_000) return false
        val f = file(ctx)
        if (!hasModel(ctx)) {
            if (!download(f)) {
                failedAt = System.currentTimeMillis()
                return false
            }
        }
        return try {
            load(f)
            JarvisBus.log("जाँच: आवाज़ पहचान का मॉडल तैयार")
            true
        } catch (t: Throwable) {
            val c = t.cause ?: t
            JarvisBus.log("जाँच: आवाज़ पहचान नहीं खुली: " + c.javaClass.simpleName + " " + (c.message ?: ""))
            failedAt = System.currentTimeMillis()
            false
        }
    }

    private fun download(dest: File): Boolean {
        JarvisBus.log("जाँच: आवाज़ पहचान का मॉडल उतार रहा हूँ")
        val tmp = File(dest.path + ".part")
        for (u in URLS) {
            try {
                val c = URL(u).openConnection() as HttpURLConnection
                c.connectTimeout = 15000
                c.readTimeout = 30000
                c.instanceFollowRedirects = true
                if (c.responseCode != 200) {
                    JarvisBus.log("जाँच: मॉडल लिंक नहीं चला (" + c.responseCode + ")")
                    c.disconnect()
                    continue
                }
                c.inputStream.use { i -> tmp.outputStream().use { o -> i.copyTo(o) } }
                c.disconnect()
                if (tmp.length() > 1_000_000 && tmp.renameTo(dest)) {
                    JarvisBus.log("जाँच: मॉडल उतर गया (" + dest.length() / 1024 + " KB)")
                    return true
                }
            } catch (e: Exception) {
                JarvisBus.log("जाँच: मॉडल उतारने में गड़बड़: " + (e.message ?: e.javaClass.simpleName))
            }
            tmp.delete()
        }
        return false
    }

    private fun load(f: File) {
        val cfgCls = Class.forName("com.k2fsa.sherpa.onnx.SpeakerEmbeddingExtractorConfig")
        val cfg = cfgCls.getConstructor(
            String::class.java, Int::class.javaPrimitiveType,
            Boolean::class.javaPrimitiveType, String::class.java
        ).newInstance(f.absolutePath, 1, false, "cpu")
        val exCls = Class.forName("com.k2fsa.sherpa.onnx.SpeakerEmbeddingExtractor")
        extractor = exCls.getConstructor(AssetManager::class.java, cfgCls).newInstance(null, cfg)
    }

    private fun call(o: Any, name: String, vararg a: Any?): Any? {
        val m = o.javaClass.methods.first { it.name == name && it.parameterTypes.size == a.size }
        return m.invoke(o, *a)
    }

    // एक बोली की आवाज़ का अंक-समूह (न बन सके तो null)
    @Synchronized
    fun embed(samples: ShortArray): FloatArray? {
        val ex = extractor ?: return null
        return try {
            val f = FloatArray(samples.size) { samples[it] / 32768f }
            val st = call(ex, "createStream")!!
            call(st, "acceptWaveform", f, SR)
            call(st, "inputFinished")
            val ready = call(ex, "isReady", st) as Boolean
            val e = if (ready) call(ex, "compute", st) as FloatArray else null
            try { call(st, "release") } catch (t: Throwable) {}
            e
        } catch (t: Throwable) {
            val c = t.cause ?: t
            JarvisBus.log("जाँच: आवाज़ निकालने में गड़बड़: " + c.javaClass.simpleName + " " + (c.message ?: ""))
            null
        }
    }
}
