package com.jarvis.app

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

// मुख्य स्क्रीन: ऊपर पन्ना, नीचे पट्टी (Home, Chat, लाल माइक, Settings, Updates)
class MainActivity : Activity(), JarvisBus.Ui {

    private lateinit var content: FrameLayout
    private lateinit var homePage: FrameLayout
    private lateinit var orb: OrbView
    private lateinit var character: CharacterView
    private lateinit var statusText: TextView
    private lateinit var chatScroll: ScrollView
    private lateinit var chatText: TextView
    private lateinit var settingsPage: SettingsPage
    private lateinit var updatesPage: UpdatesPage
    private lateinit var inAppEdge: EdgeGlowView

    private val tabIcons = ArrayList<TextView>()
    private val tabLabels = ArrayList<TextView>()
    private var tab = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AppSettings.init(this)

        window.addFlags(WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS)
        window.statusBarColor = Color.TRANSPARENT
        window.navigationBarColor = Color.TRANSPARENT
        window.decorView.systemUiVisibility =
            View.SYSTEM_UI_FLAG_LAYOUT_STABLE or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN

        build()
        applyAvatar(AppSettings.avatar)
        select(0)
        askPermissions()
    }

    // ---- स्क्रीन बनाना ----

    private fun build() {
        val root = FrameLayout(this)
        root.setBackgroundColor(Ui.BG)

        val column = LinearLayout(this)
        column.orientation = LinearLayout.VERTICAL
        root.setOnApplyWindowInsetsListener { _, ins ->
            column.setPadding(0, ins.systemWindowInsetTop, 0, ins.systemWindowInsetBottom)
            ins
        }

        content = FrameLayout(this)
        column.addView(content, LinearLayout.LayoutParams(-1, 0, 1f))
        column.addView(buildBar(), LinearLayout.LayoutParams(-1, Ui.dp(this, 86)))
        root.addView(column, FrameLayout.LayoutParams(-1, -1))

        // पन्ने
        homePage = FrameLayout(this)
        orb = OrbView(this)
        character = CharacterView(this)
        character.visibility = View.GONE
        statusText = TextView(this).apply {
            text = JarvisBus.curStatus
            setTextColor(Ui.TEXT)
            textSize = 20f
            gravity = Gravity.CENTER
            setPadding(Ui.dp(this@MainActivity, 16), Ui.dp(this@MainActivity, 24), Ui.dp(this@MainActivity, 16), 0)
        }
        homePage.addView(orb, FrameLayout.LayoutParams(-1, -1))
        homePage.addView(character, FrameLayout.LayoutParams(-1, -1))
        homePage.addView(statusText, FrameLayout.LayoutParams(-1, -2, Gravity.TOP))

        chatText = TextView(this).apply {
            setTextColor(Ui.MUTED)
            textSize = 15f
            setPadding(Ui.dp(this@MainActivity, 16), Ui.dp(this@MainActivity, 16), Ui.dp(this@MainActivity, 16), Ui.dp(this@MainActivity, 16))
        }
        chatScroll = ScrollView(this)
        chatScroll.addView(chatText)

        settingsPage = SettingsPage(this)
        updatesPage = UpdatesPage(this)

        // किनारे की रोशनी, सिर्फ़ तब जब दूसरे ऐप के ऊपर वाली रोशनी नहीं लग सकती
        inAppEdge = EdgeGlowView(this)
        root.addView(inAppEdge, FrameLayout.LayoutParams(-1, -1))

        setContentView(root)
        reloadChat()
    }

    private fun buildBar(): View {
        val bar = FrameLayout(this)

        val strip = LinearLayout(this)
        strip.orientation = LinearLayout.HORIZONTAL
        strip.gravity = Gravity.BOTTOM
        val r = Ui.dp(this, 26).toFloat()
        val bg = Ui.round(0xFF14161B.toInt(), 0f)
        bg.cornerRadii = floatArrayOf(r, r, r, r, 0f, 0f, 0f, 0f)
        strip.background = bg
        bar.addView(strip, FrameLayout.LayoutParams(-1, Ui.dp(this, 64), Gravity.BOTTOM))

        strip.addView(navItem("🏠", "होम", 0), LinearLayout.LayoutParams(0, -1, 1f))
        strip.addView(navItem("💬", "चैट", 1), LinearLayout.LayoutParams(0, -1, 1f))
        strip.addView(View(this), LinearLayout.LayoutParams(0, -1, 1f))
        strip.addView(navItem("⚙️", "सेटिंग", 2), LinearLayout.LayoutParams(0, -1, 1f))
        strip.addView(navItem("🔄", "अपडेट", 3), LinearLayout.LayoutParams(0, -1, 1f))

        // बीच का बड़ा लाल माइक
        val mic = TextView(this)
        mic.text = "🎤"
        mic.textSize = 28f
        mic.gravity = Gravity.CENTER
        mic.background = Ui.round(Ui.RED, Ui.dp(this, 33).toFloat())
        mic.elevation = Ui.dp(this, 8).toFloat()
        mic.setOnClickListener { onMicTap() }
        bar.addView(mic, FrameLayout.LayoutParams(Ui.dp(this, 66), Ui.dp(this, 66), Gravity.TOP or Gravity.CENTER_HORIZONTAL))

        return bar
    }

    private fun navItem(icon: String, label: String, index: Int): View {
        val col = LinearLayout(this)
        col.orientation = LinearLayout.VERTICAL
        col.gravity = Gravity.CENTER

        val i = TextView(this)
        i.text = icon
        i.textSize = 20f
        i.gravity = Gravity.CENTER

        val l = TextView(this)
        l.text = label
        l.textSize = 11f
        l.gravity = Gravity.CENTER

        col.addView(i)
        col.addView(l)
        col.setOnClickListener { select(index) }
        tabIcons.add(i)
        tabLabels.add(l)
        return col
    }

    private fun select(index: Int) {
        tab = index
        content.removeAllViews()
        val page: View = when (index) {
            0 -> homePage
            1 -> chatScroll
            2 -> settingsPage.view
            else -> updatesPage.view
        }
        content.addView(page, FrameLayout.LayoutParams(-1, -1))

        for (k in tabLabels.indices) {
            val on = k == index
            tabLabels[k].setTextColor(if (on) Color.WHITE else Ui.MUTED)
            tabIcons[k].alpha = if (on) 1f else 0.55f
        }
        if (index == 1) chatScroll.post { chatScroll.fullScroll(View.FOCUS_DOWN) }
        if (index == 2) settingsPage.refresh()
        if (index == 3) updatesPage.refresh()
    }

    private fun onMicTap() {
        if (!JarvisBus.running) {
            AppSettings.alwaysOn = true
            startJarvis()
            Toast.makeText(this, "सुनना चालू कर रहा हूँ", Toast.LENGTH_SHORT).show()
        } else {
            JarvisService.instance?.say("मैं सुन रहा हूँ", true)
        }
    }

    // ---- अनुमतियाँ और सेवा ----

    private fun askPermissions() {
        val need = ArrayList<String>()
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            need.add(Manifest.permission.RECORD_AUDIO)
        }
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            need.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        if (need.isEmpty()) {
            startJarvis()
        } else {
            requestPermissions(need.toTypedArray(), 51)
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 51 &&
            checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        ) {
            startJarvis()
        }
        if (tab == 2) settingsPage.refresh()
    }

    fun startJarvis() {
        if (!AppSettings.alwaysOn) return
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) return
        try {
            startForegroundService(Intent(this, JarvisService::class.java))
        } catch (e: Exception) {
            JarvisBus.lastError = "सेवा शुरू नहीं हुई: " + (e.message ?: "")
        }
    }

    fun askOverlayPermission() {
        try {
            startActivity(
                Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName"))
            )
        } catch (e: Exception) {
        }
    }

    private fun askOverlayOnce() {
        if (Settings.canDrawOverlays(this) || AppSettings.overlayAsked) return
        AppSettings.overlayAsked = true
        AlertDialog.Builder(this)
            .setTitle("किनारे की रोशनी")
            .setMessage(
                "YouTube और Instagram के ऊपर भी रोशनी दिखाने, और आवाज़ से ऐप खोलने के लिए " +
                    "\"दूसरे ऐप के ऊपर दिखाओ\" की अनुमति चाहिए।"
            )
            .setPositiveButton("अनुमति दो") { _, _ -> askOverlayPermission() }
            .setNegativeButton("बाद में", null)
            .show()
    }

    // ---- JarvisBus.Ui ----

    override fun onLog(line: String) {
        chatText.append(line + "\n\n")
        if (tab == 1) chatScroll.post { chatScroll.fullScroll(View.FOCUS_DOWN) }
    }

    override fun onMode(mode: OrbView.Mode) {
        orb.mode = mode
        character.mode = mode
        inAppEdge.setColorMode(mode)
    }

    override fun onAvatar(kind: String) {
        applyAvatar(kind)
    }

    override fun onStatus(text: String) {
        statusText.text = text
    }

    private fun applyAvatar(kind: String) {
        if (kind != "orb" && character.load(kind)) {
            orb.visibility = View.GONE
            character.visibility = View.VISIBLE
        } else {
            orb.visibility = View.VISIBLE
            character.visibility = View.GONE
        }
    }

    fun reloadChat() {
        val lines = AppSettings.history()
        chatText.text = if (lines.isEmpty()) "" else lines.joinToString("\n\n") + "\n\n"
    }

    // ---- जीवन चक्र ----

    override fun onStart() {
        super.onStart()
        JarvisBus.ui = this
        statusText.text = JarvisBus.curStatus
        onMode(JarvisBus.curMode)
        reloadChat()
    }

    override fun onResume() {
        super.onResume()
        // अनुमति मिल गई हो तो रोशनी को दूसरे ऐप के ऊपर भी लगाओ
        JarvisService.instance?.refreshOverlay()
        val overlayLive = Settings.canDrawOverlays(this) && AppSettings.edgeLight && JarvisBus.running
        inAppEdge.visibility = if (overlayLive) View.GONE else View.VISIBLE
        if (tab == 2) settingsPage.refresh()
        if (tab == 3) updatesPage.refresh()
        askOverlayOnce()
    }

    override fun onStop() {
        JarvisBus.ui = null
        super.onStop()
    }
}
