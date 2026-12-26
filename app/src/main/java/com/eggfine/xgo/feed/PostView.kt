package com.eggfine.xgo.feed

import android.content.Context
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.graphics.drawable.toDrawable
import com.eggfine.xgo.FeedStyle
import com.eggfine.xgo.Label
import com.eggfine.xgo.ReaderControls
import java.text.DateFormat
import java.util.Date
import kotlin.math.*

/** Used unchanged by both the local sample and the host AndroidView. */
internal class PostView(context: Context) : ViewGroup(context) {
    private val d = resources.displayMetrics.density
    private fun dp(value: Int) = (value * d).roundToInt()
    private val locale = resources.configuration.locales[0]
    private val language = locale.language
    private fun Label.localized() = text(language)
    private val clock = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT, locale)
    private val cells = mutableMapOf<View, Rect>()
    private fun <V : View> child(view: V): V {
        addView(view)
        return view
    }
    private fun label(bold: Boolean = false, view: TextView = TextView(context)) = child(view.apply {
        typeface = Typeface.create(Typeface.SANS_SERIF, if (bold) 650 else 400, false)
        includeFontPadding = false
        setTextIsSelectable(false)
        ellipsize = TextUtils.TruncateAt.END
        breakStrategy = android.graphics.text.LineBreaker.BREAK_STRATEGY_SIMPLE
        gravity = Gravity.START or Gravity.CENTER_VERTICAL
    })

    private val gallery = child(PostPhotos(context))
    private val title = label(true)
    private val body = label(view = object : TextView(context) {
        override fun getTopFadingEdgeStrength() = 0f
        override fun getBottomFadingEdgeStrength() = 1f
    })
    private val author = label(true)
    private val timestamp = label()
    private val translation = label(true)
    private val avatar = child(PostImage(context).apply { scaleType = android.widget.ImageView.ScaleType.CENTER_CROP })
    private val initial = label(true)
    private val read = label(true)
    private val reply = label()
    private val link = label(true)
    private val quotes = mutableListOf<QuoteCard>()
    private val buttons = listOf(Action.LIKE, Action.REPLY, Action.BOOKMARK, Action.SHARE, Action.REPOST)
        .associateWith { child(PostControl(context, it)) }
    private val clean = child(VideoOverlayButton(context))
    private val download = child(SaveButton(context))
    private var controls = ReaderControls()
    private var save: SaveMenu? = null
    private var post: Post? = null
    private var style = FeedStyle.ORIGINAL
    private var dark = false
    private var pageHeight = 0
    private var navigationHandle = false
    private var original = false
    private var copy = Copy("", "")
    private var listener: PostEvents? = null
    private var onFailure: (Throwable) -> Unit = {}
    private var shown = emptyList<PostControl>()
    private val rail get() = style == FeedStyle.PAGES
    private val grid get() = style == FeedStyle.GRID
    private val ink get() = if (rail || dark) 0xfffafafa.toInt() else 0xff15181d.toInt()
    private val muted get() = if (rail || dark) 0xffa6a8ae.toInt() else 0xff626d78.toInt()

    init {
        layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
        setOnClickListener { fire(Action.OPEN) }
        read.setOnClickListener { fire(Action.OPEN) }
        reply.setOnClickListener { fire(Action.REPLY) }
        link.setOnClickListener { fire(Action.LINK) }
        download.setOnClickListener { save?.show(it, gallery.currentIndex) }
        clean.setOnClickListener {
            clean.isSelected = !clean.isSelected
            clean.describe()
            background?.alpha = if (clean.isSelected) 0 else 255
            requestLayout()
        }
        translation.apply {
            maxLines = 1
            gravity = Gravity.CENTER
            setTextColor(0xffa9d5fb.toInt())
            setOnClickListener {
                val model = post ?: return@setOnClickListener
                if (model.details.originalText != null) {
                    original = !original
                    bindCopy(model)
                    requestLayout()
                }
            }
        }
        title.breakStrategy = android.graphics.text.LineBreaker.BREAK_STRATEGY_BALANCED
        gallery.onPhoto = { fire(Action.PHOTO, it) }
        for (view in listOf(author, avatar, initial)) view.setOnClickListener { fire(Action.AUTHOR) }
        for ((action, view) in buttons) view.setOnClickListener {
            fire(if (action == Action.REPLY) Action.OPEN else action)
        }
    }

    private fun fire(action: Action, index: Int = 0) {
        runCatching { listener?.onAction(action, index, this) }.onFailure(onFailure)
    }

    private fun shape(color: Int, radius: Int, stroke: Int? = null) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(radius).toFloat()
        if (stroke != null) setStroke(dp(1), stroke)
    }

    fun bind(model: Post, mode: FeedStyle, night: Boolean, height: Int, images: PostImages,
             events: PostEvents, report: (Throwable) -> Unit = {}, hasNavigation: Boolean = false,
             positions: PhotoPositions? = null, options: ReaderControls = ReaderControls(), menu: SaveMenu? = null) {
        listener = events
        onFailure = report
        val changed = controls != options || (save == null) != (menu == null)
        controls = options
        save = menu
        val previous = post
        if (!changed && previous != null && style == mode && dark == night && pageHeight == height &&
            navigationHandle == hasNavigation) {
            if (previous == model) return
            if (previous.id == model.id && previous.counters.keys == model.counters.keys &&
                previous.copy(counters = model.counters) == model) {
                // A count change must not restart image loading, body layout or the current drag.
                post = model
                shown.forEach { it.bind(model.counters[it.action], rail, muted, language, !rail || !controls.hideCounts) }
                if (previous.counters[Action.REPLY]?.enabled != model.counters[Action.REPLY]?.enabled) requestLayout()
                return
            }
        }
        if (post?.id != model.id || model.details.originalText == null) original = false
        post = model
        style = mode
        dark = night
        pageHeight = height
        navigationHandle = hasNavigation
        val video = rail && model.videoAspect != null
        if (!video || model.id != previous?.id) clean.isSelected = false
        val card = rail && model.details.attachment != null
        val overlay = video || card
        // Leave unoccupied pixels to the player underneath the overlay.
        isClickable = !overlay
        body.setOnClickListener(if (overlay) OnClickListener { fire(Action.OPEN) } else null)
        body.isClickable = overlay
        val picture = model.photos.isNotEmpty()
        val paper = if (dark) 0xff1a1e22.toInt() else Color.WHITE
        background = when {
            card -> Color.TRANSPARENT.toDrawable()
            video -> GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, intArrayOf(
                0x44000000, 0, 0, 0, 0, 0x12000000, 0x4a000000, 0xb3000000.toInt(), 0xdd000000.toInt(),
            ))
            rail && picture -> Color.BLACK.toDrawable()
            rail -> GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(0xff202020.toInt(), 0xff202020.toInt(), 0xff131313.toInt()))
            else -> shape(paper, if (grid) 13 else 17)
        }
        clipToOutline = !rail
        if (video && clean.isSelected) background?.alpha = 0
        gallery.background = when {
            rail -> null
            else -> shape(if (dark) 0xff2c3338.toInt() else 0xffe8eef1.toInt(), if (grid) 0 else 10)
        }
        gallery.clipToOutline = !rail && !grid
        gallery.bind(model, images, rail, report, positions)
        while (quotes.size > model.details.quotes.size) removeView(quotes.removeAt(quotes.lastIndex))
        model.details.quotes.forEachIndexed { i, ref ->
            if (i >= quotes.size) quotes += child(QuoteCard(context, i > 0)).apply {
                setOnClickListener { fire(Action.QUOTE, i) }
            }
            quotes[i].bind(ref, images, report, rail || dark)
        }
        link.apply {
            text = model.details.link?.let { "↗  $it" }
            setTextColor(if (rail || dark) 0xffb5d8ff.toInt() else 0xff156192.toInt())
            maxLines = 1
            font(13f)
            background = shape(0x28b2cfee, 9)
            setPaddingRelative(dp(10), 0, dp(10), 0)
        }
        bindCopy(model)
        body.ellipsize = if (rail && !overlay) null else TextUtils.TruncateAt.END
        title.setTextColor(ink)
        body.setTextColor(if (rail) 0xffeeeeee.toInt() else if (dark) 0xffcbd2da.toInt() else 0xff46505a.toInt())
        val spacing = controls.reading.spacing.extra
        title.setLineSpacing(0f, (if (rail) 1.11f else 1.07f) + spacing * .55f)
        body.setLineSpacing(0f, (if (overlay) 1.12f else if (rail) 1.25f else 1.18f) + spacing)
        for (label in listOf(author, body, timestamp)) {
            if (video) label.setShadowLayer(2f * d, 0f, .5f * d, 0x99000000.toInt())
            else label.setShadowLayer(0f, 0f, 0f, 0)
        }
        title.letterSpacing = if (rail) .012f else 0f
        body.letterSpacing = if (rail && !overlay) .012f else 0f
        localeText(model)
        if (overlay || !rail) body.isVerticalFadingEdgeEnabled = false
        read.background = shape(Color.TRANSPARENT, 50, 0x55ffffff)
        read.gravity = Gravity.CENTER
        read.setTextColor(ink)
        read.text = Label.READ_POST.localized()
        reply.background = shape(0x1fffffff, 50)
        reply.setPaddingRelative(dp(18), 0, dp(18), 0)
        reply.setTextColor(0xffb8b8bc.toInt())
        reply.text = Label.POST_REPLY.localized()
        avatar.setPadding(0, 0, 0, 0)
        avatar.background = shape(if (rail) Color.WHITE else 0xffcad8ea.toInt(), 100)
        avatar.clipToOutline = true
        avatar.foreground = if (rail) shape(Color.TRANSPARENT, 100, Color.WHITE) else null
        avatar.contentDescription = model.author
        avatar.bind(model.avatar, images, onFailure)
        initial.setTextColor(0xff244a61.toInt())
        initial.background = shape(0xffc2dae9.toInt(), 100)
        initial.gravity = Gravity.CENTER
        initial.text = model.author.takeIf { it.isNotEmpty() }?.let { it.substring(0, it.offsetByCodePoints(0, 1)) }
        val order = when {
            grid -> listOf(Action.LIKE)
            rail -> controls.order.filterNot { it in controls.hidden }
            else -> listOf(Action.LIKE, Action.REPLY, Action.REPOST, Action.BOOKMARK, Action.SHARE)
        }
        shown = order.mapNotNull { action ->
            if (action !in model.counters && action != Action.REPLY) return@mapNotNull null
            buttons.getValue(action).also { it.bind(model.counters[action], rail, muted, language, !rail || !controls.hideCounts) }
        }
        requestLayout()
    }

    private fun bindCopy(model: Post) {
        val visible = if (original) model.details.originalText ?: model.text else model.text
        copy = splitText(visible)
        title.text = if (grid && model.photos.isNotEmpty()) visible.substringBefore('\n') else copy.headline
        body.text = when {
            model.videoAspect != null || model.details.attachment != null -> visible.trim()
            grid && model.photos.isNotEmpty() -> ""
            rail -> copy.body
            else -> copy.body.replace("\n\n", "\n")
        }
        translation.text = (if (original) Label.SHOW_TRANSLATION else Label.SHOW_ORIGINAL).localized()
    }

    private fun localeText(model: Post) {
        val nick = model.author.ifBlank { model.handle }
        author.text = when {
            model.details.sponsored -> "${Label.SPONSORED.localized()}   $nick"
            model.details.article -> "${Label.ARTICLE.localized()}   $nick"
            else -> nick
        }
        author.setTextColor(if (grid) muted else ink)
        val handle = model.handle.removePrefix("@")
        val date = if (model.timestamp > 0) clock.format(Date(model.timestamp)) else ""
        timestamp.text = listOfNotNull(
            handle.takeIf { it.isNotEmpty() && !it.equals(nick.removePrefix("@"), ignoreCase = true) }?.let { "@$it" },
            date.takeIf { it.isNotEmpty() },
        ).joinToString("   ")
        timestamp.setTextColor(muted)
    }

    private fun put(view: View, x: Int, y: Int, w: Int, h: Int) {
        if (w <= 0 || h <= 0) return
        view.measure(MeasureSpec.makeMeasureSpec(w, MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(h, MeasureSpec.EXACTLY))
        val left = if (layoutDirection == LAYOUT_DIRECTION_RTL && !rail) contentWidth - x - w else x
        cells[view] = Rect(left, y, left + w, y + h)
    }

    private fun TextView.font(size: Float) {
        val scale = resources.configuration.fontScale.coerceIn(.85f, if (rail) 1.18f else 1.35f)
        // Use the same metrics for line breaking, actual text and the preview.
        val factor = if (this === title || this === body) controls.reading.scale.factor else 1f
        val px = size * d * scale * factor
        if (abs(textSize - px) > .05f) setTextSize(TypedValue.COMPLEX_UNIT_PX, px)
    }

    private fun lines(view: TextView, x: Int, y: Int, w: Int, size: Float,
                      limit: Int, available: Int = Int.MAX_VALUE): Int {
        if (view.text.isNullOrBlank() || w < 1 || available <= 0) return 0
        view.font(size)
        val fit = if (available == Int.MAX_VALUE) limit else min(limit, 1 + available / view.lineHeight.coerceAtLeast(1))
        if (view.maxLines != fit) view.maxLines = fit
        view.measure(MeasureSpec.makeMeasureSpec(w, MeasureSpec.EXACTLY), MeasureSpec.UNSPECIFIED)
        // A font fallback (CJK, Arabic, emoji) can be taller than TextView.lineHeight.
        while (view.measuredHeight > available && view.maxLines > 1) {
            view.maxLines = min(view.maxLines - 1, view.lineCount.coerceAtLeast(2) - 1)
            view.measure(MeasureSpec.makeMeasureSpec(w, MeasureSpec.EXACTLY), MeasureSpec.UNSPECIFIED)
        }
        if (view.measuredHeight > available) return 0
        val h = view.measuredHeight
        put(view, x, y, w, h)
        return h
    }

    private fun byline(model: Post, left: Int, top: Int, width: Int, compact: Boolean = false) {
        author.font(if (compact) 15f else 17f)
        author.maxLines = 1
        val control = if (model.details.originalText == null) 0 else {
            translation.font(12f)
            val w = min(width * 2 / 5, translation.paint.measureText(translation.text.toString()).toInt() + dp(16))
            put(translation, left + width - w, top - dp(5), w, dp(38))
            w + dp(4)
        }
        put(author, left, top, width - control, dp(27))
        if (!compact) {
            timestamp.maxLines = 1
            timestamp.font(12f)
            put(timestamp, left, top + dp(26), width, dp(22))
        }
    }

    private fun face(model: Post, x: Int, y: Int, side: Int) {
        if (rail && controls.hideAvatar) return
        initial.font(side / d * .52f)
        put(if (model.avatar.isNullOrBlank()) initial else avatar, x, y, side, side)
    }

    private var contentWidth = 0

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        contentWidth = MeasureSpec.getSize(widthMeasureSpec)
        cells.clear()
        val model = post
        val height = when {
            model == null || contentWidth == 0 -> 0
            rail -> {
                val bounded = MeasureSpec.getMode(heightMeasureSpec) != MeasureSpec.UNSPECIFIED
                val viewport = when {
                    pageHeight > 0 -> pageHeight
                    bounded -> MeasureSpec.getSize(heightMeasureSpec)
                    else -> resources.displayMetrics.heightPixels - dp(156)
                }
                if (model.details.attachment != null) attachmentPage(model, contentWidth, viewport)
                else if (model.videoAspect != null) videoPage(model, contentWidth, viewport)
                else page(model, contentWidth, viewport)
                viewport
            }
            grid -> tile(model, contentWidth)
            else -> article(model, contentWidth)
        }
        if (save != null && model != null && !(model.videoAspect != null && clean.isSelected)) {
            val side = dp(46)
            val x = when {
                !rail -> 0
                model.videoAspect != null -> contentWidth - dp(94)
                else -> contentWidth - dp(50)
            }
            val y = if (rail) dp(4) else cells[gallery]?.top ?: 0
            put(download, x, y, side, side)
        }
        setMeasuredDimension(contentWidth, resolveSize(height, heightMeasureSpec))
    }

    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        for (i in 0 until childCount) {
            val view = getChildAt(i)
            val rect = cells[view]
            if (rect == null) {
                view.importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
                view.layout(0, 0, 0, 0)
            } else {
                if (view.importantForAccessibility == IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS) {
                    view.importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_AUTO
                }
                view.layout(rect.left, rect.top, rect.right, rect.bottom)
            }
        }
    }

    /** Cover and caption have the whole column. The byline is a compact footer. */
    private fun tile(model: Post, w: Int): Int {
        val edge = dp(10)
        val inner = w - 2 * edge
        val media = model.photos.firstOrNull()
        val footer = min((w * 1.09f).roundToInt(), dp(240)) + dp(58)
        if (media != null) {
            title.font(14f)
            val caption = measureCopy(title, title.text.toString(), inner.coerceAtLeast(1), 2)
            val cover = if (caption == null) footer - dp(4) else footer - caption.height - dp(15)
            put(gallery, 0, 0, w, cover)
            lines(title, edge, cover + dp(9), inner, 14f, 2)
        } else {
            val h = lines(title, edge, dp(17), inner, 18f, 4, footer - dp(26))
            lines(body, edge, dp(28) + h, inner, 14f, 8, footer - dp(37) - h)
        }
        val authorSize = dp(21)
        val actions = if (shown.isEmpty()) 0 else min(dp(62), (w * .33f).roundToInt())
        val y = footer + dp(1)
        face(model, edge, y + dp(8), authorSize)
        author.font(11.8f)
        author.maxLines = 1
        put(author, edge + dp(26), y, inner - dp(26) - actions, dp(37))
        shown.firstOrNull()?.let { put(it, w - actions - dp(4), footer - dp(4), actions, dp(44)) }
        return footer + dp(44)
    }

    private fun article(model: Post, w: Int): Int {
        val edge = dp(16)
        val inner = w - edge * 2
        var y = dp(17)
        y += lines(title, edge, y, inner, 20f, 3)
        if (body.text.isNotBlank()) {
            y += dp(10)
            y += lines(body, edge, y, inner, 16f, 6)
        }
        model.photos.firstOrNull()?.let {
            val h = (inner.toLong() * it.height / it.width.coerceAtLeast(1)).toInt().coerceIn(dp(130), dp(254))
            if (title.text.isNotBlank()) y += dp(13)
            put(gallery, edge, y, inner, h)
            y += h
        }
        if (link.text.isNotBlank()) {
            y += dp(10)
            put(link, edge, y, inner, dp(40))
            y += dp(40)
        }
        quotes.forEachIndexed { index, card ->
            val inset = index * dp(12)
            val size = card.preferredHeight(inner - inset)
            y += dp(10)
            put(card, edge + inset, y, inner - inset, size)
            y += size
        }
        y += dp(15)
        face(model, edge, y, dp(32))
        author.maxLines = 1
        timestamp.maxLines = 1
        author.font(13.5f)
        timestamp.font(11f)
        put(author, edge + dp(41), y - dp(2), inner - dp(41), dp(19))
        put(timestamp, edge + dp(41), y + dp(17), inner - dp(41), dp(16))
        y += dp(38)
        val each = inner / shown.size.coerceAtLeast(1)
        shown.forEachIndexed { i, button -> put(button, edge + each * i, y, each, dp(41)) }
        return y + dp(45)
    }

    private val faceSlots get() = if (controls.hideAvatar) 0 else 1
    private val actionSlots get() = (shown.size + faceSlots).coerceAtLeast(1)
    private fun sideWidth(size: Int) = if (shown.isEmpty() && controls.hideAvatar) 0 else dp(size)
    // Keep the order within the byline and quotes, and move only the action column.
    private fun railX(w: Int, side: Int) = if (controls.reading.left) 0 else w - side
    private fun textX(side: Int, edge: Int, gap: Int) =
        if (controls.reading.left && side > 0) side + dp(gap) else dp(edge)

    private fun attachmentPage(model: Post, w: Int, h: Int) {
        val top = attachmentHeight(h, d, quotes.size)
        val side = sideWidth(60)
        val x = textX(side, 18, 12)
        val textWidth = w - side - dp(30)
        val room = h - top
        val step = min(dp(56), room / actionSlots)
        val avatarSide = min(dp(42), step * 4 / 5)
        val actions = railX(w, side)
        face(model, actions + (side - avatarSide) / 2, top + (step - avatarSide) / 2, avatarSide)
        shown.forEachIndexed { i, view -> put(view, actions, top + (i + faceSlots) * step, side, step) }
        val authorY = h - dp(60)
        byline(model, x, authorY, textWidth)
        val available = (authorY - top - dp(12) - quotes.size * dp(7)).coerceAtLeast(0)
        val panels = planPageSpace(available, d, false, if (body.text.isBlank()) 0 else dp(82),
            quotes.map { min(dp(98), it.preferredHeight(textWidth)) })
        val n = lines(body, x, top, textWidth, 15.5f, 6, panels.text)
        var y = top + (panels.text - n) / 2
        if (n > 0) put(body, x, y, textWidth, n)
        y += n
        quotes.forEachIndexed { i, view ->
            y += dp(7)
            put(view, x, y, textWidth, panels.quotes[i])
            y += panels.quotes[i]
        }
    }

    /** Reserve the lower edge for X's native playback / seek controls. */
    private fun videoPage(model: Post, w: Int, h: Int) {
        clean.describe()
        val left = if (layoutDirection == LAYOUT_DIRECTION_RTL) 0 else w - dp(50)
        put(clean, left, 0, dp(50), dp(50))
        if (clean.isSelected) return
        val compact = h < dp(490)
        val side = sideWidth(if (compact) 54 else 64)
        val edge = textX(side, 16, 10)
        val textWidth = w - side - dp(26)
        val bottom = h - dp(if (compact) 36 else 50)
        val step = min(dp(72), (bottom - dp(50)) / actionSlots)
        val diameter = min(dp(46), (step * .78f).roundToInt())
        val start = bottom - step * shown.size
        val actions = railX(w, side)
        face(model, actions + (side - diameter) / 2, start - (step + diameter) / 2, diameter)
        shown.forEachIndexed { index, view -> put(view, actions, start + step * index, side, step) }
        var baseline = bottom
        if (!link.text.isNullOrBlank()) {
            put(link, edge, bottom - dp(36), textWidth, dp(36))
            baseline -= dp(46)
        }
        val perQuote = min(dp(86), (baseline - dp(145)) / quotes.size.coerceAtLeast(1) - dp(8))
        for (i in quotes.indices.reversed()) {
            val panel = min(quotes[i].preferredHeight(textWidth), perQuote).coerceAtLeast(0)
            put(quotes[i], edge, baseline - panel, textWidth, panel)
            baseline -= panel + dp(8)
        }
        val caption = lines(body, edge, 0, textWidth, if (compact) 14f else 15.5f,
            if (compact || quotes.isNotEmpty()) 2 else 3, baseline - dp(80))
        if (caption > 0) put(body, edge, baseline - caption, textWidth, caption)
        val nameY = baseline - caption - dp(if (caption > 0) 34 else 27)
        byline(model, edge, nameY, textWidth, compact = true)
    }

    /** Plan media, text, links and both quote cards together, using real font metrics. */
    private fun page(model: Post, w: Int, h: Int) {
        val compact = h < dp(560) || w < dp(350)
        val short = h < dp(415)
        val side = sideWidth(if (short) 52 else 61)
        val edge = if (compact) 16 else 21
        val margin = textX(side, edge, 11)
        val width = (w - side - dp(edge + 11)).coerceAtLeast(1)
        val hasImage = model.photos.isNotEmpty()
        val hasText = copy.headline.isNotEmpty() || copy.body.isNotEmpty()
        val hasLink = !link.text.isNullOrBlank()
        val base = h - dp(10)
        val credit = dp(if (short) 32 else 52)
        val top = when {
            hasImage -> dp(10)
            navigationHandle -> dp(53)
            else -> dp(if (short) 12 else 27)
        }
        val inset = dp(if (short) 6 else 10)
        val linkHeight = if (hasLink) dp(40) else 0
        val extra = quotes.size * inset + if (hasLink) linkHeight + inset else 0
        val room = base - credit - dp(12) - top - extra
        val dense = compact || hasImage || hasLink
        val titleSize = min(if (dense) 22.5f else 28f, width / d / 9.6f).coerceAtLeast(17f)
        val bodySize = if (dense) 15.5f else 17f
        title.font(titleSize)
        body.font(bodySize)
        val gap = dp(if (dense || hasImage) 10 else 16)
        val button = dp(if (compact) 36 else 40)

        val heading = measureCopy(title, copy.headline, width, 4)
        val prose = measureCopy(body, copy.body, width, 7)
        val demand = (heading?.height ?: 0) + (prose?.height ?: 0) +
            (if (prose != null && heading != null) gap else 0) +
            (if (model.hasMore) button + dp(8) else 0)
        val composer = !short && !controls.hideReply && model.counters[Action.REPLY]?.enabled == true &&
            canFitReply(room, d, hasImage, quotes.size, demand)
        val bottom = if (composer) base - dp(54) else base
        if (composer) {
            reply.font(14.5f)
            reply.maxLines = 1
            put(reply, dp(14), base - dp(42), w - dp(28), dp(42))
        }
        val authorY = bottom - credit
        if (controls.reading.left) byline(model, margin, authorY, width, short)
        else byline(model, dp(16), authorY, w - side - dp(20), short)
        val quoteHeights = quotes.mapIndexed { i, card -> card.preferredHeight(width - i * dp(12)) }
        val space = planPageSpace(room - (base - bottom), d, hasImage, demand, quoteHeights)
        val photoHeight = space.media
        if (hasImage) put(gallery, 0, 0, w, photoHeight)

        val last = bottom - dp(3)
        val slots = actionSlots
        val reserve = if (controls.reading.left && navigationHandle || !controls.reading.left && save != null) 52 else 4
        val step = minOf(dp(if (compact) 61 else 70), (last - dp(reserve)).coerceAtLeast(0) / slots,
            max(dp(51), (last - photoHeight + dp(16)) / slots))
        val diameter = min(dp(46), (step * .78f).roundToInt())
        val start = last - step * shown.size
        val actions = railX(w, side)
        face(model, actions + (side - diameter) / 2, start - (step + diameter) / 2, diameter)
        shown.forEachIndexed { i, view -> put(view, actions, start + i * step, side, step) }

        val textTop = top + photoHeight
        val textLimit = textTop + space.text
        val (textEnd, compactRead) = if (hasText) layoutText(
            margin, width, textTop, textLimit, heading, titleSize, bodySize, gap, button, model.hasMore,
        ) else TextPlacement(textTop)
        if (compactRead && !cells.containsKey(translation)) {
            // On a crowded page leave a full-text target beside the byline
            // rather than covering a line of text or dropping a quote.
            val size = min(dp(106), width * 2 / 5)
            val right = margin + width
            val name = cells[author]
            if (name != null) put(author, name.left, name.top, right - size - name.left - dp(7), name.height())
            read.font(12f)
            read.maxLines = 1
            put(read, right - size, authorY - dp(3), size, dp(32))
        }
        // Use the extra space around the whole group rather than separating a quote from its author.
        val free = (textLimit - textEnd).coerceAtLeast(0)
        val shift = when {
            hasImage -> min(free / 4, dp(20))
            quotes.isNotEmpty() -> free / 2
            prose == null -> (free * .46f).roundToInt()
            else -> min(free / 3, dp(74))
        }
        if (shift > 0) {
            for (part in listOf(title, body, read)) cells[part]?.takeIf { it.bottom <= textLimit }?.offset(0, shift)
        }
        var y = textEnd + shift
        if (hasLink) {
            y += inset
            put(link, margin, y, width, linkHeight)
            y += linkHeight
        }
        quotes.forEachIndexed { i, card ->
            val indent = i * dp(12)
            y += inset
            put(card, margin + indent, y, width - indent, space.quotes[i])
            y += space.quotes[i]
        }
    }

    private fun measureCopy(view: TextView, text: String, width: Int, lines: Int): android.text.StaticLayout? {
        if (text.isBlank()) return null
        return android.text.StaticLayout.Builder.obtain(text, 0, text.length, view.paint, width)
            .setIncludePad(false).setUseLineSpacingFromFallbacks(true)
            .setLineSpacing(0f, view.lineSpacingMultiplier)
            .setBreakStrategy(view.breakStrategy).setMaxLines(lines).build()
    }

    private data class TextPlacement(val end: Int, val compactRead: Boolean = false)

    private fun layoutText(
        x: Int, w: Int, top: Int, end: Int, heading: android.text.Layout?,
        titleSize: Float, bodySize: Float, gap: Int, button: Int, more: Boolean,
    ): TextPlacement {
        val room = end - top
        val reserve = if (copy.body.isNotEmpty() || more) min(dp(69), room / 2) else 0
        var count = min(heading?.lineCount ?: 0, 3)
        if (heading != null) while (count > 0 && heading.getLineBottom(count - 1) > room - reserve) count--
        val cutoff = if (count > 0 && heading != null) {
            titleBoundary(copy.headline, heading.getLineEnd(count - 1))
        } else 0
        val lead = balancedTitle(copy.headline.take(cutoff).trimEnd(), w) { title.paint.measureText(it) }
        if (title.text.toString() != lead) title.text = lead
        val headline = lines(title, x, top, w, titleSize, 3, room - reserve)
        val rest = if (headline == 0) copy.headline else copy.headline.drop(cutoff).trimStart()
        val remainder = when {
            rest.isEmpty() -> copy.body
            copy.body.isEmpty() -> rest
            else -> "$rest\n${copy.body}"
        }
        if (body.text.toString() != remainder) body.text = remainder
        val bodyY = top + headline + if (remainder.isNotEmpty() && headline > 0) gap else 0
        val bodyLayout = measureCopy(body, remainder, w, 31)
        val truncated = bodyLayout != null && (bodyLayout.height > end - bodyY || bodyLayout.lineCount > 30)
        val showButton = (truncated || more) && end - bodyY >= button + dp(12) &&
            (bodyLayout == null || end - bodyY >= button + bodyLayout.getLineBottom(0) + dp(9))
        val compactRead = (truncated || more) && !showButton
        body.ellipsize = if (compactRead) TextUtils.TruncateAt.END else null
        val limit = if (showButton) end - button - dp(9) else end
        val size = lines(body, x, bodyY, w, bodySize, 30, limit - bodyY)
        val visibleEnd = if (size > 0) bodyY + size else top + headline
        val fade = showButton && truncated && size > dp(40)
        body.isVerticalFadingEdgeEnabled = fade
        if (fade) body.setFadingEdgeLength(min(dp(31), size / 3))
        if (!showButton) return TextPlacement(visibleEnd, compactRead)
        val bw = min(dp(172), w)
        read.maxLines = 1
        read.font(15f)
        val buttonTop = min(visibleEnd + dp(12), end - button)
        put(read, x + (w - bw) / 2, buttonTop, bw, button)
        return TextPlacement(buttonTop + button)
    }
}
