package com.jarvis.app

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

class MainActivity : Activity(), JarvisBus.Ui {

    private lateinit var root: LinearLayout
    private lateinit var orb: OrbView
    private lateinit var character: CharacterView
    private lateinit var status: TextView
    private lateinit var led: View
    private lateinit var gearBtn: Button
    private lateinit var powerBtn: Button
    private lateinit var logView: TextView
    private lateinit var logScroll: ScrollView

    companion object {
        private const val REQ = 42
    }

    // ---- शुरुआत ----

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildUi()
        askPermissions()
    }

    override fun onResume() {
        super.onResume()
        JarvisBus.ui = this
        applyTheme()
        showAvatar(AppSettings.avatar(this))
        refreshLog()
        updatePower()
        if (AppSettings.alwaysOn(this) && hasMic()) startJarvis()
    }

    override fun onPause() {
        super.onPause()
        JarvisBus.ui = null
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    private fun buildUi() {
        orb = OrbView(this)
        character = CharacterView(this).apply { visibility = View.GONE }

        val avatarBox = FrameLayout(this).apply {
            addView(orb, FrameLayout.LayoutParams(-1, -1))
            addView(character, FrameLayout.LayoutParams(-1, -1))
        }

        status = TextView(this).apply {
            text = "Jarvis"
            textSize = 18f
            setTextColor(Color.WHITE)
        }

        led = View(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(18), dp(18)).apply {
                setMargins(dp(8), 0, dp(12), 0)
            }
        }

        gearBtn = Button(this).apply {
            text = "⚙"
            textSize = 22f
            setOnClickListener {
                startActivity(Intent(this@MainActivity, SettingsActivity::class.java))
            }
        }

        val topRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            addView(status, LinearLayout.LayoutParams(0, -2, 1f))
            addView(led)
            addView(gearBtn, LinearLayout.LayoutParams(dp(56), dp(56)))
        }

        powerBtn = Button(this).apply {
            setOnClickListener { togglePower() }
        }

        logView = TextView(this).apply {
            textSize = 15f
            setPadding(dp(8), dp(8), dp(8), dp(8))
        }
        logScroll = ScrollView(this).apply { addView(logView) }

        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(40), dp(16), dp(16))
            addView(topRow)
            addView(avatarBox, LinearLayout.LayoutParams(-1, 0, 1f))
            addView(powerBtn, LinearLayout.LayoutParams(-1, -2))
            addView(logScroll, LinearLayout.LayoutParams(-1, dp(110)))
        }
        setContentView(root)
        setMode(OrbView.Mode.IDLE)
    }

    // ---- थीम और रंग ----

    private fun box(fill: Int, stroke: Int, oval: Boolean): GradientDrawable = GradientDrawable().apply {
        shape = if (oval) GradientDrawable.OVAL else GradientDrawable.RECTANGLE
        cornerRadius = dp(12).toFloat()
        setColor(fill)
        setStroke(dp(2), stroke)
    }

    private fun applyTheme() {
        val c = AppSettings.palette(this)
        root.setBackgroundColor(c[0])
        status.setTextColor(c[2])
        logView.setTextColor(c[1])

        gearBtn.setTextColor(c[2])
        gearBtn.background = box(0xFF0B1E3A.toInt(), c[1], true)

        powerBtn.setTextColor(c[2])
        powerBtn.background = box(0xFF0B1E3A.toInt(), c[1], false)
    }

    // ---- आवाज़ और हालत ----

    private fun setMode(m: OrbView.Mode) {
        orb.mode = m
        character.mode = m
        val color = when (m) {
            OrbView.Mode.LISTENING -> 0xFF39FF14.toInt()
            OrbView.Mode.SPEAKING -> 0xFFFF3B30.toInt()
            OrbView.Mode.IDLE -> 0xFF2FA8FF.toInt()
        }
        led.background = box(color, color, true)
    }

    private fun showAvatar(kind: String) {
        val useChar = kind != "orb" && character.load(if (kind == "girl") "girl" else "boy")
        orb.visibility = if (useChar) View.GONE else View.VISIBLE
        character.visibility = if (useChar) View.VISIBLE else View.GONE
    }

    // ---- लॉग ----

    private fun refreshLog() {
        logView.text = AppSettings.history(this).joinToString("\n")
        logScroll.post { logScroll.fullScroll(View.FOCUS_DOWN) }
    }

    // ---- JarvisBus से खबरें ----

    override fun onLog(line: String) {
        logView.append(line + "\n")
        logScroll.post { logScroll.fullScroll(View.FOCUS_DOWN) }
    }

    override fun onMode(mode: OrbView.Mode) {
        setMode(mode)
    }

    override fun onAvatar(kind: String) {
        showAvatar(kind)
    }

    override fun onStatus(text: String) {
        status.text = text
    }

    // ---- 24 घंटे सुनने का बटन ----

    private fun updatePower() {
        powerBtn.text = if (AppSettings.alwaysOn(this)) {
            "24 घंटे सुनना: चालू (दबाकर बंद करें)"
        } else {
            "24 घंटे सुनना: बंद (दबाकर चालू करें)"
        }
    }

    private fun togglePower() {
        val on = !AppSettings.alwaysOn(this)
        AppSettings.setAlwaysOn(this, on)
        if (on) {
            startJarvis()
        } else {
            stopService(Intent(this, JarvisService::class.java))
        }
        updatePower()
    }

    private fun startJarvis() {
        if (!hasMic()) {
            askPermissions()
            return
        }
        startForegroundService(Intent(this, JarvisService::class.java))
    }

    // ---- अनुमतियाँ ----

    private fun hasMic(): Boolean =
        checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

    private fun askPermissions() {
        val need = mutableListOf<String>()
        if (!hasMic()) need.add(Manifest.permission.RECORD_AUDIO)
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            need.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        if (need.isNotEmpty()) requestPermissions(need.toTypedArray(), REQ)
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQ && hasMic() && AppSettings.alwaysOn(this)) startJarvis()
    }
}
