package com.eggfine.xgo

import android.annotation.SuppressLint
import android.content.SharedPreferences

/** Local snapshots carry only customization. Session diagnostics and timing always stay on this device. */
internal enum class ProfilePart(val title: Label) {
    LAYOUT(Label.FEED), RECOMMENDED(Label.FOR_YOU), FOLLOWING(Label.FOLLOWING), ACTIONS(Label.ACTIONS),
    BAR(Label.BAR), DRAWER(Label.DRAWER), SEARCH(Label.SEARCH), ME(Label.ME), MEDIA(Label.MEDIA);

    fun apply(to: ModuleSettings, from: ModuleSettings): ModuleSettings {
        fun flags(scope: Set<Option>) = (to.options - scope) + from.options.intersect(scope)
        return when (this) {
            LAYOUT -> to.copy(feed = from.feed)
            RECOMMENDED -> to.copy(filters = to.filters.copy(forYou = from.filters.forYou))
            FOLLOWING -> to.copy(filters = to.filters.copy(following = from.filters.following))
            ACTIONS -> to.copy(controls = from.controls)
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

internal data class SavedProfile(val id: Int, val name: String, val settings: ModuleSettings)

/** A bounded bank of private preferences. Names never become paths or remote preference keys. */
internal class ProfileStore(private val slot: (Int) -> SharedPreferences) {
    fun load(): List<SavedProfile> = (0 until LIMIT).mapNotNull { id ->
        val prefs = slot(id)
        val name = prefs.getString(TITLE, null)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
        SavedProfile(id, name, ModuleSettings().loadParts(ModuleSettings.read(prefs)))
    }

    @SuppressLint("UseKtx")
    fun save(id: Int, name: String, current: ModuleSettings): Boolean {
        val title = name.trim()
        if (id !in 0 until LIMIT || title.isEmpty() || title.length > NAME_LIMIT || title.any(Char::isISOControl)) return false
        if (load().any { it.id != id && it.name.equals(title, ignoreCase = true) }) return false
        val editor = slot(id).edit().clear()
        ModuleSettings().loadParts(current).stage(editor)
        return editor.putString(TITLE, title).commit()
    }

    @SuppressLint("UseKtx")
    fun remove(id: Int) = id in 0 until LIMIT && slot(id).edit().clear().commit()

    companion object {
        const val LIMIT = 12
        const val NAME_LIMIT = 32
        private const val TITLE = "profile_name"
    }
}
