package com.eggfine.xgo.feed

import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sign

/** Distances are in pages. A second drag starts at the actual animated position. */
internal class PhotoScroll {
    var count = 0
        private set
    var position = 0f
        private set
    var index = 0
        private set
    private var origin = 0f

    fun reset(size: Int, selected: Int = 0) {
        count = size
        index = selected.coerceIn(0, (size - 1).coerceAtLeast(0))
        position = index.toFloat()
        origin = position
    }

    fun begin() { origin = position }

    fun drag(distance: Float) {
        if (count <= 1) return
        val raw = origin + distance.coerceIn(-1f, 1f)
        val edge = raw.coerceIn(0f, count - 1f)
        val excess = raw - edge
        position = edge + .18f * excess / (1f + abs(excess) * 2f)
    }

    fun destination(velocity: Float, cancelled: Boolean): Int {
        if (cancelled || count <= 1) return index
        val moved = position - origin
        val intent = moved + (velocity * .095f).coerceIn(-.38f, .38f)
        val nearest = origin.roundToInt()
        val next = when {
            abs(moved) >= .035f && abs(intent) >= .24f && intent.sign == moved.sign ->
                nearest + intent.sign.toInt()
            else -> position.roundToInt()
        }
        return next.coerceIn(0, count - 1)
    }

    fun commit(target: Int) {
        index = target.coerceIn(0, (count - 1).coerceAtLeast(0))
    }

    fun animate(value: Float) { position = value }
}

/** Only the last few non-first pages are remembered, in memory, in this feed. */
internal class PhotoPositions {
    private val indices = object : LinkedHashMap<Long, Int>(16, .75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<Long, Int>?) = size > 48
    }

    fun read(id: Long, count: Int) = indices[id]?.takeIf { it in 0 until count } ?: 0
    fun save(id: Long, index: Int) {
        if (index > 0) indices[id] = index else indices.remove(id)
    }
}
