package com.eggfine.xgo

import com.eggfine.xgo.feed.Action

internal enum class Section(val title: Label) {
    HUB(Label.FEATURES),
    BAR(Label.BAR),
    DRAWER(Label.DRAWER),
    SEARCH(Label.SEARCH),
    ME(Label.ME),
    CHANGES(Label.CHANGES),
    FEED(Label.FEED),
    FILTERS(Label.FILTERS),
    ACTIONS(Label.ACTIONS),
    MEDIA(Label.MEDIA),
    DIAGNOSTICS(Label.DIAGNOSTICS),
    PROFILES(Label.PROFILES),
    READING(Label.READING);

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
    val lane: Lane? = null,
    val value: String? = null,
    val aliases: String = "",
    val linkOnly: Boolean = false,
    val valueLabel: Label? = null,
) {
    fun label(language: String) = title.text(language)
    fun matches(query: String): Boolean = query.trim().split(' ').all { word ->
        val hints = when {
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
            Section.FILTERS -> "过滤 净化 filter"
            Section.MEDIA -> "下载 download save"
            Section.ACTIONS -> "自定义 排序 DIY 互动栏"
            Section.READING -> "字号 字体 排版 阅读 左手 行间距 typography font reading"
            Section.DIAGNOSTICS -> "兼容性 适配 诊断 diagnostics"
            else -> ""
        }
        "${page.title.zh}${title.zh} ${title.zh}${page.title.zh} ${page.title.searchTerms} ${title.searchTerms} $scope $aliases $hints ${lane?.title?.searchTerms.orEmpty()}".contains(word, ignoreCase = true)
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

        add(Setting(Section.PROFILES, "profiles", Label.PROFILES, false, false, { config },
            aliases = "存档 方案 切换 保存 配置 备份 迁移 profile backup " +
                Label.IMPORT.searchTerms + " " + Label.EXPORT.searchTerms + " " + Starter.entries.joinToString(" ") { it.title.searchTerms },
            linkOnly = true))
        add(Setting(Section.FILTERS, "trial", Label.TEST_RULES, false, false, { config },
            aliases = "试算 测试 为什么 隐藏 原因 preview", linkOnly = true))
        add(Setting(Section.BAR, "tab_order", Label.TAB_ORDER, bar.order.isNotEmpty(), bar.order.isNotEmpty(),
            { config.copy(bar = bar.copy(order = emptyList())) }, aliases = "底栏顺序 排序 重排 reorder",
            valueLabel = if (bar.order.isEmpty()) Label.BADGE_DEFAULT else Label.CUSTOM))
        add(Setting(Section.BAR, "badges", Label.BADGES, bar.badges != BadgeMode.NATIVE, bar.badges != BadgeMode.NATIVE,
            { config.copy(bar = bar.copy(badges = BadgeMode.NATIVE)) }, aliases = "小红点 通知角标 圆点 unread dots",
            valueLabel = bar.badges.title))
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
        for (lane in Lane.entries) {
            val rule = filters[lane]
            fun apply(next: FeedRule) = config.copy(filters = filters.set(lane, next))
            fun ruleRow(id: String, title: Label, checked: Boolean, value: String? = null, alias: String = "",
                        change: (Boolean) -> FeedRule) {
                add(Setting(Section.FILTERS, "${lane.name}_$id", title, checked, checked,
                    { apply(change(it)) }, lane = lane, value = value, aliases = alias))
            }
            ruleRow("pause", Label.PAUSE, rule.paused) { rule.copy(paused = it) }
            for (item in Hide.entries) {
                ruleRow(item.name, item.title, item in rule.hidden,
                    alias = if (item == Hide.PROMOTED) "去广告 过滤广告 ads promoted" else "") { rule.set(item, it) }
            }
            ruleRow("format", Label.KEEP_FORMAT, rule.keep != Keep.ALL, rule.keep.title.name,
                Keep.entries.joinToString(" ") { it.title.searchTerms }) { rule.copy(keep = Keep.ALL) }
            for (key in Words.entries) {
                val size = rule.words[key].orEmpty().size
                ruleRow(key.name, key.title, size > 0, size.toString()) { rule.edit(key, "") }
            }
        }
        fun flag(page: Section, id: String, title: Label, checked: Boolean, default: Boolean = false,
                 change: (Boolean) -> ModuleSettings) {
            add(Setting(page, id, title, checked, checked != default, change))
        }
        val buttons = mapOf(Action.LIKE to Label.POST_LIKE, Action.REPLY to Label.POST_COMMENTS,
            Action.REPOST to Label.POST_REPOST, Action.BOOKMARK to Label.POST_SAVE, Action.SHARE to Label.POST_SHARE)
        for (action in controls.order) {
            flag(Section.ACTIONS, action.name, buttons.getValue(action), action !in controls.hidden,
                action !in ReaderControls.initiallyHidden) { config.copy(controls = controls.show(action, it)) }
        }
        flag(Section.ACTIONS, "counts", Label.COUNTS, !controls.hideCounts, true) { config.copy(controls = controls.copy(hideCounts = !it)) }
        flag(Section.ACTIONS, "reply", Label.REPLY_BOX, !controls.hideReply, true) { config.copy(controls = controls.copy(hideReply = !it)) }
        flag(Section.ACTIONS, "avatar", Label.AVATAR, !controls.hideAvatar, true) { config.copy(controls = controls.copy(hideAvatar = !it)) }
        flag(Section.ACTIONS, "order", Label.REORDER, controls.order != ReaderControls.defaults) {
            config.copy(controls = controls.copy(order = ReaderControls.defaults))
        }
        val reading = controls.reading
        fun read(next: Reading) = config.copy(controls = controls.copy(reading = next))
        val size = reading.scale != TextScale.NORMAL
        val spaced = reading.spacing != LineSpace.NORMAL
        add(Setting(Section.READING, "text_size", Label.TEXT_SIZE, size, size,
            { read(reading.copy(scale = TextScale.NORMAL)) }, valueLabel = reading.scale.title))
        add(Setting(Section.READING, "line_space", Label.LINE_SPACE, spaced, spaced,
            { read(reading.copy(spacing = LineSpace.NORMAL)) }, valueLabel = reading.spacing.title))
        flag(Section.READING, "left_hand", Label.LEFT_HAND, reading.left) { read(reading.copy(left = it)) }
        flag(Section.MEDIA, "photos", Label.SAVE_PHOTO, downloads.photos) { config.copy(downloads = downloads.copy(photos = it)) }
        flag(Section.MEDIA, "videos", Label.SAVE_MOVIE, downloads.videos) { config.copy(downloads = downloads.copy(videos = it)) }
        flag(Section.MEDIA, "batch", Label.SAVE_ALL, downloads.batch) { config.copy(downloads = downloads.copy(batch = it)) }
        flag(Section.MEDIA, "original", Label.ORIGINAL_IMAGE, downloads.original) { config.copy(downloads = downloads.copy(original = it)) }
        flag(Section.DIAGNOSTICS, "session", Label.SESSION, diagnostics) { config.copy(diagnostics = it) }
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

internal fun ModuleSettings.resetPage(section: Section, lane: Lane? = null): ModuleSettings = when (section) {
    Section.BAR -> copy(options = options - Navigation.hideOptions.values.toSet() - Option.CENTER_POST, bar = BarStyle())
    Section.DRAWER -> copy(drawer = drawer.copy(hidden = emptySet()))
    Section.SEARCH -> toggle(Option.TOP_SEARCH, false).copy(search = SearchDestination.EXPLORE)
    Section.ME -> toggle(Option.SHOW_ME, false).copy(drawer = drawer.copy(pinned = emptySet()))
    Section.FEED -> copy(feed = FeedStyle.ORIGINAL)
    Section.FILTERS -> copy(filters = if (lane == null) FeedFilters() else filters.set(lane, FeedRule()))
    Section.MEDIA -> copy(downloads = DownloadOptions())
    Section.ACTIONS -> copy(controls = ReaderControls(reading = controls.reading))
    Section.READING -> copy(controls = controls.copy(reading = Reading()))
    Section.DIAGNOSTICS -> copy(diagnostics = false)
    Section.CHANGES -> ModuleSettings(options = options.intersect(setOf(Option.TIMING)))
    Section.HUB, Section.PROFILES -> this
}
