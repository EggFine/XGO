package com.eggfine.xgo

import android.content.SharedPreferences
import org.junit.Assert.*
import org.junit.Test
import java.lang.reflect.Proxy

class SettingsStorageTest {
    private val values = mutableMapOf<String, Any>()
    private val pending = mutableMapOf<String, Any>()
    private var writes = 0
    private var failCommit = false

    private inline fun <reified T : Any> proxy(noinline call: (Any, String, Array<out Any?>) -> Any?): T {
        val type = T::class.java
        return requireNotNull(type.cast(Proxy.newProxyInstance(type.classLoader, arrayOf(type)) { instance, method, args ->
            call(instance, method.name, args.orEmpty())
        }))
    }

    private val editor = proxy<SharedPreferences.Editor> { instance, method, args ->
        when (method) {
            "clear" -> {
                pending.clear()
                values.clear()
                instance
            }
            "putBoolean", "putString" -> {
                pending[args[0] as String] = requireNotNull(args[1])
                instance
            }
            "commit" -> {
                writes++
                values.putAll(pending)
                pending.clear()
                !failCommit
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
        assertEquals(BarStyle(), old.bar)
        val updated = old.copy(
            filters = FeedFilters(FeedRule().use(Preset.ORIGINALS).edit(Words.TEXT, "Hello"),
                FeedRule(keep = Keep.PHOTOS, paused = true).edit(Words.EXEMPT, "@Guest")),
            downloads = DownloadOptions(true, true, true, true),
            controls = ReaderControls(hideCounts = true).move(com.eggfine.xgo.feed.Action.SHARE, -1),
            diagnostics = true,
            bar = BarStyle.restore("DM,HOME", BadgeMode.DOT.name),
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

    @Test fun localProfilesAreIndependentAndDoNotCaptureDiagnostics() {
        val slots = List(ProfileStore.LIMIT) { SettingsStorageTest() }
        val profiles = ProfileStore { slots[it].preferences }
        val a = ModuleSettings(options = setOf(Option.HIDE_GROK, Option.TIMING), diagnostics = true,
            feed = FeedStyle.GRID, bar = BarStyle.restore("DM,HOME", "HIDDEN"),
            filters = FeedFilters(forYou = FeedRule().edit(Words.TEXT, "Offer")))
        assertTrue(profiles.load().isEmpty())
        assertTrue(profiles.save(0, " Work ", a))
        assertEquals(1, slots[0].writes)
        val stored = profiles.load().single()
        assertEquals("Work", stored.name)
        assertEquals(a.copy(options = setOf(Option.HIDE_GROK), diagnostics = false), stored.settings)
        assertFalse(profiles.save(1, "work", a))
        assertFalse(profiles.save(1, "", a))
        assertFalse(profiles.save(1, "a".repeat(33), a))
        assertFalse(profiles.save(ProfileStore.LIMIT, "a", a))
        assertTrue(profiles.save(2, "Other", ModuleSettings()))
        assertTrue(profiles.save(0, "Reading", a.copy(feed = FeedStyle.READER)))
        assertEquals(listOf("Reading", "Other"), profiles.load().map { it.name })
        assertTrue(profiles.remove(0))
        assertTrue(slots[0].values.isEmpty())
        assertEquals(ModuleSettings(), profiles.load().single().settings)
        assertTrue(values.isEmpty())
    }

    @Test fun importUsesEmptySlotsAndRollsBackFailedBatch() {
        val slots = List(ProfileStore.LIMIT) { SettingsStorageTest() }
        val profiles = ProfileStore { slots[it].preferences }
        val saved = SavedProfile(3, "Existing", ModuleSettings(feed = FeedStyle.READER))
        assertTrue(profiles.save(saved.id, saved.name, saved.settings))
        val sanitized = saved.copy(includesLists = false)
        slots[1].failCommit = true
        assertFalse(profiles.addCopies(listOf(saved, sanitized)))
        assertEquals(listOf(saved), profiles.load())
        slots[1].failCommit = false
        assertTrue(profiles.addCopies(listOf(saved, sanitized)))
        assertEquals(listOf("Existing (2)", "Existing (3)", "Existing"), profiles.load().map { it.name })
        assertFalse(profiles.load()[1].includesLists)
        assertFalse(profiles.addCopies(List(ProfileStore.LIMIT) { saved }))
        assertEquals(3, profiles.load().size)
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
