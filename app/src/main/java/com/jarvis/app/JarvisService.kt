package com.jarvis.app

import android.Manifest
import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.graphics.drawable.Icon
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import org.json.JSONObject
import org.vosk.Model
import org.vosk.Recognizer
import org.vosk.SpeakerModel
import java.util.Locale
import java.util.concurrent.Executors
import kotlin.math.max

// हमेशा चलने वाली सेवा: माइक कभी बंद नहीं होता (सिर्फ़ तब जब आप खुद "सुनना बंद" कहें)
class JarvisService : Service() {

    companion object {
        @Volatile var instance: JarvisService? = null
        const val ACTION_STOP = "com.jarvis.app.STOP"
        const val ACTION_RESUME = "com.jarvis.app.RESUME"
        private const val CHANNEL = "jarvis_listen"
        private const val NOTIF_ID = 7
        private const val WAKE_MS = 60 * 60 * 1000L     // वेक-लॉक 1 घंटे का, वॉचडॉग हर 5 मिनट में फिर लेता है
        private const val TICK_MS = 60 * 1000L
        private const val IDLE_UNLOAD_MS = 120_000L   // इतनी देर बात न हो तो भारी मॉडल मेमोरी से हटाओ
        private const val COLD_MIN_FRAMES = 12        // मॉडल बंद हो तो इससे छोटी आवाज़ (खाँसी, खटका) पर मॉडल न खोलो
        private const val FRAME = 320            // 20 मिलीसेकंड
        private const val PREROLL = 15           // बोलने से पहले की 300 मिलीसेकंड
        private const val END_FRAMES = 22        // चुप्पी इतनी देर रहे तो बात खत्म (~0.45 सेकंड)
        private const val MIN_FRAMES = 8         // इससे छोटी आवाज़ शोर मानी जाती है
        private val HALLUCINATIONS = listOf("thank you", "thanks for watching", "subtitles", "धन्यवाद")
    }

    private val main = Handler(Looper.getMainLooper())
    private var worker = Executors.newSingleThreadExecutor()

    private var voice: VoiceOut? = null
    private var router: Router? = null
    private var overlay: EdgeOverlay? = null
    private var wake: PowerManager.WakeLock? = null
    private var audioThread: Thread? = null

    @Volatile private var alive = false
    @Volatile private var paused = false      // दूसरा ऐप खुला है, सुनना रुका है
    @Volatile private var loaded = false       // भारी मॉडल अभी मेमोरी में है
    @Volatile private var unloadNow = false    // दूसरा ऐप खुला: मॉडल तुरंत हटाओ
    private var lastUse = 0L
    @Volatile private var geminiOffUntil = 0L   // Gemini फेल हुआ तो कुछ देर न आज़माओ, वरना हर बात पर इंतज़ार
    @Volatile private var groqBadKey = ""     // जिस चाबी पर Groq ने 401 दिया, उसे दोबारा न भेजो
    @Volatile private var lastFrameAt = 0L      // माइक से आख़िरी बार आवाज़ का टुकड़ा कब आया
    @Volatile private var peakLevel = 0.0       // पिछली जाँच के बाद का सबसे ऊँचा आवाज़-स्तर
    @Volatile private var reopenMic = false
    private var deadTicks = 0
    private var beatTicks = 0
    @Volatile private var wantLoad = false   // क्लाउड फेल हुआ: अगली बार के लिए ऑफ़लाइन मॉडल अभी खोलो
    @Volatile private var light = false       // हल्का मोड: भारी मॉडल नहीं खुले, आवाज़ Groq से लिखी जाती है
    private val pauseLock = Any()
    @Volatile private var ignoreUntil = 0L

    private var model: Model? = null
    private var spkModel: SpeakerModel? = null
    private var recGrammar: Recognizer? = null
    private var recFree: Recognizer? = null

    // आवाज़ सिखाने की हालत
    @Volatile private var enrolling = false
    private val enrollVecs = ArrayList<FloatArray>()
    @Volatile private var enrollDeadline = 0L
    @Volatile private var lastNagAt = 0L

    // ---- सेवा का जीवन ----

