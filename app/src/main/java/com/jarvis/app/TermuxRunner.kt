package com.jarvis.app

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build

// Termux में तय स्क्रिप्ट चलाना (Termux का अपना RUN_COMMAND तरीका)
// Termux में एक बार: ~/.termux/termux.properties में  allow-external-apps=true
// और Android की ऐप-अनुमतियों में "Run commands in Termux environment" देना होता है।
object TermuxRunner {

    const val PKG = "com.termux"
    const val PERM = "com.termux.permission.RUN_COMMAND"
    private const val HOME = "/data/data/com.termux/files/home"
    private const val BASH = "/data/data/com.termux/files/usr/bin/bash"

    private var counter = 100

    fun installed(ctx: Context): Boolean {
        return try {
            ctx.packageManager.getPackageInfo(PKG, 0)
            true
        } catch (e: Exception) {
            false
        }
    }

    fun hasPermission(ctx: Context): Boolean {
        return ctx.checkSelfPermission(PERM) == PackageManager.PERMISSION_GRANTED
    }

    // गड़बड़ हो तो उसका संदेश लौटाता है, ठीक हो तो null
    @Synchronized
    fun run(ctx: Context, label: String, script: String, workdir: String): String? {
        if (!installed(ctx)) return "Termux इस फ़ोन में नहीं मिला"
        if (!hasPermission(ctx)) {
            return "Termux चलाने की अनुमति नहीं है, सेटिंग में जाकर दीजिए"
        }

        return try {
            val intent = Intent("com.termux.RUN_COMMAND")
            intent.setClassName(PKG, "com.termux.app.RunCommandService")
            intent.putExtra("com.termux.RUN_COMMAND_PATH", BASH)
            intent.putExtra("com.termux.RUN_COMMAND_ARGUMENTS", arrayOf("-c", script))
            intent.putExtra("com.termux.RUN_COMMAND_WORKDIR", absDir(workdir))
            intent.putExtra("com.termux.RUN_COMMAND_BACKGROUND", true)

            val back = Intent(ctx, TermuxResultReceiver::class.java)
            back.putExtra("label", label)
            var flags = PendingIntent.FLAG_UPDATE_CURRENT
            if (Build.VERSION.SDK_INT >= 31) flags = flags or PendingIntent.FLAG_MUTABLE
            val pi = PendingIntent.getBroadcast(ctx, counter++, back, flags)
            intent.putExtra("com.termux.RUN_COMMAND_PENDING_INTENT", pi)

            val started = ctx.startService(intent)
            if (started == null) "Termux की सेवा नहीं मिली, allow-external-apps जाँचिए" else null
        } catch (e: SecurityException) {
            "Termux ने अनुमति नहीं दी, allow-external-apps जाँचिए"
        } catch (e: Exception) {
            "Termux चल नहीं पाया: " + (e.message ?: "")
        }
    }

    private fun absDir(dir: String): String {
        return when {
            dir == "~" || dir.isBlank() -> HOME
            dir.startsWith("~/") -> HOME + dir.substring(1)
            else -> dir
        }
    }
}

// Termux ने काम खत्म करके जो नतीजा भेजा, उसे Jarvis तक पहुँचाता है
class TermuxResultReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val label = intent.getStringExtra("label") ?: ""
        val b = intent.getBundleExtra("result")
        val exit = b?.getInt("exitCode", -1) ?: -1
        val out = (b?.getString("stdout") ?: "").trim()
        val err = (b?.getString("stderr") ?: "").trim()
        val errmsg = (b?.getString("errmsg") ?: "").trim()
        JarvisService.instance?.onTermuxResult(label, exit, out, err, errmsg)
    }
}
