package com.jarvis.app

import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.net.Uri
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
            true
        } catch (e: Exception) {
            JarvisBus.log("जाँच: $pkg नहीं खुला: " + (e.message ?: ""))
            false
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