    override fun onCreate() {
        super.onCreate()
        AppSettings.init(this)
        // जाँच: अगर ऐप कोई गड़बड़ी से बंद हो तो उसका नाम हिस्ट्री में लिख दो
        val old = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { t, e ->
            try {
                AppSettings.crashNow("जाँच: क्रैश हुआ: " + e.javaClass.simpleName + " " + (e.message ?: "") + ", " + timeText())
            } catch (x: Throwable) {
            }
            old?.uncaughtException(t, e)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        AppSettings.init(this)
        // जाँच: सेवा कब और क्यों शुरू हुई (intent null = सिस्टम ने दोबारा शुरू की)
        JarvisBus.log("जाँच: सेवा शुरू हुई, " + (if (intent == null) "सिस्टम ने दोबारा शुरू की" else "ऐप या बटन से") + ", " + timeText())
        logExitReasons()

        if (intent?.action == ACTION_STOP) {
            AppSettings.alwaysOn = false
            stopEverything()
            stopSelf()
            return START_NOT_STICKY
        }

        if (!goForeground()) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (!alive) startEverything()
        if (intent?.action == ACTION_RESUME) resumeListening()
        return START_STICKY
    }

    // Android 11+: पिछली बार प्रक्रिया क्यों मरी, सिस्टम खुद बताता है। नई वजह एक बार ही दिखती है
    @SuppressLint("NewApi")
    private fun logExitReasons() {
        if (Build.VERSION.SDK_INT < 30) return
        try {
            val am = getSystemService(ACTIVITY_SERVICE) as android.app.ActivityManager
            val sp = getSharedPreferences("jarvis_exit", MODE_PRIVATE)
            val seen = sp.getLong("ts", 0L)
            var newest = seen
            for (r in am.getHistoricalProcessExitReasons(packageName, 0, 5).reversed()) {
                if (r.timestamp <= seen) continue
                if (r.timestamp > newest) newest = r.timestamp
                JarvisBus.log(
                    "जाँच: पिछली बार बंद होने की वजह: " + exitName(r.reason) +
                        " (कोड " + r.reason + "), " + (r.description ?: "") +
                        ", importance=" + r.importance
                )
            }
            if (newest > seen) sp.edit().putLong("ts", newest).apply()
        } catch (e: Throwable) {
        }
    }

    @SuppressLint("NewApi")
    private fun exitName(c: Int): String {
        return when (c) {
            android.app.ApplicationExitInfo.REASON_EXIT_SELF -> "खुद बंद (EXIT_SELF)"
            android.app.ApplicationExitInfo.REASON_SIGNALED -> "सिस्टम ने मारा (SIGNALED)"
            android.app.ApplicationExitInfo.REASON_LOW_MEMORY -> "मेमोरी कम (LOW_MEMORY)"
            android.app.ApplicationExitInfo.REASON_CRASH -> "क्रैश (CRASH)"
            android.app.ApplicationExitInfo.REASON_CRASH_NATIVE -> "नेटिव क्रैश (CRASH_NATIVE)"
            android.app.ApplicationExitInfo.REASON_ANR -> "ANR (अटक गया)"
            android.app.ApplicationExitInfo.REASON_INITIALIZATION_FAILURE -> "शुरू नहीं हो पाई (INITIALIZATION_FAILURE)"
            android.app.ApplicationExitInfo.REASON_PERMISSION_CHANGE -> "अनुमति बदली (PERMISSION_CHANGE)"
            android.app.ApplicationExitInfo.REASON_EXCESSIVE_RESOURCE_USAGE -> "ज़्यादा संसाधन (EXCESSIVE_RESOURCE_USAGE)"
            android.app.ApplicationExitInfo.REASON_USER_REQUESTED -> "आपने बंद किया (USER_REQUESTED)"
            android.app.ApplicationExitInfo.REASON_USER_STOPPED -> "यूज़र ने रोका (USER_STOPPED)"
            android.app.ApplicationExitInfo.REASON_DEPENDENCY_DIED -> "निर्भर सेवा मरी (DEPENDENCY_DIED)"
            android.app.ApplicationExitInfo.REASON_OTHER -> "अन्य (OTHER)"
            android.app.ApplicationExitInfo.REASON_UNKNOWN -> "अज्ञात (UNKNOWN)"
            android.app.ApplicationExitInfo.REASON_FREEZER -> "फ्रीज़र ने रोका (FREEZER)"
            else -> "कोड $c"
        }
    }

    override fun onDestroy() {
        JarvisBus.log("जाँच: सेवा बंद हुई, " + timeText())
        stopEverything()
        super.onDestroy()
    }

    // ऐप स्वाइप करके हटाने पर भी सेवा 2 सेकंड बाद दोबारा शुरू हो जाए
    override fun onTaskRemoved(rootIntent: Intent?) {
        try {
            val am = getSystemService(ALARM_SERVICE) as AlarmManager
            val pi = PendingIntent.getService(
                this, 2, Intent(this, JarvisService::class.java),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            am.set(AlarmManager.ELAPSED_REALTIME_WAKEUP, SystemClock.elapsedRealtime() + 2000, pi)
        } catch (e: Exception) {
            JarvisBus.lastError = "दोबारा शुरू करने का शेड्यूल नहीं हुआ"
        }
        super.onTaskRemoved(rootIntent)
    }

    // ---- 24 घंटे चालू रखने के लिए वॉचडॉग ----
    // हर 5 मिनट: वेक-लॉक दोबारा लो और सुनने वाला थ्रेड मर जाए तो दोबारा शुरू करो
    private val keepHandler = Handler(Looper.getMainLooper())
    private val keepTick = object : Runnable {
        override fun run() {
            if (!alive) return
            try {
                wake?.let { if (!it.isHeld) it.acquire(WAKE_MS) }
            } catch (e: Exception) {
            }
            if (AppSettings.edgeLight) main.post { checkOverlay() }

            // माइक सच में सुन रहा है या सिस्टम ने चुप कर दिया? (देर तक कुछ न बोलने पर कमांड न सुनने की वजह खोजने के लिए)
            val sinceFrame = SystemClock.elapsedRealtime() - lastFrameAt
            val peak = peakLevel
            peakLevel = 0.0
            if (!paused && lastFrameAt != 0L && sinceFrame > 90_000) {
                JarvisBus.log("जाँच: माइक से आवाज़ आना रुक गया था, माइक दोबारा खोल रहा हूँ")
                reopenMic = true
            }
            deadTicks = if (peak < 1.0) deadTicks + 1 else 0
            if (!paused && deadTicks >= 3) {
                deadTicks = 0
                JarvisBus.log("जाँच: माइक 3 मिनट से बिल्कुल सन्नाटा दे रहा है (शायद सिस्टम ने चुप किया), दोबारा खोल रहा हूँ")
                reopenMic = true
            }
            beatTicks++
            if (beatTicks >= 10) {
                beatTicks = 0
                JarvisBus.log("जाँच: ज़िंदा हूँ, माइक का स्तर %.0f, मेमोरी %s, %s".format(Locale.US, peak, memText(), timeText()))
            }

            val t = audioThread
            if (!paused && (t == null || !t.isAlive)) {
                JarvisBus.log("जाँच: सुनने वाला थ्रेड रुका था, दोबारा शुरू किया")
                audioThread = Thread({ audioMain() }, "jarvis-audio").also { it.start() }
            }
            keepHandler.postDelayed(this, TICK_MS)
        }
    }

    private fun buildNotif(): Notification {
        val fl = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        val open = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), fl)
        val stop = PendingIntent.getService(
            this, 1, Intent(this, JarvisService::class.java).setAction(ACTION_STOP), fl
        )
        val b = Notification.Builder(this, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setContentIntent(open)
            .setOngoing(true)
        if (paused) {
            val resume = PendingIntent.getService(
                this, 4, Intent(this, JarvisService::class.java).setAction(ACTION_RESUME), fl
            )
            b.setContentTitle("Jarvis रुका हुआ है").setContentText("दूसरा ऐप खुला है, सुनना बंद है")
            b.addAction(
                Notification.Action.Builder(
                    Icon.createWithResource(this, android.R.drawable.ic_media_play), "सुनना शुरू करो", resume
                ).build()
            )
        } else {
            b.setContentTitle("Jarvis सुन रहा है").setContentText("माइक चालू है")
        }
        b.addAction(
            Notification.Action.Builder(
                Icon.createWithResource(this, android.R.drawable.ic_media_pause), "बंद करो", stop
            ).build()
        )
        return b.build()
    }

    private fun updateNotif() {
        try {
            (getSystemService(NOTIFICATION_SERVICE) as NotificationManager).notify(NOTIF_ID, buildNotif())
        } catch (e: Exception) {
        }
    }

    // दूसरा ऐप खुलते ही: सुनना रोको और मॉडल की मेमोरी खाली करो, वरना फ़ोन Jarvis को मार देता है
    fun pauseForApp() {
        if (!alive || paused) return
        paused = true
        JarvisBus.log("जाँच: दूसरा ऐप खुला, सुनना रोका और मेमोरी खाली की, " + timeText())
        JarvisBus.setStatus("सुनना रुका है, फिर चालू करने के लिए Jarvis खोलें")
        JarvisBus.setMode(OrbView.Mode.IDLE)
        main.post { updateNotif() }
        Thread({
            try { audioThread?.join(2500) } catch (e: Exception) {}
            closeModels(true)
        }, "jarvis-pause").start()
    }

    // Jarvis खोलने पर या सूचना के "सुनना शुरू करो" से दोबारा सुनना शुरू
    fun resumeListening() {
        if (!alive || !paused) return
        Thread({
            try { audioThread?.join(5000) } catch (e: Exception) {}
            var go = false
            synchronized(pauseLock) {
                if (paused && alive) {
                    paused = false
                    go = true
                }
            }
            if (go) {
                JarvisBus.log("जाँच: सुनना फिर शुरू, " + timeText())
                JarvisBus.setStatus("मॉडल तैयार हो रहे हैं...")
                main.post { updateNotif() }
                audioThread = Thread({ audioMain("फिर से सुन रहा हूँ") }, "jarvis-audio").also { it.start() }
            }
        }, "jarvis-resume").start()
    }

    // सब मॉडल बंद करो (दो जगह से एक साथ बंद न हों, इसलिए ताले के अंदर)
    private fun closeModels(onlyIfPaused: Boolean = false) {
        synchronized(pauseLock) {
            if (!onlyIfPaused || paused) {
                try { recGrammar?.close() } catch (e: Throwable) {}
                try { recFree?.close() } catch (e: Throwable) {}
                try { spkModel?.close() } catch (e: Throwable) {}
                try { model?.close() } catch (e: Throwable) {}
                recGrammar = null
                recFree = null
                spkModel = null
                model = null
                loaded = false
            }
        }
    }

    private fun goForeground(): Boolean {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            JarvisBus.lastError = "माइक की अनुमति नहीं है"
            return false
        }

        val nm = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        val ch = NotificationChannel(CHANNEL, "Jarvis सुन रहा है", NotificationManager.IMPORTANCE_LOW)
        nm.createNotificationChannel(ch)

        val n = buildNotif()

        return try {
            if (Build.VERSION.SDK_INT >= 29) {
                startForeground(NOTIF_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE)
            } else {
                startForeground(NOTIF_ID, n)
            }
            true
        } catch (e: Exception) {
            JarvisBus.lastError = "सेवा शुरू नहीं हो पाई: " + (e.message ?: "")
            false
        }
    }

