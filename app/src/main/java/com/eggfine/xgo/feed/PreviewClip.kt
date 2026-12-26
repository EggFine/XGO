package com.eggfine.xgo.feed

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.os.SystemClock
import android.view.View
import com.eggfine.xgo.Label
import kotlin.math.max

/** Silent, local motion study for settings. X itself always supplies the real player. */
internal class PreviewClip(context: Context) : View(context) {
    private val scene = Horizon(2)
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val density = resources.displayMetrics.density
    private val play = Path().apply {
        moveTo(-10 * density, -16 * density)
        lineTo(17 * density, 0f)
        lineTo(-10 * density, 16 * density)
        close()
    }
    private val name = Label.VIDEO_SAMPLE.text(resources.configuration.locales[0].language)
    private var elapsed = 0L
    private var last = 0L
    private var playing = true

    init {
        contentDescription = name
        setOnClickListener {
            playing = !playing
            last = 0L
            isSelected = !playing
            invalidate()
        }
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        val scale = max(w / 900f, h / 810f)
        val x = ((w - scale * 900) / 2).toInt()
        val y = ((h - scale * 810) / 2).toInt()
        scene.setBounds(x, y, w - x, h - y)
    }

    override fun onDraw(canvas: Canvas) {
        if (playing && hasWindowFocus() && isShown) {
            val now = SystemClock.uptimeMillis()
            if (last > 0) elapsed = (elapsed + (now - last).coerceAtMost(100L)) % 12_000
            last = now
            postInvalidateDelayed(32)
        }
        val progress = elapsed / 12_000f
        scene.phase = progress
        scene.draw(canvas)
        paint.color = 0xb0ffffff.toInt()
        paint.textAlign = Paint.Align.RIGHT
        paint.textSize = density * 12
        canvas.drawText(name, width - 16 * density, 31 * density, paint)
        paint.color = 0x40ffffff
        val y = height - 22 * density
        val pad = 16 * density
        canvas.drawRect(pad, y, width - pad, y + 2 * density, paint)
        paint.color = Color.WHITE
        canvas.drawRect(pad, y, pad + (width - pad * 2) * progress, y + 2 * density, paint)
        if (!playing) {
            canvas.translate(width / 2f, height / 2f)
            paint.alpha = 220
            canvas.drawPath(play, paint)
        }
    }

    override fun onWindowFocusChanged(hasWindowFocus: Boolean) {
        super.onWindowFocusChanged(hasWindowFocus)
        last = 0
        if (hasWindowFocus) invalidate()
    }
}
