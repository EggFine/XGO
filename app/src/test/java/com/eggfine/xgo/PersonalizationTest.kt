package com.eggfine.xgo

import com.eggfine.xgo.navigation.Tab
import org.junit.Assert.*
import org.junit.Test

class PersonalizationTest {
    private val start = ModuleSettings(options = setOf(Option.TIMING, Option.TOP_SEARCH), diagnostics = true,
        filters = FeedFilters(FeedRule().edit(Words.TEXT, "a"), FeedRule().edit(Words.DOMAINS, "old.org")))
    private val target = ModuleSettings(options = setOf(Option.CENTER_POST, Option.HIDE_SEARCH, Option.SHOW_ME),
        search = SearchDestination.HISTORY, feed = FeedStyle.PAGES,
        filters = FeedFilters(FeedRule().use(Preset.CLEAN), FeedRule().edit(Words.EXEMPT, "@user")),
        controls = ReaderControls(hideReply = true, reading = Reading(left = true)), downloads = DownloadOptions(photos = true),
        drawer = DrawerPreferences(setOf(DrawerItem.PREMIUM), setOf(DrawerItem.LISTS)),
        bar = BarStyle.restore("DM,HOME", "DOT"))

    @Test fun everyProfileSubsetIsIndependentAndIdempotent() {
        assertEquals(ProfilePart.entries, start.differences(target))
        for (bits in 0 until (1 shl ProfilePart.entries.size)) {
            val parts = ProfilePart.entries.filter { bits and (1 shl it.ordinal) != 0 }
            val next = start.loadParts(target, parts)
            assertEquals(parts, start.differences(next))
            assertEquals(next, start.loadParts(target, parts.reversed()))
            assertEquals(next, next.loadParts(target, parts))
            assertTrue(Option.TIMING in next.options && next.diagnostics)
        }
        assertEquals(target.copy(options = target.options + Option.TIMING, diagnostics = true), start.loadParts(target))
    }

    @Test fun switchCanOnlyUndoItsOwnChange() {
        val next = start.loadParts(target, setOf(ProfilePart.LAYOUT, ProfilePart.RECOMMENDED))
        assertEquals(start.filters.following, next.filters.following)
        assertEquals(target.filters.forYou, next.filters.forYou)
        val change = ProfileChange(start, next)
        assertEquals(start, change.undo(next))
        assertNull(change.undo(next.copy(diagnostics = false)))
    }

    @Test fun diffShowsChangedSettingsButNeverPrivateLists() {
        val source = start.copy(filters = FeedFilters(FeedRule().edit(Words.TEXT, "private-word")))
        val diff = ProfileDiff(source, target, "en", "On", "Off")
        for (part in source.differences(target)) assertTrue(part.name, diff.describe(part).isNotBlank())
        assertTrue(diff.describe(ProfilePart.RECOMMENDED).contains(Label.KEYWORDS.en))
        assertFalse(diff.describe(ProfilePart.RECOMMENDED).contains("private-word"))
        assertTrue(diff.describe(ProfilePart.BAR).contains(Label.BADGE_DOT.en))
        assertTrue(diff.describe(ProfilePart.SEARCH).contains(Label.RECENT.en))
        assertFalse(diff.describe(ProfilePart.BAR).contains(Label.TOP_SEARCH.en))
    }

    @Test fun startersKeepPersonalListsAndLeaveFollowingAlone() {
        for (starter in Starter.entries) {
            val next = starter.make(start)
            assertEquals(start.filters.forYou.words, next.filters.forYou.words)
            assertEquals(start.filters.following, next.filters.following)
            assertEquals(next, starter.make(next))
            assertEquals(start.downloads, next.downloads)
            assertEquals(start.options, next.options)
        }
        assertEquals(BadgeMode.DOT, Starter.READING.make(start).bar.badges)
        assertEquals(Keep.PHOTOS, Starter.ALBUM.make(start).filters.forYou.keep)
        assertTrue(Starter.SWIPE.make(start).controls.hideReply)
    }

