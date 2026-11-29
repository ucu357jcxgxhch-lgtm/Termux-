package com.jarvis.app

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.view.View
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.sin

// किरदार की तस्वीर दिखाता है। बोलते समय मुँह खुलता-बंद होता है।
// तस्वीरें res/drawable-nodpi में इन नामों से रहती हैं:
//   <नाम>_full, <नाम>_closed, <नाम>_half, <नाम>_open   (जैसे girl_closed)
class CharacterView(context: Context) : View(context) {

    var mode = OrbView.Mode.IDLE

    private var full: Bitmap? = null
    private var closed: Bitmap? = null
    private var half: Bitmap? = null
    private var open: Bitmap? = null

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val dst = RectF()
    private val startNs = System.nanoTime()

    // कम से कम एक तस्वीर मिले तो true
    fun load(prefix: String): Boolean {
        full = decode(prefix + "_full")
        closed = decode(prefix + "_closed")
        half = decode(prefix + "_half")
        open = decode(prefix + "_open")
        invalidate()
        return full != null || closed != null || half != null || open != null
    }

    private fun decode(name: String): Bitmap? {
        val id = resources.getIdentifier(name, "drawable", context.packageName)
        if (id == 0) return null

        // बड़ी तस्वीर को छोटा करके खोलते हैं, ताकि memory न भरे
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeResource(resources, id, bounds)

        var sample = 1
        while (bounds.outWidth / sample > 1400 || bounds.outHeight / sample > 1400) {
            sample *= 2
        }
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        return BitmapFactory.decodeResource(resources, id, opts)
    }

    // अभी कौन-सी तस्वीर दिखानी है
    private fun currentBitmap(t: Float): Bitmap? {
        val idle = closed ?: full ?: half ?: open
        if (mode != OrbView.Mode.SPEAKING) return idle

        // हर ~0.11 सेकंड में मुँह की नई हालत, थोड़ी बेतरतीब
        val step = (t * 9f).toInt()
        val r = abs(sin(step * 12.9898f) * 43758.5453f) % 1f

        return when {
            r < 0.25f -> idle
            r < 0.60f -> half ?: open ?: idle
            else -> open ?: half ?: idle
        }
    }

    override fun onDraw(canvas: Canvas) {
        val t = (System.nanoTime() - startNs) / 1e9f
        val bmp = currentBitmap(t)

        if (bmp != null && width > 0 && height > 0) {
            val density = resources.displayMetrics.density

            // साँस लेने जैसा हल्का ऊपर-नीचे होना
            val bob = sin(t * 1.6f) * 3f * density
            val pulse = if (mode == OrbView.Mode.SPEAKING) {
                1f + 0.012f * sin(t * 8f)
            } else {
                1f
            }

            val fit = min(width / bmp.width.toFloat(), height / bmp.height.toFloat())
            val scale = fit * 0.98f * pulse
            val w = bmp.width * scale
            val h = bmp.height * scale
            val left = (width - w) / 2f
            val top = (height - h) / 2f + bob

            dst.set(left, top, left + w, top + h)
            canvas.drawBitmap(bmp, null, dst, paint)
        }

        postInvalidateOnAnimation()
    }
}
