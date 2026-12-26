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

internal enum class SearchDestination {
    EXPLORE, HISTORY, DIRECT;

    companion object {
        fun restore(saved: String?, legacyHideTrends: Boolean, atTop: Boolean): SearchDestination =
            entries.find { it.name == saved } ?: when {
                !legacyHideTrends -> EXPLORE
                atTop -> DIRECT
                else -> HISTORY
            }
    }
}

internal enum class BadgeMode(val title: Label) {
    NATIVE(Label.BADGE_DEFAULT), DOT(Label.BADGE_DOT), HIDDEN(Label.BADGE_HIDDEN),
}

/** Empty order follows the host. A custom order never creates destinations X didn't supply. */
internal data class BarStyle(
    val order: List<String> = emptyList(),
    val badges: BadgeMode = BadgeMode.NATIVE,
) {
    val custom get() = order.isNotEmpty() || badges != BadgeMode.NATIVE

    fun arranged(tabs: List<String>): List<String> {
        if (order.isEmpty() || tabs.distinct().size != tabs.size) return tabs
        val known = order.filter { it in tabs }.iterator()
        // Leave unfamiliar tabs where X put them.
        return tabs.map { if (it in order) known.next() else it }
    }

    fun move(id: String, step: Int, visible: List<String>): BarStyle {
        val shown = visible.filter { it in sortable }
        val from = shown.indexOf(id)
        if (from == -1 || (step != -1 && step != 1) || from + step !in shown.indices) return this
        val next = order.ifEmpty { sortable }.toMutableList()
        val other = shown[from + step]
        if (id !in next || other !in next) return this
        java.util.Collections.swap(next, next.indexOf(id), next.indexOf(other))
        return copy(order = next)
    }

    companion object {
        val sortable by lazy { Navigation.hideOptions.keys.toList() + Navigation.ME }
        fun restore(order: String?, badges: String?): BarStyle {
            val names = order.orEmpty().split(',').filter { it in sortable }.distinct()
            return BarStyle(
                if (names.size < 2) emptyList() else names + (sortable - names.toSet()),
                BadgeMode.entries.firstOrNull { it.name == badges } ?: BadgeMode.NATIVE,
            )
        }
    }
}

internal data class Navigation(
    private val hidden: Set<String> = emptySet(),
    val centerPost: Boolean = false,
    val topSearch: Boolean = false,
    val showMe: Boolean = false,
    val searchDestination: SearchDestination = SearchDestination.EXPLORE,
    val drawer: DrawerPreferences = DrawerPreferences(),
    val bar: BarStyle = BarStyle(),
) {
    val customSearch get() = searchDestination != SearchDestination.EXPLORE
    val needsNavigation get() = hidden.isNotEmpty() || centerPost || topSearch || showMe || customSearch || bar.custom
    val enabled get() = needsNavigation || drawer.hidden.isNotEmpty()

    /** Only change the effective session. The user's preferences survive a skipped hook. */
    fun supported(post: Boolean, me: Boolean, title: Boolean, search: Boolean): Navigation = copy(
        centerPost = centerPost && post,
        showMe = showMe && me,
        topSearch = topSearch && title && search,
        searchDestination = if (search) searchDestination else SearchDestination.EXPLORE,
    )

    fun visible(name: String) = name !in hidden && !(topSearch && name == SEARCH)

    /** X's sliding indicator expects at least two tabs and a valid selected index. */
    fun requiresOwnRow(slots: List<String>, selected: String): Boolean =
        centerPost || showMe || bar.custom || (customSearch && SEARCH in slots) || slots.size < 2 || selected !in slots

    /** Work on a display list only. Hidden destinations remain routable inside X. */
    fun slots(tabs: List<String>): List<String> {
        val items = tabs.filter(::visible).toMutableList()
        if (showMe) items.add(ME)
        val sorted = bar.arranged(items)
        if (!centerPost) return sorted
        return sorted.toMutableList().apply { add(size / 2, POST) }
    }

    companion object {
        const val POST = "XGO_NEW_POST"
        const val ME = "XGO_ME"
        const val SEARCH = "EXPLORE"
        fun tabLabel(id: String): Label? = when (id) {
            POST -> Label.POST
            ME -> Label.ME
            "HOME" -> Label.HOME
            SEARCH -> Label.SEARCH
            "NOTIFICATIONS" -> Label.NOTIFICATIONS
            "DM" -> Label.MESSAGES
            "GROK" -> Label.GROK
            "COMMUNITIES" -> Label.COMMUNITIES
            "SPACES" -> Label.SPACES
            else -> null
        }

        val hideOptions = linkedMapOf(
            "HOME" to Option.HIDE_HOME,
            SEARCH to Option.HIDE_SEARCH,
            "GROK" to Option.HIDE_GROK,
            "NOTIFICATIONS" to Option.HIDE_NOTIFICATIONS,
            "DM" to Option.HIDE_MESSAGES,
            "COMMUNITIES" to Option.HIDE_COMMUNITIES,
            "SPACES" to Option.HIDE_SPACES,
        )

        fun from(
            options: Set<Option>,
            search: SearchDestination = SearchDestination.restore(null, Option.HIDE_TRENDS in options, Option.TOP_SEARCH in options),
            drawer: DrawerPreferences = DrawerPreferences(),
            bar: BarStyle = BarStyle(),
        ) = Navigation(
            hidden = hideOptions.filterValues { it in options }.keys,
            centerPost = Option.CENTER_POST in options,
            topSearch = Option.TOP_SEARCH in options,
            showMe = Option.SHOW_ME in options,
            searchDestination = search,
            drawer = drawer,
            bar = bar,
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
