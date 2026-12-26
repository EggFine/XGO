package com.eggfine.xgo

import android.annotation.SuppressLint
import android.content.SharedPreferences

/** Local snapshots carry only customization. Session diagnostics and timing always stay on this device. */
internal enum class ProfilePart(val title: Label) {
    LAYOUT(Label.FEED), RECOMMENDED(Label.FOR_YOU), FOLLOWING(Label.FOLLOWING), READING(Label.READING),
    ACTIONS(Label.ACTIONS),
    BAR(Label.BAR), DRAWER(Label.DRAWER), SEARCH(Label.SEARCH), ME(Label.ME), MEDIA(Label.MEDIA);

    fun apply(to: ModuleSettings, from: ModuleSettings): ModuleSettings {
        fun flags(scope: Set<Option>) = (to.options - scope) + from.options.intersect(scope)
        return when (this) {
            LAYOUT -> to.copy(feed = from.feed)
            RECOMMENDED -> to.copy(filters = to.filters.copy(forYou = from.filters.forYou))
            FOLLOWING -> to.copy(filters = to.filters.copy(following = from.filters.following))
            READING -> to.copy(controls = to.controls.copy(reading = from.controls.reading))
            ACTIONS -> to.copy(controls = from.controls.copy(reading = to.controls.reading))
            BAR -> to.copy(bar = from.bar, options = flags(Navigation.hideOptions.values.toSet() + Option.CENTER_POST))
            DRAWER -> to.copy(drawer = to.drawer.copy(hidden = from.drawer.hidden))
            SEARCH -> to.copy(search = from.search, options = flags(setOf(Option.TOP_SEARCH)))
            ME -> to.copy(drawer = to.drawer.copy(pinned = from.drawer.pinned), options = flags(setOf(Option.SHOW_ME)))
            MEDIA -> to.copy(downloads = from.downloads)
        }
    }
}

internal fun ModuleSettings.loadParts(from: ModuleSettings, parts: Collection<ProfilePart> = ProfilePart.entries) =
    parts.fold(this) { current, part -> part.apply(current, from) }

internal fun ModuleSettings.differences(from: ModuleSettings) = ProfilePart.entries.filter { it.apply(this, from) != this }

internal data class ProfileChange(val before: ModuleSettings, val after: ModuleSettings) {
    // A later edit must never be overwritten by a stale Undo action.
    fun undo(current: ModuleSettings) = if (current == after) before else null
}

internal enum class Starter(val title: Label, val summary: Label) {
    READING(Label.FOCUS_READING, Label.FOCUS_GUIDE),
    ALBUM(Label.GALLERY, Label.GALLERY_GUIDE),
    SWIPE(Label.QUIET_SWIPE, Label.SWIPE_GUIDE);

    fun make(base: ModuleSettings) = with(base) {
        when (this@Starter) {
            READING -> copy(feed = FeedStyle.READER, filters = filters.copy(forYou = filters.forYou.use(Preset.ORIGINALS)),
                bar = bar.copy(badges = BadgeMode.DOT))
            ALBUM -> copy(feed = FeedStyle.GRID,
                filters = filters.copy(forYou = filters.forYou.use(Preset.CLEAN).copy(keep = Keep.PHOTOS)))
            SWIPE -> copy(feed = FeedStyle.PAGES, controls = controls.copy(hideCounts = true, hideReply = true))
        }
    }
}

internal data class SavedProfile(
    val id: Int, val name: String, val settings: ModuleSettings, val includesLists: Boolean = true,
) {
    // Omitting private lists from a shared profile is different from explicitly clearing them.
    fun resolve(current: ModuleSettings): ModuleSettings {
        if (includesLists) return settings
        return settings.copy(filters = FeedFilters(
            settings.filters.forYou.copy(words = current.filters.forYou.words),
            settings.filters.following.copy(words = current.filters.following.words),
        ))
    }
}

internal fun ModuleSettings.withoutLists() = copy(filters = FeedFilters(
    filters.forYou.copy(words = emptyMap()), filters.following.copy(words = emptyMap()),
))

internal fun validProfileName(name: String) = name.isNotBlank() && name.length <= ProfileStore.NAME_LIMIT &&
    name.none { it.isISOControl() || it in '\u202a'..'\u202e' || it in '\u2066'..'\u2069' }

internal fun planImport(existing: List<SavedProfile>, chosen: List<SavedProfile>): List<SavedProfile> {
    val slots = (0 until ProfileStore.LIMIT).filter { id -> existing.none { it.id == id } }
    require(chosen.size <= slots.size)
    val names = existing.map { it.name }.toMutableList()
    return chosen.mapIndexed { index, item ->
        require(validProfileName(item.name))
        val base = item.name.trim()
        var name = base
        var suffix = 2
        while (names.any { it.equals(name, true) }) {
            val tail = " (${suffix++})"
            val prefix = base.take(ProfileStore.NAME_LIMIT - tail.length).dropLastWhile { it.isHighSurrogate() }
            name = prefix.trimEnd() + tail
        }
        names.add(name)
        item.copy(id = slots[index], name = name)
    }
}

/** A bounded bank of private preferences. Names never become paths or remote preference keys. */
internal class ProfileStore(private val slot: (Int) -> SharedPreferences) {
    fun load(): List<SavedProfile> = (0 until LIMIT).mapNotNull { id ->
        val prefs = slot(id)
        val name = prefs.getString(TITLE, null)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
        SavedProfile(id, name, ModuleSettings().loadParts(ModuleSettings.read(prefs)), prefs.getBoolean(LISTS, true))
    }

    @SuppressLint("UseKtx")
    fun save(id: Int, name: String, current: ModuleSettings, includeLists: Boolean = true): Boolean = synchronized(lock) {
        val title = name.trim()
        if (id !in 0 until LIMIT || !validProfileName(title)) return false
        if (load().any { it.id != id && it.name.equals(title, ignoreCase = true) }) return false
        val editor = slot(id).edit().clear()
        ModuleSettings().loadParts(if (includeLists) current else current.withoutLists()).stage(editor)
        editor.putString(TITLE, title).putBoolean(LISTS, includeLists).commit()
    }

    fun addCopies(selected: List<SavedProfile>): Boolean = synchronized(lock) {
        val existing = load()
        if (selected.isEmpty() || existing.size + selected.size > LIMIT) return false
        val plan = planImport(existing, selected)
        val attempted = mutableListOf<Int>()
        var complete = false
        try {
            for (item in plan) {
                attempted.add(item.id)
                if (!save(item.id, item.name, item.settings, item.includesLists)) return false
            }
            complete = true
            true
        } finally {
            if (!complete) attempted.forEach { remove(it) }
        }
    }

    @SuppressLint("UseKtx")
    fun remove(id: Int) = synchronized(lock) { id in 0 until LIMIT && slot(id).edit().clear().commit() }

    companion object {
        const val LIMIT = 12
        const val NAME_LIMIT = 32
        private const val TITLE = "profile_name"
        private const val LISTS = "profile_has_lists"
        private val lock = Any()
    }
}
