package com.eggfine.xgo

/** An exact change list, derived from the two snapshots without displaying any list entries. */
internal class ProfileDiff(
    private val before: ModuleSettings,
    private val after: ModuleSettings,
    private val lang: String,
    private val on: String,
    private val off: String,
) {
    private val old = before.catalog().associateBy { it.id }
    private val next = after.catalog()
    private fun flag(name: String, checked: Boolean) = name + "  " + if (checked) on else off

    fun describe(part: ProfilePart): String = buildList {
        fun changes(section: Section) {
            for (row in next) {
                if (row.page != section || row.linkOnly || row.id in listOf("tab_order", "badges", "order")) continue
                val prior = old.getValue(row.id)
                if (prior.checked != row.checked) {
                    if (row.destination == null) add(flag(row.label(lang), row.checked))
                    else if (row.checked) add(row.label(lang))
                }
            }
        }
        when (part) {
            ProfilePart.LAYOUT -> add(after.feed.title.text(lang))
            ProfilePart.READING -> {
                val a = before.controls.reading
                val b = after.controls.reading
                if (a.scale != b.scale) add(Label.TEXT_SIZE.text(lang) + "  " + b.scale.title.text(lang))
                if (a.spacing != b.spacing) add(Label.LINE_SPACE.text(lang) + "  " + b.spacing.title.text(lang))
                if (a.left != b.left) add(flag(Label.LEFT_HAND.text(lang), b.left))
            }
            ProfilePart.RECOMMENDED, ProfilePart.FOLLOWING -> {
                val lane = if (part == ProfilePart.RECOMMENDED) Lane.FOR_YOU else Lane.FOLLOWING
                val a = before.filters[lane]
                val b = after.filters[lane]
                if (a.paused != b.paused) add(flag(Label.PAUSE.text(lang), b.paused))
                for (hide in Hide.entries) {
                    if ((hide in a.hidden) != (hide in b.hidden)) add(flag(hide.title.text(lang), hide in b.hidden))
                }
                if (a.keep != b.keep) add(b.keep.title.text(lang))
                if (a.words != b.words) {
                    add(Label.REPLACES_LISTS.text(lang))
                    for (key in Words.entries) {
                        if (a.words[key] != b.words[key]) add(key.title.text(lang) + "  " + b.words[key].orEmpty().size)
                    }
                }
            }
            ProfilePart.BAR -> {
                changes(Section.BAR)
                if (before.bar.order != after.bar.order) {
                    val order = after.bar.order.mapNotNull { Navigation.tabLabel(it)?.text(lang) }
                    add(if (order.isEmpty()) Label.TAB_ORDER.text(lang) + "  " + Label.BADGE_DEFAULT.text(lang)
                        else order.joinToString(" / "))
                }
                if (before.bar.badges != after.bar.badges) add(Label.BADGES.text(lang) + "  " + after.bar.badges.title.text(lang))
            }
            ProfilePart.ACTIONS -> {
                changes(Section.ACTIONS)
                if (before.controls.order != after.controls.order) {
                    add(after.controls.order.joinToString(" / ") { action -> old.getValue(action.name).label(lang) })
                }
            }
            ProfilePart.MEDIA -> changes(Section.MEDIA)
            ProfilePart.DRAWER -> changes(Section.DRAWER)
            ProfilePart.ME -> changes(Section.ME)
            ProfilePart.SEARCH -> changes(Section.SEARCH)
        }
    }.joinToString("\n")
}
