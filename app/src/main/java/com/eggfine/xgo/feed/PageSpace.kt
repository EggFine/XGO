package com.eggfine.xgo.feed

import kotlin.math.min
import kotlin.math.roundToInt

internal data class PageSpace(val media: Int, val quotes: List<Int>, val text: Int)

/**
 * Allocate the measured body area, after subtracting system bars, byline, link
 * and fixed gaps. Reserve a readable caption and a tappable row per quote
 * before stretching media. All inputs and results are in pixels.
 */
internal fun planPageSpace(room: Int, dp: Float, media: Boolean, desiredText: Int, quotes: List<Int>): PageSpace {
    val total = room.coerceAtLeast(0)
    fun px(n: Int) = (n * dp).roundToInt()
    val slots = quotes.size + (if (media) 1 else 0) + (if (desiredText > 0) 1 else 0)
    val share = total / slots.coerceAtLeast(1)
    val smallest = min(px(72), share)
    val heights = quotes.map { min(it, smallest) }.toMutableList()
    var photo = if (media) min(px(128), share) else 0
    val remaining = total - photo - heights.sum()
    var text = min(remaining, desiredText.coerceIn(0, px(if (media) 148 else 196)))
    var spare = remaining - text
    for (i in heights.indices) {
        val grow = min(spare, quotes[i] - heights[i])
        heights[i] += grow
        spare -= grow
    }
    if (media) {
        val cap = if (desiredText <= 0) total else (total * .72f).roundToInt()
        photo += min(spare, (cap - photo).coerceAtLeast(0))
    }
    text = total - photo - heights.sum()
    return PageSpace(photo, heights, text)
}

/** The reply composer is redundant with the discussion shortcut on very short pages. */
internal fun canFitReply(room: Int, density: Float, media: Boolean, quotes: Int, desiredText: Int): Boolean {
    val minHeight = (if (media) 128 else 0) + quotes * 76 + 55
    return room >= minHeight * density + min(desiredText.toFloat(), 140f * density)
}
