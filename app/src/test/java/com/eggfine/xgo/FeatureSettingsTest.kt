package com.eggfine.xgo

import com.eggfine.xgo.hook.DrawerTypes
import org.junit.Assert.*
import org.junit.Test

class FeatureSettingsTest {
    @Test fun filtersOnlyKnownRequestedRowsAndPreservesTheOriginalList() {
        val base = "com.x.main.api.landing."
        val source = listOf("l", "j0", "i0", "q", "r", "o", "d0", "l0", "t", "a0", "k0", "b0", "new")
        val hidden = setOf(DrawerItem.PREMIUM, DrawerItem.HISTORY, DrawerItem.GROK_BOT)
        val visible = DrawerTypes.filtered(source, hidden) { base + it }
        assertEquals(source - setOf("i0", "o", "a0"), visible)
        assertEquals(13, source.size)
        assertEquals(3, DrawerTypes.shortcuts(source, hidden) { base + it }.size)
        assertNull(DrawerTypes.identify("other.package.j0"))
        assertEquals(DrawerItem.GROK_BOT, DrawerTypes.identify(base + "v"))
    }

    @Test fun importingHiddenItemsIsAdditiveAndIndependent() {
        val before = DrawerPreferences(setOf(DrawerItem.LISTS), setOf(DrawerItem.CALLS))
        val copied = before.importHidden()
        assertEquals(setOf(DrawerItem.LISTS, DrawerItem.CALLS), copied.pinned)
        assertEquals(before.hidden, copied.hidden)
        val restored = copied.toggle(DrawerItem.LISTS, me = false, show = true)
        assertTrue(restored.hidden.isEmpty())
        assertEquals(copied.pinned, restored.pinned)
        val config = ModuleSettings().withShortcuts(copied.pinned)
        assertTrue(config.navigation.showMe)
        assertEquals(copied.pinned, config.toggle(Option.SHOW_ME, false).drawer.pinned)
    }

    @Test fun unavailableItemsAreNotSynthesized() {
        val available = listOf("q", "k0", "q")
        val wanted = setOf(DrawerItem.PREMIUM, DrawerItem.CALLS, DrawerItem.THEME)
        assertEquals(listOf(DrawerItem.CALLS, DrawerItem.THEME),
            DrawerTypes.shortcuts(available, wanted) { "com.x.main.api.landing.$it" })
        assertEquals(setOf(DrawerItem.LISTS), DrawerItem.decode("LISTS,UNKNOWN,LISTS"))
    }

    @Test fun threeSearchModesAreExclusiveAndIndependentOfPosition() {
        for (mode in SearchDestination.entries) {
            val option = ModuleSettings().catalog().single { it.destination == mode }
            val changed = option.update(true)
            for (top in listOf(true, false)) {
                val config = changed.toggle(Option.TOP_SEARCH, top)
                assertEquals(mode, config.navigation.searchDestination)
                assertEquals(1, config.catalog().count { it.destination != null && it.checked })
            }
        }
        assertEquals(SearchDestination.HISTORY, SearchDestination.restore(null, true, false))
        assertEquals(SearchDestination.DIRECT, SearchDestination.restore(null, true, true))
        assertEquals(SearchDestination.EXPLORE, SearchDestination.restore(null, false, true))
        assertEquals(SearchDestination.DIRECT, SearchDestination.restore("DIRECT", false, false))
    }

    @Test fun catalogNavigationAndResetPreserveOtherSections() {
        val start = ModuleSettings(options = setOf(Option.TIMING, Option.HIDE_GROK), search = SearchDestination.HISTORY)
        assertEquals(2, start.catalog().count { it.changed })
        assertEquals(setOf(Section.SEARCH, Section.DRAWER, Section.ME),
            start.catalog().filter { it.matches("历史") }.map { it.page }.toSet())
        assertEquals(Section.SEARCH, start.catalog().single { it.matches("热搜") }.page)
        val drawer = start.catalog().single { it.page == Section.DRAWER && it.drawerItem == DrawerItem.HISTORY }
        val hidden = drawer.update(false)
        assertTrue(DrawerItem.HISTORY in hidden.drawer.hidden)
        assertEquals(start, hidden.resetPage(Section.DRAWER))
        assertEquals(ModuleSettings(setOf(Option.TIMING)), hidden.resetPage(Section.CHANGES))
        assertEquals(start.catalog().size, start.catalog().distinctBy { it.id }.size)
    }
}
