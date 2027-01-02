package com.jarvis.app

import android.content.Intent
import android.media.AudioManager
import android.net.Uri
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class JarvisSmokeTest {

    @Test
    fun appHasLaunchableMainActivity() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val launchIntent = context.packageManager.getLaunchIntentForPackage(context.packageName)
        assertNotNull("Jarvis launcher activity is missing from the installed APK", launchIntent)
        launchIntent!!.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(launchIntent)
        InstrumentationRegistry.getInstrumentation().waitForIdleSync()
        assertNotNull(
            "Jarvis main activity could not be launched",
            context.packageManager.getActivityInfo(
                android.content.ComponentName(context.packageName, "com.jarvis.app.MainActivity"),
                0
            )
        )
    }

    @Test
    fun youtubeSongPlaybackSmokeTestWhenYoutubeIsInstalled() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val youtubeIntent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("https://www.youtube.com/watch?v=jfKfPfyJRdk")
        ).apply {
            setPackage("com.google.android.youtube")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        val youtubeHandler = context.packageManager.resolveActivity(youtubeIntent, 0)
        assumeTrue(
            "SKIPPED: YouTube app is not installed in this CI emulator; install YouTube or run on a device with YouTube.",
            youtubeHandler != null
        )

        context.startActivity(youtubeIntent)
        val audio = context.getSystemService(AudioManager::class.java)
        var musicActive = false
        val deadline = System.currentTimeMillis() + 30_000L
        while (System.currentTimeMillis() < deadline) {
            instrumentation.waitForIdleSync()
            if (audio.isMusicActive) {
                musicActive = true
                break
            }
            Thread.sleep(1_000L)
        }

        assertTrue(
            "YouTube opened but Android reported no active music audio after 30 seconds. Check network, YouTube sign-in/consent, video availability, device volume, and playback controls.",
            musicActive
        )
    }
}