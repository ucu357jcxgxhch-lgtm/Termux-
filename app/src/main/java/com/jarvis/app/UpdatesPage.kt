package com.jarvis.app

import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.view.View
import android.widget.LinearLayout
import android.widget.ScrollView
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

// अपडेट पन्ना: आज की तारीख, ऐप का संस्करण, जुड़ाव की स्थिति, नया संस्करण जाँच
class UpdatesPage(private val a: MainActivity) {

    val view: View
    private val box = LinearLayout(a)
    private val dateLine = Ui.line(a, "")
    private val versionLine = Ui.line(a, "")
    private val netLine = Ui.line(a, "")
    private val keysLine = Ui.line(a, "")
    private val modelsLine = Ui.line(a, "")
    private val permsLine = Ui.line(a, "")
    private val newLine = Ui.note(a, "नया संस्करण जाँचने के लिए नीचे का बटन दबाइए")
    private var downloadUrl: String? = null

    init {
        box.orientation = LinearLayout.VERTICAL
        box.setPadding(Ui.dp(a, 16), Ui.dp(a, 8), Ui.dp(a, 16), Ui.dp(a, 24))

        box.addView(Ui.header(a, "आज"))
        box.addView(dateLine)
        box.addView(Ui.header(a, "ऐप"))
        box.addView(versionLine)
        box.addView(Ui.header(a, "जुड़ाव"))
        box.addView(netLine)
        box.addView(keysLine)
        box.addView(Ui.header(a, "तैयारी"))
        box.addView(modelsLine)
        box.addView(permsLine)

        box.addView(Ui.header(a, "नया संस्करण"))
        box.addView(newLine)
        box.addView(Ui.button(a, "नया संस्करण जाँचो") { checkNew() }, Ui.full(a))
        box.addView(Ui.button(a, "नया संस्करण डाउनलोड करो") {
            val u = downloadUrl
            if (u == null) {
                newLine.text = "पहले जाँचिए कि नया संस्करण है या नहीं"
            } else {
                MediaControl.openUrl(a, u)
            }
        }, Ui.full(a))

        val sv = ScrollView(a)
        sv.addView(box)
        view = sv
    }

    fun refresh() {
        dateLine.text = dateText() + "\n" + SimpleDateFormat("h:mm a", Locale.US).format(Date())

        val pi = a.packageManager.getPackageInfo(a.packageName, 0)
        @Suppress("DEPRECATION")
        val code = if (Build.VERSION.SDK_INT >= 28) pi.longVersionCode else pi.versionCode.toLong()
        val installed = SimpleDateFormat("d MMM yyyy, h:mm a", Locale("hi", "IN")).format(Date(pi.lastUpdateTime))
        versionLine.text = "संस्करण ${pi.versionName} (build $code)\nइंस्टॉल हुआ: $installed"

        netLine.text = "इंटरनेट: " + (if (online()) "जुड़ा है ✓" else "नहीं जुड़ा ✗") +
            "\nसुनना: " + (if (JarvisBus.running) "चालू ✓" else "बंद ✗")

        keysLine.text = "Groq चाबी: " + (if (AppSettings.groqKey.isBlank()) "खाली" else "सेव ✓") +
            "\nGemini चाबी: " + (if (AppSettings.geminiKey.isBlank()) "खाली" else "सेव ✓")

        modelsLine.text = "हिंदी सुनना (Vosk): " + (if (JarvisBus.voskReady) "तैयार ✓" else "तैयार नहीं") +
            "\nआवाज़ पहचान: " + (if (JarvisBus.spkReady) "तैयार ✓" else "तैयार नहीं") +
            "\nचेहरा मॉडल: " + (if (JarvisBus.faceReady) "तैयार ✓" else "पहली बार चेहरे वाले काम पर बनेगा")

        permsLine.text = "माइक अनुमति: " + yes(a.checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) == 0) +
            "\nकैमरा अनुमति: " + yes(a.checkSelfPermission(android.Manifest.permission.CAMERA) == 0) +
            "\nऊपर दिखने की अनुमति: " + yes(Settings.canDrawOverlays(a)) +
            "\nTermux: " + yes(TermuxRunner.installed(a) && TermuxRunner.hasPermission(a))
    }

    private fun yes(b: Boolean) = if (b) "है ✓" else "नहीं ✗"

    private fun online(): Boolean {
        return try {
            val cm = a.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
            val caps = cm.getNetworkCapabilities(cm.activeNetwork)
            caps != null && caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        } catch (e: Exception) {
            false
        }
    }

    // GitHub की "latest" रिलीज़ देखकर बताओ कि ऐप से नई है या नहीं
    private fun checkNew() {
        newLine.text = "जाँच रहा हूँ..."
        Thread {
            var msg = ""
            var url: String? = null
            try {
                val c = URL("https://api.github.com/repos/ucu357jcxgxhch-lgtm/Termux-/releases/tags/latest")
                    .openConnection() as HttpURLConnection
                c.connectTimeout = 6000
                c.readTimeout = 8000
                c.setRequestProperty("User-Agent", "jarvis-app")
                c.setRequestProperty("Accept", "application/vnd.github+json")
                val code = c.responseCode
                if (code != 200) {
                    msg = "जाँच नहीं हो पाई (HTTP $code)"
                } else {
                    val body = c.inputStream.bufferedReader().use { it.readText() }
                    val j = JSONObject(body)
                    val published = j.optString("published_at", "")
                    val fmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
                    fmt.timeZone = TimeZone.getTimeZone("UTC")
                    val pubTime = fmt.parse(published)?.time ?: 0L
                    val installed = a.packageManager.getPackageInfo(a.packageName, 0).lastUpdateTime
                    val assets = j.optJSONArray("assets")
                    if (assets != null && assets.length() > 0) {
                        url = assets.getJSONObject(0).optString("browser_download_url", "")
                    }
                    msg = if (pubTime > installed + 60_000) {
                        "नया संस्करण मौजूद है (" +
                            SimpleDateFormat("d MMM, h:mm a", Locale("hi", "IN")).format(Date(pubTime)) + ")"
                    } else {
                        "आपके पास सबसे नया संस्करण है ✓"
                    }
                }
                c.disconnect()
            } catch (e: Exception) {
                msg = "जाँच नहीं हो पाई: " + (e.message ?: "")
            }
            a.runOnUiThread {
                newLine.text = msg
                val u = url
                downloadUrl = if (u.isNullOrBlank()) null else u
            }
        }.start()
    }
}
