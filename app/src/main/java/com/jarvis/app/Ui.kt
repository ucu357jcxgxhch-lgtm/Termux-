package com.jarvis.app

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

// स्क्रीन बनाने के छोटे औज़ार (सारे बटन एक जैसे दिखें)
object Ui {

    const val BG = 0xFF0B0D12.toInt()
    const val CARD = 0xFF1B1F27.toInt()
    const val TEXT = 0xFFEDEFF3.toInt()
    const val MUTED = 0xFF9AA3B2.toInt()
    const val RED = 0xFFFF3B30.toInt()
    const val GREEN = 0xFF39FF14.toInt()
    const val BLUE = 0xFF2FA8FF.toInt()

    fun dp(ctx: Context, v: Int): Int = (v * ctx.resources.displayMetrics.density).toInt()

    fun round(color: Int, radiusPx: Float): GradientDrawable {
        val d = GradientDrawable()
        d.setColor(color)
        d.cornerRadius = radiusPx
        return d
    }

    fun styleButton(ctx: Context, b: Button) {
        b.setTextColor(TEXT)
        b.isAllCaps = false
        b.textSize = 15f
        b.background = round(CARD, dp(ctx, 14).toFloat())
        b.setPadding(dp(ctx, 12), dp(ctx, 10), dp(ctx, 12), dp(ctx, 10))
    }

    fun button(ctx: Context, label: String, onClick: () -> Unit): Button {
        val b = Button(ctx)
        b.text = label
        styleButton(ctx, b)
        b.setOnClickListener { onClick() }
        return b
    }

    // दबाने पर लेबल बदलने वाला बटन (चालू/बंद जैसा)
    fun toggle(ctx: Context, label: () -> String, onTap: () -> Unit): Button {
        val b = Button(ctx)
        b.text = label()
        styleButton(ctx, b)
        b.setOnClickListener {
            onTap()
            b.text = label()
        }
        return b
    }

    fun header(ctx: Context, text: String): TextView {
        val t = TextView(ctx)
        t.text = text
        t.setTextColor(TEXT)
        t.textSize = 17f
        t.setTypeface(t.typeface, android.graphics.Typeface.BOLD)
        t.setPadding(0, dp(ctx, 22), 0, dp(ctx, 6))
        return t
    }

    fun note(ctx: Context, text: String): TextView {
        val t = TextView(ctx)
        t.text = text
        t.setTextColor(MUTED)
        t.textSize = 13f
        t.setPadding(0, dp(ctx, 2), 0, dp(ctx, 4))
        return t
    }

    fun line(ctx: Context, text: String): TextView {
        val t = TextView(ctx)
        t.text = text
        t.setTextColor(TEXT)
        t.textSize = 15f
        t.setPadding(0, dp(ctx, 6), 0, dp(ctx, 6))
        return t
    }

    // बराबर चौड़ाई के बटन एक पंक्ति में
    fun row(ctx: Context, vararg views: View): LinearLayout {
        val r = LinearLayout(ctx)
        r.orientation = LinearLayout.HORIZONTAL
        r.gravity = Gravity.CENTER_VERTICAL
        for ((i, v) in views.withIndex()) {
            val lp = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            if (i > 0) lp.leftMargin = dp(ctx, 8)
            r.addView(v, lp)
        }
        return r
    }

    fun full(ctx: Context): LinearLayout.LayoutParams {
        val lp = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        )
        lp.topMargin = dp(ctx, 6)
        return lp
    }

    fun transparent(): Int = Color.TRANSPARENT
}
