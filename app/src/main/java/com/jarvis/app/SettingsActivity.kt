package com.jarvis.app

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Spinner
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast

class SettingsActivity : Activity(), TextToSpeech.OnInitListener {

    private lateinit var root: LinearLayout
    private lateinit var nameIn: EditText
    private lateinit var wakeIn: EditText
    private lateinit var groqIn: EditText
    private lateinit var geminiIn: EditText
    private lateinit var langSpin: Spinner
    private lateinit var themeSpin: Spinner
    private lateinit var voiceSpin: Spinner
    private lateinit var volSeek: SeekBar
    private lateinit var volLabel: TextView
    private lateinit var autoSwitch: Switch
    private lateinit var alwaysSwitch: Switch
    private lateinit var micStatus: TextView

    private var tts: TextToSpeech? = null
    private var voiceNames: List<String> = listOf("डिफ़ॉल्ट")
    private var accent = 0xFF2FA8FF.toInt()

    private val langValues = listOf("hi", "en")
    private val langLabels = listOf("हिंदी", "English")
    private val themeValues = listOf("blue", "dark", "neon")
    private val themeLabels = listOf("Blue (नीला)", "Dark (काला)", "Neon (नियॉन)")

    companion object {
        private const val REQ_MIC = 7
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildUi()
        loadValues()
        tts = TextToSpeech(this, this)
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) fillVoices()
    }

    override fun onDestroy() {
        tts?.shutdown()
        super.onDestroy()
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    private fun toast(text: String) {
        Toast.makeText(this, text, Toast.LENGTH_SHORT).show()
    }

    private fun hasMic(): Boolean =
        checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

    // ---- बनावट ----

    private fun buildUi() {
        val colors = AppSettings.palette(this)
        accent = colors[1]

        nameIn = edit("असिस्टेंट का नाम")
        wakeIn = edit("Wake Word (जैसे: जार्विस)")
        groqIn = edit("Groq API Key", password = true)
        geminiIn = edit("Gemini API Key", password = true)

        langSpin = spinner(langLabels)
        themeSpin = spinner(themeLabels)
        voiceSpin = spinner(voiceNames)

        volLabel = TextView(this).apply { setTextColor(Color.WHITE) }
        volSeek = SeekBar(this).apply { max = 100 }
        volSeek.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(bar: SeekBar?, progress: Int, fromUser: Boolean) {
                volLabel.text = "आवाज़: $progress%"
            }
            override fun onStartTrackingTouch(bar: SeekBar?) {}
            override fun onStopTrackingTouch(bar: SeekBar?) {}
        })

        autoSwitch = toggle("Auto Listen (बिना Wake Word के भी सुने)")
        alwaysSwitch = toggle("24 घंटे सुनना (माइक हमेशा चालू)")
        micStatus = TextView(this).apply { setTextColor(Color.WHITE) }

        val title = TextView(this).apply {
            text = "⚙  सेटिंग"
            textSize = 24f
            setTextColor(accent)
            gravity = Gravity.CENTER
            setPadding(0, dp(8), 0, dp(12))
        }

        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(colors[0])
            setPadding(dp(20), dp(36), dp(20), dp(24))

            add(button("← वापस") { finish() })
            add(title)

            add(section("असिस्टेंट"))
            add(label("नाम"))
            add(nameIn)
            add(label("Wake Word"))
            add(wakeIn)
            add(label("भाषा"))
            add(langSpin)

            add(section("आवाज़"))
            add(label("Assistant की आवाज़"))
            add(voiceSpin)
            add(volLabel)
            add(volSeek)

            add(section("थीम"))
            add(themeSpin)

            add(section("सुनना"))
            add(autoSwitch)
            add(alwaysSwitch)
            add(micStatus)
            add(button("माइक की अनुमति दो") {
                if (!hasMic()) requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), REQ_MIC)
            })

            add(section("API Keys"))
            add(label("Groq"))
            add(groqIn)
            add(keyRow(groqIn, "Groq") { AppSettings.setGroqKey(this@SettingsActivity, "") })
            add(label("Gemini"))
            add(geminiIn)
            add(keyRow(geminiIn, "Gemini") { AppSettings.setGeminiKey(this@SettingsActivity, "") })

            add(section("डेटा"))
            add(button("Chat History साफ़ करो") {
                AppSettings.clearHistory(this@SettingsActivity)
                toast("Chat History साफ़ हो गई")
            })

            add(button("💾 Save Settings") { saveAll() })
        }

        setContentView(ScrollView(this).apply {
            setBackgroundColor(colors[0])
            addView(root)
        })

        onSelect(themeSpin) { root.setBackgroundColor(AppSettings.colorsOf(themeValues[it])[0]) }
        onSelect(langSpin) { fillVoices() }
    }

    private fun LinearLayout.add(v: View) {
        addView(v, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { setMargins(0, dp(6), 0, dp(6)) })
    }

    private fun box(fill: Int, stroke: Int): GradientDrawable = GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        cornerRadius = dp(10).toFloat()
        setColor(fill)
        setStroke(dp(2), stroke)
    }

    private fun button(label: String, action: () -> Unit): Button = Button(this).apply {
        text = label
        setTextColor(Color.WHITE)
        background = box(0xFF0B1E3A.toInt(), accent)
        setOnClickListener { action() }
    }

    private fun section(title: String): TextView = TextView(this).apply {
        text = title
        textSize = 16f
        setTextColor(accent)
        setPadding(0, dp(18), 0, dp(2))
    }

    private fun label(title: String): TextView = TextView(this).apply {
        text = title
        textSize = 13f
        setTextColor(0xFF8FA9C4.toInt())
    }

    private fun edit(hint: String, password: Boolean = false): EditText = EditText(this).apply {
        this.hint = hint
        setTextColor(Color.WHITE)
        setHintTextColor(0xFF5C7A99.toInt())
        background = box(0xFF06142A.toInt(), accent)
        setPadding(dp(12), dp(10), dp(12), dp(10))
        if (password) {
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        }
    }

    private fun toggle(text: String): Switch = Switch(this).apply {
        this.text = text
        setTextColor(Color.WHITE)
        textSize = 15f
    }

    private fun spinner(items: List<String>): Spinner = Spinner(this).apply {
        adapter = ArrayAdapter(this@SettingsActivity, android.R.layout.simple_spinner_dropdown_item, items)
    }

    private fun onSelect(s: Spinner, action: (Int) -> Unit) {
        s.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                action(position)
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
    }

    // API Key दिखाना/छिपाना और हटाना
    private fun keyRow(field: EditText, name: String, onRemove: () -> Unit): LinearLayout {
        val showBtn = button("दिखाओ") {}
        showBtn.setOnClickListener {
            val hidden = (field.inputType and InputType.TYPE_TEXT_VARIATION_PASSWORD) != 0
            field.inputType = if (hidden) {
                InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
            } else {
                InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            }
            showBtn.text = if (hidden) "छिपाओ" else "दिखाओ"
            field.setSelection(field.text.length)
        }

        val removeBtn = button("Key हटाओ") {
            field.setText("")
            onRemove()
            toast("$name Key हटा दी")
        }

        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            addView(showBtn, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            addView(removeBtn, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        }
    }

    // ---- मान लोड और सेव ----

    private fun loadValues() {
        nameIn.setText(AppSettings.name(this))
        wakeIn.setText(AppSettings.wakeWord(this))
        groqIn.setText(AppSettings.groqKey(this))
        geminiIn.setText(AppSettings.geminiKey(this))

        langSpin.setSelection(langValues.indexOf(AppSettings.language(this)).coerceAtLeast(0))
        themeSpin.setSelection(themeValues.indexOf(AppSettings.theme(this)).coerceAtLeast(0))

        val vol = AppSettings.volume(this)
        volSeek.progress = vol
        volLabel.text = "आवाज़: $vol%"

        autoSwitch.isChecked = AppSettings.autoListen(this)
        alwaysSwitch.isChecked = AppSettings.alwaysOn(this)
        refreshMicStatus()
    }

    private fun refreshMicStatus() {
        micStatus.text = if (hasMic()) "माइक की अनुमति: मिली हुई है ✓" else "माइक की अनुमति: नहीं है"
    }

    private fun fillVoices() {
        val lang = langValues[langSpin.selectedItemPosition.coerceAtLeast(0)]
        val all = tts?.voices ?: emptySet()
        val names = all.filter { it.locale.language == lang }.map { it.name }.sorted()

        voiceNames = listOf("डिफ़ॉल्ट") + names
        voiceSpin.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, voiceNames)
        voiceSpin.setSelection(voiceNames.indexOf(AppSettings.voice(this)).coerceAtLeast(0))
    }

    private fun saveAll() {
        AppSettings.setName(this, nameIn.text.toString().trim().ifEmpty { "Jarvis" })
        AppSettings.setWakeWord(this, wakeIn.text.toString().trim().ifEmpty { "जार्विस" })
        AppSettings.setLanguage(this, langValues[langSpin.selectedItemPosition.coerceAtLeast(0)])
        AppSettings.setTheme(this, themeValues[themeSpin.selectedItemPosition.coerceAtLeast(0)])

        val pos = voiceSpin.selectedItemPosition
        AppSettings.setVoice(this, if (pos <= 0) "" else voiceNames[pos])

        AppSettings.setVolume(this, volSeek.progress)
        AppSettings.setAutoListen(this, autoSwitch.isChecked)
        AppSettings.setGroqKey(this, groqIn.text.toString().trim())
        AppSettings.setGeminiKey(this, geminiIn.text.toString().trim())

        applyAlwaysOn(alwaysSwitch.isChecked)
        toast("सेटिंग सेव हो गई")
    }

    // सेवा को नए सिरे से चलाते हैं, ताकि भाषा और आवाज़ तुरंत लागू हों
    private fun applyAlwaysOn(on: Boolean) {
        AppSettings.setAlwaysOn(this, on)
        val svc = Intent(this, JarvisService::class.java)
        stopService(svc)
        if (on) {
            if (hasMic()) {
                startForegroundService(svc)
            } else {
                toast("24 घंटे सुनने के लिए माइक की अनुमति दें")
            }
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQ_MIC) refreshMicStatus()
    }
}
