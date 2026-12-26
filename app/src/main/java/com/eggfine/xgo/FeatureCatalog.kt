package com.eggfine.xgo

internal enum class Section(val title: Label) {
    HUB(Label.FEATURES),
    BAR(Label.BAR),
    DRAWER(Label.DRAWER),
    SEARCH(Label.SEARCH),
    ME(Label.ME),
    CHANGES(Label.CHANGES),
    FEED(Label.FEED);

    fun label(language: String) = title.text(language)
}

internal data class Setting(
    val page: Section,
    val id: String,
    val title: Label,
    val checked: Boolean,
    val changed: Boolean,
    val update: (Boolean) -> ModuleSettings,
    val drawerItem: DrawerItem? = null,
    val destination: SearchDestination? = null,
    val feed: FeedStyle? = null,
) {
    fun label(language: String) = title.text(language)
    fun matches(query: String): Boolean = query.trim().split(' ').all { word ->
        val aliases = when {
            feed == FeedStyle.GRID -> "小红书 双排 双栏 图文 rednote xiaohongshu grid"
            feed == FeedStyle.READER -> "知乎 单列 zhihu reader"
            feed == FeedStyle.PAGES -> "抖音 tiktok 短视频 一屏一帖 上下滑动 刷帖 翻页 swipe pager"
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
            Section.FEED -> "首页 时间线 推荐 关注 布局 timeline layout"
            else -> ""
        }
        "${page.title.zh}${title.zh} ${title.zh}${page.title.zh} ${page.title.searchTerms} ${title.searchTerms} $scope $aliases".contains(word, ignoreCase = true)
    }
}

/** Used for category counts, the search index, and the actual setting controls. */
internal fun ModuleSettings.catalog(): List<Setting> {
    val config = this
    return buildList {
        fun entry(page: Section, option: Option, title: Label, inverted: Boolean = false) {
            val set = option in config.options
            add(Setting(page, option.key, title, set xor inverted, set, { show -> config.toggle(option, show xor inverted) }))
        }

        entry(Section.BAR, Option.CENTER_POST, Label.CENTER)
        for ((id, option) in Navigation.hideOptions) {
            entry(Section.BAR, option, requireNotNull(Navigation.tabLabel(id)), inverted = true)
        }
        entry(Section.SEARCH, Option.TOP_SEARCH, Label.TOP_SEARCH)
        for (mode in SearchDestination.entries) {
            val title = when (mode) {
                SearchDestination.EXPLORE -> Label.EXPLORE
                SearchDestination.HISTORY -> Label.RECENT
                SearchDestination.DIRECT -> Label.DIRECT
            }
            val selected = config.search == mode
            add(Setting(Section.SEARCH, mode.name, title, selected, selected && mode != SearchDestination.EXPLORE,
                { config.copy(search = if (it) mode else SearchDestination.EXPLORE) }, destination = mode))
        }
        entry(Section.ME, Option.SHOW_ME, Label.SHOW_ME)
        for (style in FeedStyle.entries) {
            val selected = config.feed == style
            add(Setting(Section.FEED, "feed_${style.name}", style.title, selected,
                selected && style != FeedStyle.ORIGINAL,
                { config.copy(feed = if (it) style else FeedStyle.ORIGINAL) }, feed = style))
        }
        for (item in DrawerItem.entries) {
            for (section in listOf(Section.DRAWER, Section.ME)) {
                val me = section == Section.ME
                val checked = config.drawer.visible(item, me)
                add(Setting(
                    section, "${section.name}_${item.name}", item.title,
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
    Section.FEED -> copy(feed = FeedStyle.ORIGINAL)
    Section.CHANGES -> ModuleSettings(options = options.intersect(setOf(Option.TIMING)))
    Section.HUB -> this
}
