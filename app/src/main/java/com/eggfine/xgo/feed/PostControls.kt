package com.eggfine.xgo.feed

import android.content.Context
import android.graphics.*
import androidx.core.graphics.withTranslation
import android.view.View
import android.view.animation.OvershootInterpolator
import com.eggfine.xgo.Label
import kotlin.math.*

internal class PostControl @JvmOverloads constructor(context: Context, val action: Action = Action.LIKE) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        textAlign = Paint.Align.CENTER
    }
    private val icon = Path().apply {
        when (action) {
            Action.LIKE -> {
                moveTo(12f, 21.6f)
                cubicTo(10.7f, 20.7f, 1.6f, 14.3f, 1.6f, 8.2f)
                cubicTo(1.6f, 2.5f, 8.4f, .2f, 12f, 5.4f)
                cubicTo(15.6f, .2f, 22.4f, 2.5f, 22.4f, 8.2f)
                cubicTo(22.4f, 14.3f, 13.3f, 20.7f, 12f, 21.6f)
                close()
            }
            Action.REPLY -> {
                moveTo(12f, 2f)
                cubicTo(18f, 2f, 22.4f, 5.7f, 22.4f, 11.2f)
                cubicTo(22.4f, 16.7f, 18f, 20.2f, 12.6f, 22.6f)
                quadTo(11.6f, 23f, 11.6f, 22f)
                lineTo(11.6f, 20.3f)
                cubicTo(5.8f, 20.3f, 1.6f, 16.6f, 1.6f, 11.2f)
                cubicTo(1.6f, 5.7f, 6.3f, 2f, 12f, 2f)
                close()
            }
            Action.BOOKMARK -> {
                for (i in 0 until 10) {
                    val r = if (i % 2 == 0) 11.6f else 6.5f
                    val a = i * PI / 5 - PI / 2
                    val x = 12 + r * cos(a).toFloat()
                    val y = 12.5f + r * sin(a).toFloat()
                    if (i == 0) moveTo(x, y) else lineTo(x, y)
                }
                close()
            }
            Action.SHARE -> {
                moveTo(1.6f, 19f)
                quadTo(2.6f, 8f, 13.7f, 7f)
                lineTo(13.7f, 3.4f)
                quadTo(13.7f, 2f, 15f, 3f)
                lineTo(22.2f, 9.5f)
                quadTo(23.2f, 10.5f, 22.2f, 11.5f)
                lineTo(15f, 18f)
                quadTo(13.7f, 19f, 13.7f, 17.6f)
                lineTo(13.7f, 14.3f)
                quadTo(7.1f, 14.1f, 2.5f, 19.6f)
                quadTo(1.4f, 20.7f, 1.6f, 19f)
                close()
            }
            Action.REPOST -> {
                moveTo(1f, 8f); lineTo(5f, 4f); lineTo(9f, 8f)
                moveTo(5f, 4f); lineTo(5f, 16f); quadTo(5f, 19f, 8f, 19f); lineTo(12f, 19f)
                moveTo(23f, 16f); lineTo(19f, 20f); lineTo(15f, 16f)
                moveTo(19f, 20f); lineTo(19f, 8f); quadTo(19f, 5f, 16f, 5f); lineTo(12f, 5f)
            }
            else -> Unit
        }
    }
    private var value = ""
    private var vertical = false
    private var color = Color.WHITE
    private val density = resources.displayMetrics.density

    fun bind(counter: Counter?, page: Boolean, muted: Int, language: String, counts: Boolean = true) {
        vertical = page
        val title = when (action) {
            Action.LIKE -> Label.POST_LIKE
            Action.REPLY -> Label.POST_COMMENTS
            Action.SHARE -> Label.POST_SHARE
            Action.REPOST -> Label.POST_REPOST
            else -> Label.POST_SAVE
        }.text(language)
        value = if (counts) compactNumber(counter?.value, language) else ""
        if (counts && vertical && value.isEmpty()) value = title
        isEnabled = counter?.enabled == true || action == Action.REPLY
        isSelected = counter?.active == true
        alpha = if (isEnabled) 1f else .48f
        color = if (vertical) 0xfff7f7f7.toInt() else muted
        contentDescription = if (counts) "$title ${counter?.value ?: ""}".trim() else title
        invalidate()
    }

    override fun setPressed(pressed: Boolean) {
        super.setPressed(pressed)
        val size = if (pressed) .85f else 1f
        animate().scaleX(size).scaleY(size).setDuration(if (pressed) 75 else 230)
            .setInterpolator(OvershootInterpolator(if (pressed) 0f else 1.65f)).start()
    }

    override fun onDraw(canvas: Canvas) {
        val label = (if (vertical) 12.5f else 11.5f) * density
        paint.textSize = label
        val side = if (vertical) min(width * .76f, min(height * .64f, 38 * density))
            else min(width * .45f, 17 * density)
        val gap = if (value.isEmpty()) 0f else 4 * density
        val remaining = (if (vertical) width.toFloat() else width - side - gap).coerceAtLeast(1f)
        paint.textSize *= min(1f, remaining / paint.measureText(value).coerceAtLeast(1f))
        val text = paint.measureText(value)
        val cx = (width - (if (vertical) 0f else text + gap)) / 2f
        val cy = if (vertical && value.isNotEmpty()) (height - label - gap) / 2f else height / 2f
        canvas.withTranslation(cx - side / 2f, cy - side / 2f) {
            canvas.scale(side / 24, side / 24)
            if (vertical) paint.setShadowLayer(2f, 0f, .8f, 0x78000000)
            paint.style = if ((vertical || isSelected) && action != Action.REPOST) Paint.Style.FILL_AND_STROKE
                else Paint.Style.STROKE
            paint.color = when {
                !isSelected -> color
                action == Action.LIKE -> 0xffff305b.toInt()
                action == Action.BOOKMARK -> 0xffffb51b.toInt()
                else -> 0xff00ae78.toInt()
            }
            paint.strokeWidth = if (vertical) .7f else 1.85f
            canvas.drawPath(icon, paint)
            paint.clearShadowLayer()
            if (action == Action.REPLY && vertical) {
                paint.color = 0xff272727.toInt()
                paint.style = Paint.Style.FILL
                repeat(3) { canvas.drawCircle(7.1f + 4.9f * it, 11.4f, 1.42f, paint) }
            }
        }
        paint.style = Paint.Style.FILL
        paint.color = color
        val x = if (vertical) cx else cx + side / 2 + gap + text / 2
        val y = if (vertical) cy + side / 2 + gap + label / 2 else cy
        if (vertical) paint.setShadowLayer(2f * density, 0f, density, 0x99000000.toInt())
        canvas.drawText(value, x, y - (paint.ascent() + paint.descent()) / 2, paint)
        paint.clearShadowLayer()
    }
}
