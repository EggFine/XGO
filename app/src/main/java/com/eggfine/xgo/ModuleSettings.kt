package com.eggfine.xgo

import android.annotation.SuppressLint
import android.content.SharedPreferences

/** Stable identifiers are saved. X's build-specific class names stay in the hook package. */
internal enum class DrawerItem(val title: Label) {
    PROFILE(Label.PROFILE),
    PREMIUM(Label.PREMIUM),
    CALLS(Label.CALLS),
    COMMUNITIES(Label.COMMUNITIES),
    HISTORY(Label.HISTORY),
    LISTS(Label.LISTS),
    SPACES(Label.SPACES),
    STUDIO(Label.STUDIO),
    GROK_BOT(Label.GROK_BOT),
    SETTINGS(Label.SETTINGS),
    HELP(Label.HELP),
    THEME(Label.THEME),
    ARTICLES(Label.ARTICLES),
    NOTES(Label.NOTES),
    SPORTS(Label.SPORTS),
    ANALYTICS(Label.ANALYTICS),
    REQUESTS(Label.REQUESTS),
    MONETIZATION(Label.MONETIZATION),
    OFFLINE(Label.OFFLINE),
    BOOST(Label.BOOST),
    FEEDBACK(Label.FEEDBACK);

    fun label(language: String) = title.text(language)

    companion object {
        val primary = entries.takeWhile { it != ARTICLES }
        val extra = entries.drop(primary.size)
        val essentials = setOf(PROFILE, HISTORY, LISTS, SETTINGS, HELP, THEME)
        fun decode(raw: String?): Set<DrawerItem> {
            val ids = raw.orEmpty().split(',').toSet()
            return entries.filterTo(linkedSetOf()) { it.name in ids }
        }
    }
}

internal data class DrawerPreferences(
    val hidden: Set<DrawerItem> = emptySet(),
    val pinned: Set<DrawerItem> = emptySet(),
) {
    fun visible(entry: DrawerItem, me: Boolean) = if (me) entry in pinned else entry !in hidden

    fun toggle(entry: DrawerItem, me: Boolean, show: Boolean) = if (me) {
        copy(pinned = pinned.with(entry, show))
    } else {
        copy(hidden = hidden.with(entry, !show))
    }

    fun importHidden() = copy(pinned = pinned + hidden)
}

private fun <T> Set<T>.with(value: T, include: Boolean) = if (include) this + value else this - value

internal data class ModuleSettings(
    val options: Set<Option> = emptySet(),
    val drawer: DrawerPreferences = DrawerPreferences(),
    val search: SearchDestination = SearchDestination.EXPLORE,
    val feed: FeedStyle = FeedStyle.ORIGINAL,
    val filters: FeedFilters = FeedFilters(),
    val controls: ReaderControls = ReaderControls(),
    val downloads: DownloadOptions = DownloadOptions(),
    val diagnostics: Boolean = false,
    val bar: BarStyle = BarStyle(),
) {
    val navigation get() = Navigation.from(options, search, drawer, bar)
    fun toggle(key: Option, checked: Boolean) = copy(options = options.with(key, checked))
    fun withShortcuts(pins: Set<DrawerItem>) = copy(
        options = if (pins.isNotEmpty()) options + Option.SHOW_ME else options,
        drawer = drawer.copy(pinned = pins),
    )

    // Keep the result of a single remote commit, including bulk changes.
    @SuppressLint("UseKtx")
    fun writeTo(prefs: SharedPreferences): Boolean = prefs.edit().also(::stage).commit()

    fun stage(writer: SharedPreferences.Editor) {
        for (option in Option.entries) {
            if (option != Option.HIDE_TRENDS) writer.putBoolean(option.key, option in options)
        }
        // Keep the old preference usable on downgrade. The explicit mode takes priority.
        writer.putBoolean(Option.HIDE_TRENDS.key, search != SearchDestination.EXPLORE)
        writer.putString(SEARCH_MODE, search.name)
        writer.putString(FEED_STYLE, feed.name)
        filters.write(writer)
        writer.putString(CONTROLS, controls.encode())
        writer.putString(DOWNLOADS, downloads.encode())
        writer.putBoolean(REPORT, diagnostics)
        writer.putString(BAR_ORDER, bar.order.joinToString(","))
        writer.putString(BADGES, bar.badges.name)
        writer.putString(DRAWER_HIDDEN, drawer.hidden.joinToString(",") { it.name })
        writer.putString(PROFILE_ITEMS, drawer.pinned.joinToString(",") { it.name })
    }

    companion object {
        private const val SEARCH_MODE = "search_mode"
        private const val FEED_STYLE = "home_feed_style"
        private const val CONTROLS = "reading_controls"
        private const val DOWNLOADS = "media_downloads"
        private const val REPORT = "compatibility_counters"
        private const val BAR_ORDER = "navigation_order"
        private const val BADGES = "navigation_badges"
        private const val DRAWER_HIDDEN = "drawer_hidden"
        private const val PROFILE_ITEMS = "profile_items"

        fun read(prefs: SharedPreferences): ModuleSettings {
            val options = Option.entries.filterTo(mutableSetOf()) {
                it != Option.HIDE_TRENDS && prefs.getBoolean(it.key, false)
            }
            val search = SearchDestination.restore(
                prefs.getString(SEARCH_MODE, null),
                prefs.getBoolean(Option.HIDE_TRENDS.key, false),
                Option.TOP_SEARCH in options,
            )
            return ModuleSettings(
                options,
                DrawerPreferences(
                    DrawerItem.decode(prefs.getString(DRAWER_HIDDEN, null)),
                    DrawerItem.decode(prefs.getString(PROFILE_ITEMS, null)),
                ),
                search,
                FeedStyle.restore(prefs.getString(FEED_STYLE, null)),
                FeedFilters.read(prefs),
                ReaderControls.decode(prefs.getString(CONTROLS, null)),
                DownloadOptions.decode(prefs.getString(DOWNLOADS, null)),
                prefs.getBoolean(REPORT, false),
                BarStyle.restore(prefs.getString(BAR_ORDER, null), prefs.getString(BADGES, null)),
            )
        }
    }
}
