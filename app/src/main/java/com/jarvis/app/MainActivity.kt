package com.jarvis.app

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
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
import android.view.ViewGroup
import android.widget.Button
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

    private lateinit var status: TextView
    private lateinit var logView: TextView
    private lateinit var logScroll: ScrollView
    private lateinit var listenBtn: Button

    // यहाँ अपनी 9 शायरी डालें, हर एक नए "..." में
    private val shayari = listOf(
        "शायरी 1 यहाँ लिखें",
        "शायरी 2 यहाँ लिखें"
    )

    companion object {
        private const val REQ_MIC = 101
    }

    // ---- शुरुआत ----

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildUi()
        tts = TextToSpeech(this, this)
    }

    private fun buildUi() {
        status = TextView(this).apply {
            text = "Jarvis online"
            textSize = 24f
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, 24)
        }

        listenBtn = makeButton("सुनना चालू करो") { toggleListening() }

        logView = TextView(this).apply {
            textSize = 16f
            setPadding(8, 8, 8, 8)
        }
        logScroll = ScrollView(this).apply { addView(logView) }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(32, 48, 32, 32)
            addView(status)
            addView(listenBtn)
            addView(makeButton("हाँ हूँ") { say("हाँ हूँ", true) })
            addView(makeButton("शायरी सुनाओ") { sayRandomShayari() })
            addView(makeButton("बंद करो") { tts?.stop() })
            addView(
                logScroll,
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f)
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
            override fun onStart(utteranceId: String?) {}

            override fun onDone(utteranceId: String?) {
                handler.postDelayed({
                    if (continuous && tts?.isSpeaking != true) startListening()
                }, 400)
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

        when {
            hasAny(cmd, "सुनना बंद", "बातचीत बंद", "stop listening", "exit") -> {
                say("ठीक है, अब नहीं सुनूँगा", true)
                stopContinuous()
                return
            }

            hasAny(cmd, "चुप", "रुको") -> tts?.stop()

            hasAny(cmd, "समय", "टाइम", "time") ->
                say("अभी समय है " + timeText(), true)

            hasAny(cmd, "तारीख", "तिथि", "date") ->
                say("आज " + dateText() + " है", true)

            hasAny(cmd, "शायरी", "शेर", "shayari") -> sayRandomShayari()

            hasAny(cmd, "गाना", "गाने", "song", "youtube", "यूट्यूब") -> {
                val (spoken, url) = youtubeTarget(cmd)
                say(spoken, true)
                openUrl(url)
            }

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
