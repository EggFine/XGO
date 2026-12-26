package com.eggfine.xgo.feed

import android.content.Context
import android.graphics.*
import android.view.View
import android.view.ViewGroup
import android.view.ViewTreeObserver
import com.eggfine.xgo.Label
import kotlin.math.roundToInt

/** X uses -Float.MAX_VALUE until its app bar has been measured. */
internal fun navigationOffset(limit: Float, visible: Boolean): Float? {
    if (!limit.isFinite() || limit >= 0f || limit == -Float.MAX_VALUE) return null
    return if (visible) 0f else limit
}

/** Only the on-screen home feed owns these controls. */
internal interface FeedNavigation {
    val visible: Boolean
    fun toggle()
    fun attach(button: NavigationHandle)
    fun detach(button: NavigationHandle)
    fun onFrame(button: NavigationHandle)
}

internal class NavigationHandle(context: Context) : View(context), ViewTreeObserver.OnPreDrawListener {
    private val d = resources.displayMetrics.density
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val path = Path()
    private val area = Rect()
    private var owner: FeedNavigation? = null
    private var shown = false

    init {
        layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        isFocusable = true
        setOnClickListener { owner?.toggle() }
    }

    fun bind(value: FeedNavigation) {
        if (owner === value) return
        if (isAttachedToWindow) owner?.detach(this)
        owner = value
        if (isAttachedToWindow) value.attach(this)
        update(value.visible)
    }

    fun update(visible: Boolean) {
        shown = visible
        contentDescription = (if (shown) Label.HIDE_BARS else Label.SHOW_BARS)
            .text(resources.configuration.locales[0].language)
        invalidate()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        viewTreeObserver.addOnPreDrawListener(this)
        owner?.attach(this)
    }

    override fun onDetachedFromWindow() {
        if (viewTreeObserver.isAlive) viewTreeObserver.removeOnPreDrawListener(this)
        owner?.detach(this)
        super.onDetachedFromWindow()
    }

    override fun onPreDraw(): Boolean {
        if (hasWindowFocus() && isShown && getGlobalVisibleRect(area) && area.width() >= width / 2) {
            owner?.onFrame(this)
        }
        return true
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val side = (50 * d).roundToInt()
        setMeasuredDimension(resolveSize(side, widthMeasureSpec), resolveSize(side, heightMeasureSpec))
    }

    override fun onDraw(canvas: Canvas) {
        val x = width * .55f
        val y = height * .54f
        paint.style = Paint.Style.FILL
        paint.color = if (isPressed) 0x99000000.toInt() else 0x66000000
        canvas.drawCircle(x, y, d * 15, paint)
        paint.color = 0xf5ffffff.toInt()
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 1.9f * d
        val dy = if (shown) -2.4f * d else 2.4f * d
        path.rewind()
        path.moveTo(x - 5*d, y - dy)
        path.lineTo(x, y + dy)
        path.lineTo(x + 5*d, y - dy)
        canvas.drawPath(path, paint)
    }
}
