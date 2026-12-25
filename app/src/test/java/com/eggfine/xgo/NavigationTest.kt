package com.eggfine.xgo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NavigationTest {
    @Test fun eachSwitchOnlyChangesItsOwnDestination() {
        val input = listOf("HOME", "EXPLORE", "GROK", "NOTIFICATIONS", "DM")
        for (mask in 0..7) {
            val flags = Navigation(mask and 1 != 0, mask and 2 != 0, mask and 4 != 0)
            val slots = flags.slots(input)
            assertEquals(!flags.hideGrok, "GROK" in slots)
            assertEquals(!flags.topSearch, "EXPLORE" in slots)
            assertEquals(if (flags.centerPost) 1 else 0, slots.count { it == Navigation.POST })
            assertEquals(input.filter(flags::visible), slots.filterNot { it == Navigation.POST })
        }
    }

    @Test fun centeredRegardlessOfExtraTabsAndHiddenSearch() {
        val extra = listOf("COMMUNITIES", "SPACES")
        for (count in 0..extra.size) {
            for (hide in listOf(true, false)) for (search in listOf(true, false)) {
                val tabs = Navigation(hide, true, search).slots(Navigation.standard + extra.take(count))
                val centers = slotCenters(tabs)
                assertEquals(.5f, centers[tabs.indexOf(Navigation.POST)])
                assertTrue(centers.zipWithNext().all { (left, right) -> left < right })
                assertTrue(centers.all { it > 0f && it < 1f })
            }
        }
    }

    @Test fun retainsCustomOrderAndUnknownItems() {
        val tabs = listOf("HOME", "NEW", "DM", "NOTIFICATIONS")
        assertEquals(tabs, Navigation().slots(tabs))
        assertEquals(tabs, Navigation(true, false, true).slots(tabs))
    }
}
