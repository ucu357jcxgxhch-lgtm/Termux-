package com.jarvis.app

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.view.KeyEvent

// ऐप खोलना और गाने/वीडियो की मीडिया-कुंजियाँ
object MediaControl {

    const val YOUTUBE = "com.google.android.youtube"
    const val INSTAGRAM = "com.instagram.android"

    fun sendKey(ctx: Context, code: Int) {
        val am = ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        am.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, code))
        am.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, code))
    }

    fun pause(ctx: Context) = sendKey(ctx, KeyEvent.KEYCODE_MEDIA_PAUSE)
    fun play(ctx: Context) = sendKey(ctx, KeyEvent.KEYCODE_MEDIA_PLAY)
    fun next(ctx: Context) = sendKey(ctx, KeyEvent.KEYCODE_MEDIA_NEXT)
    fun previous(ctx: Context) = sendKey(ctx, KeyEvent.KEYCODE_MEDIA_PREVIOUS)

    // ऐप खुल गया तो true
    fun openApp(ctx: Context, pkg: String): Boolean {
        return try {
            val i = ctx.packageManager.getLaunchIntentForPackage(pkg)
            if (i == null) {
                JarvisBus.log("जाँच: $pkg का लॉन्च नहीं मिला")
                return false
            }
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            ctx.startActivity(i)
            // भारी ऐप खुला है: Jarvis अपना भारी मॉडल हटाए (माइक चालू रहता है), वरना फ़ोन उसे मार देता है
            JarvisService.instance?.unloadSoon()
            // जाँच के लिए: चैट में दिखेगा कि खोलने की कोशिश हुई, और किस समय
            JarvisBus.log("जाँच: $pkg खोलने की कोशिश की, " + timeText())
            JarvisBus.lastError = "आख़िरी खोलना: $pkg"
            verifyLaunch(ctx, pkg, i)
            true
        } catch (e: Exception) {
            JarvisBus.log("जाँच: $pkg नहीं खुला: " + (e.message ?: ""))
            false
        }
    }

    private val ui = Handler(Looper.getMainLooper())

    private fun frontPkg(): String? {
        val acc = JarvisAccess.instance ?: return null
        return try {
            acc.rootInActiveWindow?.packageName?.toString()
        } catch (e: Exception) {
            null
        }
    }

    // ऐप सच में सामने आया या नहीं (एक्सेसिबिलिटी चालू हो तब जाँच होती है):
    // न आया हो तो एक्सेसिबिलिटी से दोबारा खोलो, फिर भी न आए तो सूचना भेजो (उस पर दबाने से खुलेगा)
    fun verifyLaunch(ctx: Context, pkg: String, i: Intent) {
        if (JarvisAccess.instance == null) return
        ui.postDelayed({
            val now = frontPkg()
            if (now == pkg) return@postDelayed
            JarvisBus.log("जाँच: $pkg सामने नहीं आया (अभी सामने: " + (now ?: "पता नहीं") + "), दोबारा कोशिश")
            try {
                JarvisAccess.instance?.startActivity(Intent(i).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            } catch (e: Exception) {
                JarvisBus.log("जाँच: दोबारा कोशिश नहीं हो पाई: " + (e.message ?: ""))
            }
            ui.postDelayed({
                if (frontPkg() == pkg) {
                    JarvisBus.log("जाँच: दोबारा कोशिश से $pkg खुल गया")
                    return@postDelayed
                }
                JarvisBus.log("जाँच: फिर भी $pkg नहीं खुला, सूचना भेज रहा हूँ (उस पर दबाइए)")
                notifyOpen(ctx, pkg, i)
            }, 3000)
        }, 3000)
    }

    private fun notifyOpen(ctx: Context, pkg: String, i: Intent) {
        try {
            val pi = PendingIntent.getActivity(
                ctx, pkg.hashCode(), Intent(i).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            val n = Notification.Builder(ctx, "jarvis_listen")
                .setSmallIcon(android.R.drawable.ic_menu_view)
                .setContentTitle("ऐप खोलने के लिए यहाँ दबाइए")
                .setContentText(pkg)
                .setContentIntent(pi)
                .setAutoCancel(true)
                .build()
            (ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).notify(9, n)
        } catch (e: Exception) {
            JarvisBus.log("जाँच: सूचना नहीं भेज पाया: " + (e.message ?: ""))
        }
    }

    fun openUrl(ctx: Context, url: String): Boolean {
        return try {
            val i = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            ctx.startActivity(i)
            JarvisService.instance?.unloadSoon()
            true
        } catch (e: Exception) {
            false
        }
    }
}
