package com.jarvis.app

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.os.SystemClock

// User-enabled notification reader: announces incoming call and WhatsApp notifications.
class NotificationAnnouncer : NotificationListenerService() {
    private var lastKey = ""
    private var lastAt = 0L

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null || sbn.packageName == packageName) return
        val extras = sbn.notification.extras ?: return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        val body = (extras.getCharSequence(Notification.EXTRA_BIG_TEXT)
            ?: extras.getCharSequence(Notification.EXTRA_TEXT))?.toString()?.trim().orEmpty()
        if (title.isBlank() && body.isBlank()) return

        val isWhatsApp = sbn.packageName == "com.whatsapp" ||
            sbn.packageName == "com.whatsapp.w4b"
        val isPhone = sbn.packageName in setOf(
            "com.google.android.dialer", "com.android.dialer",
            "com.android.phone", "com.android.incallui"
        )
        val isCall = sbn.notification.category == Notification.CATEGORY_CALL ||
            (isPhone && (title.contains("call", true) || body.contains("incoming", true) ||
                title.contains("कॉल") || body.contains("कॉल")))
        if (!isWhatsApp && !isCall) return

        val now = SystemClock.elapsedRealtime()
        val key = sbn.packageName + "|" + title + "|" + body
        if (key == lastKey && now - lastAt < 12_000L) return
        if (now - lastAt < 1800L) return
        lastKey = key
        lastAt = now

        val message = if (isCall) {
            "फोन आ रहा है। " + listOf(title, body).filter { it.isNotBlank() }.distinct().joinToString(". ")
        } else {
            "व्हाट्सएप संदेश। " + listOf(title, body).filter { it.isNotBlank() }.distinct().joinToString(". ")
        }
        android.os.Handler(mainLooper).post {
            JarvisService.instance?.say(message.take(420), true)
        }
    }
}
