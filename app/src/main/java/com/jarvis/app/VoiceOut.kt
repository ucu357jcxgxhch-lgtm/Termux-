package com.jarvis.app

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.Locale
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger

// जवाब बोलना: पहले Gemini की (ऑनलाइन) आवाज़, न चले तो फ़ोन की अपनी आवाज़
// quick = true हो तो सीधे फ़ोन की आवाज़ (तुरंत, नेट की देर नहीं)
class VoiceOut(
    ctx: Context,
    private val onState: (Boolean) -> Unit
) : TextToSpeech.OnInitListener {

    private var tts: TextToSpeech? = null
    @Volatile private var ready = false
    @Volatile private var initFailed = false
    @Volatile private var pending: String? = null
    @Volatile private var currentId = ""

    @Volatile var speaking = false
        private set

    private val gen = AtomicInteger(0)
    private val exec = Executors.newSingleThreadExecutor()

    @Volatile private var failStreak = 0
    @Volatile private var backoffUntil = 0L

    init {
        tts = TextToSpeech(ctx.applicationContext, this)
    }

    override fun onInit(status: Int) {
        val t = tts ?: return
        if (status != TextToSpeech.SUCCESS) {
            initFailed = true
            JarvisBus.lastError = "फ़ोन की आवाज़ शुरू नहीं हो पाई"
            if (pending != null) setSpeaking(false)
            return
        }

        val r = t.setLanguage(Locale("hi", "IN"))
        if (r == TextToSpeech.LANG_MISSING_DATA || r == TextToSpeech.LANG_NOT_SUPPORTED) {
            t.setLanguage(Locale.US)
        }
        t.setSpeechRate(1.05f)
        t.setPitch(1.05f)
        t.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                if (utteranceId == currentId) setSpeaking(true)
            }

            override fun onDone(utteranceId: String?) {
                if (utteranceId == currentId) setSpeaking(false)
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                if (utteranceId == currentId) setSpeaking(false)
            }
        })
        ready = true

        val p = pending
        pending = null
        if (p != null) speakLocal(p, gen.get())
    }

    fun speak(text: String, quick: Boolean) {
        val my = gen.incrementAndGet()
        try {
            tts?.stop()
        } catch (e: Exception) {
        }
        setSpeaking(true)

        val key = AppSettings.geminiKey
        val online = !quick && AppSettings.onlineVoice && key.isNotBlank() &&
            System.currentTimeMillis() >= backoffUntil

        if (!online) {
            speakLocal(text, my)
            return
        }

        exec.execute {
            if (gen.get() != my) return@execute
            val r = GeminiClient.tts(key, text)
            if (gen.get() != my) return@execute

            val audio = r.audio
            if (audio == null) {
                failStreak++
                if (failStreak >= 2) backoffUntil = System.currentTimeMillis() + 5 * 60 * 1000L
                JarvisBus.lastError = "ऑनलाइन आवाज़: " + (r.error ?: "अज्ञात")
                speakLocal(text, my)
            } else {
                failStreak = 0
                JarvisBus.lastError = ""
                play(audio, text, my)
            }
        }
    }

    fun stop() {
        gen.incrementAndGet()
        try {
            tts?.stop()
        } catch (e: Exception) {
        }
        setSpeaking(false)
    }

    fun shutdown() {
        gen.incrementAndGet()
        exec.shutdownNow()
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (e: Exception) {
        }
        tts = null
    }

    // ---- अंदर के काम ----

    private fun speakLocal(text: String, my: Int) {
        if (gen.get() != my) return
        val t = tts
        if (initFailed || t == null) {
            setSpeaking(false)
            return
        }
        if (!ready) {
            pending = text
            return
        }

        val params = Bundle()
        params.putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, AppSettings.volume / 100f)
        currentId = "j$my"
        val code = t.speak(text, TextToSpeech.QUEUE_FLUSH, params, currentId)
        if (code != TextToSpeech.SUCCESS) setSpeaking(false)
    }

    private fun play(audio: GeminiClient.Audio, text: String, my: Int) {
        val pcm = audio.pcm
        if (pcm.size < 2) {
            speakLocal(text, my)
            return
        }

        var track: AudioTrack? = null
        try {
            track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(audio.rate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(pcm.size)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            track.write(pcm, 0, pcm.size)
            track.setVolume(AppSettings.volume / 100f)
            track.play()

            val frames = pcm.size / 2
            var waited = 0
            while (gen.get() == my &&
                track.playState == AudioTrack.PLAYSTATE_PLAYING &&
                track.playbackHeadPosition < frames &&
                waited < 90000
            ) {
                Thread.sleep(30)
                waited += 30
            }
        } catch (e: Exception) {
            JarvisBus.lastError = "आवाज़ चलाने में गड़बड़: " + (e.message ?: "")
            if (gen.get() == my) speakLocal(text, my)
            return
        } finally {
            try {
                track?.stop()
            } catch (e: Exception) {
            }
            track?.release()
        }

        if (gen.get() == my) setSpeaking(false)
    }

    private fun setSpeaking(b: Boolean) {
        if (speaking != b) {
            speaking = b
            onState(b)
        }
    }
}
