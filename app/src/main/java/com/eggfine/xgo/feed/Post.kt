package com.eggfine.xgo.feed

import android.widget.ImageView
import java.text.BreakIterator
import java.util.Locale

internal enum class Action { LIKE, REPLY, BOOKMARK, SHARE, REPOST, OPEN, AUTHOR, PHOTO, QUOTE, LINK }

internal data class Counter(val value: Long?, val active: Boolean, val enabled: Boolean)

internal data class Photo(val url: String, val width: Int, val height: Int, val description: String)

internal data class QuotedPost(
    val id: Long, val author: String, val avatar: String?, val text: String, val photo: Photo? = null,
)

internal enum class Attachment { CARD, SUPPLEMENT, MEDIA }

internal data class PostDetails(
    val quotes: List<QuotedPost> = emptyList(),
    val link: String? = null,
    val attachment: Attachment? = null,
    val sponsored: Boolean = false,
    val article: Boolean = false,
    val originalText: String? = null,
)

internal data class Post(
    val id: Long,
    val author: String,
    val handle: String,
    val avatar: String?,
    val timestamp: Long,
    val text: String,
    val hasMore: Boolean,
    val photos: List<Photo>,
    val counters: Map<Action, Counter>,
    val videoAspect: Float? = null,
    val details: PostDetails = PostDetails(),
)

/** Height reserved above the caption, shared with X's native card container. */
internal fun attachmentHeight(pageHeight: Int, density: Float, quotes: Int = 0): Int {
    val caption = if (quotes == 0) minOf(pageHeight * .52f, 268f * density)
        else minOf(pageHeight * .66f, (225f + 68f * quotes) * density)
    return (pageHeight - caption).toInt().coerceAtLeast(0)
}

internal fun articleText(title: String?, summary: String?, fallback: String) =
    listOfNotNull(title?.trim(), summary?.trim()).filter(String::isNotBlank)
        .distinct().joinToString("\n").ifBlank { fallback }

/** A linked URL is already represented by the clickable chip. Preserve all other links. */
internal fun captionWithoutLink(caption: String, token: String?): String {
    if (token.isNullOrBlank() || !caption.endsWith(token)) return caption
    val start = caption.length - token.length
    return if (start == 0 || caption[start - 1].isWhitespace()) caption.take(start).trimEnd() else caption
}

/** A portrait clip can fill a portrait page. Don't crop landscape or very tall outliers. */
internal fun cropVideo(aspect: Float, viewport: Float): Boolean =
    aspect in .01f..<1f && viewport in .01f..<1f && minOf(aspect, viewport) / maxOf(aspect, viewport) >= .70f

internal fun interface PostEvents {
    fun onAction(action: Action, index: Int, source: android.view.View)
}

internal fun interface PostImages {
    /** Cancel the request when its view leaves the composition or is rebound. */
    fun load(target: ImageView, url: String): () -> Unit
}

internal data class Copy(val headline: String, val body: String)

/** Favor a natural two-line pause if both halves actually fit. */
internal inline fun balancedTitle(text: String, width: Int, measure: (String) -> Float): String {
    if (text.length < 5 || width <= 0 || measure(text) <= width) return text
    for (i in text.indices) {
        if (text[i] !in "，、：。！？") continue
        val before = text.take(i + 1)
        val after = text.drop(i + 1).trimStart()
        val left = measure(before)
        val right = measure(after)
        if (left <= width && right <= width && minOf(left, right) >= width * .36f) {
            return "$before\n$after"
        }
    }
    return text
}

// Decimal points, addresses and names such as GPT-6.3 are part of a word.
// Do not manufacture a heading boundary in the middle of any of them.
private val sentenceEnd = Regex("""[。！？；]+|[!?.]+(?=\s|$)""")
private val token = Regex("""https?://\S+|[A-Za-zÀ-ÖØ-öø-ÿ\d_@#]+(?:[.,:/+_@-]+[A-Za-zÀ-ÖØ-öø-ÿ\d_]+)*""")

internal fun titleBoundary(value: String, end: Int): Int {
    if (end <= 0 || end >= value.length) return end.coerceIn(0, value.length)
    val inside = token.findAll(value).takeWhile { it.range.first < end }
        .firstOrNull { it.range.last >= end }
    if (inside != null) return inside.range.first
    val breaks = BreakIterator.getLineInstance(Locale.ROOT).apply { setText(value) }
    return if (breaks.isBoundary(end)) end else breaks.preceding(end).coerceAtLeast(0)
}

/** Preserve the author's words. Use a paragraph or a sentence as the heading. */
internal fun splitText(text: String): Copy {
    val value = text.trim()
    val total = value.codePointCount(0, value.length)
    if (total == 0) return Copy("", "")
    val limit = if (value.take(60).count { it.code > 0x2e7f } >= 5) 30 else 70
    val edge = value.offsetByCodePoints(0, minOf(limit, total))
    val paragraph = value.indexOf('\n')
    val sentence = sentenceEnd.findAll(value).takeWhile { it.range.last < edge }
        .firstOrNull { it.range.last >= 2 }?.range?.last
    val end = when {
        paragraph in 1..edge -> paragraph
        sentence != null -> sentence + 1
        total <= limit -> value.length
        else -> {
            val pause = value.take(edge).indexOfLast { it in "，、；" }
            if (pause >= edge / 2) pause + 1 else titleBoundary(value, edge)
        }
    }
    if (end == 0) return Copy("", value)
    return Copy(value.substring(0, end).trimEnd(), value.substring(end).trimStart())
}

/** X's display range is expressed in Unicode code points. Only strip a media link on photo posts. */
internal fun displayText(raw: String, from: Int?, until: Int?, photos: Boolean): String {
    val visible = if (from != null && until != null && from >= 0 && until > from &&
        until <= raw.codePointCount(0, raw.length)) {
        raw.substring(raw.offsetByCodePoints(0, from), raw.offsetByCodePoints(0, until))
    } else raw
    return if (photos) mediaSuffix.replace(visible, "").trim() else visible.trim()
}

private val mediaSuffix = Regex("""(?:^|\s)https://t\.co/[a-zA-Z0-9]+\s*$""")

internal fun compactNumber(value: Long?, language: String): String {
    if (value == null || value < 0) return ""
    val chinese = language == "zh"
    val (unit, suffix) = when {
        chinese && value >= 100_000_000 -> 100_000_000 to "亿"
        chinese && value >= 10_000 -> 10_000 to "万"
        chinese -> return value.toString()
        value >= 1_000_000_000 -> 1_000_000_000 to "B"
        value >= 1_000_000 -> 1_000_000 to "M"
        value >= 1_000 -> 1_000 to "K"
        else -> return value.toString()
    }
    return String.format(Locale.ROOT, "%.1f", value.toDouble() / unit).removeSuffix(".0") + suffix
}

internal fun actionType(name: String) = when (name) {
    "Favorite", "Unfavorite" -> Action.LIKE
    "Reply" -> Action.REPLY
    "AddToBookmarks", "RemoveFromBookmarks" -> Action.BOOKMARK
    "Share" -> Action.SHARE
    "Retweet", "UndoRetweet" -> Action.REPOST
    else -> null
}

internal fun isSelected(name: String) =
    name == "Unfavorite" || name == "RemoveFromBookmarks" || name == "UndoRetweet"