    private fun startEverything() {
        alive = true
        instance = this
        JarvisBus.running = true
        worker = Executors.newSingleThreadExecutor()

        val pm = getSystemService(POWER_SERVICE) as PowerManager
        wake = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "jarvis:listen").also {
            try {
                it.acquire(WAKE_MS)
            } catch (e: Exception) {
            }
        }
        keepHandler.removeCallbacks(keepTick)
        keepHandler.postDelayed(keepTick, TICK_MS)
        HeartbeatReceiver.schedule(this)

        voice = VoiceOut(this) { speaking -> onSpeaking(speaking) }
        router = Router(this)

        val ov = EdgeOverlay(this)
        overlay = ov
        JarvisBus.overlay = ov
        if (AppSettings.edgeLight) checkOverlay()

        JarvisBus.setMode(OrbView.Mode.IDLE)
        JarvisBus.setStatus("मॉडल तैयार हो रहे हैं...")

        audioThread = Thread({ audioMain() }, "jarvis-audio").also { it.start() }
        Thread({
            Thread.sleep(8000)
            JarvisBus.log("जाँच: Jarvis की मेमोरी अभी " + memText())
        }, "jarvis-mem0").start()
        if (AppSettings.voiceLockActive()) Thread({ SpeakerId.prepare(this) }, "jarvis-spk").start()
    }

    private fun stopEverything() {
        if (!alive && instance == null) return
        alive = false
        keepHandler.removeCallbacks(keepTick)
        if (!AppSettings.alwaysOn) HeartbeatReceiver.cancel(this)
        try {
            audioThread?.join(1500)
        } catch (e: Exception) {
        }

        paused = false
        closeModels()

        voice?.shutdown()
        voice = null
        overlay?.hide()
        overlay = null
        JarvisBus.overlay = null

        try {
            wake?.let { if (it.isHeld) it.release() }
        } catch (e: Exception) {
        }
        wake = null

        worker.shutdownNow()
        JarvisBus.running = false
        JarvisBus.setMode(OrbView.Mode.IDLE)
        JarvisBus.setStatus("सुनना बंद है")
        instance = null
        try {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } catch (e: Exception) {
        }
    }

    // ---- दूसरों के लिए ----

    fun say(text: String, quick: Boolean) {
        JarvisBus.log("Jarvis: $text")
        voice?.speak(text, quick)
    }

    // स्क्रीन से लिखकर दिया गया कमांड
    fun typed(text: String) {
        JarvisBus.log("तुम: $text")
        main.post { router?.handleText(text) }
    }

    fun stopSpeaking() {
        voice?.stop()
    }

    fun stopListeningSoon() {
        AppSettings.alwaysOn = false
        main.postDelayed({
            stopEverything()
            stopSelf()
        }, 2200)
    }

    private var ovWarned = false

    private fun checkOverlay() {
        val ov = overlay ?: return
        if (ov.isShowing()) return
        if (!ov.canShow()) {
            if (!ovWarned) {
                ovWarned = true
                JarvisBus.log("जाँच: किनारे की रोशनी बंद है, फ़ोन सेटिंग में Jarvis को \"दूसरे ऐप के ऊपर दिखाओ\" की अनुमति दीजिए")
            }
            return
        }
        if (!ov.show()) JarvisBus.log("जाँच: " + JarvisBus.lastError)
    }

    fun refreshOverlay() {
        main.post {
            if (AppSettings.edgeLight) checkOverlay() else overlay?.hide()
        }
    }

    fun launchCamera(mode: String) {
        try {
            val i = Intent(this, CameraActivity::class.java)
            i.putExtra("mode", mode)
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            startActivity(i)
        } catch (e: Exception) {
            say("कैमरा नहीं खुल पाया, ऐप खोलकर फिर कहिए", true)
        }
    }

    fun startVoiceEnroll() {
        enrollVecs.clear()
        if (!SpeakerId.hasModel(this)) say("पहले आवाज़ पहचान का छोटा मॉडल उतार रहा हूँ, थोड़ा रुकिए", true)
        Thread({
            if (!SpeakerId.prepare(this)) {
                say("आवाज़ पहचान नहीं खुली, चैट में कारण देखिए", true)
            } else {
                enrolling = true
                enrollDeadline = SystemClock.elapsedRealtime() + 90_000
                say("ठीक है, अब तीन अलग-अलग वाक्य बोलिए, हर वाक्य पाँच सेकंड का रखिए", true)
            }
        }, "jarvis-enroll").start()
    }

    fun onTermuxResult(label: String, exit: Int, out: String, err: String, errmsg: String) {
        JarvisBus.log("Termux[$label] exit=$exit " + (err.ifBlank { out }).take(120))
        if (errmsg.isNotBlank()) {
            say("Termux में गड़बड़ हुई", true)
            JarvisBus.lastError = errmsg
            return
        }
        when (label) {
            "update" -> say(if (exit == 0) "पैकेज अपडेट पूरा हो गया" else "अपडेट में गड़बड़ हुई", true)
            "bring" -> when {
                out.contains("NOZIP") -> say("डाउनलोड में कोई ज़िप फाइल नहीं मिली", true)
                exit == 0 -> say("ज़िप फाइल फोल्डर में आ गई", true)
                else -> say("ज़िप लाने में गड़बड़ हुई", true)
            }
            "unzip" -> when {
                out.contains("NOZIP") -> say("इस फोल्डर में कोई ज़िप फाइल नहीं है", true)
                exit == 0 -> say("ज़िप खुल गई", true)
                else -> say("ज़िप खोलने में गड़बड़ हुई", true)
            }
            else -> {}
        }
    }

    private fun onSpeaking(speaking: Boolean) {
        if (speaking) {
            JarvisBus.setMode(OrbView.Mode.SPEAKING)
        } else {
            ignoreUntil = SystemClock.elapsedRealtime() + 350
            JarvisBus.setMode(OrbView.Mode.IDLE)
        }
    }

    // ---- सुनने का मुख्य चक्र ----

    private fun audioMain(announce: String? = "Jarvis online") {
        // भारी मॉडल यहाँ नहीं खोलते: माइक चालू रहता है, मॉडल तभी खुलता है जब आप बोलें
        if (!paused) {
            JarvisBus.setStatus("मैं सुन रहा हूँ")
            if (announce != null) say(announce, true)
        }
        try {
            listenLoop()
        } catch (e: Throwable) {
            JarvisBus.lastError = "सुनने का चक्र रुका: " + (e.message ?: e.javaClass.simpleName)
            JarvisBus.setStatus("सुनना रुक गया")
        }
        // लोड होते समय रोक लग गई हो तो अभी-अभी लोड हुए मॉडल भी तुरंत छोड़ दो
        if (paused) closeModels(true)
    }

    // दूसरा ऐप खुलते ही बुलाओ: सुनने वाला धागा मॉडल हटा देगा (माइक चालू रहता है)
    fun unloadSoon() {
        if (loaded) unloadNow = true
        // आवाज़ पहचान का छोटा मॉडल भी हटाओ, मेमोरी का हाल चैट में दिखाओ
        Thread({
            val before = memText()
            SpeakerId.release()
            JarvisBus.log("जाँच: दूसरा ऐप खुला, Jarvis की मेमोरी $before → " + memText())
        }, "jarvis-mem").start()
    }

    private fun memText(): String {
        return try {
            val am = getSystemService(android.content.Context.ACTIVITY_SERVICE) as android.app.ActivityManager
            val mi = am.getProcessMemoryInfo(intArrayOf(android.os.Process.myPid()))[0]
            (mi.totalPss / 1024).toString() + " MB"
        } catch (e: Throwable) {
            "पता नहीं"
        }
    }

    private fun ensureModels() {
        if (loaded) return
        JarvisBus.setStatus("मॉडल खुल रहे हैं...")
        loadModels()
        loaded = model != null
        JarvisBus.setStatus("मैं सुन रहा हूँ")
    }

    // पूरी रिकॉर्डिंग एक साथ पहचानो (मॉडल अभी-अभी खुला हो तब): (तय कमांड वाला, खुला वाला)
    private fun decodeBatch(samples: ShortArray): Pair<String, String> {
        try { recGrammar?.reset() } catch (e: Throwable) {}
        try { recFree?.reset() } catch (e: Throwable) {}
        var i = 0
        while (i < samples.size) {
            val n = minOf(4000, samples.size - i)
            val chunk = samples.copyOfRange(i, i + n)
            try { recGrammar?.acceptWaveForm(chunk, n) } catch (e: Throwable) {}
            try { recFree?.acceptWaveForm(chunk, n) } catch (e: Throwable) {}
            i += n
        }
        val g = try { recGrammar?.finalResult ?: "" } catch (e: Throwable) { "" }
        val f = try { recFree?.finalResult ?: "" } catch (e: Throwable) { "" }
        return Pair(g, f)
    }

    private fun loadModels() {
        // हल्का मोड (सिर्फ़ तब जब आपने "हल्का मोड चालू" कहा हो, Groq की चाबी हो और आवाज़-ताला बंद हो):
        // ~300 MB वाला Vosk मॉडल खोलते ही नहीं, ताकि फ़ोन मेमोरी कम पड़ने पर Jarvis को न मारे
        val wasLight = light
        light = AppSettings.lightMode &&
            (AppSettings.groqKey.isNotBlank() || AppSettings.geminiKey.isNotBlank())
        if (light) {
            if (!wasLight) JarvisBus.log("जाँच: हल्का मोड चालू, भारी मॉडल नहीं खोला, बोली इंटरनेट (Groq/Gemini) से लिखी जाएगी")
            return
        }
        try {
            val dir = ModelStore.voskDir(this)
            if (dir != null) {
                val m = Model(dir.absolutePath)
                model = m
                recGrammar = Recognizer(m, 16000f, Phrases.grammarJson())
                JarvisBus.voskReady = true

                val spkDir = ModelStore.spkDir(this)
                if (spkDir != null) {
                    val sm = SpeakerModel(spkDir.absolutePath)
                    spkModel = sm
                    recFree = Recognizer(m, 16000f, sm)
                    JarvisBus.spkReady = true
                } else {
                    recFree = Recognizer(m, 16000f)
                }
            } else {
                JarvisBus.lastError = "Vosk हिंदी मॉडल ऐप में नहीं मिला"
            }
        } catch (e: Throwable) {
            JarvisBus.lastError = "मॉडल खुले नहीं: " + (e.message ?: e.javaClass.simpleName)
        }
    }

    @SuppressLint("MissingPermission")
    private fun openRecord(): AudioRecord? {
        val min = AudioRecord.getMinBufferSize(
            16000, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT
        )
        val size = max(min, 16000 * 2)
        for (src in intArrayOf(MediaRecorder.AudioSource.VOICE_RECOGNITION, MediaRecorder.AudioSource.MIC)) {
            try {
                val r = AudioRecord(
                    src, 16000, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, size
                )
                if (r.state == AudioRecord.STATE_INITIALIZED) {
                    r.startRecording()
                    if (r.recordingState == AudioRecord.RECORDSTATE_RECORDING) return r
                }
                r.release()
            } catch (e: Exception) {
            }
        }
        return null
    }

    private fun feed(buf: ShortArray, n: Int) {
        try {
            recGrammar?.acceptWaveForm(buf, n)
            recFree?.acceptWaveForm(buf, n)
        } catch (e: Throwable) {
        }
    }

    private fun listenLoop() {
        val frame = ShortArray(FRAME)
        val preroll = Array(PREROLL) { ShortArray(FRAME) }
        var prePos = 0
        var preCount = 0

        val utter = ShortArray(16000 * 12)
        var uLen = 0

        var inSpeech = false
        var voicedRun = 0
        var silenceRun = 0
        var speechFrames = 0
        var frameNo = 0
        var handled = false
        var noise = 250.0
        var rec: AudioRecord? = null

        while (alive && !paused) {
            if (rec == null) {
                rec = openRecord()
                if (rec == null) {
                    Thread.sleep(1000)
                    continue
                }
            }

            if (reopenMic) {
                reopenMic = false
                try { rec.stop() } catch (e: Exception) {}
                try { rec.release() } catch (e: Exception) {}
                rec = null
                continue
            }

            val n = rec.read(frame, 0, FRAME)
            if (n <= 0) {
                // माइक अटका तो फिर से खोलो (बंद नहीं रहने देते)
                try { rec.stop() } catch (e: Exception) {}
                try { rec.release() } catch (e: Exception) {}
                rec = null
                Thread.sleep(300)
                continue
            }

            val now = SystemClock.elapsedRealtime()
            lastFrameAt = now
            val lv0 = AudioUtil.rms(frame, n)
            if (lv0 > peakLevel) peakLevel = lv0

            // भारी मॉडल सिर्फ़ ज़रूरत भर मेमोरी में रहे: कुछ देर बात न हो या दूसरा ऐप खुले तो खाली करो
            if (loaded && !inSpeech && (unloadNow || now - lastUse > IDLE_UNLOAD_MS)) {
                unloadNow = false
                closeModels()
                JarvisBus.log("जाँच: भारी मॉडल बंद किया, मेमोरी खाली, " + timeText())
            }

            // क्लाउड फेल हुआ था: अब चुपचाप ऑफ़लाइन मॉडल खोलो ताकि अगला कमांड तेज़ चले
            if (wantLoad && !loaded && !inSpeech) {
                wantLoad = false
                ensureModels()
                lastUse = SystemClock.elapsedRealtime()
            }

            // आवाज़ सीखना बहुत देर चले तो रद्द
            if (enrolling && now > enrollDeadline) {
                enrolling = false
                say("आवाज़ सीखना रद्द किया", true)
            }

            // अपनी ही आवाज़ न सुनें
            if (voice?.speaking == true || now < ignoreUntil) {
                inSpeech = false
                voicedRun = 0
                uLen = 0
                handled = false
                preCount = 0
                continue
            }

            val level = AudioUtil.rms(frame, n)
            val loud = level > max(noise * 3.0, 500.0)

            if (!inSpeech) {
                System.arraycopy(frame, 0, preroll[prePos], 0, n)
                prePos = (prePos + 1) % PREROLL
                if (preCount < PREROLL) preCount++

                if (!loud) {
                    noise = (noise * 0.98 + level * 0.02).coerceIn(80.0, 1500.0)
                    voicedRun = 0
                    continue
                }
                voicedRun++
                if (voicedRun >= 2) {
                    inSpeech = true
                    silenceRun = 0
                    speechFrames = voicedRun
                    frameNo = 0
                    handled = false
                    uLen = 0

                    try { recGrammar?.reset() } catch (e: Throwable) {}
                    try { recFree?.reset() } catch (e: Throwable) {}

                    // बोलने से ठीक पहले का हिस्सा भी जोड़ो
                    val start = if (preCount < PREROLL) 0 else prePos
                    for (k in 0 until preCount) {
                        val f = preroll[(start + k) % PREROLL]
                        if (uLen + FRAME <= utter.size) {
                            System.arraycopy(f, 0, utter, uLen, FRAME)
                            uLen += FRAME
                        }
                        feed(f, FRAME)
                    }
                    JarvisBus.setMode(OrbView.Mode.LISTENING)
                }
                continue
            }

            // बोलने के बीच
            if (uLen + n <= utter.size) {
                System.arraycopy(frame, 0, utter, uLen, n)
                uLen += n
            }
            feed(frame, n)
            frameNo++
            if (loud) {
                silenceRun = 0
                speechFrames++
            } else {
                silenceRun++
            }

            // आधी बात पर तुरंत चलाना (आवाज़-लॉक बंद हो तब ही, वरना पहले आवाज़ जाँचनी होती है)
            if (!handled && frameNo % 5 == 0 && !enrolling && !AppSettings.voiceLockActive() && !AppSettings.needWake) {
                val partial = try {
                    JSONObject(recGrammar?.partialResult ?: "{}").optString("partial", "")
                } catch (e: Throwable) {
                    ""
                }
                val act = if (partial.isBlank()) null else Phrases.instant(partial)
                if (act != null) {
                    handled = true
                    JarvisBus.log("तुम: $partial")
                    main.post { router?.runAct(act) }
                }
            }

            val tooLong = uLen >= utter.size - FRAME
            if (silenceRun >= END_FRAMES || tooLong) {
                val samples = utter.copyOf(uLen)
                val wasHandled = handled
                val frames = speechFrames
                var gJson = ""
                var fJson = ""
                var skip = false
                if (loaded) {
                    // मॉडल खुला था: बोलते समय ही फ़ीड हो चुका है
                    gJson = try { recGrammar?.finalResult ?: "" } catch (e: Throwable) { "" }
                    fJson = try { recFree?.finalResult ?: "" } catch (e: Throwable) { "" }
                } else if (frames >= COLD_MIN_FRAMES &&
                    AppSettings.geminiKey.isNotBlank() &&
                    SystemClock.elapsedRealtime() > geminiOffUntil &&
                    !enrolling
                ) {
                    // मॉडल बंद है पर Gemini चालू है: मॉडल खोले बिना सीधे क्लाउड से लिखवाओ (तेज़)
                } else if (frames >= COLD_MIN_FRAMES) {
                    // मॉडल बंद था: अभी खोलो और पूरी रिकॉर्डिंग एक साथ पहचानो (कुछ सेकंड लगते हैं)
                    ensureModels()
                    val r = decodeBatch(samples)
                    gJson = r.first
                    fJson = r.second
                } else {
                    skip = true
                }
                lastUse = SystemClock.elapsedRealtime()

                inSpeech = false
                voicedRun = 0
                silenceRun = 0
                uLen = 0
                handled = false
                preCount = 0
                JarvisBus.setMode(OrbView.Mode.IDLE)

                if (!skip && !wasHandled && frames >= MIN_FRAMES) {
                    try {
                        worker.execute {
                            try {
                                process(samples, gJson, fJson, frames)
                            } catch (e: Throwable) {
                                JarvisBus.lastError = "कमांड में गड़बड़: " + (e.message ?: "")
                            }
                        }
                    } catch (e: Exception) {
                    }
                }
            }
        }

        try { rec?.stop() } catch (e: Exception) {}
        try { rec?.release() } catch (e: Exception) {}
    }

    // ---- एक पूरी बात का हिसाब ----

    private fun spkVector(json: String): FloatArray? {
        return try {
            val arr = JSONObject(json).optJSONArray("spk") ?: return null
            FloatArray(arr.length()) { arr.getDouble(it).toFloat() }
        } catch (e: Exception) {
            null
        }
    }

    private fun textOf(json: String): String {
        return try {
            JSONObject(json).optString("text", "")
        } catch (e: Exception) {
            ""
        }
    }

    private val wakeRe = Regex("maya|माया|माय|मया", RegexOption.IGNORE_CASE)

    private fun wakeOk(text: String): Boolean {
        if (!AppSettings.needWake || enrolling) return true
        if (wakeRe.containsMatchIn(text)) return true
        JarvisBus.log("जाँच: \"जार्विस\" नहीं बोला गया, अनदेखा किया")
        return false
    }

    private fun process(samples: ShortArray, gJson: String, fJson: String, frames: Int) {
        if (paused) return
        val t0 = SystemClock.elapsedRealtime()
        val spk = spkVector(fJson)

        // 1. आवाज़ सीखना
        if (enrolling) {
            handleEnroll(samples, frames)
            return
        }

        // 2. क्या यह मालिक की आवाज़ है?
        if (AppSettings.voiceLockActive()) {
            val owner = AppSettings.ownerVoice
            if (owner != null) {
                if (frames < 25) {
                    JarvisBus.log("आवाज़ बहुत छोटी थी, अनदेखा किया")
                    return
                }
                if (!SpeakerId.prepare(this)) {
                    JarvisBus.log("जाँच: आवाज़ पहचान तैयार नहीं, सुरक्षा के लिए कमांड रोका")
                    return
                }
                val e = SpeakerId.embed(samples)
                if (e == null || e.size != owner.size) {
                    JarvisBus.log("जाँच: आवाज़ का मिलान नहीं हो पाया, कमांड रोका")
                    return
                }
                val d = AudioUtil.cosineDistance(owner, e)
                if (d > AppSettings.voiceThreshold / 100.0) {
                    JarvisBus.log("अनजान आवाज़ (दूरी %.2f), अनदेखा किया".format(Locale.US, d))
                    return
                }
            }
        }

        // 3. तय कमांड, तुरंत (ऑफ़लाइन)
        val g = textOf(gJson)
        if (g.isNotBlank() && !g.contains("[unk]")) {
            val act = Phrases.instant(g)
            if (act != null && !wakeOk(g)) return
            if (act != null) {
                JarvisBus.log("तुम: $g")
                main.post { router?.runAct(act) }
                return
            }
        }

        // 4. बाकी सब: Groq Whisper, न चले तो ऑफ़लाइन लिखा हुआ
        var text: String? = null
        val key = AppSettings.groqKey
        if (key.isNotBlank() && key != groqBadKey) {
            JarvisBus.log("जाँच: बोली पकड़ी, Groq को भेज रहा हूँ")
            val r = GroqClient.transcribe(key, AudioUtil.wav(samples, samples.size))
            val got = r.text
            if (got != null) {
                text = got
                JarvisBus.lastError = ""
                if (got.isBlank()) JarvisBus.log("जाँच: Groq ने कुछ लिखकर नहीं दिया")
            } else {
                JarvisBus.lastError = r.error ?: ""
                JarvisBus.log("जाँच: Groq की गड़बड़: " + (r.error ?: "अज्ञात"))
                if ((r.error ?: "").contains("401")) groqBadKey = key
            }
        }

        // Groq न चले या चाबी न हो तो Gemini से बोली लिखवाओ
        val gKey = AppSettings.geminiKey
        if (text.isNullOrBlank() && gKey.isNotBlank() && SystemClock.elapsedRealtime() > geminiOffUntil) {
            JarvisBus.log("जाँच: बोली पकड़ी, Gemini को भेज रहा हूँ")
            val g = GeminiClient.transcribe(gKey, AudioUtil.wav(samples, samples.size))
            val got = g.text
            if (got != null) {
                if (got.isNotBlank() && !got.contains("[खाली]")) {
                    text = got
                    JarvisBus.lastError = ""
                } else {
                    JarvisBus.log("जाँच: Gemini को साफ़ बोली नहीं मिली")
                }
            } else {
                JarvisBus.lastError = g.error ?: ""
                JarvisBus.log("जाँच: Gemini की गड़बड़: " + (g.error ?: "अज्ञात"))
                geminiOffUntil = SystemClock.elapsedRealtime() + 120_000
                JarvisBus.log("जाँच: Gemini 2 मिनट के लिए रोका, तब तक ऑफ़लाइन लिखा हुआ चलेगा")
            }
        } else if (light && key.isBlank() && gKey.isBlank()) {
            JarvisBus.log("जाँच: Groq/Gemini की चाबी खाली है, सेटिंग में डालकर सेव दबाइए")
        }
        if (text.isNullOrBlank() && !loaded && !light) wantLoad = true
        if (text.isNullOrBlank()) {
            val offline = textOf(fJson)
            if (offline.isNotBlank()) text = offline
        }

        val finalText: String = text ?: ""
        if (finalText.isBlank()) {
            if (key.isBlank() && gKey.isBlank() && !JarvisBus.voskReady) nag()
            return
        }

        val low = finalText.lowercase(Locale.ROOT).trim()
        if (low.length < 2 || HALLUCINATIONS.any { low == it || low == "$it." }) return

        if (!wakeOk(finalText)) return
        JarvisBus.log("तुम: $finalText  (समझने में %.1f सेकंड)".format(Locale.US, (SystemClock.elapsedRealtime() - t0) / 1000.0))
        val commandText = finalText.replace(Regex("(?i)^\\s*(maya|माया|माय|मया)[, ]*"), "").trim()
        if (commandText.isBlank()) return
        main.post { router?.handleText(commandText) }
    }

    private fun handleEnroll(samples: ShortArray, frames: Int) {
        if (frames < 100) {
            say("थोड़ा लंबा वाक्य बोलिए", true)
            return
        }
        val spk = SpeakerId.embed(samples)
        if (spk == null) {
            say("आवाज़ समझ नहीं आई, फिर बोलिए", true)
            return
        }
        enrollVecs.add(spk)
        if (enrollVecs.size < 3) {
            say("ठीक है, अब अगला वाक्य", true)
            return
        }
        val avg = AudioUtil.mean(enrollVecs)
        enrolling = false
        if (avg != null) {
            AppSettings.ownerVoice = avg
            say("आपकी आवाज़ याद कर ली। अब सिर्फ़ आपकी आवाज़ पर चलूँगा", true)
        } else {
            say("आवाज़ याद नहीं हो पाई, फिर कोशिश कीजिए", true)
        }
    }

    // सुनने का कोई साधन नहीं हो तो मिनट में एक बार बताओ
    private fun nag() {
        val now = SystemClock.elapsedRealtime()
        if (now - lastNagAt < 60_000) return
        lastNagAt = now
        say("सुनने का कोई साधन तैयार नहीं है, सेटिंग में Groq की चाबी डालिए", true)
    }
}
