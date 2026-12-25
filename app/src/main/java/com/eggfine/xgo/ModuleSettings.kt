package com.eggfine.xgo

import android.annotation.SuppressLint
import android.content.SharedPreferences

/** Stable identifiers are saved. X's build-specific class names stay in the hook package. */
internal enum class DrawerItem(val zh: String, val en: String) {
    PROFILE("个人资料", "Profile"),
    PREMIUM("Premium", "Premium"),
    CALLS("通话", "Calls"),
    COMMUNITIES("社群", "Communities"),
    HISTORY("历史", "History"),
    LISTS("列表", "Lists"),
    SPACES("空间", "Spaces"),
    STUDIO("创作者工作室", "Creator Studio"),
    GROK_BOT("Grok Bot", "Grok Bot"),
    SETTINGS("设置和隐私", "Settings and privacy"),
    HELP("帮助中心", "Help Center"),
    THEME("主题外观", "Display"),
    ARTICLES("文章", "Articles"),
    NOTES("社群附注", "Community Notes"),
    SPORTS("体育", "Sports"),
    ANALYTICS("数据分析", "Analytics"),
    REQUESTS("关注请求", "Follow requests"),
    MONETIZATION("创收", "Monetization"),
    OFFLINE("离线内容", "Offline"),
    BOOST("推广", "Boost"),
    FEEDBACK("反馈", "Feedback");

    fun label(chinese: Boolean) = if (chinese) zh else en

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
) {
    val navigation get() = Navigation.from(options, search, drawer)
    fun toggle(key: Option, checked: Boolean) = copy(options = options.with(key, checked))
    fun withShortcuts(pins: Set<DrawerItem>) = copy(
        options = if (pins.isNotEmpty()) options + Option.SHOW_ME else options,
        drawer = drawer.copy(pinned = pins),
    )

    // Keep the result of a single remote commit, including bulk changes.
    @SuppressLint("UseKtx")
    fun writeTo(prefs: SharedPreferences): Boolean {
        val writer = prefs.edit()
        for (option in Option.entries) {
            if (option != Option.HIDE_TRENDS) writer.putBoolean(option.key, option in options)
        }
        // Keep the old preference usable on downgrade. The explicit mode takes priority.
        writer.putBoolean(Option.HIDE_TRENDS.key, search != SearchDestination.EXPLORE)
        writer.putString(SEARCH_MODE, search.name)
        writer.putString(DRAWER_HIDDEN, drawer.hidden.joinToString(",") { it.name })
        writer.putString(PROFILE_ITEMS, drawer.pinned.joinToString(",") { it.name })
        return writer.commit()
    }

    companion object {
        private const val SEARCH_MODE = "search_mode"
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
            )
        }
    }
}
