package com.eggfine.xgo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NavigationTest {
    private val all = listOf("HOME", "EXPLORE", "GROK", "NOTIFICATIONS", "DM", "COMMUNITIES", "SPACES")

    @Test fun eachSwitchOnlyChangesItsOwnDestination() {
        assertEquals(all, Navigation.hideOptions.keys.toList())
        for ((id, option) in Navigation.hideOptions) {
            assertEquals(all - id, Navigation.from(setOf(option)).slots(all))
        }
    }

    @Test fun everyCombinationKeepsTheHostOrderAndCentersPosting() {
        val options = Option.entries.filterNot { it == Option.TIMING }
        val input = listOf("HOME", "DM", "NOTIFICATIONS", "GROK", "EXPLORE", "COMMUNITIES", "SPACES")
        for (mask in 0 until (1 shl options.size)) {
            val flags = options.filterIndexed { index, _ -> mask and (1 shl index) != 0 }.toSet()
            val navigation = Navigation.from(flags)
            val slots = navigation.slots(input)
            val expected = input.filterNot { id ->
                Navigation.hideOptions[id] in flags || (id == "EXPLORE" && Option.TOP_SEARCH in flags)
            }
            val targets = slots.filterNot { it == Navigation.POST }
            assertEquals(if (Option.SHOW_ME in flags) expected + Navigation.ME else expected, targets)
            assertEquals(Option.CENTER_POST in flags, Navigation.POST in slots)
            assertEquals(slots.distinct(), slots)
            val centers = slotCenters(slots)
            if (Option.CENTER_POST in flags) assertEquals(.5f, centers[slots.indexOf(Navigation.POST)])
            assertTrue(centers.zipWithNext().all { (left, right) -> left < right })
            assertTrue(centers.all { it > 0f && it < 1f })
        }
    }

    @Test fun keepsUnknownDestinationsAndNeverInventsOptionalTabs() {
        val tabs = listOf("HOME", "NEW", "DM", "NOTIFICATIONS")
        assertEquals(tabs, Navigation().slots(tabs))
        assertEquals(tabs, Navigation.from(setOf(Option.HIDE_GROK, Option.TOP_SEARCH)).slots(tabs))
        assertEquals(tabs + Navigation.ME, Navigation(showMe = true).slots(tabs))
    }

    @Test fun allNativeTabsCanBeHiddenIndependentlyOfActions() {
        val hidden = Navigation.hideOptions.values.toSet()
        assertTrue(Navigation.from(hidden).slots(all).isEmpty())
        assertTrue(slotCenters(emptyList()).isEmpty())
        assertEquals(listOf(Navigation.ME), Navigation.from(hidden + Option.SHOW_ME).slots(all))
        assertEquals(listOf(Navigation.POST), Navigation.from(hidden + Option.CENTER_POST).slots(all))
    }

    @Test fun searchPlacementDoesNotTurnOffTrendsOrForgetTheBottomPreference() {
        for (hide in listOf(true, false)) {
            val base = if (hide) setOf(Option.HIDE_SEARCH) else emptySet()
            val moved = base + Option.TOP_SEARCH
            assertFalse(Navigation.from(moved).visible(Navigation.SEARCH))
            assertEquals(!hide, Navigation.from(moved - Option.TOP_SEARCH).visible(Navigation.SEARCH))
            for (placement in listOf(base, moved)) {
                assertEquals(SearchDestination.EXPLORE, Navigation.from(placement).searchDestination)
                val direct = Navigation.from(placement + Option.HIDE_TRENDS)
                assertEquals(if (Option.TOP_SEARCH in placement) SearchDestination.DIRECT else SearchDestination.HISTORY, direct.searchDestination)
                assertEquals(Navigation.from(placement).slots(all), direct.slots(all))
            }
        }
    }

    @Test fun existingPreferenceKeysAndDefaultsAreStable() {
        assertEquals("navigation_hide_grok", Option.HIDE_GROK.key)
        assertEquals("navigation_center_post", Option.CENTER_POST.key)
        assertEquals("navigation_top_search", Option.TOP_SEARCH.key)
        assertEquals(Option.entries.size, Option.entries.map { it.key }.distinct().size)
        assertFalse(Navigation.from(setOf(Option.TIMING)).enabled)
        assertFalse(Navigation().showMe)
        assertEquals(SearchDestination.EXPLORE, Navigation().searchDestination)
    }

    @Test fun filteringKeepsXsOwnRowWhenItHasAValidSelection() {
        val prefs = Navigation.from(setOf(Option.HIDE_GROK, Option.TOP_SEARCH))
        val slots = prefs.slots(all)
        assertFalse(prefs.requiresOwnRow(slots, "HOME"))
        assertTrue(prefs.requiresOwnRow(slots, "EXPLORE"))
        assertTrue(prefs.requiresOwnRow(listOf("DM"), "DM"))
        assertTrue(Navigation(showMe = true).requiresOwnRow(all, "HOME"))
        assertTrue(Navigation(centerPost = true).requiresOwnRow(all, "HOME"))
        assertTrue(Navigation(searchDestination = SearchDestination.DIRECT).requiresOwnRow(all, "HOME"))
    }
}
