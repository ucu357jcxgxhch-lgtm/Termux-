package com.jarvis.app

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import org.json.JSONObject
import org.vosk.Model
import org.vosk.Recognizer
import org.vosk.android.SpeechService
import java.io.File
import java.net.URL
import java.util.Locale
import java.util.zip.ZipInputStream

// UI तक खबर पहुँचाने का पुल। MainActivity खुली हो, तभी उसे दिखाया जाता है
object JarvisBus {
    interface Ui {
        fun onLog(line: String)
        fun onMode(mode: OrbView.Mode)
        fun onAvatar(kind: String)
        fun onStatus(text: String)
    }

    @Volatile
    var ui: Ui? = null
    private val main = Handler(Looper.getMainLooper())

    fun log(line: String) { main.post { ui?.onLog(line) } }
    fun mode(m: OrbView.Mode) { main.post { ui?.onMode(m) } }
    fun avatar(kind: String) { main.post { ui?.onAvatar(kind) } }
    fun status(text: String) { main.post { ui?.onStatus(text) } }
}

// 24 घंटे चलने वाली सेवा: माइक कभी नहीं रुकता, ऑफ़लाइन Wake Word पहचानता है
class JarvisService : Service(), TextToSpeech.OnInitListener {

    private val main = Handler(Looper.getMainLooper())
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var model: Model? = null
    private var speech: SpeechService? = null
    private var running = false
    private var awaitingUntil = 0L

    // यहाँ अपनी 9 शायरी डालें, हर एक नए "..." में
    private val shayari = listOf(
        "शायरी 1 यहाँ लिखें",
        "शायरी 2 यहाँ लिखें"
    )

    companion object {
        private const val CHANNEL = "jarvis_listen"
        private const val NOTE_ID = 1
        private const val SAMPLE_RATE = 16000.0f
        private const val MODEL_URL =
            "https://alphacephei.com/vosk/models/vosk-model-small-hi-0.22.zip"
    }

    override fun onCreate() {
        super.onCreate()
        makeChannel()
        tts = TextToSpeech(this, this)
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForeground(NOTE_ID, notification("Jarvis तैयार हो रहा है"))

        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            report("माइक की अनुमति नहीं है")
            stopSelf()
            return START_NOT_STICKY
        }

