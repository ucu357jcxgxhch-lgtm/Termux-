package com.jarvis.app

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.text.InputType
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

// सेटिंग पन्ना: ज़्यादातर चीज़ें बटन से; लिखना सिर्फ़ दो चाबियों के लिए
class SettingsPage(private val a: MainActivity) {

    val view: View
    private val box = LinearLayout(a)
    private val statusLines = ArrayList<Pair<TextView, () -> String>>()

    init {
        box.orientation = LinearLayout.VERTICAL
        box.setPadding(Ui.dp(a, 16), Ui.dp(a, 8), Ui.dp(a, 16), Ui.dp(a, 24))
        build()

        val sv = ScrollView(a)
        sv.addView(box)
        view = sv
    }

    private fun add(v: View) = box.addView(v, Ui.full(a))

    private fun status(fn: () -> String): TextView {
        val t = Ui.note(a, fn())
        statusLines.add(Pair(t, fn))
        return t
    }

    // वापस आने पर स्थिति वाली पंक्तियाँ नई करो
    fun refresh() {
        for ((t, fn) in statusLines) t.text = fn()
    }

    private fun build() {
        // ---- सुनना ----
        box.addView(Ui.header(a, "सुनना"))
        add(Ui.toggle(a, {
            if (JarvisBus.running) "सुनना बंद करो" else "सुनना चालू करो"
        }, {
            if (JarvisBus.running) {
                a.startService(Intent(a, JarvisService::class.java).setAction(JarvisService.ACTION_STOP))
            } else {
                AppSettings.alwaysOn = true
                a.startJarvis()
            }
        }))
        add(status { if (JarvisBus.running) "माइक चालू है" else "माइक बंद है" })
        add(Ui.button(a, "माइक की अनुमति दो") {
            a.requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), 51)
        })
        add(Ui.button(a, "बैटरी की रोक हटाओ (24 घंटे चलाने के लिए)") {
            try {
                a.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
            } catch (e: Exception) {
            }
        })

        // ---- चाबियाँ ----
        box.addView(Ui.header(a, "चाबियाँ"))
        box.addView(keyBlock("Groq चाबी (तेज़ सुनने के लिए)", { AppSettings.groqKey }, { AppSettings.groqKey = it }))
        box.addView(keyBlock("Gemini चाबी (आवाज़ और फोटो के लिए)", { AppSettings.geminiKey }, { AppSettings.geminiKey = it }))

        // ---- मेरी पहचान ----
        box.addView(Ui.header(a, "सिर्फ़ मेरी आवाज़ और चेहरा"))
        add(Ui.toggle(a, {
            "आवाज़ लॉक: " + if (AppSettings.voiceLock) "चालू" else "बंद"
        }, { AppSettings.voiceLock = !AppSettings.voiceLock }))
        add(status {
            if (AppSettings.ownerVoice == null) "आवाज़ अभी सिखाई नहीं है, कहिए: मेरी आवाज़ सीखो"
            else "आपकी आवाज़ याद है ✓"
        })
        add(thresholdRow("आवाज़ सख़्ती", { AppSettings.voiceThreshold }, { AppSettings.voiceThreshold = it }, true))
        add(Ui.button(a, "आवाज़ भूल जाओ") { AppSettings.ownerVoice = null; refresh() })
        add(status {
            if (AppSettings.ownerFace == null) "चेहरा अभी सिखाया नहीं है, कहिए: मेरा चेहरा सीखो"
            else "आपका चेहरा याद है ✓"
        })
        add(thresholdRow("चेहरा सख़्ती", { AppSettings.faceThreshold }, { AppSettings.faceThreshold = it }, false))
        add(Ui.button(a, "चेहरा भूल जाओ") { AppSettings.ownerFace = null; refresh() })
        add(Ui.button(a, "कैमरे की अनुमति दो") {
            a.requestPermissions(arrayOf(Manifest.permission.CAMERA), 53)
        })

        // ---- जवाब की आवाज़ ----
        box.addView(Ui.header(a, "जवाब की आवाज़"))
        add(Ui.toggle(a, {
            "ऑनलाइन आवाज़ (Gemini): " + if (AppSettings.onlineVoice) "चालू" else "बंद"
        }, { AppSettings.onlineVoice = !AppSettings.onlineVoice }))
        add(volumeRow())
        add(Ui.button(a, "आवाज़ जाँचो") {
            JarvisService.instance?.say("नमस्ते, यह आवाज़ की जाँच है", false)
            if (JarvisService.instance == null) JarvisBus.setStatus("पहले सुनना चालू कीजिए")
        })
        add(status {
            if (JarvisBus.lastError.isBlank()) "आख़िरी गड़बड़: कोई नहीं" else "आख़िरी गड़बड़: " + JarvisBus.lastError
        })

        // ---- किनारे की रोशनी ----
        box.addView(Ui.header(a, "किनारे की रोशनी"))
        add(Ui.toggle(a, {
            "रोशनी: " + if (AppSettings.edgeLight) "चालू" else "बंद"
        }, {
            AppSettings.edgeLight = !AppSettings.edgeLight
            JarvisService.instance?.refreshOverlay()
        }))
        add(status {
            if (Settings.canDrawOverlays(a)) "दूसरे ऐप के ऊपर दिखने की अनुमति है ✓"
            else "अनुमति नहीं है, इसलिए रोशनी सिर्फ़ इस ऐप में दिखेगी"
        })
        add(Ui.button(a, "दूसरे ऐप के ऊपर दिखने की अनुमति दो") { a.askOverlayPermission() })

        // ---- फोटो और Gemini ----
        box.addView(Ui.header(a, "फोटो देखकर बताना"))
        add(Ui.note(a, "\"मैं कहाँ बैठा हूँ\" कहने पर कैमरे की एक फोटो Google के Gemini को जाती है। यह तभी होगा जब आप नीचे हाँ करेंगे।"))
        add(Ui.toggle(a, {
            "फोटो Gemini को भेजने की मंज़ूरी: " + if (AppSettings.sceneConsent) "हाँ" else "नहीं"
        }, { AppSettings.sceneConsent = !AppSettings.sceneConsent }))

        // ---- Termux ----
        box.addView(Ui.header(a, "Termux से काम"))
        add(Ui.note(a, "Termux में एक बार चलाइए:\necho \"allow-external-apps=true\" >> ~/.termux/termux.properties\ntermux-reload-settings"))
        add(status {
            val inst = if (TermuxRunner.installed(a)) "Termux मिला ✓" else "Termux नहीं मिला"
            val perm = if (TermuxRunner.hasPermission(a)) "अनुमति ✓" else "अनुमति नहीं"
            "$inst, $perm, फोल्डर: " + AppSettings.termuxDir
        })
        add(Ui.button(a, "Termux चलाने की अनुमति माँगो") {
            a.requestPermissions(arrayOf(TermuxRunner.PERM), 52)
        })
        add(Ui.button(a, "इस ऐप की अनुमतियाँ खोलो") {
            try {
                a.startActivity(
                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + a.packageName))
                )
            } catch (e: Exception) {
            }
        })
        add(Ui.button(a, "फोल्डर घर (~) पर लौटाओ") { AppSettings.termuxDir = "~"; refresh() })

        // ---- दूसरे ऐप चलाना ----
        box.addView(Ui.header(a, "दूसरे ऐप चलाना"))
        add(Ui.note(a, "लिखना, बटन दबाना और स्क्रॉल करने के लिए इसे चालू कीजिए। यह फ़ोन की एक्सेसिबिलिटी सेटिंग में चालू होता है।"))
        add(status { if (JarvisAccess.instance != null) "एक्सेसिबिलिटी चालू है ✓" else "एक्सेसिबिलिटी बंद है" })
        add(Ui.button(a, "एक्सेसिबिलिटी सेटिंग खोलो") {
            try {
                a.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            } catch (e: Exception) {
            }
        })

        // ---- किरदार ----
        box.addView(Ui.header(a, "किरदार"))
        add(Ui.row(
            a,
            Ui.button(a, "गोला") { JarvisBus.setAvatar("orb") },
            Ui.button(a, "लड़की") { JarvisBus.setAvatar("girl") },
            Ui.button(a, "लड़का") { JarvisBus.setAvatar("boy") }
        ))

        // ---- सफ़ाई ----
        box.addView(Ui.header(a, "सफ़ाई"))
        add(Ui.button(a, "याद की हुई बातें साफ़ करो") { AppSettings.clearMemory(); refresh() })
        add(status { "याद की हुई बातें: " + AppSettings.memory().size })
        add(Ui.button(a, "चैट साफ़ करो") { AppSettings.clearHistory(); a.reloadChat() })
    }

    // चाबी का खाना: दिखाओ/छिपाओ, सेव, हटाओ
    private fun keyBlock(title: String, get: () -> String, set: (String) -> Unit): View {
        val col = LinearLayout(a)
        col.orientation = LinearLayout.VERTICAL

        col.addView(Ui.line(a, title))

        val edit = EditText(a)
        edit.setText(get())
        edit.hint = "खाली है"
        edit.setTextColor(Ui.TEXT)
        edit.setHintTextColor(Ui.MUTED)
        edit.isSingleLine = true
        edit.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        col.addView(edit, Ui.full(a))

        val state = Ui.note(a, "")
        fun upd() {
            state.text = if (get().isBlank()) "अभी खाली है" else "सेव है ✓"
        }
        upd()

        var shown = false
        val showBtn = Button(a)
        showBtn.text = "दिखाओ"
        Ui.styleButton(a, showBtn)
        showBtn.setOnClickListener {
            shown = !shown
            edit.inputType = InputType.TYPE_CLASS_TEXT or
                (if (shown) InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
                else InputType.TYPE_TEXT_VARIATION_PASSWORD)
            edit.setSelection(edit.text.length)
            showBtn.text = if (shown) "छिपाओ" else "दिखाओ"
        }

        val saveBtn = Ui.button(a, "सेव") {
            set(edit.text.toString())
            upd()
        }
        val removeBtn = Ui.button(a, "हटाओ") {
            set("")
            edit.setText("")
            upd()
        }
        col.addView(Ui.row(a, showBtn, saveBtn, removeBtn), Ui.full(a))
        col.addView(state)
        return col
    }

    // − और + बटन वाली संख्या
    private fun thresholdRow(
        name: String,
        get: () -> Int,
        set: (Int) -> Unit,
        lowerIsStricter: Boolean
    ): View {
        val label = TextView(a)
        label.setTextColor(Ui.TEXT)
        label.textSize = 15f
        label.gravity = android.view.Gravity.CENTER
        fun upd() {
            label.text = "$name: " + get() + "%" + if (lowerIsStricter) "  (कम = सख़्त)" else "  (ज़्यादा = सख़्त)"
        }
        upd()

        val minus = Ui.button(a, "−") { set(get() - 5); upd() }
        val plus = Ui.button(a, "+") { set(get() + 5); upd() }
        val r = LinearLayout(a)
        r.orientation = LinearLayout.HORIZONTAL
        r.gravity = android.view.Gravity.CENTER_VERTICAL
        r.addView(minus, LinearLayout.LayoutParams(Ui.dp(a, 56), -2))
        r.addView(label, LinearLayout.LayoutParams(0, -2, 1f))
        r.addView(plus, LinearLayout.LayoutParams(Ui.dp(a, 56), -2))
        return r
    }

    private fun volumeRow(): View {
        val label = TextView(a)
        label.setTextColor(Ui.TEXT)
        label.textSize = 15f
        label.gravity = android.view.Gravity.CENTER
        fun upd() {
            label.text = "आवाज़ तेज़ी: " + AppSettings.volume + "%"
        }
        upd()

        val minus = Ui.button(a, "−") { AppSettings.volume = AppSettings.volume - 10; upd() }
        val plus = Ui.button(a, "+") { AppSettings.volume = AppSettings.volume + 10; upd() }
        val r = LinearLayout(a)
        r.orientation = LinearLayout.HORIZONTAL
        r.gravity = android.view.Gravity.CENTER_VERTICAL
        r.addView(minus, LinearLayout.LayoutParams(Ui.dp(a, 56), -2))
        r.addView(label, LinearLayout.LayoutParams(0, -2, 1f))
        r.addView(plus, LinearLayout.LayoutParams(Ui.dp(a, 56), -2))
        return r
    }

}
