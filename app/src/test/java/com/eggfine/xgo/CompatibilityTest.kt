package com.eggfine.xgo

import org.junit.Assert.*
import org.junit.Test

class CompatibilityTest {
    @Test fun unlistedBuildsTryMatchingWithoutAnAllowList() {
        assertEquals(XTarget.Mode.UNAVAILABLE, XTarget.mode(null))
        assertEquals(XTarget.Mode.UNAVAILABLE, XTarget.mode(0L))
        assertEquals(XTarget.Mode.REFERENCE, XTarget.mode(312542001L))
        assertEquals(XTarget.Mode.AUTOMATIC, XTarget.mode(312543001L))
        assertEquals(XTarget.Mode.AUTOMATIC, XTarget.mode(999000000L))
    }

    private val choices = Navigation.from(
        setOf(Option.HIDE_GROK, Option.CENTER_POST, Option.SHOW_ME, Option.TOP_SEARCH),
        SearchDestination.HISTORY,
        DrawerPreferences(hidden = setOf(DrawerItem.CALLS), pinned = setOf(DrawerItem.LISTS)),
    )

    @Test fun allFeatureCombinationsKeepIndependentFeaturesAndOriginalPreferences() {
        for (mask in 0..15) {
            val post = mask and 1 != 0
            val me = mask and 2 != 0
            val title = mask and 4 != 0
            val history = mask and 8 != 0
            val active = choices.supported(post, me, title, history)
            val tabs = active.slots(listOf("HOME", "EXPLORE", "GROK", "DM"))
            assertEquals(post, Navigation.POST in tabs)
            assertEquals(me, Navigation.ME in tabs)
            assertEquals(title && history, active.topSearch)
            assertEquals(!(title && history), Navigation.SEARCH in tabs)
            assertEquals(history, active.customSearch)
            assertFalse("GROK" in tabs)
            assertEquals(choices.drawer, active.drawer)
        }
        assertTrue(choices.centerPost && choices.showMe && choices.topSearch)
        assertEquals(SearchDestination.HISTORY, choices.searchDestination)
    }

    @Test fun unavailableCapabilitiesCannotTurnOnUnrequestedFeatures() {
        assertEquals(Navigation(), Navigation().supported(true, true, true, true))
    }
}
