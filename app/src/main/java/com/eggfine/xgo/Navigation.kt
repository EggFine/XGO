package com.eggfine.xgo

/** Stable preference keys shared by the settings process and X. */
internal enum class Option(val key: String) {
    HIDE_HOME("navigation_hide_home"),
    HIDE_SEARCH("navigation_hide_search"),
    HIDE_GROK("navigation_hide_grok"),
    HIDE_NOTIFICATIONS("navigation_hide_notifications"),
    HIDE_MESSAGES("navigation_hide_messages"),
    HIDE_COMMUNITIES("navigation_hide_communities"),
    HIDE_SPACES("navigation_hide_spaces"),
    CENTER_POST("navigation_center_post"),
    SHOW_ME("navigation_show_me"),
    TOP_SEARCH("navigation_top_search"),
    HIDE_TRENDS("navigation_hide_trends"),
    TIMING(XTarget.TIME_INITIALIZATION),
}

internal enum class SearchDestination { EXPLORE, DIRECT }

internal data class Navigation(
    private val hidden: Set<String> = emptySet(),
    val centerPost: Boolean = false,
    val topSearch: Boolean = false,
    val showMe: Boolean = false,
    val hideTrends: Boolean = false,
) {
    val enabled get() = hidden.isNotEmpty() || centerPost || topSearch || showMe || hideTrends
    val searchDestination get() = if (hideTrends) SearchDestination.DIRECT else SearchDestination.EXPLORE

    fun visible(name: String) = name !in hidden && !(topSearch && name == SEARCH)

    /** X's sliding indicator expects at least two tabs and a valid selected index. */
    fun requiresOwnRow(slots: List<String>, selected: String): Boolean =
        centerPost || showMe || (hideTrends && SEARCH in slots) || slots.size < 2 || selected !in slots

    /** Work on a display list only. Hidden destinations remain routable inside X. */
    fun slots(tabs: List<String>): List<String> {
        val items = tabs.filter(::visible).toMutableList()
        if (showMe) items.add(ME)
        if (centerPost) items.add(items.size / 2, POST)
        return items
    }

    companion object {
        const val POST = "XGO_NEW_POST"
        const val ME = "XGO_ME"
        const val SEARCH = "EXPLORE"
        val hideOptions = linkedMapOf(
            "HOME" to Option.HIDE_HOME,
            SEARCH to Option.HIDE_SEARCH,
            "GROK" to Option.HIDE_GROK,
            "NOTIFICATIONS" to Option.HIDE_NOTIFICATIONS,
            "DM" to Option.HIDE_MESSAGES,
            "COMMUNITIES" to Option.HIDE_COMMUNITIES,
            "SPACES" to Option.HIDE_SPACES,
        )

        fun from(options: Set<Option>) = Navigation(
            hidden = hideOptions.filterValues { it in options }.keys,
            centerPost = Option.CENTER_POST in options,
            topSearch = Option.TOP_SEARCH in options,
            showMe = Option.SHOW_ME in options,
            hideTrends = Option.HIDE_TRENDS in options,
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
