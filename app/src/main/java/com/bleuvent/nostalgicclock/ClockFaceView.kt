package com.bleuvent.nostalgicclock

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.view.View
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

class ClockFaceView(context: Context) : View(context) {
    init { setLayerType(LAYER_TYPE_SOFTWARE, null) }
    private val rim = Paint(Paint.ANTI_ALIAS_FLAG)
    private val face = Paint(Paint.ANTI_ALIAS_FLAG)
    private val detail = Paint(Paint.ANTI_ALIAS_FLAG)
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER }
    private val hand = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeCap = Paint.Cap.ROUND }
    private val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())
    private val dateFormat = SimpleDateFormat("EEEE, d MMMM", Locale.getDefault())

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val side = min(width, height).toFloat()
        val cx = width / 2f
        val cy = height / 2f
        val r = side * 0.46f
        canvas.save()
        canvas.translate(cx - r, cy - r)
        val d = r * 2f
        bounds.set(0f, 0f, d, d)

        rim.style = Paint.Style.FILL
        rim.setShadowLayer(r * .035f, 0f, r * .045f, 0xB0000000.toInt())
        rim.shader = android.graphics.LinearGradient(0f, 0f, d, d,
            intArrayOf(0xFFF0D8A8.toInt(), 0xFF66513A.toInt(), 0xFFD8B77D.toInt(), 0xFF39302A.toInt()),
            null, android.graphics.Shader.TileMode.CLAMP)
        canvas.drawCircle(r, r, r, rim)
        rim.clearShadowLayer()
        rim.shader = null

        face.shader = android.graphics.RadialGradient(r*.42f, r*.34f, r*1.25f,
            intArrayOf(0xFF33363B.toInt(), 0xFF17191D.toInt(), 0xFF08090C.toInt()),
            null, android.graphics.Shader.TileMode.CLAMP)
        canvas.drawCircle(r, r, r*.94f, face)
        face.shader = null

        detail.style = Paint.Style.STROKE
        detail.strokeWidth = r*.012f
        detail.color = 0xFF9D8156.toInt()
        canvas.drawCircle(r, r, r*.875f, detail)
        detail.color = 0xFF4C4A45.toInt()
        detail.strokeWidth = r*.004f
        canvas.drawCircle(r, r, r*.84f, detail)

        for (i in 0 until 60) {
            val a = Math.toRadians(i * 6.0 - 90.0)
            val outer = r * .81f
            val inner = if (i % 5 == 0) r*.72f else r*.775f
            detail.color = if (i % 5 == 0) 0xFFE3C99C.toInt() else 0xFF77716A.toInt()
            detail.strokeWidth = if (i % 5 == 0) r*.018f else r*.006f
            canvas.drawLine(r + cos(a).toFloat()*inner, r + sin(a).toFloat()*inner,
                r + cos(a).toFloat()*outer, r + sin(a).toFloat()*outer, detail)
        }

        val now = Date()
        val cal = java.util.Calendar.getInstance()
        val hour = cal.get(java.util.Calendar.HOUR)
        val minute = cal.get(java.util.Calendar.MINUTE)
        val second = cal.get(java.util.Calendar.SECOND)
        val minuteAngle = Math.toRadians(minute * 6.0 + second * .1 - 90.0)
        val hourAngle = Math.toRadians((hour + minute / 60.0) * 30.0 - 90.0)
        hand.color = 0xFFE8D4B1.toInt()
        hand.strokeWidth = r*.035f
        canvas.drawLine(r, r, r + cos(hourAngle).toFloat()*r*.43f, r + sin(hourAngle).toFloat()*r*.43f, hand)
        hand.strokeWidth = r*.019f
        canvas.drawLine(r, r, r + cos(minuteAngle).toFloat()*r*.63f, r + sin(minuteAngle).toFloat()*r*.63f, hand)
        hand.color = 0xFFC76D4D.toInt()
        hand.strokeWidth = r*.007f
        val secondAngle = Math.toRadians((minute*60.0+second)*6.0-90.0)
        canvas.drawLine(r, r, r + cos(secondAngle).toFloat()*r*.69f, r + sin(secondAngle).toFloat()*r*.69f, hand)
        face.color = 0xFFE2C99F.toInt()
        canvas.drawCircle(r, r, r*.035f, face)

        text.color = 0xFFE8DCC8.toInt()
        text.textSize = r*.105f
        text.typeface = android.graphics.Typeface.create("serif", android.graphics.Typeface.BOLD)
        canvas.drawText(timeFormat.format(now), r, r*1.55f, text)
        text.textSize = r*.055f
        text.typeface = android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.NORMAL)
        text.color = 0xFFB9AD9A.toInt()
        canvas.drawText(dateFormat.format(now).uppercase(Locale.getDefault()), r, r*1.68f, text)
        text.color = 0xFFE1C18B.toInt()
        text.textSize = r*.06f
        canvas.drawText("TSF  •  NOSTALGIC", r, r*1.82f, text)

        canvas.restore()
        postInvalidateDelayed(1000L)
    }
}
