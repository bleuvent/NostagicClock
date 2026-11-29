package com.bleuvent.nostalgicclock

import android.app.Activity
import android.os.Bundle
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(28, 32, 28, 32)
            setBackgroundColor(0xFF090B10.toInt())
        }
        val clock = ClockFaceView(this).apply {
            layoutParams = LinearLayout.LayoutParams(280, 280)
        }
        val title = TextView(this).apply {
            text = "NOSTALGIC CLOCK"
            textSize = 20f
            letterSpacing = 0.18f
            gravity = Gravity.CENTER
            setTextColor(0xFFE7D7BD.toInt())
            setPadding(0, 28, 0, 8)
        }
        val subtitle = TextView(this).apply {
            text = "Reconstruyendo el reloj meteorológico clásico de TSF"
            textSize = 13f
            gravity = Gravity.CENTER
            setTextColor(0xFF9A9AA0.toInt())
        }
        root.addView(clock)
        root.addView(title)
        root.addView(subtitle)
        setContentView(root)
    }
}
