package com.eggfine.xgo.navigation

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.view.View
import android.widget.FrameLayout
import com.eggfine.xgo.BadgeMode
import com.eggfine.xgo.Navigation
import com.eggfine.xgo.slotCenters
import kotlin.math.roundToInt

/** Only platform views cross the host's class loader boundary. */
internal data class Tab(val id: String, val count: Int = 0, val unread: Boolean = false) {
    fun styled(mode: BadgeMode) = when (mode) {
        BadgeMode.NATIVE -> this
        BadgeMode.DOT -> Tab(id, unread = unread || count > 0)
        BadgeMode.HIDDEN -> Tab(id)
    }
}

internal fun Context.dp(value: Float) = (resources.displayMetrics.density * value).roundToInt()

internal class NavigationBarView(context: Context) : FrameLayout(context) {
    private var centers = emptyList<Float>()
    private var floating = false

    init {
        clipChildren = false
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
    }

    fun bind(
        tabs: List<Tab>,
        selected: String,
        dark: Boolean,
        glass: Boolean,
        onTap: ((String) -> Unit)?,
        onHold: ((String) -> Unit)? = null,
        immersive: Boolean = false,
    ) {
        val ink = if (dark) Color.WHITE else Color.rgb(15, 20, 25)
        floating = glass
        // All other tabs keep X's native Haze / glass background.
        if (immersive) setBackgroundColor(Color.BLACK) else background = null
        centers = slotCenters(tabs.map { it.id })
        while (childCount > tabs.size) removeViewAt(childCount - 1)
        tabs.forEachIndexed { i, tab ->
            val item = (getChildAt(i) as? ActionIcon) ?: ActionIcon(context).also { addView(it) }
            item.tab = tab
            item.ink = when {
                !immersive -> ink
                selected == tab.id -> Color.WHITE
                else -> 0xffaaaaaf.toInt()
            }
            item.immersive = immersive
            item.text = Navigation.tabLabel(tab.id)?.text(resources.configuration.locales[0].language) ?: tab.id
            item.glass = glass && !immersive
            item.isSelected = selected == tab.id
            item.contentDescription = tab.label(resources.configuration.locales[0].language)
            item.importantForAccessibility = if (onTap == null) IMPORTANT_FOR_ACCESSIBILITY_NO else IMPORTANT_FOR_ACCESSIBILITY_YES
            item.setOnClickListener(if (onTap != null) OnClickListener { onTap(tab.id) } else null)
            item.isClickable = onTap != null
            item.isFocusable = onTap != null
            val canHold = onHold != null && tab.id != Navigation.POST && tab.id != Navigation.ME
            item.setOnLongClickListener(if (canHold) OnLongClickListener { onHold.invoke(tab.id); true } else null)
            item.isLongClickable = canHold
            item.invalidate()
        }
        requestLayout()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val full = MeasureSpec.getSize(widthMeasureSpec)
        val width = if (full > 0) full else resources.displayMetrics.widthPixels
        val height = resolveSize(context.dp(if (floating) 56f else 54f), heightMeasureSpec)
        setMeasuredDimension(width, height)
        for (i in centers.indices) {
            getChildAt(i).measure(
                MeasureSpec.makeMeasureSpec(rightEdge(i) - leftEdge(i), MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(height, MeasureSpec.EXACTLY),
            )
        }
    }

    private fun leftEdge(index: Int) = if (index == 0) 0 else rightEdge(index - 1)
    private fun rightEdge(index: Int) = if (index == centers.lastIndex) measuredWidth
        else ((centers[index] + centers[index + 1]) * measuredWidth / 2).roundToInt()

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        val rtl = layoutDirection == LAYOUT_DIRECTION_RTL
        for (i in centers.indices) {
            val child = getChildAt(i) as ActionIcon
            val x = if (rtl) width - rightEdge(i) else leftEdge(i)
            child.iconX = (if (rtl) 1 - centers[i] else centers[i]) * width - x
            child.layout(x, 0, x + child.measuredWidth, height)
        }
    }

    private fun Tab.label(language: String): String {
        val name = Navigation.tabLabel(id)?.text(language) ?: id
        return when {
            count > 0 -> "$name, $count"
            unread -> "$name, " + com.eggfine.xgo.Label.UNREAD.text(language)
            else -> name
        }
    }
}

