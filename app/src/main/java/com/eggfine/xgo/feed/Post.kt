package com.eggfine.xgo.feed

import android.widget.ImageView
import java.util.Locale

internal enum class Action { LIKE, REPLY, BOOKMARK, SHARE, REPOST, OPEN, AUTHOR, PHOTO }

internal data class Counter(val value: Long?, val active: Boolean, val enabled: Boolean)

internal data class Photo(val url: String, val width: Int, val height: Int, val description: String)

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
)

internal fun interface PostEvents {
    fun onAction(action: Action, index: Int, source: android.view.View)
}

internal fun interface PostImages {
    /** Cancel the request when its view leaves the composition or is rebound. */
    fun load(target: ImageView, url: String): () -> Unit
}

internal data class Copy(val headline: String, val body: String)

/** Preserve the author's words. Use a paragraph or a sentence as the heading. */
internal fun splitText(text: String): Copy {
    val value = text.trim()
    val total = value.codePointCount(0, value.length)
    if (total == 0) return Copy("", "")
    val limit = if (value.take(60).count { it.code > 0x2e7f } >= 5) 30 else 70
    val edge = value.offsetByCodePoints(0, minOf(limit, total))
    val paragraph = value.indexOf('\n')
    val sentence = value.take(edge).indexOfFirst { it in "。！？!?；" }
    val end = when {
        paragraph in 1..edge -> paragraph
        sentence >= 3 -> sentence + 1
        total <= limit -> value.length
        else -> {
            val pause = value.take(edge).indexOfLast { it.isWhitespace() || it in "，,、。.！?" }
            if (pause >= edge / 2) pause + 1 else edge
        }
    }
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
