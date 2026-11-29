package com.jarvis.app

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.util.Locale

class MainActivity : Activity(), TextToSpeech.OnInitListener {

    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var recognizer: SpeechRecognizer? = null
    private var continuous = false
    private var isListening = false
    private val handler = Handler(Looper.getMainLooper())

    private lateinit var orb: OrbView
    private lateinit var character: CharacterView
    private lateinit var avatarBox: FrameLayout
    private lateinit var settingsPanel: ScrollView
    private lateinit var status: TextView
    private lateinit var logView: TextView
    private lateinit var logScroll: ScrollView
    private lateinit var listenBtn: Button
    private lateinit var settingsBtn: Button

    // यहाँ अपनी 9 शायरी डालें, हर एक नए "..." में
    private val shayari = listOf(
        "शायरी 1 यहाँ लिखें",
        "शायरी 2 यहाँ लिखें"
    )

    companion object {
        private const val REQ_MIC = 101
        private const val PREFS = "jarvis"
        private const val KEY_AVATAR = "avatar"
    }

    // ---- शुरुआत ----

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildUi()

        val saved = getSharedPreferences(PREFS, MODE_PRIVATE)
            .getString(KEY_AVATAR, "orb") ?: "orb"
        setAvatar(saved, false)

        tts = TextToSpeech(this, this)
    }

    private fun buildUi() {
        status = TextView(this).apply {
            text = "Jarvis online"
            textSize = 22f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            setPadding(0, 0, 0, 8)
        }

        orb = OrbView(this)
        character = CharacterView(this).apply { visibility = View.GONE }

        avatarBox = FrameLayout(this).apply {
            addView(orb, FrameLayout.LayoutParams(-1, -1))
            addView(character, FrameLayout.LayoutParams(-1, -1))
        }

        settingsPanel = buildSettingsPanel().apply { visibility = View.GONE }

        val contentBox = FrameLayout(this).apply {
            addView(avatarBox, FrameLayout.LayoutParams(-1, -1))
            addView(settingsPanel, FrameLayout.LayoutParams(-1, -1))
        }

        listenBtn = makeButton("सुनना चालू करो") { toggleListening() }
        settingsBtn = makeButton("सेटिंग") { toggleSettings() }
        val stopBtn = makeButton("बंद करो") { tts?.stop() }

        val bottomRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            addView(settingsBtn, weightParams())
            addView(stopBtn, weightParams())
        }

        logView = TextView(this).apply {
            textSize = 15f
            setTextColor(0xFFB0B0B0.toInt())
            setPadding(8, 8, 8, 8)
        }
        logScroll = ScrollView(this).apply { addView(logView) }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.BLACK)
            setPadding(24, 48, 24, 24)
            addView(status)
            addView(
                contentBox,
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f)
            )
            addView(
                listenBtn,
                LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
            )
            addView(bottomRow)
            addView(
                logScroll,
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(90))
            )
        }
        setContentView(root)
    }

    private fun makeButton(label: String, action: () -> Unit): Button {
        return Button(this).apply {
            text = label
            setOnClickListener { action() }
        }
    }

    private fun weightParams(): LinearLayout.LayoutParams {
        return LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
    }

    private fun dp(v: Int): Int {
        return (v * resources.displayMetrics.density).toInt()
    }

    // ---- सेटिंग पैनल ----

    private fun buildSettingsPanel(): ScrollView {
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, 16, 0, 16)
            addView(sectionLabel("बातचीत"))
            addView(makeButton("हाँ हूँ") { say("हाँ हूँ", true) })
            addView(makeButton("शायरी सुनाओ") { sayRandomShayari() })
            addView(sectionLabel("किरदार"))
            addView(makeButton("गोला") { setAvatar("orb", true) })
            addView(makeButton("लड़की") { setAvatar("girl", true) })
            addView(makeButton("लड़का") { setAvatar("boy", true) })
            addView(sectionLabel("वीडियो (YouTube / Instagram)"))
            addView(makeButton("वीडियो चलाओ / रोको") { videoPlayPause() })
            addView(makeButton("अगला वीडियो") { videoNext() })
            addView(makeButton("पिछला वीडियो") { videoPrevious() })
            addView(sectionLabel("ऐप"))
            addView(makeButton("YouTube खोलो") { openApp(MediaControl.YOUTUBE, "यूट्यूब") })
            addView(makeButton("Instagram खोलो") { openApp(MediaControl.INSTAGRAM, "इंस्टाग्राम") })
            addView(makeButton("वापस") { toggleSettings() })
        }
        return ScrollView(this).apply { addView(col) }
    }

    private fun sectionLabel(text: String): TextView {
        return TextView(this).apply {
            this.text = text
            textSize = 14f
            setTextColor(0xFF7FD6C2.toInt())
            setPadding(8, 24, 8, 4)
        }
    }

    private fun toggleSettings() {
        val open = settingsPanel.visibility != View.VISIBLE
        settingsPanel.visibility = if (open) View.VISIBLE else View.GONE
        avatarBox.visibility = if (open) View.GONE else View.VISIBLE
        settingsBtn.text = if (open) "वापस" else "सेटिंग"
    }

    // ---- वीडियो और ऐप ----

    private fun videoPlayPause() {
        MediaControl.playPause(this)
        say("वीडियो चलाया या रोका", true)
    }

    private fun videoNext() {
        MediaControl.next(this)
        say("अगला वीडियो", true)
    }

    private fun videoPrevious() {
        MediaControl.previous(this)
        say("पिछला वीडियो", true)
    }

    // true लौटाए तो कमांड पूरा हो गया
    private fun handleVideo(cmd: String): Boolean {
        return when {
            hasAny(cmd, "अगला", "अगली", "next", "आगे") -> { videoNext(); true }
            hasAny(cmd, "पिछला", "पिछली", "previous", "पीछे") -> { videoPrevious(); true }
            hasAny(cmd, "चलाओ", "चला", "रोको", "रोकें", "pause", "play") -> { videoPlayPause(); true }
            else -> false
        }
    }

    private fun openApp(packageName: String, name: String) {
        if (MediaControl.openApp(this, packageName)) {
            say("$name खोल रहा हूँ", true)
        } else {
            say("$name ऐप इस फ़ोन में नहीं मिला", true)
        }
    }

    // ---- गोला / लड़की / लड़का ----

    private fun setAvatar(kind: String, announce: Boolean) {
        if (kind == "orb") {
            orb.visibility = View.VISIBLE
            character.visibility = View.GONE
            saveAvatar("orb")
            if (announce) say("गोला हाज़िर है", true)
            return
        }

        val loaded = character.load(if (kind == "girl") "girl" else "boy")
        if (!loaded) {
            if (announce) say("इसकी तस्वीर अभी ऐप में नहीं है", true)
            return
        }

        orb.visibility = View.GONE
        character.visibility = View.VISIBLE
        saveAvatar(kind)
        if (announce) {
            say(if (kind == "girl") "लड़की हाज़िर है" else "लड़का हाज़िर है", true)
        }
    }

    private fun saveAvatar(kind: String) {
        getSharedPreferences(PREFS, MODE_PRIVATE)
            .edit()
            .putString(KEY_AVATAR, kind)
            .apply()
    }

    // ---- हालत (गोला और किरदार दोनों साथ बदलते हैं) ----

    private fun setMode(m: OrbView.Mode) {
        orb.mode = m
        character.mode = m
    }

    private fun settleMode() {
        if (tts?.isSpeaking == true) return
        setMode(if (isListening) OrbView.Mode.LISTENING else OrbView.Mode.IDLE)
    }

    // ---- बोलना ----

    override fun onInit(code: Int) {
        if (code != TextToSpeech.SUCCESS) {
            setStatus("आवाज़ शुरू नहीं हो पाई")
            return
        }

        val result = tts?.setLanguage(Locale("hi", "IN"))
        if (result == TextToSpeech.LANG_MISSING_DATA ||
            result == TextToSpeech.LANG_NOT_SUPPORTED
        ) {
            tts?.setLanguage(Locale.US)
            setStatus("Hindi आवाज़ नहीं मिली, English में बोलूँगा")
        }

        tts?.setSpeechRate(0.95f)
        tts?.setPitch(1.1f)
        tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                handler.post { setMode(OrbView.Mode.SPEAKING) }
            }

            override fun onDone(utteranceId: String?) {
                handler.postDelayed({
                    settleMode()
                    if (continuous && tts?.isSpeaking != true) startListening()
                }, 400)
            }

            override fun onStop(utteranceId: String?, interrupted: Boolean) {
                handler.postDelayed({ settleMode() }, 300)
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {}
        })
        ttsReady = true

        // शुरुआत में: greeting, फिर एक शायरी
        say("Jarvis online", true)
        sayRandomShayari()
    }

    private fun say(text: String, flush: Boolean = false) {
        log("Jarvis: $text")
        if (!ttsReady) {
            setStatus("आवाज़ तैयार हो रही है...")
            return
        }
        // बोलते समय माइक बंद, ताकि अपनी आवाज़ न सुने
        recognizer?.cancel()
        isListening = false

        val mode = if (flush) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
        tts?.speak(text, mode, null, "jarvis-" + System.nanoTime())
        setMode(OrbView.Mode.SPEAKING)
    }

    private fun sayRandomShayari() {
        if (shayari.isEmpty()) return
        say(shayari.random(), false)
    }

    // ---- सुनना ----

    private fun hasMicPermission(): Boolean {
        return checkSelfPermission(Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
    }

    private fun toggleListening() {
        if (continuous) stopContinuous() else startContinuous()
    }

    private fun startContinuous() {
        if (!hasMicPermission()) {
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), REQ_MIC)
            return
        }
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            setStatus("इस फ़ोन में सुनने की सुविधा नहीं है")
            return
        }
        continuous = true
        listenBtn.text = "सुनना बंद करो"
        startListening()
    }

    private fun stopContinuous() {
        continuous = false
        listenBtn.text = "सुनना चालू करो"
        handler.removeCallbacksAndMessages(null)
        recognizer?.cancel()
        isListening = false
        settleMode()
        setStatus("सुनना बंद है")
    }

    private fun startListening() {
        if (!continuous || isListening) return

        if (tts?.isSpeaking == true) {
            scheduleRestart(500)
            return
        }

        if (recognizer == null) {
            recognizer = SpeechRecognizer.createSpeechRecognizer(this).apply {
                setRecognitionListener(listener)
            }
        }

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
            )
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "hi-IN")
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }

        isListening = true
        setMode(OrbView.Mode.LISTENING)
        setStatus("सुन रहा हूँ...")
        recognizer?.startListening(intent)
    }

    private fun scheduleRestart(delayMs: Long) {
        handler.postDelayed({ startListening() }, delayMs)
    }

    private val listener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {}
        override fun onBeginningOfSpeech() {}
        override fun onRmsChanged(rmsdB: Float) {}
        override fun onBufferReceived(buffer: ByteArray?) {}
        override fun onEndOfSpeech() {}
        override fun onPartialResults(partialResults: Bundle?) {}
        override fun onEvent(eventType: Int, params: Bundle?) {}

        override fun onError(error: Int) {
            isListening = false
            settleMode()
            when (error) {
                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> {
                    stopContinuous()
                    say("माइक की अनुमति नहीं है", true)
                }
                SpeechRecognizer.ERROR_NO_MATCH,
                SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> scheduleRestart(300)
                else -> {
                    recognizer?.destroy()
                    recognizer = null
                    scheduleRestart(1500)
                }
            }
        }

        override fun onResults(results: Bundle?) {
            isListening = false
            settleMode()
            val text = results
                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                ?.firstOrNull()

            if (text.isNullOrBlank()) {
                scheduleRestart(300)
                return
            }
            log("तुम: $text")
            handleCommand(text)
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQ_MIC) {
            if (grantResults.isNotEmpty() &&
                grantResults[0] == PackageManager.PERMISSION_GRANTED
            ) {
                startContinuous()
            } else {
                say("माइक की अनुमति चाहिए", true)
            }
        }
    }

    // ---- कमांड ----

    private fun handleCommand(raw: String) {
        val cmd = raw.lowercase(Locale.getDefault()).trim()

        if (hasAny(cmd, "सुनना बंद", "बातचीत बंद", "stop listening", "exit")) {
            say("ठीक है, अब नहीं सुनूँगा", true)
            stopContinuous()
            return
        }

        // वीडियो के कमांड पहले; न समझें तो आगे की शर्तें देखी जाएँ
        if (hasAny(cmd, "वीडियो", "video", "रील", "reel") && handleVideo(cmd)) {
            if (continuous) scheduleRestart(600)
            return
        }

        when {
            hasAny(cmd, "चुप", "रुको") -> tts?.stop()

            hasAny(cmd, "इंस्टाग्राम", "इंस्टा", "instagram") ->
                openApp(MediaControl.INSTAGRAM, "इंस्टाग्राम")

            // गाने का नाम पहले, ताकि "गाना लड़की..." से किरदार न बदल जाए
            hasAny(cmd, "गाना", "गाने", "song", "youtube", "यूट्यूब") -> {
                val (spoken, url) = youtubeTarget(cmd)
                say(spoken, true)
                openUrl(url)
            }

            hasAny(cmd, "गोला", "गोल", "orb") -> setAvatar("orb", true)

            hasAny(cmd, "लड़की", "लडकी", "girl") -> setAvatar("girl", true)

            hasAny(cmd, "लड़का", "लडका", "boy") -> setAvatar("boy", true)

            hasAny(cmd, "समय", "टाइम", "time") ->
                say("अभी समय है " + timeText(), true)

            hasAny(cmd, "तारीख", "तिथि", "date") ->
                say("आज " + dateText() + " है", true)

            hasAny(cmd, "शायरी", "शेर", "shayari") -> sayRandomShayari()

            hasAny(cmd, "गूगल", "google") -> {
                val (spoken, url) = googleTarget(cmd)
                say(spoken, true)
                openUrl(url)
            }

            else -> {
                val answer = Calc.answer(cmd)
                when {
                    answer != null -> say(answer, true)
                    hasAny(cmd, "जार्विस", "जारविस", "जार्वीस", "jarvis", "hello", "हेलो", "सुनो") ->
                        say("हाँ हूँ", true)
                    else -> say("मुझे यह समझ नहीं आया", true)
                }
            }
        }

        if (continuous) scheduleRestart(600)
    }

    private fun openUrl(url: String) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (e: Exception) {
            say("यह खोल नहीं पाया", true)
        }
    }

    // ---- स्क्रीन और बंद होना ----

    private fun setStatus(text: String) {
        status.text = text
    }

    private fun log(line: String) {
        logView.append(line + "\n")
        logScroll.post { logScroll.fullScroll(ScrollView.FOCUS_DOWN) }
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        recognizer?.destroy()
        tts?.stop()
        tts?.shutdown()
        super.onDestroy()
    }
}