    @Test fun badgeStylingCannotCreateOrClearActualUnreadState() {
        val tab = Tab("DM", 14)
        assertEquals(tab, tab.styled(BadgeMode.NATIVE))
        assertEquals(Tab("DM", 0, true), tab.styled(BadgeMode.DOT))
        assertEquals(Tab("DM"), tab.styled(BadgeMode.HIDDEN))
        assertEquals(14, tab.count)
        assertEquals(Tab("DM"), Tab("DM").styled(BadgeMode.DOT))
    }

    @Test fun orderPreservesUnknownSlotsAndCentersPostAfterFiltering() {
        val host = listOf("HOME", "NEW", "EXPLORE", "DM", "GROK")
        val style = BarStyle.restore("XGO_ME,DM,DM,EXPLORE,HOME,SPACES,UNKNOWN", "DOT")
        val bar = Navigation.from(setOf(Option.SHOW_ME, Option.CENTER_POST, Option.TOP_SEARCH, Option.HIDE_GROK), bar = style)
        val slots = bar.slots(host)
        assertEquals(listOf(Navigation.ME, "NEW", Navigation.POST, "DM", "HOME"), slots)
        assertEquals(.5f, slotCenters(slots)[2])
        assertTrue(bar.requiresOwnRow(slots, "HOME"))
        assertTrue(Navigation(bar = BarStyle(badges = BadgeMode.HIDDEN)).needsNavigation)
        assertEquals(BarStyle(), BarStyle.restore("invalid,HOME", "missing"))
        assertEquals(BarStyle(), target.resetPage(Section.BAR).bar)
        assertEquals(target.bar, target.resetPage(Section.SEARCH).bar)
    }

    @Test fun moveSwapsVisibleNeighborsOnlyAndCanBeReverted() {
        val display = listOf("HOME", "DM", Navigation.ME)
        val initial = BarStyle(badges = BadgeMode.HIDDEN)
        val moved = initial.move("DM", -1, display)
        assertEquals(listOf("DM", "HOME", Navigation.ME), moved.arranged(display))
        assertEquals(BarStyle.sortable.indexOf("GROK"), moved.order.indexOf("GROK"))
        assertEquals(initial.badges, moved.badges)
        assertEquals(moved, moved.move("GROK", 1, display))
        assertEquals(moved, moved.move("DM", -1, moved.arranged(display)))
        assertEquals(initial.arranged(display), moved.move("HOME", -1, moved.arranged(display)).arranged(display))
    }

    @Test fun filterTrialExplainsActualPrecedenceForBothLanes() {
        val rule = FeedRule().use(Preset.ORIGINALS).edit(Words.EXEMPT, "@guest").edit(Words.DOMAINS, "example.org")
        val post = trialPost("hello https://A.example.org/path，ok", " @GUEST ", TrialType.REPLY, TrialMedia.BOTH, true)
        assertTrue(post.reply && post.video && post.photo)
        assertEquals(Decision.AD, rule.decide(post))
        assertEquals(Decision.EXEMPT, rule.decide(post.copy(promoted = false)))
        assertEquals(Decision.REPLY, rule.decide(post.copy(promoted = false, handle = "")))
        assertEquals(Decision.PAUSED, rule.copy(paused = true).decide(post))
        assertEquals(Decision.OFF, FeedRule().decide(post))
        val regular = post.copy(promoted = false, reply = false, handle = "")
        assertEquals(Decision.DOMAIN, rule.decide(regular))
        assertEquals(FilterHit.DOMAIN, rule.match(regular))
        assertEquals(Decision.LINK, rule.set(Hide.LINKS, true).decide(regular))
        assertEquals(Decision.FORMAT, FeedRule(keep = Keep.TEXT).decide(regular))
        assertTrue(trialPost("https://bad@@host", "", TrialType.POST, TrialMedia.NONE, false).hosts.isEmpty())
    }
}
