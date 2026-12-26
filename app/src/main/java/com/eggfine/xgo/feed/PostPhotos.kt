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
    private var backdrop: RenderNode? = null

    fun fitInside(immersive: Boolean, footer: Int) {
        scaleType = if (immersive) ScaleType.FIT_CENTER else ScaleType.CENTER_CROP
        setPadding(0, 0, 0, footer)
        if (immersive && backdrop == null) {
            val radius = resources.displayMetrics.density * 18f
            backdrop = RenderNode("Photo backdrop").apply {
                setRenderEffect(RenderEffect.createBlurEffect(radius, radius, Shader.TileMode.CLAMP))
                alpha = .32f
            }
        }
    }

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
        backdrop?.discardDisplayList()
        setImageDrawable(null)
    }

    // The actual image always fits. Only the dim backdrop bleeds into the
    // letterbox. It uses the same drawable and never starts a second request.
    override fun onDraw(canvas: Canvas) {
        val source = drawable
        val node = backdrop
        if (node != null && source != null && scaleType == ScaleType.FIT_CENTER && canvas.isHardwareAccelerated &&
            width > 0 && height > 0 && !source.bounds.isEmpty) {
            if (!node.hasDisplayList() || node.width != width || node.height != height) {
                val dw = source.bounds.width()
                val dh = source.bounds.height()
                val scale = max(width.toFloat() / dw, height.toFloat() / dh)
                node.setPosition(0, 0, width, height)
                val drawing = node.beginRecording()
                try {
                    drawing.translate((width - dw * scale) / 2, (height - dh * scale) / 2)
                    drawing.scale(scale, scale)
                    source.draw(drawing)
                } finally {
                    node.endRecording()
                }
            }
            canvas.drawRenderNode(node)
        }
        super.onDraw(canvas)
    }

    override fun setImageDrawable(drawable: android.graphics.drawable.Drawable?) {
        backdrop?.discardDisplayList()
        super.setImageDrawable(drawable)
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
    private val scroll = PhotoScroll()
    private val index get() = scroll.index
    val currentIndex get() = if (photos.isEmpty()) null else index
    private var positions: PhotoPositions? = null
    private var loader: PostImages? = null
    private var onFailure: (Throwable) -> Unit = {}
    private var startX = 0f
    private var startY = 0f
    private var velocity: VelocityTracker? = null
    private var interrupted = false
    private var multiTouch = false
    private var moving = false
    private var vertical = false
    private var settle: ValueAnimator? = null
    var onPhoto: (Int) -> Unit = {}

    init {
        setOnClickListener { onPhoto(index) }
        isFocusable = true
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_YES
    }

    fun bind(post: Post, loader: PostImages, immersive: Boolean, report: (Throwable) -> Unit, positions: PhotoPositions?) {
        this.positions = positions
        this.loader = loader
        onFailure = report
        if (post.id != id || post.photos != photos) {
            settle?.cancel()
            releaseTouch()
            val selected = positions?.read(post.id, post.photos.size) ?: 0
            scroll.reset(post.photos.size, selected)
            id = post.id
            photos = post.photos
        }
        page = immersive
        while (childCount > photos.size) removeViewAt(childCount - 1)
        repeat(photos.size) { position ->
            val image = getChildAt(position) as? PostImage ?: PostImage(context).also { addView(it) }
            val footer = if (!page) 0 else ((if (photos.size > 1) 30 else 16) * density).roundToInt()
            image.fitInside(page, footer)
        }
        bindNeighbors()
        describe()
        invalidate()
    }

    private fun bindNeighbors() {
        val source = loader ?: return
        photos.forEachIndexed { i, photo ->
            val child = getChildAt(i) as? PostImage ?: return@forEachIndexed
            child.bind(photo.url.takeIf { abs(i - index) <= 1 }, source, onFailure)
        }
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
        for (i in 0 until childCount) getChildAt(i).translationX = (i - scroll.position) * width
        invalidate()
    }

    private fun snap(target: Int) {
        val previous = index
        settle?.cancel()
        scroll.commit(target)
        if (previous != index) {
            positions?.save(id, index)
            bindNeighbors()
            describe()
        }
        val remaining = abs(scroll.position - index)
        if (remaining < .001f || !isAttachedToWindow) {
            scroll.animate(index.toFloat())
            place()
            return
        }
        settle = ValueAnimator.ofFloat(scroll.position, index.toFloat()).apply {
            duration = (115 + 135 * remaining.coerceAtMost(1f)).toLong()
            interpolator = DecelerateInterpolator(1.7f)
            addUpdateListener { scroll.animate(it.animatedValue as Float); place() }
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
        if (childCount <= 1 || width == 0) return super.onTouchEvent(event)
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                releaseTouch()
                interrupted = abs(scroll.position - index) > .01f
                settle?.cancel()
                scroll.begin()
                velocity = VelocityTracker.obtain().apply { addMovement(event) }
                startX = event.x
                startY = event.y
            }
            MotionEvent.ACTION_POINTER_DOWN -> multiTouch = true
            MotionEvent.ACTION_MOVE -> {
                if (multiTouch || velocity == null) return true
                velocity?.addMovement(event)
                val dx = event.x - startX
                val dy = event.y - startY
                if (!moving && !vertical && max(abs(dx), abs(dy)) > slop) {
                    moving = abs(dx) > abs(dy) * 1.15f
                    vertical = !moving
                    if (moving) parent.requestDisallowInterceptTouchEvent(true)
                }
                if (moving) {
                    scroll.drag(-dx / width)
                    place()
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                val tracker = velocity ?: return false
                tracker.addMovement(event)
                tracker.computeCurrentVelocity(1000)
                val release = !multiTouch && event.actionMasked == MotionEvent.ACTION_UP
                val click = release && !interrupted && !moving && !vertical &&
                    abs(event.x - startX) <= slop && abs(event.y - startY) <= slop
                val next = scroll.destination(-tracker.xVelocity / width, !release || !moving)
                releaseTouch()
                snap(next)
                if (click) performClick()
            }
        }
        return true
    }

    private fun releaseTouch() {
        if (moving) parent?.requestDisallowInterceptTouchEvent(false)
        velocity?.recycle()
        velocity = null
        moving = false
        vertical = false
        multiTouch = false
    }

    override fun onDetachedFromWindow() {
        releaseTouch()
        settle?.cancel()
        scroll.animate(index.toFloat())
        place()
        super.onDetachedFromWindow()
    }

    override fun onWindowFocusChanged(hasWindowFocus: Boolean) {
        super.onWindowFocusChanged(hasWindowFocus)
        if (!hasWindowFocus || photos.size < 2 || moving) return
        val restored = positions?.read(id, photos.size) ?: return
        if (restored != index) {
            settle?.cancel()
            scroll.reset(photos.size, restored)
            bindNeighbors()
            describe()
            place()
        }
    }

    override fun dispatchDraw(canvas: Canvas) {
        super.dispatchDraw(canvas)
        if (page) {
            ink.color = Color.BLACK
            val edge = (height - (if (childCount > 1) 30 else 16) * density).coerceAtLeast(0f)
            if (edge >= height) return
            ink.shader = LinearGradient(0f, edge, 0f, height.toFloat(), 0, Color.BLACK, Shader.TileMode.CLAMP)
            canvas.drawRect(0f, edge, width.toFloat(), height.toFloat(), ink)
            ink.shader = null
        }
        if (childCount <= 1) return
        val dots = page && childCount <= 8
        val x = when {
            dots -> width / 2f + (childCount * 5 + 5) * density
            page -> width / 2f
            else -> width - 27 * density
        }
        val y = if (page) height - 15 * density else 19 * density
        if (!page) {
            ink.color = 0x80000000.toInt()
            canvas.drawRoundRect(x - 18 * density, y - 10 * density, x + 18 * density, y + 10 * density,
                10 * density, 10 * density, ink)
        }
        ink.textAlign = Paint.Align.CENTER
        ink.textSize = 11 * density
        ink.color = if (page) 0xccffffff.toInt() else Color.WHITE
        val current = scroll.position.roundToInt().coerceIn(0, childCount - 1)
        canvas.drawText("${current + 1}/$childCount", x, y - (ink.ascent() + ink.descent()) / 2, ink)
        if (dots) repeat(childCount) { i ->
            val dx = width / 2f + ((i - (childCount - 1) / 2f) * 10 - 15) * density
            val strength = (1 - abs(i - scroll.position)).coerceIn(0f, 1f)
            ink.color = Color.WHITE
            ink.alpha = (95 + strength * 160).roundToInt()
            canvas.drawCircle(dx, height - 15 * density, density * (2f + strength * .65f), ink)
        }
    }
}
