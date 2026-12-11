package com.jarvis.app

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.provider.AlarmClock
import android.provider.MediaStore
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// कमांड वाले छोटे फ़ीचर। हर फ़ंक्शन एक जवाब (बोलने वाला वाक्य) लौटाता है।
object Features {

    // बोले गए वाक्य से पहला नंबर निकालो: "5 बजे" या "पाँच बजे"
    fun number(cmd: String): Int? {
        Regex("\\d+").find(cmd)?.value?.toIntOrNull()?.let { return it }
        val words = listOf(
            "एक" to 1, "दो" to 2, "तीन" to 3, "चार" to 4, "पांच" to 5, "पाँच" to 5,
            "छह" to 6, "छः" to 6, "सात" to 7, "आठ" to 8, "नौ" to 9, "दस" to 10,
            "ग्यारह" to 11, "बारह" to 12
        )
        val parts = cmd.split(" ")
        for ((w, n) in words) if (parts.contains(w)) return n
        return null
    }

    fun volume(ctx: Context, up: Boolean): String {
        val am = ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        am.adjustStreamVolume(
            AudioManager.STREAM_MUSIC,
            if (up) AudioManager.ADJUST_RAISE else AudioManager.ADJUST_LOWER,
            AudioManager.FLAG_SHOW_UI
        )
        return if (up) "आवाज़ बढ़ा दी" else "आवाज़ कम कर दी"
    }

    fun alarm(ctx: Context, hour: Int, minute: Int): String {
        val i = Intent(AlarmClock.ACTION_SET_ALARM)
            .putExtra(AlarmClock.EXTRA_HOUR, hour)
            .putExtra(AlarmClock.EXTRA_MINUTES, minute)
            .putExtra(AlarmClock.EXTRA_SKIP_UI, true)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return try {
            ctx.startActivity(i)
            "$hour बजकर ${"%02d".format(minute)} मिनट का अलार्म लगा दिया"
        } catch (e: Exception) {
            "फ़ोन में अलार्म ऐप नहीं मिला"
        }
    }

    fun timer(ctx: Context, minutes: Int): String {
        val i = Intent(AlarmClock.ACTION_SET_TIMER)
            .putExtra(AlarmClock.EXTRA_LENGTH, minutes * 60)
            .putExtra(AlarmClock.EXTRA_SKIP_UI, true)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return try {
            ctx.startActivity(i)
            "$minutes मिनट का टाइमर लगा दिया"
        } catch (e: Exception) {
            "फ़ोन में टाइमर ऐप नहीं मिला"
        }
    }

    // नोट फ़ोन के अंदर की फ़ाइल में जुड़ता है
    fun note(ctx: Context, text: String): String {
        if (text.isBlank()) return "क्या नोट करूँ?"
        val stamp = SimpleDateFormat("dd-MM HH:mm", Locale.US).format(Date())
        File(ctx.filesDir, "notes.txt").appendText("$stamp  $text\n")
        return "नोट सेव हो गया"
    }

    // स्क्रीनशॉट: एक्सेसिबिलिटी चालू होनी चाहिए (Android 9 या नया)
    fun screenshot(): String {
        val acc = JarvisAccess.instance ?: return "पहले एक्सेसिबिलिटी चालू कीजिए"
        if (Build.VERSION.SDK_INT < 28) return "यह फ़ोन स्क्रीनशॉट का रास्ता नहीं देता"
        return if (acc.performGlobalAction(AccessibilityService.GLOBAL_ACTION_TAKE_SCREENSHOT))
            "स्क्रीनशॉट ले लिया"
        else "स्क्रीनशॉट नहीं हो पाया"
    }

    // गैलरी की सबसे नई फ़ोटो
    fun latestPhoto(ctx: Context): Uri? {
        return try {
            ctx.contentResolver.query(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                arrayOf(MediaStore.Images.Media._ID),
                null, null,
                MediaStore.Images.Media.DATE_ADDED + " DESC"
            )?.use { c ->
                if (c.moveToFirst()) Uri.withAppendedPath(
                    MediaStore.Images.Media.EXTERNAL_CONTENT_URI, c.getLong(0).toString()
                ) else null
            }
        } catch (e: Exception) {
            null
        }
    }

    // फ़ोटो को किसी ऐप के शेयर में भेजो। पोस्ट का आखिरी बटन आप खुद दबाएँगे।
    fun sharePhoto(ctx: Context, pkg: String, label: String): String {
        val uri = latestPhoto(ctx) ?: return "कोई फ़ोटो नहीं मिली, गैलरी की अनुमति देखिए"
        val i = Intent(Intent.ACTION_SEND)
            .setType("image/*")
            .putExtra(Intent.EXTRA_STREAM, uri)
            .setPackage(pkg)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        return try {
            ctx.startActivity(i)
            "$label में फ़ोटो खोल दी, आखिरी बटन आप दबाइए"
        } catch (e: Exception) {
            "$label ऐप नहीं मिला"
        }
    }
}
