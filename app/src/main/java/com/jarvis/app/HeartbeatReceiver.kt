package com.jarvis.app

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.SystemClock

// हर 10 मिनट एक अलार्म: सेवा बंद मिले और आपने "हमेशा चालू" रखा हो, तो दोबारा शुरू करो
// अलार्म सिस्टम में रहता है, इसलिए Jarvis की प्रक्रिया मरने के बाद भी चलता है
class HeartbeatReceiver : BroadcastReceiver() {

    override fun onReceive(ctx: Context, intent: Intent?) {
        AppSettings.init(ctx)
        if (!AppSettings.alwaysOn) return

        if (JarvisService.instance == null) {
            JarvisBus.log("जाँच: अलार्म ने सेवा दोबारा शुरू करने की कोशिश की, " + timeText())
            try {
                ctx.startForegroundService(Intent(ctx, JarvisService::class.java))
            } catch (e: Exception) {
                JarvisBus.log("जाँच: दोबारा शुरू नहीं हो पाई: " + (e.message ?: ""))
            }
        }
        schedule(ctx)
    }

    companion object {
        private const val GAP_MS = 10 * 60 * 1000L
        private const val REQ = 3

        private fun pending(ctx: Context): PendingIntent =
            PendingIntent.getBroadcast(
                ctx, REQ, Intent(ctx, HeartbeatReceiver::class.java),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )

        fun schedule(ctx: Context) {
            try {
                val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
                am.setAndAllowWhileIdle(
                    AlarmManager.ELAPSED_REALTIME_WAKEUP,
                    SystemClock.elapsedRealtime() + GAP_MS,
                    pending(ctx)
                )
            } catch (e: Exception) {
                JarvisBus.lastError = "अलार्म सेट नहीं हुआ: " + (e.message ?: "")
            }
        }

        fun cancel(ctx: Context) {
            try {
                val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
                am.cancel(pending(ctx))
            } catch (e: Exception) {
            }
        }
    }
}
