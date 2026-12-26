package com.eggfine.xgo

internal enum class FeedStyle(val title: Label) {
    ORIGINAL(Label.ORIGINAL), GRID(Label.GRID), READER(Label.READER), PAGES(Label.PAGES);

    companion object {
        fun restore(value: String?) = entries.firstOrNull { it.name == value } ?: ORIGINAL
    }

    fun appliesTo(timeline: String?) = this != ORIGINAL &&
        (timeline == "FOR_YOU" || timeline == "FOLLOWING")
}

/**
 * A grid row can only combine adjacent ordinary posts. Do not reindex the
 * timeline: X uses the original indices for pagination and restoring scroll.
 */
internal enum class FeedSlot { NATIVE, CARD, PAIR, COMPANION }

/**
 * X adds room to pass behind the floating compose button, even when the button
 * has moved to the tab bar. Remove at most that run-out. Keep the live bar,
 * gesture insets and any additional space reserved by other UI.
 */
internal fun pageBottomInset(original: Float, navigation: Float, allowance: Float): Float {
    if (!original.isFinite() || !navigation.isFinite() || !allowance.isFinite() ||
        navigation < 0f || allowance <= 0f || original <= navigation) return original
    return maxOf(navigation, original - allowance)
}

/** A post taller than the viewport has a range of valid resting positions. */
internal fun pageSnapOffset(offset: Int, height: Int, viewport: Int, native: Float): Float {
    if (viewport <= 0 || height <= viewport || offset >= 0) return native
    val bottom = offset + height - viewport
    // No page boundary has crossed into view. Keep the current reading position.
    if (bottom >= 0) return 0f
    // When dragging back into the bottom of a long post, land on its actions.
    return native.coerceAtLeast(bottom.toFloat())
}

internal fun FeedStyle.plan(posts: BooleanArray): List<FeedSlot> {
    val slots = MutableList(posts.size) { FeedSlot.NATIVE }
    if (this == FeedStyle.ORIGINAL) return slots
    var i = 0
    while (i < posts.size) {
        if (posts[i]) {
            if (this == FeedStyle.GRID && i < posts.lastIndex && posts[i + 1]) {
                slots[i] = FeedSlot.PAIR
                slots[++i] = FeedSlot.COMPANION
            } else slots[i] = FeedSlot.CARD
        }
        i++
    }
    return slots
}
