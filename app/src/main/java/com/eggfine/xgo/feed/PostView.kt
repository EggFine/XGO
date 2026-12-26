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
    private fun label(bold: Boolean = false) = child(TextView(context).apply {
        typeface = Typeface.create(Typeface.SANS_SERIF, if (bold) 650 else 400, false)
        includeFontPadding = false
        setTextIsSelectable(false)
        ellipsize = TextUtils.TruncateAt.END
        breakStrategy = android.graphics.text.LineBreaker.BREAK_STRATEGY_SIMPLE
        gravity = Gravity.START or Gravity.CENTER_VERTICAL
    })

    private val gallery = child(PostPhotos(context))
    private val title = label(true)
    private val body = label()
    private val fade = child(View(context))
    private val author = label(true)
    private val timestamp = label()
    private val avatar = child(PostImage(context).apply { scaleType = android.widget.ImageView.ScaleType.CENTER_CROP })
    private val initial = label(true)
    private val read = label(true)
    private val reply = label()
    private val link = label(true)
    private val quotes = mutableListOf<QuoteCard>()
    private val buttons = listOf(Action.LIKE, Action.REPLY, Action.BOOKMARK, Action.SHARE, Action.REPOST)
        .associateWith { child(PostControl(context, it)) }
    private var post: Post? = null
    private var style = FeedStyle.ORIGINAL
    private var dark = false
    private var pageHeight = 0
    private var navigationHandle = false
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
             events: PostEvents, report: (Throwable) -> Unit = {}, hasNavigation: Boolean = false) {
        listener = events
        onFailure = report
        if (model == post && style == mode && dark == night && pageHeight == height &&
            navigationHandle == hasNavigation) return
        post = model
        style = mode
        dark = night
        pageHeight = height
        navigationHandle = hasNavigation
        val video = rail && model.videoAspect != null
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
        gallery.background = when {
            rail -> null
            else -> shape(if (dark) 0xff2c3338.toInt() else 0xffe8eef1.toInt(), if (grid) 0 else 10)
        }
        gallery.clipToOutline = !rail && !grid
        gallery.bind(model, images, rail, report)
        while (quotes.size > model.details.quotes.size) removeView(quotes.removeAt(quotes.lastIndex))
        model.details.quotes.forEachIndexed { i, ref ->
            if (i >= quotes.size) quotes += child(QuoteCard(context, i > 0)).apply {
                setOnClickListener { fire(Action.QUOTE, i) }
            }
            quotes[i].bind(ref, images, report)
        }
        link.apply {
            text = model.details.link?.let { "↗  $it" }
            setTextColor(0xffb5d8ff.toInt())
            maxLines = 1
            font(13f)
            background = shape(0x28b2cfee, 9)
            setPaddingRelative(dp(10), 0, dp(10), 0)
        }
        copy = splitText(model.text)
        body.ellipsize = if (rail && !overlay) null else TextUtils.TruncateAt.END
        title.text = if (grid && picture) model.text.substringBefore('\n') else copy.headline
        body.text = when {
            overlay -> model.text.trim()
            grid && picture -> ""
            rail -> copy.body
            else -> copy.body.replace("\n\n", "\n")
        }
        title.setTextColor(ink)
        body.setTextColor(if (rail) 0xffeeeeee.toInt() else if (dark) 0xffcbd2da.toInt() else 0xff46505a.toInt())
        title.setLineSpacing(0f, if (rail) 1.15f else 1.09f)
        body.setLineSpacing(0f, if (overlay) 1.12f else if (rail) 1.34f else 1.21f)
        for (label in listOf(author, body, timestamp)) {
            if (video) label.setShadowLayer(2f * d, 0f, .5f * d, 0x99000000.toInt())
            else label.setShadowLayer(0f, 0f, 0f, 0)
        }
        title.letterSpacing = if (rail) .012f else 0f
        body.letterSpacing = if (rail) .024f else 0f
        localeText(model)
        val fadeColor = if (picture) Color.BLACK else 0xff1b1b1b.toInt()
        fade.background = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(fadeColor and 0x00ffffff, fadeColor))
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
            rail -> listOf(Action.LIKE, Action.REPLY, Action.BOOKMARK, Action.SHARE)
            else -> listOf(Action.LIKE, Action.REPLY, Action.REPOST, Action.BOOKMARK, Action.SHARE)
        }
        shown = order.mapNotNull { action ->
            if (action !in model.counters && action != Action.REPLY) return@mapNotNull null
            buttons.getValue(action).also { it.bind(model.counters[action], rail, muted, language) }
        }
        requestLayout()
    }

    private fun localeText(model: Post) {
        val nick = if (rail) "@${model.author.removePrefix("@")}" else model.author
        author.text = when {
            model.details.sponsored -> "${Label.SPONSORED.localized()}   $nick"
            model.details.article -> "${Label.ARTICLE.localized()}   $nick"
            else -> nick
        }
        author.setTextColor(if (grid) muted else ink)
        timestamp.text = if (model.timestamp > 0) clock.format(Date(model.timestamp)) else "@${model.handle}"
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
        val px = size * d * scale
        if (abs(textSize - px) > .05f) setTextSize(TypedValue.COMPLEX_UNIT_PX, px)
    }

    private fun lines(view: TextView, x: Int, y: Int, w: Int, size: Float,
                      limit: Int, available: Int = Int.MAX_VALUE): Int {
        if (view.text.isNullOrBlank() || w < 1 || available <= 0) return 0
        view.font(size)
        val fit = if (available == Int.MAX_VALUE) limit else min(limit, max(1, available / view.lineHeight.coerceAtLeast(1)))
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

    private fun face(model: Post, x: Int, y: Int, side: Int) {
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
        setMeasuredDimension(contentWidth, resolveSize(height, heightMeasureSpec))
    }

    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        for (i in 0 until childCount) {
            val view = getChildAt(i)
            val rect = cells[view]
            if (rect == null) view.layout(0, 0, 0, 0)
            else view.layout(rect.left, rect.top, rect.right, rect.bottom)
        }
    }

    /** Cover and caption have the whole column. The byline is a compact footer. */
    private fun tile(model: Post, w: Int): Int {
        val edge = dp(10)
        val inner = w - 2 * edge
        val media = model.photos.firstOrNull()
        val cover = min((w * 1.09f).roundToInt(), dp(240))
        val footer = cover + dp(58)
        if (media != null) {
            put(gallery, 0, 0, w, cover)
            lines(title, edge, cover + dp(9), inner, 14f, 2, dp(45))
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
            val h = (inner * it.height / it.width.coerceAtLeast(1)).coerceIn(dp(130), dp(254))
            if (title.text.isNotBlank()) y += dp(13)
            put(gallery, edge, y, inner, h)
            y += h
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

    private fun attachmentPage(model: Post, w: Int, h: Int) {
        val top = attachmentHeight(h, d)
        val side = dp(60)
        val x = dp(18)
        val textWidth = w - side - x - dp(12)
        val room = h - top
        val step = min(dp(56), room / (shown.size + 1))
        val avatarSide = min(dp(42), step * 4 / 5)
        face(model, w - (side + avatarSide) / 2, top + (step - avatarSide) / 2, avatarSide)
        shown.forEachIndexed { i, view -> put(view, w - side, top + (i + 1) * step, side, step) }
        val authorY = h - dp(60)
        author.font(17f)
        author.maxLines = 1
        put(author, x, authorY, textWidth, dp(25))
        timestamp.font(12f)
        timestamp.maxLines = 1
        put(timestamp, x, authorY + dp(27), textWidth, dp(20))
        val available = authorY - top - dp(16)
        val n = lines(body, x, top + dp(4), textWidth, 16f, 6, available)
        if (n > 0) put(body, x, top + (available - n) / 2, textWidth, n)
    }

    /** Reserve the lower edge for X's native playback / seek controls. */
    private fun videoPage(model: Post, w: Int, h: Int) {
        val compact = h < dp(490)
        val edge = dp(16)
        val side = dp(if (compact) 54 else 64)
        val textWidth = w - side - edge - dp(10)
        val bottom = h - dp(if (compact) 36 else 50)
        val step = min(dp(72), (bottom - dp(50)) / (shown.size + 1))
        val diameter = min(dp(46), (step * .78f).roundToInt())
        val start = bottom - step * shown.size
        face(model, w - (side + diameter) / 2, start - (step + diameter) / 2, diameter)
        shown.forEachIndexed { index, view -> put(view, w - side, start + step * index, side, step) }
        var baseline = bottom
        if (!link.text.isNullOrBlank()) {
            put(link, edge, bottom - dp(36), textWidth, dp(36))
            baseline -= dp(46)
        }
        if (quotes.isNotEmpty()) {
            put(quotes.first(), edge, baseline - dp(78), textWidth, dp(78))
            baseline -= dp(86)
        }
        val caption = lines(body, edge, 0, textWidth, if (compact) 14f else 15.5f, if (compact) 2 else 3)
        if (caption > 0) put(body, edge, baseline - caption, textWidth, caption)
        val byline = baseline - caption - dp(if (caption > 0) 35 else 27)
        author.font(if (compact) 16f else 18f)
        author.maxLines = 1
        put(author, edge, byline, textWidth, dp(28))
    }

    /** Pure text and photography use different vertical anchors, sharing a fixed action rail. */
    private fun page(model: Post, w: Int, h: Int) {
        val hasImage = model.photos.isNotEmpty()
        val compact = h < dp(535)
        val short = h < dp(415)
        val side = if (short) dp(50) else dp(62)
        val bottom = h - dp(11)
        val hasReply = model.counters[Action.REPLY]?.enabled == true && (quotes.isEmpty() || !compact)
        val bylineBottom = if (hasReply && !short) bottom - dp(55) else bottom
        if (hasReply && !short) {
            reply.maxLines = 1
            reply.font(15f)
            put(reply, dp(13), bottom - dp(42), w - dp(26), dp(42))
        }
        val byline = bylineBottom - dp(if (short) 29 else 54)
        val margin = dp(if (compact) 17 else 24)
        val lineWidth = w - side - margin - dp(13)
        val bylineX = dp(15)
        author.maxLines = 1
        author.font(if (short) 15f else 18f)
        put(author, bylineX, byline, w - side - bylineX, dp(27))
        if (!short) {
            timestamp.maxLines = 1
            timestamp.font(12f)
            put(timestamp, bylineX, byline + dp(28), w - side - bylineX, dp(23))
        }

        val last = bylineBottom - dp(3)
        val ratio = when {
            quotes.size == 1 && copy.body.isBlank() && !compact -> .55f
            quotes.isNotEmpty() -> if (compact) .32f else .41f
            model.text.isBlank() -> 1f
            copy.body.isBlank() -> .64f
            else -> .48f
        }
        val galleryHeight = if (hasImage) (byline * ratio).roundToInt().coerceAtLeast(0) else 0
        val gap = if (model.photos.size > 1) dp(30) else dp(16)
        val space = (last - galleryHeight + gap) / (shown.size + 1)
        val step = minOf(dp(if (compact) 57 else 71), (last - dp(6)) / (shown.size + 1), max(dp(51), space))
        val face = min(dp(48), (step * .80f).roundToInt())
        val start = last - step * shown.size
        face(model, w - (side + face) / 2, start - (step + face) / 2, face)
        shown.forEachIndexed { i, view -> put(view, w - side, start + step * i, side, step) }

        val top = if (hasImage) {
            val photoHeight = if (model.text.isBlank()) galleryHeight else
                min(galleryHeight, max(byline / 3, start - (step + face) / 2 + gap))
            put(gallery, 0, 0, w, photoHeight)
            photoHeight + dp(if (compact) 2 else 9)
        } else {
            val topInset = when {
                navigationHandle -> dp(54)
                short -> dp(12)
                compact -> dp(24)
                else -> dp(39)
            }
            if (model.text.length < 60 && !model.hasMore && quotes.isEmpty())
                max(topInset, (h * .22f).roundToInt()) else topInset
        }

        var textBottom = byline - dp(if (short) 6 else 18)
        if (!link.text.isNullOrBlank() && textBottom - top > dp(126)) {
            put(link, margin, textBottom - dp(36), lineWidth, dp(36))
            textBottom -= dp(46)
        }
        if (quotes.isNotEmpty()) {
            val room = (textBottom - top - dp(if (model.text.isBlank()) 0 else 80)).coerceAtLeast(0)
            val count = if (room < dp(145)) 1 else quotes.size
            val perCard = min(dp(if (hasImage) 102 else 155), room / count - dp(8))
            for (i in count - 1 downTo 0) {
                val indent = dp(i * 13)
                val panel = if (i == 0) perCard else min(perCard, dp(113))
                if (panel < dp(59)) break
                textBottom -= panel
                put(quotes[i], margin + indent, textBottom, lineWidth - indent, panel)
                textBottom -= dp(9)
            }
        }
        val buttonY = textBottom - dp(if (compact) 36 else 42)
        val titleSize = min(if (compact) 22f else 29f, lineWidth / d / 9.8f).coerceAtLeast(17f)
        if (title.text.toString() != copy.headline) title.text = copy.headline
        val budget = textBottom - top
        val maxTitle = if (copy.body.isEmpty()) budget else min((budget * .54f).toInt(), budget - dp(68))
        var headline = lines(title, margin, top, lineWidth, titleSize, if (short) 2 else 3, maxTitle)
        var remainder = copy.body
        // When a headline wraps on a narrow screen, reflow the overflow into
        // the body instead of dropping it behind TextView's ellipsis.
        val heading = title.layout
        if (copy.headline.isNotEmpty() && (headline == 0 || (heading != null && heading.lineCount > 0 &&
                heading.getEllipsisCount(heading.lineCount - 1) > 0))) {
            val lastLine = (heading?.lineCount ?: 0) - 1
            val stop = if (headline == 0 || lastLine < 0 || heading == null) 0 else titleBoundary(copy.headline,
                heading.getLineStart(lastLine) + heading.getEllipsisStart(lastLine))
            title.text = copy.headline.take(stop).trimEnd()
            remainder = listOf(copy.headline.drop(stop).trimStart(), copy.body)
                .filter(String::isNotBlank).joinToString("\n")
            cells.remove(title)
            headline = lines(title, margin, top, lineWidth, titleSize, 3, maxTitle)
        }
        if (body.text.toString() != remainder) body.text = remainder
        val bodyTop = top + headline + when {
            headline == 0 -> 0
            compact || hasImage -> dp(10)
            else -> dp(18)
        }
        val bodySize = if (compact) 15f else 17f
        body.font(bodySize)
        // Measure the actual glyphs, paragraphs and line spacing before reserving a button.
        val fits = remainder.isBlank() || (lineWidth > 0 && android.text.StaticLayout.Builder
            .obtain(remainder, 0, remainder.length, body.paint, lineWidth)
            .setIncludePad(false).setUseLineSpacingFromFallbacks(true)
            .setLineSpacing(0f, body.lineSpacingMultiplier).setMaxLines(31)
            .build().let { it.lineCount <= 30 && it.height <= textBottom - bodyTop })
        val showButton = !short && (model.hasMore || !fits) && buttonY >= top + headline
        val copyEnd = if (showButton) buttonY - dp(12) else textBottom
        val bodyHeight = lines(body, margin, bodyTop, lineWidth, bodySize, 30, copyEnd - bodyTop)
        if (showButton) {
            if (bodyHeight > dp(30)) {
                val y = bodyTop + bodyHeight
                val band = min(dp(40), bodyHeight / 2)
                put(fade, margin, y - band, lineWidth, band + dp(1))
            }
            val bw = min(dp(190), lineWidth)
            read.maxLines = 1
            read.font(16f)
            put(read, margin + (lineWidth - bw) / 2, buttonY, bw, textBottom - buttonY)
        }
        // Keep short comments and their quotes together as a single reading block.
        val first = quotes.firstOrNull()?.let(cells::get)
        if (first != null) {
            val end = cells[read]?.bottom ?: cells[body]?.bottom ?: cells[title]?.bottom ?: top
            val excess = (first.top - end - dp(18)).coerceAtLeast(0)
            val shift = if (hasImage) 0 else excess / 2
            for (part in listOf(title, body, fade, read)) cells[part]?.offset(0, shift)
            for (quote in quotes) cells[quote]?.offset(0, shift - excess)
        }
    }
}
