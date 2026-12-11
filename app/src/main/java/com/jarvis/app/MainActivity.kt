package com.jarvis.app

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.View
import android.view.WindowManager
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import android.widget.Toast
import org.json.JSONObject
import java.io.File

// पूरी स्क्रीन एक वेब पन्ना है (docs/ से), फ़ोन के काम WebBridge से होते हैं
class MainActivity : Activity(), JarvisBus.Ui {

    private lateinit var web: WebView
    private lateinit var root: FrameLayout
    private var webDead = false          // स्क्रीन छिपने पर WebView हटा दिया गया
    private var insTop = 0f
    private var insBot = 0f

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AppSettings.init(this)

        window.addFlags(WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS)
        window.statusBarColor = Color.TRANSPARENT
        window.navigationBarColor = Color.TRANSPARENT
        window.decorView.systemUiVisibility =
            View.SYSTEM_UI_FLAG_LAYOUT_STABLE or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN

        root = FrameLayout(this)
        root.setBackgroundColor(0xFF07080C.toInt())
        root.setOnApplyWindowInsetsListener { _, ins ->
            val d = resources.displayMetrics.density
            insTop = ins.systemWindowInsetTop / d
            insBot = ins.systemWindowInsetBottom / d
            js("Jarvis.onInsets(" + insTop + "," + insBot + ")")
            ins
        }

        createWeb()
        setContentView(root)

        loadPage()
        // पहले से रखी स्क्रीन दिखाओ, पीछे से नई ले आओ
        Thread {
            if (WebSync.sync(this)) runOnUiThread { loadPage() }
        }.start()

        if (AppSettings.onboarded) askBasePermissions()
    }

    // WebView बनाओ। स्क्रीन छिपे तो इसे हटाकर मेमोरी लौटाते हैं और लौटने पर फिर बनाते हैं
    private fun createWeb() {
        web = WebView(this)
        web.setBackgroundColor(0xFF07080C.toInt())

        val st = web.settings
        st.javaScriptEnabled = true
        st.domStorageEnabled = true
        st.allowFileAccess = true
        st.allowContentAccess = false
        st.cacheMode = WebSettings.LOAD_NO_CACHE
        st.mediaPlaybackRequiresUserGesture = false
        st.textZoom = 100

        web.addJavascriptInterface(WebBridge(this), "Android")
        web.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(v: WebView, r: WebResourceRequest): Boolean {
                val u = r.url.toString()
                if (u.startsWith("file://")) return false
                if (u.startsWith("https://")) {
                    try {
                        startActivity(Intent(Intent.ACTION_VIEW, r.url))
                    } catch (e: Exception) {
                    }
                }
                return true
            }

            // पन्ना लोड होने पर किनारों की नाप दोबारा भेजो (नया WebView बना हो तो ज़रूरी)
            override fun onPageFinished(v: WebView?, url: String?) {
                if (insTop > 0f || insBot > 0f) {
                    js("Jarvis.onInsets(" + insTop + "," + insBot + ")")
                }
            }
        }
        root.addView(web, FrameLayout.LayoutParams(-1, -1))
    }

    fun loadPage() {
        if (webDead) return
        web.loadUrl(WebSync.pageUrl(this))
    }

    init { JarvisBus.jsRunner = { c -> js(c) } }

    fun js(code: String) {
        runOnUiThread {
            try {
                web.evaluateJavascript("try{" + code + "}catch(e){}", null)
            } catch (e: Exception) {
            }
        }
    }

    // ---- सुनना ----

    private fun askBasePermissions() {
        val need = ArrayList<String>()
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            need.add(Manifest.permission.RECORD_AUDIO)
        }
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            need.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        if (need.isEmpty()) startJarvis(false) else requestPermissions(need.toTypedArray(), 51)
    }

    override fun onRequestPermissionsResult(code: Int, perms: Array<out String>, res: IntArray) {
        super.onRequestPermissionsResult(code, perms, res)
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED &&
            AppSettings.onboarded
        ) {
            startJarvis(false)
        }
        js("Jarvis.onPerms()")
    }

    fun startJarvis(force: Boolean) {
        if (!force && !AppSettings.alwaysOn) return
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), 51)
            return
        }
        try {
            startForegroundService(Intent(this, JarvisService::class.java))
        } catch (e: Exception) {
            JarvisBus.lastError = "सेवा शुरू नहीं हुई: " + (e.message ?: "")
        }
    }

    fun onMicTap() {
        if (!JarvisBus.running) {
            AppSettings.alwaysOn = true
            startJarvis(true)
            Toast.makeText(this, "सुनना चालू कर रहा हूँ", Toast.LENGTH_SHORT).show()
        } else {
            JarvisService.instance?.say("मैं सुन रहा हूँ", true)
        }
    }

    // ---- फ़ोटो चुनना ----

    fun pickPhoto() {
        try {
            startActivityForResult(
                Intent(Intent.ACTION_GET_CONTENT).setType("image/*").addCategory(Intent.CATEGORY_OPENABLE),
                70
            )
        } catch (e: Exception) {
            Toast.makeText(this, "गैलरी नहीं खुली", Toast.LENGTH_SHORT).show()
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 70 && resultCode == RESULT_OK && data?.data != null) {
            val bmp = PhotoUtil.decode(this, data.data!!)
            if (bmp != null) {
                File(filesDir, "avatar.jpg").writeBytes(PhotoUtil.toJpeg(PhotoUtil.shrink(bmp, 900)))
                js("Jarvis.onPhoto()")
            }
        }
    }

    // ---- JarvisBus.Ui (सेवा से स्क्रीन को ख़बर) ----

    override fun onLog(line: String) = js("Jarvis.onLog(" + JSONObject.quote(line) + ")")

    override fun onMode(mode: OrbView.Mode) = js("Jarvis.onMode('" + mode.name + "')")

    override fun onAvatar(kind: String) = js("Jarvis.onAvatar(" + JSONObject.quote(kind) + ")")

    override fun onStatus(text: String) = js("Jarvis.onStatus(" + JSONObject.quote(text) + ")")

    // ---- जीवन चक्र ----

    override fun onStart() {
        super.onStart()
        JarvisBus.ui = this
        if (webDead) {
            webDead = false
            createWeb()
            loadPage()
        }
    }

    override fun onResume() {
        super.onResume()
        JarvisService.instance?.resumeListening()
        JarvisService.instance?.refreshOverlay()
        val live = android.provider.Settings.canDrawOverlays(this) && AppSettings.edgeLight && JarvisBus.running
        js("Jarvis.onOverlay(" + live + ");Jarvis.onPerms()")
    }

    override fun onStop() {
        JarvisBus.ui = null
        // स्क्रीन छिपी है: WebView (ब्राउज़र इंजन) की मेमोरी लौटा दो, ताकि फ़ोन Jarvis को न मारे
        try {
            web.stopLoading()
            root.removeView(web)
            web.destroy()
            webDead = true
        } catch (e: Exception) {
        }
        super.onStop()
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        web.evaluateJavascript("(window.Jarvis&&Jarvis.back&&Jarvis.back())?'1':'0'") { r ->
            if (r != "\"1\"") finish()
        }
    }
}
