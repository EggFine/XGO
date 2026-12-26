package com.eggfine.xgo

import android.content.SharedPreferences
import org.junit.Assert.*
import org.junit.Test
import java.lang.reflect.Proxy

class SettingsStorageTest {
    private val values = mutableMapOf<String, Any>()
    private val pending = mutableMapOf<String, Any>()
    private var writes = 0

    private inline fun <reified T : Any> proxy(noinline call: (Any, String, Array<out Any?>) -> Any?): T {
        val type = T::class.java
        return requireNotNull(type.cast(Proxy.newProxyInstance(type.classLoader, arrayOf(type)) { instance, method, args ->
            call(instance, method.name, args.orEmpty())
        }))
    }

    private val editor = proxy<SharedPreferences.Editor> { instance, method, args ->
        when (method) {
            "putBoolean", "putString" -> {
                pending[args[0] as String] = requireNotNull(args[1])
                instance
            }
            "commit" -> {
                writes++
                values.putAll(pending)
                pending.clear()
                true
            }
            else -> error(method)
        }
    }

    private val preferences = proxy<SharedPreferences> { _, method, args ->
        when (method) {
            "getString", "getBoolean" -> values[args[0] as String] ?: args[1]
            "edit" -> editor
            else -> error(method)
        }
    }

    @Test fun customizationsUpgradeAndResetIndependently() {
        values["home_feed_style"] = FeedStyle.PAGES.name
        values[Option.CENTER_POST.key] = true
        val old = ModuleSettings.read(preferences)
        assertTrue(Option.CENTER_POST in old.options)
        assertFalse(old.filters.active || old.downloads.enabled || old.diagnostics)
        val updated = old.copy(
            filters = FeedFilters(FeedRule().use(Preset.ORIGINALS).edit(Words.TEXT, "Hello"),
                FeedRule(keep = Keep.PHOTOS, paused = true).edit(Words.EXEMPT, "@Guest")),
            downloads = DownloadOptions(true, true, true, true),
            controls = ReaderControls(hideCounts = true).move(com.eggfine.xgo.feed.Action.SHARE, -1),
            diagnostics = true,
        )
        assertTrue(updated.writeTo(preferences))
        assertEquals(1, writes)
        assertEquals(updated, ModuleSettings.read(preferences))
        assertEquals(updated.copy(filters = FeedFilters()), updated.resetPage(Section.FILTERS))
        val one = updated.resetPage(Section.FILTERS, Lane.FOLLOWING)
        assertEquals(updated.filters.forYou, one.filters.forYou)
        assertEquals(FeedRule(), one.filters.following)
        assertEquals(updated.copy(downloads = DownloadOptions()), updated.resetPage(Section.MEDIA))
        assertEquals(updated.copy(controls = ReaderControls()), updated.resetPage(Section.ACTIONS))
        assertEquals(updated.copy(diagnostics = false), updated.resetPage(Section.DIAGNOSTICS))
        assertEquals(ModuleSettings(), updated.resetPage(Section.CHANGES))
    }

    @Test fun batchUpdatePersistsBothMenusInOneCommit() {
        val before = ModuleSettings(
            options = setOf(Option.SHOW_ME, Option.CENTER_POST, Option.TIMING),
            drawer = DrawerPreferences(setOf(DrawerItem.PREMIUM, DrawerItem.LISTS), setOf(DrawerItem.LISTS)),
            search = SearchDestination.HISTORY,
            feed = FeedStyle.PAGES,
        )
        assertTrue(before.writeTo(preferences))
        assertEquals(1, writes)
        assertEquals(before, ModuleSettings.read(preferences))
        for (mode in SearchDestination.entries) {
            val next = before.copy(search = mode)
            next.writeTo(preferences)
            assertEquals(next, ModuleSettings.read(preferences))
        }
        val reset = before.resetPage(Section.CHANGES)
        reset.writeTo(preferences)
        assertEquals(ModuleSettings(setOf(Option.TIMING)), ModuleSettings.read(preferences))
    }

    @Test fun legacyAndUnknownFeedKeysPreserveTheNativeTimeline() {
        assertEquals(FeedStyle.ORIGINAL, ModuleSettings.read(preferences).feed)
        values["home_feed_style"] = "unknown-layout"
        assertEquals(FeedStyle.ORIGINAL, ModuleSettings.read(preferences).feed)
        for (style in FeedStyle.entries) {
            assertTrue(ModuleSettings(feed = style).writeTo(preferences))
            assertEquals(style, ModuleSettings.read(preferences).feed)
        }
    }

    @Test fun legacySearchIsResolvedOnceBeforeTheLocationChanges() {
        values[Option.HIDE_TRENDS.key] = true
        val legacy = ModuleSettings.read(preferences)
        assertEquals(SearchDestination.HISTORY, legacy.search)
        legacy.toggle(Option.TOP_SEARCH, true).writeTo(preferences)
        assertEquals(SearchDestination.HISTORY, ModuleSettings.read(preferences).search)
    }
}
