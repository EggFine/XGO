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
