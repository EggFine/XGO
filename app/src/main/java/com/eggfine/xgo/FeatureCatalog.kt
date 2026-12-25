package com.eggfine.xgo

internal enum class Section(val zh: String, val en: String) {
    HUB("功能", "Features"),
    BAR("底栏", "Bottom bar"),
    DRAWER("侧栏", "Sidebar"),
    SEARCH("搜索", "Search"),
    ME("我", "Me"),
    CHANGES("已修改", "Changes");

    fun label(chinese: Boolean) = if (chinese) zh else en
}

internal data class Setting(
    val page: Section,
    val id: String,
    val zh: String,
    val en: String,
    val checked: Boolean,
    val changed: Boolean,
    val update: (Boolean) -> ModuleSettings,
    val drawerItem: DrawerItem? = null,
    val destination: SearchDestination? = null,
) {
    fun label(chinese: Boolean) = if (chinese) zh else en
    fun matches(query: String): Boolean = query.trim().split(' ').all { word ->
        val aliases = when {
            destination == SearchDestination.EXPLORE -> "热门 热搜 趋势 trends"
            destination == SearchDestination.HISTORY -> "最近 搜索记录 recent"
            destination == SearchDestination.DIRECT -> "直搜 直接搜 全关"
            drawerItem == DrawerItem.HISTORY -> "书签 收藏 bookmarks"
            drawerItem == DrawerItem.THEME -> "外观 主题 深色 浅色"
            drawerItem == DrawerItem.PROFILE || id == Option.SHOW_ME.key -> "个人信息 个人中心 主页 账号"
            else -> ""
        }
        val scope = when (page) {
            Section.BAR -> "导航 底部 净化 隐藏"
            Section.DRAWER -> "抽屉 菜单 净化 隐藏"
            Section.ME -> "个人主页 菜单 快捷入口"
            else -> ""
        }
        "${page.zh}$zh $zh${page.zh} ${page.en} $en $scope $aliases".contains(word, ignoreCase = true)
    }
}

/** Used for category counts, the search index, and the actual setting controls. */
internal fun ModuleSettings.catalog(): List<Setting> {
    val config = this
    return buildList {
        fun entry(page: Section, option: Option, zh: String, en: String, inverted: Boolean = false) {
            val set = option in config.options
            add(Setting(page, option.key, zh, en, set xor inverted, set, { show -> config.toggle(option, show xor inverted) }))
        }

        entry(Section.BAR, Option.CENTER_POST, "发帖按钮居中", "Center the post button")
        for ((id, option) in Navigation.hideOptions) {
            val (zh, en) = when (id) {
                "HOME" -> "首页" to "Home"
                "EXPLORE" -> "搜索" to "Search"
                "GROK" -> "Grok" to "Grok"
                "NOTIFICATIONS" -> "通知" to "Notifications"
                "DM" -> "私信" to "Messages"
                "COMMUNITIES" -> "社群" to "Communities"
                "SPACES" -> "空间" to "Spaces"
                else -> id to id
            }
            entry(Section.BAR, option, zh, en, inverted = true)
        }
        entry(Section.SEARCH, Option.TOP_SEARCH, "顶部搜索框", "Search at the top")
        for (mode in SearchDestination.entries) {
            val (zh, en) = when (mode) {
                SearchDestination.EXPLORE -> "热点" to "Explore"
                SearchDestination.HISTORY -> "历史记录" to "Search history"
                SearchDestination.DIRECT -> "直接搜索" to "Direct search"
            }
            val selected = config.search == mode
            add(Setting(Section.SEARCH, mode.name, zh, en, selected, selected && mode != SearchDestination.EXPLORE,
                { config.copy(search = if (it) mode else SearchDestination.EXPLORE) }, destination = mode))
        }
        entry(Section.ME, Option.SHOW_ME, "在底栏显示「我」", "Show Me in the bottom bar")
        for (item in DrawerItem.entries) {
            for (section in listOf(Section.DRAWER, Section.ME)) {
                val me = section == Section.ME
                val checked = config.drawer.visible(item, me)
                add(Setting(
                    section, "${section.name}_${item.name}", item.zh, item.en,
                    checked, if (me) checked else !checked,
                    { on ->
                        val next = config.drawer.toggle(item, me, on)
                        if (me && on) config.withShortcuts(next.pinned) else config.copy(drawer = next)
                    },
                    drawerItem = item,
                ))
            }
        }
    }
}

internal fun ModuleSettings.resetPage(section: Section): ModuleSettings = when (section) {
    Section.BAR -> copy(options = options - Navigation.hideOptions.values.toSet() - Option.CENTER_POST)
    Section.DRAWER -> copy(drawer = drawer.copy(hidden = emptySet()))
    Section.SEARCH -> toggle(Option.TOP_SEARCH, false).copy(search = SearchDestination.EXPLORE)
    Section.ME -> toggle(Option.SHOW_ME, false).copy(drawer = drawer.copy(pinned = emptySet()))
    Section.CHANGES -> ModuleSettings(options = options.intersect(setOf(Option.TIMING)))
    Section.HUB -> this
}
