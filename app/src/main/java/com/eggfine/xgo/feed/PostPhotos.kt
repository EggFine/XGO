package com.eggfine.xgo.feed

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.*
import android.os.Bundle
import android.view.*
import android.view.accessibility.AccessibilityNodeInfo
import android.view.animation.DecelerateInterpolator
import android.widget.ImageView
import kotlin.math.*

internal class PostImage(context: Context) : ImageView(context) {
    private var source: String? = null
    private var images: PostImages? = null
    private var cancel: (() -> Unit)? = null
    private var report: (Throwable) -> Unit = {}

    fun bind(url: String?, loader: PostImages, onFailure: (Throwable) -> Unit) {
        report = onFailure
        if (source == url && images === loader) return
        clear()
        images = loader
        source = url
        if (isAttachedToWindow) load()
    }

    private fun load() {
        val url = source?.takeIf { it.isNotBlank() } ?: return
        cancel = runCatching { images?.load(this, url) }.onFailure(report).getOrNull()
    }

    private fun clear() {
        runCatching { cancel?.invoke() }.onFailure(report)
        cancel = null
        setImageDrawable(null)
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (cancel == null) load()
    }

    override fun onDetachedFromWindow() {
        clear()
        super.onDetachedFromWindow()
    }
}

/** A horizontal drag claims a photo strip only after crossing touch slop. Vertical drags stay with X. */
internal class PostPhotos(context: Context) : ViewGroup(context) {
    private val density = resources.displayMetrics.density
    private val slop = ViewConfiguration.get(context).scaledTouchSlop
    private val ink = Paint(Paint.ANTI_ALIAS_FLAG)
    private var id = 0L
    private var photos = emptyList<Photo>()
    private var page = false
    private var index = 0
    private var offset = 0f
    private var startX = 0f
    private var startY = 0f
    private var time = 0L
    private var moving = false
    private var vertical = false
    private var settle: ValueAnimator? = null
    var onPhoto: (Int) -> Unit = {}

    init {
        setOnClickListener { onPhoto(index) }
        isFocusable = true
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_YES
    }

    fun bind(post: Post, loader: PostImages, immersive: Boolean, report: (Throwable) -> Unit) {
        if (post.id != id || post.photos != photos) {
            settle?.cancel()
            index = 0
            offset = 0f
            id = post.id
            photos = post.photos
        }
        page = immersive
        while (childCount > photos.size) removeViewAt(childCount - 1)
        photos.forEachIndexed { position, photo ->
            val image = getChildAt(position) as? PostImage ?: PostImage(context).also { addView(it) }
            image.scaleType = ImageView.ScaleType.CENTER_CROP
            image.bind(photo.url, loader, report)
        }
        describe()
        invalidate()
    }

    private fun describe() {
        contentDescription = photos.getOrNull(index)?.let {
            if (photos.size == 1) it.description else "${index + 1} / ${photos.size}  ${it.description}"
        }
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        setMeasuredDimension(MeasureSpec.getSize(widthMeasureSpec), MeasureSpec.getSize(heightMeasureSpec))
        for (i in 0 until childCount) getChildAt(i).measure(widthMeasureSpec, heightMeasureSpec)
    }

    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        for (i in 0 until childCount) getChildAt(i).layout(0, 0, width, height)
        place()
    }

    private fun place() {
        for (i in 0 until childCount) getChildAt(i).translationX = (i - index) * width + offset
        invalidate()
    }

    private fun snap(target: Int) {
        val next = target.coerceIn(0, childCount - 1)
        offset += (next - index) * width
        index = next
        describe()
        settle?.cancel()
        settle = ValueAnimator.ofFloat(offset, 0f).apply {
            duration = 225
            interpolator = DecelerateInterpolator(1.7f)
            addUpdateListener { offset = it.animatedValue as Float; place() }
            start()
        }
    }

    override fun performClick() = photos.isNotEmpty() && super.performClick()

    override fun onInitializeAccessibilityNodeInfo(info: AccessibilityNodeInfo) {
        super.onInitializeAccessibilityNodeInfo(info)
        info.isScrollable = childCount > 1
        if (index > 0) info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_BACKWARD)
        if (index < childCount - 1) info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_FORWARD)
    }

    override fun performAccessibilityAction(action: Int, arguments: Bundle?): Boolean {
        when {
            action == AccessibilityNodeInfo.ACTION_SCROLL_FORWARD && index < childCount - 1 -> snap(index + 1)
            action == AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD && index > 0 -> snap(index - 1)
            else -> return super.performAccessibilityAction(action, arguments)
        }
        return true
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (childCount <= 1) return super.onTouchEvent(event)
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                settle?.cancel()
                time = event.eventTime
                startX = event.x
                startY = event.y
                moving = false
                vertical = false
            }
            MotionEvent.ACTION_MOVE -> {
                val dx = event.x - startX
                val dy = event.y - startY
                if (!moving && !vertical && max(abs(dx), abs(dy)) > slop) {
                    moving = abs(dx) > abs(dy) * 1.15f
                    vertical = !moving
                    if (moving) parent.requestDisallowInterceptTouchEvent(true)
                }
                if (moving) {
                    val edge = (index == 0 && dx > 0) || (index == childCount - 1 && dx < 0)
                    offset = dx * if (edge) .18f else 1f
                    place()
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                val release = event.actionMasked == MotionEvent.ACTION_UP
                val quick = event.eventTime - time < 255 && abs(offset) > slop * 2
                val step = if (release && moving && (abs(offset) > width * .22f || quick)) -offset.sign.toInt() else 0
                if (moving) parent.requestDisallowInterceptTouchEvent(false)
                if (release && !moving && !vertical) performClick()
                if (photos.isNotEmpty()) snap(index + step)
                moving = false
            }
        }
        return true
    }

    override fun onDetachedFromWindow() {
        settle?.cancel()
        super.onDetachedFromWindow()
    }

    override fun dispatchDraw(canvas: Canvas) {
        super.dispatchDraw(canvas)
        if (page) {
            ink.color = Color.BLACK
            ink.shader = LinearGradient(0f, height * .46f, 0f, height.toFloat(),
                intArrayOf(0, 0x40000000, 0xd0000000.toInt(), Color.BLACK),
                floatArrayOf(0f, .38f, .78f, 1f), Shader.TileMode.CLAMP)
            canvas.drawRect(0f, height * .46f, width.toFloat(), height.toFloat(), ink)
            ink.shader = null
        }
        if (childCount <= 1) return
        ink.color = 0x80000000.toInt()
        val x = width - 27 * density
        val y = 19 * density
        canvas.drawRoundRect(x - 18 * density, y - 10 * density, x + 18 * density, y + 10 * density,
            10 * density, 10 * density, ink)
        ink.textAlign = Paint.Align.CENTER
        ink.textSize = 11 * density
        ink.color = Color.WHITE
        canvas.drawText("${index + 1}/$childCount", x, y - (ink.ascent() + ink.descent()) / 2, ink)
        if (page) repeat(childCount) { i ->
            val dx = width / 2f + (i - (childCount - 1) / 2f) * 10 * density
            ink.color = if (i == index) Color.WHITE else 0x66ffffff
            canvas.drawCircle(dx, height - 15 * density, density * 2.3f, ink)
        }
    }
}
