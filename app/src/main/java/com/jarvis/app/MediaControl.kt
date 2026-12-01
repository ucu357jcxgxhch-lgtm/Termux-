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
            val i = ctx.packageManager.getLaunchIntentForPackage(pkg) ?: return false
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            ctx.startActivity(i)
            true
        } catch (e: Exception) {
            false
        }
    }

    fun openUrl(ctx: Context, url: String): Boolean {
        return try {
            val i = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            ctx.startActivity(i)
            true
        } catch (e: Exception) {
            false
        }
    }
}
