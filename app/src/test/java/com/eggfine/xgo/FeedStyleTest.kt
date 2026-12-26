package com.eggfine.xgo

import org.junit.Assert.*
import org.junit.Test

class FeedStyleTest {
    @Test fun stylesOnlyAffectTheTwoHomeFeeds() {
        for (style in FeedStyle.entries) {
            for (timeline in listOf("FOR_YOU", "FOLLOWING")) {
                assertEquals(style != FeedStyle.ORIGINAL, style.appliesTo(timeline))
            }
            for (other in listOf(null, "GENERIC", "EXPLORE_FOR_YOU", "CONVERSATION", "SEARCH", "PROFILE", "LIST_POSTS", "VIDEO_TAB")) {
                assertFalse(style.appliesTo(other))
            }
        }
    }

    @Test fun groupingKeepsEveryKeyAndPostOnceAcrossAllShortTimelines() {
        for (count in 0..9) for (bits in 0 until (1 shl count)) {
            val posts = BooleanArray(count) { bits and (1 shl it) != 0 }
            for (style in FeedStyle.entries) {
                val slots = style.plan(posts)
                assertEquals(count, slots.size)
                val rendered = mutableListOf<Int>()
                slots.forEachIndexed { index, slot ->
                    if (style == FeedStyle.ORIGINAL || !posts[index]) assertEquals(FeedSlot.NATIVE, slot)
                    when (slot) {
                        FeedSlot.NATIVE -> rendered.add(index)
                        FeedSlot.CARD -> {
                            assertTrue(posts[index])
                            rendered.add(index)
                        }
                        FeedSlot.PAIR -> {
                            assertEquals(FeedStyle.GRID, style)
                            assertTrue(posts[index] && posts[index + 1])
                            assertEquals(FeedSlot.COMPANION, slots[index + 1])
                            rendered.add(index)
                            rendered.add(index + 1)
                        }
                        FeedSlot.COMPANION -> assertEquals(FeedSlot.PAIR, slots[index - 1])
                    }
                }
                assertEquals(posts.indices.toList(), rendered)
            }
        }
    }

    @Test fun aModuleBreaksTheGridAndAnOddPostRemainsFullWidth() {
        val input = booleanArrayOf(true, false, true, true, true)
        assertEquals(listOf(FeedSlot.CARD, FeedSlot.NATIVE, FeedSlot.PAIR, FeedSlot.COMPANION, FeedSlot.CARD),
            FeedStyle.GRID.plan(input))
        for (style in listOf(FeedStyle.PAGES, FeedStyle.READER)) {
            assertEquals(listOf(FeedSlot.CARD, FeedSlot.NATIVE, FeedSlot.CARD, FeedSlot.CARD, FeedSlot.CARD),
                style.plan(input))
        }
    }

    @Test fun pagingPreservesTheReadingPositionInsideTallPosts() {
        assertEquals(0f, pageSnapOffset(-310, 1700, 800, -310f))
        assertEquals(0f, pageSnapOffset(-900, 1700, 800, -900f))
        assertEquals(-40f, pageSnapOffset(-940, 1700, 800, -940f))
        assertEquals(760f, pageSnapOffset(-940, 1700, 800, 760f))
        assertEquals(-310f, pageSnapOffset(-310, 800, 800, -310f))
        assertEquals(25f, pageSnapOffset(25, 1200, 800, 25f))
    }

    @Test fun modeIsExclusiveSearchableAndResettableIndependently() {
        val before = ModuleSettings(options = setOf(Option.HIDE_GROK, Option.TIMING), search = SearchDestination.HISTORY)
        val names = mapOf("小红书" to FeedStyle.GRID, "知乎" to FeedStyle.READER, "TikTok" to FeedStyle.PAGES)
        for ((term, style) in names) {
            val setting = before.catalog().single { it.matches(term) }
            assertEquals(Section.FEED, setting.page)
            val after = setting.update(true)
            assertEquals(style, after.feed)
            val choices = after.catalog().filter { it.page == Section.FEED }
            assertEquals(style, choices.single { it.checked }.feed)
            assertEquals(style, choices.single { it.changed }.feed)
            assertEquals(before, after.resetPage(Section.FEED))
            assertEquals(FeedStyle.ORIGINAL, after.resetPage(Section.CHANGES).feed)
            assertEquals(style, after.resetPage(Section.SEARCH).feed)
        }
    }
}
