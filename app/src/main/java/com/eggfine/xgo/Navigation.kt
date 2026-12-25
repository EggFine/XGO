package com.eggfine.xgo

/** Shared by settings, the preview, and the module process. */
internal enum class Option(val key: String) {
    HIDE_GROK("navigation_hide_grok"),
    CENTER_POST("navigation_center_post"),
    TOP_SEARCH("navigation_top_search"),
    TIMING(XTarget.TIME_INITIALIZATION),
}

internal data class Navigation(
    val hideGrok: Boolean = false,
    val centerPost: Boolean = false,
    val topSearch: Boolean = false,
) {
    val enabled get() = hideGrok || centerPost || topSearch

    fun visible(name: String) = !(hideGrok && name == "GROK" || topSearch && name == "EXPLORE")

    fun slots(tabs: List<String>): List<String> {
        val items = tabs.filter(::visible).toMutableList()
        if (centerPost) items.add(items.size / 2, POST)
        return items
    }

    companion object {
        const val POST = "XGO_NEW_POST"
        val standard = listOf("HOME", "EXPLORE", "GROK", "NOTIFICATIONS", "DM")

        fun from(options: Set<Option>) = Navigation(
            Option.HIDE_GROK in options, Option.CENTER_POST in options, Option.TOP_SEARCH in options,
        )
    }
}

/** Keep the compose button centered even when the two sides have different counts. */
internal fun slotCenters(items: List<String>): List<Float> {
    val middle = items.indexOf(Navigation.POST)
    if (middle < 0) return items.indices.map { (it + .5f) / items.size }
    val half = .5f / (maxOf(middle, items.lastIndex - middle) * 2 + 1)
    val side = .5f - half
    return items.indices.map { index ->
        when {
            index == middle -> .5f
            index < middle -> side * (index + .5f) / middle
            else -> 1f - side * (items.lastIndex - index + .5f) / (items.lastIndex - middle)
        }
    }
}
