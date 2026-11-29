package com.jarvis.app

import android.content.Context
import android.media.AudioManager
import android.view.KeyEvent

// YouTube, Instagram जैसी ऐप में चल रहे वीडियो को मीडिया बटन भेजकर कंट्रोल करता है
object MediaControl {

    const val YOUTUBE = "com.google.android.youtube"
    const val INSTAGRAM = "com.instagram.android"

    private fun sendKey(context: Context, keyCode: Int) {
        val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
        audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
    }

    fun playPause(context: Context) = sendKey(context, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)

    fun next(context: Context) = sendKey(context, KeyEvent.KEYCODE_MEDIA_NEXT)

    fun previous(context: Context) = sendKey(context, KeyEvent.KEYCODE_MEDIA_PREVIOUS)

    fun openApp(context: Context, packageName: String): Boolean {
        val intent = context.packageManager.getLaunchIntentForPackage(packageName) ?: return false
        context.startActivity(intent)
        return true
    }
}
