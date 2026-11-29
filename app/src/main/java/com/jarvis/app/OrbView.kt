package com.jarvis.app

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.view.View
import java.util.Random
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

// सफ़ेद कणों का घूमता गोला: बीच में चमक, कभी बिखरता है, फिर जुड़ जाता है
class OrbView(context: Context) : View(context) {

    enum class Mode { IDLE, LISTENING, SPEAKING }

    var mode = Mode.IDLE

    private val count = 850
    private val rnd = Random(7)

    // गोले पर हर कण की जगह
    private val bx = FloatArray(count)
    private val by = FloatArray(count)
    private val bz = FloatArray(count)

    // बिखरते समय हर कण किस तरफ़ जाएगा
    private val dx = FloatArray(count)
    private val dy = FloatArray(count)
    private val dz = FloatArray(count)

    private val dot = Paint(Paint.ANTI_ALIAS_FLAG)
    private val glow = Paint(Paint.ANTI_ALIAS_FLAG)

    private val startNs = System.nanoTime()
    private var lastNs = startNs
    private var spin = 0f
    private var energy = 0f

    private var cx = 0f
    private var cy = 0f
    private var radius = 0f

    init {
        for (i in 0 until count) {
            // गोले की सतह पर एक बराबर बँटी जगह
            var x = rnd.nextGaussian().toFloat()
            var y = rnd.nextGaussian().toFloat()
            var z = rnd.nextGaussian().toFloat()
            val len = max(0.0001f, sqrt(x * x + y * y + z * z))
            x /= len
            y /= len
            z /= len

            // ज़्यादातर कण बाहरी परत पर, कुछ अंदर
            val shell = if (rnd.nextFloat() < 0.8f) {
                0.94f + 0.06f * rnd.nextFloat()
            } else {
                0.3f + 0.6f * rnd.nextFloat()
            }
            bx[i] = x * shell
            by[i] = y * shell
            bz[i] = z * shell

            // बिखरने की दिशा
            var ex = rnd.nextGaussian().toFloat()
            var ey = rnd.nextGaussian().toFloat()
            var ez = rnd.nextGaussian().toFloat()
            val el = max(0.0001f, sqrt(ex * ex + ey * ey + ez * ez))
            val power = 0.6f + rnd.nextFloat()
            ex = ex / el * power
            ey = ey / el * power
            ez = ez / el * power
            dx[i] = ex
            dy[i] = ey
            dz[i] = ez
        }
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        cx = w / 2f
        cy = h / 2f
        radius = min(w, h) * 0.30f

        glow.shader = RadialGradient(
            cx, cy, max(1f, radius * 0.9f),
            intArrayOf(
                Color.argb(230, 255, 255, 255),
                Color.argb(70, 255, 255, 255),
                Color.argb(0, 255, 255, 255)
            ),
            floatArrayOf(0f, 0.25f, 1f),
            Shader.TileMode.CLAMP
        )
    }

    override fun onDraw(canvas: Canvas) {
        val now = System.nanoTime()
        val dt = (now - lastNs) / 1e9f
        lastNs = now
        val t = (now - startNs) / 1e9f

        // मोड के हिसाब से जोश धीरे-धीरे बदलता है
        val target = when (mode) {
            Mode.SPEAKING -> 1f
            Mode.LISTENING -> 0.5f
            Mode.IDLE -> 0f
        }
        energy += (target - energy) * min(1f, dt * 4f)

        spin += dt * (0.5f + energy * 1.2f)

        // हर 9 सेकंड में एक बार बिखरता है, फिर जुड़ जाता है
        val u = (t % 9f) / 9f
        var scatter = max(0f, sin(2.0 * PI * u).toFloat()).pow(2)
        scatter *= (1f - energy * 0.8f)
        if (mode == Mode.SPEAKING) {
            scatter += 0.04f * (0.5f + 0.5f * sin(t * 14f))
        }

        val r = radius * (1f + 0.04f * energy * sin(t * 9f))
        val density = resources.displayMetrics.density

        val ca = cos(spin)
        val sa = sin(spin)
        val ct = cos(0.4f)
        val st = sin(0.4f)

        // मोड के हिसाब से कणों का रंग
        val cr: Int
        val cg: Int
        val cb: Int
        when (mode) {
            Mode.LISTENING -> { cr = 190; cg = 255; cb = 235 }
            Mode.SPEAKING -> { cr = 200; cg = 225; cb = 255 }
            Mode.IDLE -> { cr = 255; cg = 255; cb = 255 }
        }

        // बीच की चमक
        glow.alpha = min(255, (150 + 100 * energy).toInt())
        canvas.drawCircle(cx, cy, r, glow)

        for (i in 0 until count) {
            val x = bx[i] + dx[i] * scatter * 1.8f
            val y = by[i] + dy[i] * scatter * 1.8f
            val z = bz[i] + dz[i] * scatter * 1.8f

            // Y के चारों ओर घूमना
            val x1 = x * ca + z * sa
            val z1 = -x * sa + z * ca

            // थोड़ा झुकाव
            val y2 = y * ct - z1 * st
            val z2 = y * st + z1 * ct

            // पास के कण बड़े और चमकीले
            val f = 6f / (6f - z2)
            val px = cx + x1 * f * r
            val py = cy + y2 * f * r

            val depth = (z2 / 1.5f + 1f) / 2f
            val d = min(1f, max(0f, depth))
            val alpha = (60 + 195 * d).toInt()
            val size = (0.8f + 1.8f * d) * density

            dot.setARGB(alpha, cr, cg, cb)
            canvas.drawCircle(px, py, size, dot)
        }

        postInvalidateOnAnimation()
    }
}
