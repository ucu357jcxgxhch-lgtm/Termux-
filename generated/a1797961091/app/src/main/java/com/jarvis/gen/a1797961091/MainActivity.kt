package com.jarvis.gen.a1797961091

import android.app.Activity
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {
    private var count = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val rootLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(48, 48, 48, 48)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.MATCH_PARENT
            )
        }

        val titleTextView = TextView(this).apply {
            text = "साधारण काउंटर ऐप"
            textSize = 24f
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, 32)
        }

        val countTextView = TextView(this).apply {
            text = count.toString()
            textSize = 48f
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, 32)
        }

        val incrementButton = Button(this).apply {
            text = "गिनती बढ़ाएं (+)"
            textSize = 18f
            setOnClickListener {
                count++
                countTextView.text = count.toString()
            }
        }

        val decrementButton = Button(this).apply {
            text = "गिनती घटाएं (-)"
            textSize = 18f
            setOnClickListener {
                count--
                countTextView.text = count.toString()
            }
        }

        val resetButton = Button(this).apply {
            text = "रीसेट करें"
            textSize = 18f
            setOnClickListener {
                count = 0
                countTextView.text = count.toString()
            }
        }

        rootLayout.addView(titleTextView)
        rootLayout.addView(countTextView)
        rootLayout.addView(incrementButton)
        rootLayout.addView(decrementButton)
        rootLayout.addView(resetButton)

        setContentView(rootLayout)
    }
}