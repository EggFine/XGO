package com.eggfine.xgo.feed

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.view.View
import com.eggfine.xgo.Label

/** Only changes the overlay. Playback and system UI always belong to X. */
internal class VideoOverlayButton(context: Context) : View(context) {
    private val d = resources.displayMetrics.density
    private val pen = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val corners = Path()

    fun describe() {
        val action = if (isSelected) Label.SHOW_OVERLAY else Label.HIDE_OVERLAY
        contentDescription = action.text(resources.configuration.locales[0].language)
    }

    override fun getAccessibilityClassName() = "android.widget.Button"

    override fun onDraw(canvas: Canvas) {
        val x = width * .45f
        val y = height * .54f
        pen.style = Paint.Style.FILL
        pen.color = if (isPressed) 0x99000000.toInt() else 0x66000000
        canvas.drawCircle(x, y, d * 15, pen)
        pen.color = 0xf5ffffff.toInt()
        pen.style = Paint.Style.STROKE
        pen.strokeWidth = 1.65f * d
        corners.rewind()
        val a = (if (isSelected) 2.3f else 6.4f) * d
        val b = (if (isSelected) 6.6f else 2.1f) * d
        for (i in 0..3) {
            val sx = if (i % 2 == 0) -1 else 1
            val sy = if (i < 2) -1 else 1
            corners.moveTo(x + sx * a, y + sy * b)
            corners.lineTo(x + sx * a, y + sy * a)
            corners.lineTo(x + sx * b, y + sy * a)
        }
        canvas.drawPath(corners, pen)
    }
}