        if (!running) {
            running = true
            loadModelAndListen()
        }
        return START_STICKY
    }

    override fun onDestroy() {
        speech?.stop()
        speech?.shutdown()
        speech = null
        tts?.stop()
        tts?.shutdown()
        running = false
        super.onDestroy()
    }

    // ---- नोटिफिकेशन ----

    private fun makeChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            val ch = NotificationChannel(CHANNEL, "Jarvis सुनना", NotificationManager.IMPORTANCE_LOW)
            getSystemService(NotificationManager::class.java).createNotificationChannel(ch)
        }
    }

    private fun notification(text: String): Notification {
        return Notification.Builder(this, CHANNEL)
            .setContentTitle("Jarvis")
            .setContentText(text)
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setOngoing(true)
            .build()
    }

    private fun report(text: String) {
        JarvisBus.status(text)
        main.post {
            getSystemService(NotificationManager::class.java).notify(NOTE_ID, notification(text))
        }
    }

    // ---- मॉडल: पहले अंदर के टुकड़ों से, नहीं मिले तो इंटरनेट से ----

    private fun loadModelAndListen() {
        Thread {
            try {
                val dir = File(filesDir, "model")
                if (!File(dir, "am").exists()) {
                    if (hasAssetParts()) extractFromAssets(dir) else downloadAndUnzip(dir)
                }
                report("ऑफ़लाइन मॉडल लोड हो रहा है...")
                model = Model(dir.absolutePath)
                main.post { startMic() }
            } catch (e: Exception) {
                report("मॉडल नहीं खुला: ${e.message}")
                running = false
            }
        }.start()
    }

    private fun hasAssetParts(): Boolean {
        return try {
            assets.open("model_part_00").close()
            true
        } catch (e: Exception) {
            false
        }
    }

    private fun extractFromAssets(target: File) {
        report("मॉडल अंदर से खुल रहा है...")
        val zipFile = File(filesDir, "model.zip")
        zipFile.outputStream().use { out ->
            var i = 0
            while (true) {
                val part = try {
                    assets.open("model_part_%02d".format(i))
                } catch (e: Exception) {
                    null
                } ?: break
                part.use { it.copyTo(out) }
                i++
            }
        }
        unzip(zipFile, target)
        zipFile.delete()
    }

    private fun downloadAndUnzip(target: File) {
        report("आवाज़ का मॉडल डाउनलोड हो रहा है...")
        val zipFile = File(filesDir, "model.zip")
        URL(MODEL_URL).openStream().use { input ->
            zipFile.outputStream().use { out -> input.copyTo(out) }
        }
        unzip(zipFile, target)
        zipFile.delete()
    }

    private fun unzip(zipFile: File, target: File) {
        ZipInputStream(zipFile.inputStream()).use { zin ->
            var entry = zin.nextEntry
            while (entry != null) {
                // ऊपर का फ़ोल्डर नाम हटाकर सीधे model के अंदर रखते हैं
                val rel = entry.name.substringAfter('/', "")
                if (rel.isNotEmpty()) {
                    val out = File(target, rel)
                    if (entry.isDirectory) {
                        out.mkdirs()
                    } else {
                        out.parentFile?.mkdirs()
                        out.outputStream().use { zin.copyTo(it) }
                    }
                }
                zin.closeEntry()
                entry = zin.nextEntry
            }
        }
    }

    private fun startMic() {
        val m = model ?: return
        speech = SpeechService(Recognizer(m, SAMPLE_RATE), SAMPLE_RATE)
        speech?.startListening(voskListener)
        JarvisBus.mode(OrbView.Mode.LISTENING)
        report("सुन रहा हूँ... (हमेशा चालू)")
        say("${AppSettings.name(this)} online", true)
    }

    // ---- माइक से मिली बात ----

    private val voskListener = object : org.vosk.android.RecognitionListener {
        override fun onPartialResult(hypothesis: String?) {}

        override fun onResult(hypothesis: String?) {
            handleRecognized(textOf(hypothesis))
        }

        override fun onFinalResult(hypothesis: String?) {}

        override fun onError(exception: Exception?) {
            report("माइक में दिक्कत: ${exception?.message}")
        }

        override fun onTimeout() {}
    }

    private fun textOf(json: String?): String {
        return try {
            JSONObject(json ?: "").optString("text", "")
        } catch (e: Exception) {
            ""
        }
    }

    private fun handleRecognized(raw: String) {
        // Jarvis खुद बोल रहा हो, तो उसकी अपनी आवाज़ को कमांड न माने
        if (raw.isBlank() || tts?.isSpeaking == true) return
        logLine("तुम: $raw")

        val text = raw.lowercase(Locale.getDefault()).trim()
        val wake = AppSettings.wakeWord(this).lowercase(Locale.getDefault()).trim()
        val now = System.currentTimeMillis()
        val hasWake = wake.isNotEmpty() && text.contains(wake)

        when {
            hasWake -> {
                val rest = text.replace(wake, "").trim()
                if (rest.isEmpty()) {
                    awaitingUntil = now + 8000
                    say("हाँ, बोलो", true)
                } else {
                    awaitingUntil = 0
                    handleCommand(rest)
                }
            }
            now < awaitingUntil || AppSettings.autoListen(this) -> {
                awaitingUntil = 0
                handleCommand(text)
            }
        }
    }

    // ---- कमांड ----

    private fun handleCommand(cmd: String) {
        if (hasAny(cmd, "वीडियो", "video", "रील", "reel") && handleVideo(cmd)) return

        when {
            hasAny(cmd, "चुप", "रुको") -> tts?.stop()

            hasAny(cmd, "इंस्टाग्राम", "इंस्टा", "instagram") ->
                openApp(MediaControl.INSTAGRAM, "इंस्टाग्राम")

            hasAny(cmd, "गाना", "गाने", "song", "youtube", "यूट्यूब") -> {
                val (spoken, url) = youtubeTarget(cmd)
                say(spoken, true)
                openUrl(url)
            }

            hasAny(cmd, "गोला", "गोल", "orb") -> setAvatar("orb")

            hasAny(cmd, "लड़की", "लडकी", "girl") -> setAvatar("girl")

            hasAny(cmd, "लड़का", "लडका", "boy") -> setAvatar("boy")

            hasAny(cmd, "समय", "टाइम", "time") ->
                say("अभी समय है " + timeText(), true)

            hasAny(cmd, "तारीख", "तिथि", "date") ->
                say("आज " + dateText() + " है", true)

            hasAny(cmd, "शायरी", "शेर", "shayari") -> say(shayari.random(), false)

            hasAny(cmd, "गूगल", "google") -> {
                val (spoken, url) = googleTarget(cmd)
                say(spoken, true)
                openUrl(url)
            }

            else -> {
                val answer = Calc.answer(cmd)
                when {
                    answer != null -> say(answer, true)
                    hasAny(cmd, "जार्विस", "जारविस", "jarvis", "हेलो", "hello") -> say("हाँ हूँ", true)
                    else -> say("मुझे यह समझ नहीं आया", true)
                }
            }
        }
    }

    private fun handleVideo(cmd: String): Boolean {
        return when {
            hasAny(cmd, "अगला", "अगली", "next", "आगे") -> {
                MediaControl.next(this)
                say("अगला वीडियो", true)
                true
            }
            hasAny(cmd, "पिछला", "पिछली", "previous", "पीछे") -> {
                MediaControl.previous(this)
                say("पिछला वीडियो", true)
                true
            }
            hasAny(cmd, "चलाओ", "चला", "रोको", "रोकें", "pause", "play") -> {
                MediaControl.playPause(this)
                say("वीडियो चलाया या रोका", true)
                true
            }
            else -> false
        }
    }

    private fun openApp(pkg: String, name: String) {
        val intent = packageManager.getLaunchIntentForPackage(pkg)
        if (intent == null) {
            say("$name ऐप इस फ़ोन में नहीं मिला", true)
            return
        }
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        startActivity(intent)
        say("$name खोल रहा हूँ", true)
    }

    private fun openUrl(url: String) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (e: Exception) {
            say("यह खोल नहीं पाया", true)
        }
    }

    private fun setAvatar(kind: String) {
        AppSettings.setAvatar(this, kind)
        JarvisBus.avatar(kind)
        say(
            when (kind) {
                "girl" -> "लड़की हाज़िर है"
                "boy" -> "लड़का हाज़िर है"
                else -> "गोला हाज़िर है"
            },
            true
        )
    }

    // ---- बोलना ----

    private fun logLine(line: String) {
        JarvisBus.log(line)
        AppSettings.addHistory(this, line)
    }

    private fun say(text: String, flush: Boolean) {
        logLine("${AppSettings.name(this)}: $text")
        if (!ttsReady) return

        val params = Bundle()
        params.putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, AppSettings.volume(this) / 100f)
        val mode = if (flush) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
        tts?.speak(text, mode, params, "j-" + System.nanoTime())
    }

    override fun onInit(status: Int) {
        if (status != TextToSpeech.SUCCESS) return

        val locale = if (AppSettings.language(this) == "en") Locale.US else Locale("hi", "IN")
        tts?.setLanguage(locale)

        val savedVoice = AppSettings.voice(this)
        if (savedVoice.isNotEmpty()) {
            tts?.voices?.firstOrNull { it.name == savedVoice }?.let { tts?.setVoice(it) }
        }
        tts?.setSpeechRate(0.95f)
        tts?.setPitch(1.1f)

        // लाइट का रंग बदलने के लिए: बोलते समय लाल, बाद में सुनने वाला रंग
        tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                JarvisBus.mode(OrbView.Mode.SPEAKING)
            }

            override fun onDone(utteranceId: String?) {
                if (tts?.isSpeaking != true) JarvisBus.mode(OrbView.Mode.LISTENING)
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                JarvisBus.mode(OrbView.Mode.LISTENING)
            }
        })
        ttsReady = true
    }

    private fun hasAny(text: String, vararg words: String): Boolean {
        return words.any { text.contains(it) }
    }
}