private class ActionIcon(context: Context) : View(context) {
    var tab = Tab("")
    var ink = Color.WHITE
    var glass = false
    var immersive = false
    var text = ""
    var iconX = 0f
    private val pen = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        typeface = Typeface.DEFAULT_BOLD
        textAlign = Paint.Align.CENTER
    }
    private val path = Path()
    private val bounds = RectF()
    private val blue = Color.rgb(29, 155, 240)

    override fun getAccessibilityClassName(): CharSequence = "android.widget.Button"

    override fun drawableStateChanged() {
        super.drawableStateChanged()
        scaleX = if (isPressed) .94f else 1f
        scaleY = scaleX
        invalidate()
    }

    @SuppressLint("UseKtx") // Keep the host view independent of the app's AndroidX runtime.
    override fun onDraw(canvas: Canvas) = with(canvas) {
        val scale = minOf(resources.displayMetrics.density, height / 43f, width / 40f)
        save()
        translate(iconX, height / 2f)
        scale(scale, scale)
        if (isSelected && glass && tab.id != Navigation.POST) {
            pen.style = Paint.Style.FILL
            pen.color = if (ink == Color.WHITE) 0x19FFFFFF else 0x10002749
            val w = minOf(29f, width / (2f * scale) - 1f, (iconX.coerceAtMost(width - iconX)) / scale)
            drawRoundRect(-w, -20f, w, 20f, 20f, 20f, pen)
        }
        pen.color = ink
        pen.strokeWidth = if (isSelected) 2.55f else 1.85f
        pen.style = Paint.Style.STROKE
        path.rewind()
        var badgeX = 9f
        if (immersive && tab.id == Navigation.POST) {
            // A compact light key with two offset edges against the black bar.
            pen.style = Paint.Style.FILL
            pen.color = 0xff19e5e6.toInt()
            drawRoundRect(-21f, -14f, 14f, 14f, 8f, 8f, pen)
            pen.color = 0xffff3155.toInt()
            drawRoundRect(-14f, -14f, 21f, 14f, 8f, 8f, pen)
            pen.color = Color.WHITE
            drawRoundRect(-17.5f, -14f, 17.5f, 14f, 7f, 7f, pen)
            pen.color = Color.BLACK
            pen.strokeWidth = 2.5f
            drawLine(-6.25f, 0f, 6.25f, 0f, pen)
            drawLine(0f, -6.25f, 0f, 6.25f, pen)
        } else if (immersive && fitsLabel(scale)) {
            pen.style = Paint.Style.FILL
            drawText(text, 0f, -(pen.ascent() + pen.descent()) / 2f, pen)
            badgeX = minOf(pen.measureText(text) / 2f + 3f, width / (2f * scale) - 9f)
        } else when (tab.id) {
            Navigation.ME -> {
                if (isSelected) pen.style = Paint.Style.FILL
                drawCircle(0f, -5.5f, 4.35f, pen)
                path.moveTo(-9f, 9f)
                path.cubicTo(-8.75f, -.7f, 8.75f, -.7f, 9f, 9f)
                path.close()
                drawPath(path, pen)
            }
            Navigation.POST -> {
                pen.color = blue
                pen.style = Paint.Style.FILL
                drawCircle(0f, 0f, 19f, pen)
                pen.color = Color.WHITE
                pen.strokeWidth = 2.3f
                drawLine(-7.4f, 0f, 7.4f, 0f, pen)
                drawLine(0f, -7.4f, 0f, 7.4f, pen)
            }
            "HOME" -> {
                path.moveTo(-10f, -2.5f)
                path.lineTo(0f, -10f)
                path.lineTo(10f, -2.5f)
                path.lineTo(8.5f, 9f)
                path.lineTo(3f, 9f)
                path.lineTo(3f, 3f)
                path.quadTo(0f, 0f, -3f, 3f)
                path.lineTo(-3f, 9f)
                path.lineTo(-8.5f, 9f)
                path.close()
                if (isSelected) pen.style = Paint.Style.FILL
                drawPath(path, pen)
            }
            "EXPLORE" -> {
                drawCircle(-1.5f, -1.5f, 8f, pen)
                drawLine(4.4f, 4.4f, 10f, 10f, pen)
            }
            "GROK" -> {
                drawArc(-9f, -9f, 9f, 9f, -29f, 296f, false, pen)
                drawLine(-9.5f, 9.5f, 10f, -10f, pen)
            }
            "NOTIFICATIONS" -> {
                path.moveTo(-9f, 5.5f)
                path.quadTo(-7f, 1f, -7f, -2f)
                path.cubicTo(-7f, -12f, 7f, -12f, 7f, -2f)
                path.quadTo(7f, 1f, 9f, 5.5f)
                path.close()
                if (isSelected) pen.style = Paint.Style.FILL
                drawPath(path, pen)
                drawLine(-2f, 9f, 2f, 9f, pen)
            }
            "DM" -> {
                drawRoundRect(-10f, -8f, 10f, 8f, 3f, 3f, pen)
                path.moveTo(-9f, -5f)
                path.lineTo(0f, 1f)
                path.lineTo(9f, -5f)
                drawPath(path, pen)
            }
            "COMMUNITIES" -> {
                drawCircle(-3f, -4f, 4f, pen)
                drawArc(-11f, 2f, 5f, 16f, 180f, 180f, false, pen)
                drawArc(2f, -8f, 10f, 0f, -90f, 160f, false, pen)
                drawArc(-1f, 2f, 11f, 16f, -78f, 78f, false, pen)
            }
            "SPACES" -> for (i in -2..2) {
                val h = if (i == 0) 9f else if (i == -1 || i == 1) 6f else 3f
                drawLine(i * 4.4f, -h, i * 4.4f, h, pen)
            }
        }
        if (tab.count > 0 || tab.unread) {
            pen.style = Paint.Style.FILL
            pen.color = if (immersive) 0xffff2852.toInt() else blue
            if (tab.count > 0) {
                val number = if (tab.count > 99) "99+" else tab.count.toString()
                pen.textSize = 9.5f
                val half = maxOf(7f, pen.measureText(number) / 2f + 3f)
                val top = if (immersive) -21f else -16f
                bounds.set(badgeX - half, top, badgeX + half, top + 14f)
                drawRoundRect(bounds, 7f, 7f, pen)
                pen.color = Color.WHITE
                drawText(number, badgeX, top + 10.3f, pen)
            } else drawCircle(badgeX, if (immersive) -12f else -8f, 3.6f, pen)
        }
        restore()
    }

    private fun fitsLabel(scale: Float): Boolean {
        pen.typeface = Typeface.DEFAULT_BOLD
        pen.textSize = 16f
        val allowance = 2f * minOf(iconX, width - iconX) / scale - 8f
        if (pen.measureText(text) > allowance) pen.textSize = 13f
        return pen.measureText(text) <= allowance || Navigation.tabLabel(tab.id) == null
    }
}
