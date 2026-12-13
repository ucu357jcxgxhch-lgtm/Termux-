package com.jarvis.app

import android.os.Handler
import android.os.Looper

// सेवा (जो सुनती-बोलती है) और स्क्रीन के बीच का साझा बोर्ड
object JarvisBus {

    interface Ui {
        fun onLog(line: String)
        fun onMode(mode: OrbView.Mode)
        fun onAvatar(kind: String)
        fun onStatus(text: String)
    }

    @Volatile var ui: Ui? = null
    // वेब पेज में JavaScript चलाने का रास्ता (MainActivity सेट करता है)
    @Volatile var jsRunner: ((String) -> Unit)? = null
    @Volatile var overlay: EdgeOverlay? = null

    @Volatile var curMode: OrbView.Mode = OrbView.Mode.IDLE
    @Volatile var running = false
    @Volatile var curStatus = "Jarvis तैयार हो रहा है"

    // मॉडल कितने तैयार हैं (Updates पन्ने पर दिखता है)
    @Volatile var voskReady = false
    @Volatile var spkReady = false
    @Volatile var faceReady = false

    // आख़िरी गड़बड़ (आवाज़ / नेट), ताकि पता चले क्या अटका
    @Volatile var lastError = ""

    private val main = Handler(Looper.getMainLooper())

    fun log(line: String) {
        AppSettings.addHistory(line)
        main.post { ui?.onLog(line) }
    }

    fun setMode(m: OrbView.Mode) {
        curMode = m
        main.post {
            ui?.onMode(m)
            overlay?.setMode(m)
        }
    }

    fun setStatus(text: String) {
        curStatus = text
        main.post { ui?.onStatus(text) }
    }

    fun setAvatar(kind: String) {
        AppSettings.avatar = kind
        main.post { ui?.onAvatar(kind) }
    }
}
