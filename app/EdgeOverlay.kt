package com.jarvis.app

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.Shader
import android.os.Build
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import kotlin.math.sin

// स्क्रीन के चारों किनारों पर चमकती पट्टी: बोलते समय लाल, सुनते समय हरी, ख़ाली समय नीली
class EdgeGlowView(ctx: Context) : View(ctx) {

    private var color = 0xFF2FA8FF.toInt()
    private var pulsing = false
    private var phase = 0f
    private var lastNs = System.nanoTime()

    private val glow = Paint(Paint.ANTI_ALIAS_FLAG)
    private val line = Paint(Paint.ANTI_ALIAS_FLAG)
    private val density = ctx.resources.displayMetrics.density

    private var top: LinearGradient? = null
    private var bottom: LinearGradient? = null
    private var left: LinearGradient? = null
    private var right: LinearGradient? = null

    init {
        line.style = Paint.Style.STROKE
        line.strokeWidth = 3f * density
    }

    fun setColorMode(m: OrbView.Mode) {
        color = when (m) {
            OrbView.Mode.SPEAKING -> 0xFFFF3B30.toInt()
            OrbView.Mode.LISTENING -> 0xFF39FF14.toInt()
            OrbView.Mode.IDLE -> 0xFF2FA8FF.toInt()
        }
        pulsing = m != OrbView.Mode.IDLE
        rebuild()
        invalidate()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        rebuild()
    }

    private fun rebuild() {
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        val t = 20f * density
        val c0 = Color.argb(240, Color.red(color), Color.green(color), Color.blue(color))
        val c1 = Color.argb(0, Color.red(color), Color.green(color), Color.blue(color))

        top = LinearGradient(0f, 0f, 0f, t, c0, c1, Shader.TileMode.CLAMP)
        bottom = LinearGradient(0f, h, 0f, h - t, c0, c1, Shader.TileMode.CLAMP)
        left = LinearGradient(0f, 0f, t, 0f, c0, c1, Shader.TileMode.CLAMP)
        right = LinearGradient(w, 0f, w - t, 0f, c0, c1, Shader.TileMode.CLAMP)
        line.color = color
    }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        val now = System.nanoTime()
        phase += (now - lastNs) / 1e9f * 5f
        lastNs = now

        val a = if (pulsing) (0.7f + 0.3f * sin(phase)) else 1f
        val alpha = (255 * a).toInt()
        val t = 20f * density

        glow.alpha = alpha
        glow.shader = top
        canvas.drawRect(0f, 0f, w, t, glow)
        glow.shader = bottom
        canvas.drawRect(0f, h - t, w, h, glow)
        glow.shader = left
        canvas.drawRect(0f, 0f, t, h, glow)
        glow.shader = right
        canvas.drawRect(w - t, 0f, w, h, glow)

        // ठीक किनारे पर पतली तेज़ लकीर
        line.alpha = alpha
        val inset = line.strokeWidth / 2f
        canvas.drawRect(inset, inset, w - inset, h - inset, line)

        if (pulsing) postInvalidateOnAnimation()
    }
}

// दूसरे ऐप (YouTube, Instagram) के ऊपर भी दिखने वाली किनारे की रोशनी
// इसके लिए Android की "दूसरे ऐप के ऊपर दिखाओ" अनुमति चाहिए।
class EdgeOverlay(private val ctx: Context) {

    private val wm = ctx.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private var view: EdgeGlowView? = null

    fun canShow(): Boolean = Settings.canDrawOverlays(ctx)

    fun isShowing(): Boolean = view != null

    fun show(): Boolean {
        if (view != null) return true
        if (!canShow()) return false

        val v = EdgeGlowView(ctx)
        val flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS

        val lp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            flags,
            PixelFormat.TRANSLUCENT
        )
        lp.gravity = Gravity.TOP or Gravity.START
        if (Build.VERSION.SDK_INT >= 30) {
            lp.layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
        } else if (Build.VERSION.SDK_INT >= 28) {
            lp.layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }

        return try {
            wm.addView(v, lp)
            view = v
            v.setColorMode(JarvisBus.curMode)
            true
        } catch (e: Exception) {
            JarvisBus.lastError = "किनारे की रोशनी नहीं लग पाई: " + (e.message ?: "")
            false
        }
    }

    fun hide() {
        val v = view ?: return
        try {
            wm.removeView(v)
        } catch (e: Exception) {
        }
        view = null
    }

    fun setMode(m: OrbView.Mode) {
        view?.setColorMode(m)
    }
}
