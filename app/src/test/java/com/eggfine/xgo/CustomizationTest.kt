package com.eggfine.xgo

import com.eggfine.xgo.feed.*
import org.junit.Assert.*
import org.junit.Test

class CustomizationTest {
    @Test fun freshInstallKeepsNativeBehaviorAndNoCollection() {
        val config = ModuleSettings()
        assertFalse(config.filters.active)
        assertFalse(config.downloads.enabled)
        assertFalse(config.diagnostics)
        assertFalse(config.catalog().any(Setting::changed))
        assertEquals(ReaderControls(), ReaderControls.decode("unknown"))
        assertEquals(DownloadOptions(), DownloadOptions.decode("unknown"))
    }

    @Test fun filtersAreScopedToEachHomeLaneAndPauseDoesNotErase() {
        val ad = PostFacts(promoted = true)
        val rule = FeedRule().use(Preset.CLEAN)
        val filters = FeedFilters().set(Lane.FOLLOWING, rule)
        assertTrue(filters.ads)
        assertFalse(filters.content)
        val mixed = filters.set(Lane.FOR_YOU, FeedRule().edit(Words.TEXT, "sale"))
        assertTrue(mixed.ads && mixed.content)
        assertFalse(mixed.set(Lane.FOLLOWING, rule.copy(paused = true)).ads)
        assertNull(filters.forYou.match(ad))
        assertEquals(FilterHit.AD, filters.following.match(ad))
        assertNull(rule.match(PostFacts(text = "sponsored promotion ad")))
        assertNull(rule.copy(paused = true).match(ad))
        assertFalse(filters.set(Lane.FOLLOWING, rule.copy(paused = true)).active)
        assertTrue(rule.copy(paused = true).use(Preset.VISUAL).active)
    }

    @Test fun presetsPreserveListsAndExceptionsNeverOverrideAdRule() {
        val rule = FeedRule().edit(Words.TEXT, "News\n news\n\n试用 ")
            .edit(Words.AUTHORS, "@Hidden")
            .edit(Words.EXEMPT, "@Guest\nguest")
            .use(Preset.ORIGINALS)
        assertEquals(listOf("news", "试用"), rule.words[Words.TEXT])
        assertEquals(FilterHit.TEXT, rule.match(PostFacts(text = "NEWS")))
        assertEquals(FilterHit.AUTHOR, rule.match(PostFacts(handle = "hidden")))
        val exempt = PostFacts(handle = "@gUEst", text = "试用", quote = true)
        assertNull(rule.match(exempt))
        assertEquals(FilterHit.AD, rule.match(exempt.copy(promoted = true)))
        assertFalse(FeedRule().edit(Words.EXEMPT, "a").active)
        assertEquals(FeedRule(), FeedRule().edit(Words.TEXT, "a").edit(Words.TEXT, " "))
        assertEquals(64, Words.TEXT.parse((1..80).joinToString("\n")).size)
        assertEquals(100, Words.TEXT.parse("a".repeat(200)).single().length)
    }

    @Test fun domainMatchesRespectLabelBoundaries() {
        val rule = FeedRule().edit(Words.DOMAINS, "https://Example.org/path\nexample.org")
        fun checkHost(host: String) = rule.match(PostFacts(hosts = listOf(host)))
        assertEquals(FilterHit.DOMAIN, checkHost("example.org"))
        assertEquals(FilterHit.DOMAIN, checkHost("sub.EXAMPLE.org"))
        assertNull(checkHost("notexample.org"))
        assertNull(checkHost("example.org.elsewhere"))
        assertEquals(FilterHit.TYPE, rule.set(Hide.LINKS, true).match(PostFacts(hosts = listOf("test.org"))))
    }

    @Test fun structuralAndContentRulesCompose() {
        val original = FeedRule().use(Preset.ORIGINALS)
        listOf(PostFacts(reply = true), PostFacts(quote = true), PostFacts(repost = true)).forEach {
            assertEquals(FilterHit.TYPE, original.match(it))
        }
        val media = original.use(Preset.VISUAL)
        assertNull(media.match(PostFacts(photo = true, quote = true)))
        assertNull(media.match(PostFacts(video = true)))
        assertEquals(FilterHit.TYPE, media.match(PostFacts(text = "text")))
        assertEquals(FilterHit.TYPE, FeedRule(keep = Keep.PHOTOS).match(PostFacts(video = true)))
        assertEquals(FilterHit.TYPE, FeedRule(keep = Keep.VIDEO).match(PostFacts(photo = true)))
        val plain = FeedRule(keep = Keep.TEXT)
        assertNull(plain.match(PostFacts(text = "text")))
        assertEquals(FilterHit.TYPE, plain.match(PostFacts(other = true, text = "text")))
    }

    @Test fun actionOrderAndVisibilitySurviveReorderingAndInvalidKeys() {
        val controls = ReaderControls().move(Action.LIKE, -1).move(Action.BOOKMARK, -1)
            .show(Action.REPOST, true).show(Action.LIKE, false).copy(hideAvatar = true, hideReply = true)
        assertEquals(Action.BOOKMARK, controls.order[1])
        assertEquals(setOf(Action.LIKE), controls.hidden)
        assertEquals(controls, ReaderControls.decode(controls.encode()))
        val next = ReaderControls.decode("REPLY,UNKNOWN,REPLY,-LIKE")
        assertEquals(Action.REPLY, next.order.first())
        assertEquals(ReaderControls.defaults.size, next.order.distinct().size)
        assertTrue(Action.LIKE in next.hidden)
    }

    @Test fun catalogFindsIndependentRulesWithoutIndexingPrivateLists() {
        val items = ModuleSettings(filters = FeedFilters(FeedRule().edit(Words.TEXT, "sensitive-input"))).catalog()
        assertEquals(2, items.count { it.matches("去广告") })
        assertEquals(Lane.FOLLOWING, items.single { it.matches("正在关注 去广告") }.lane)
        assertFalse(items.any { it.matches("sensitive-input") })
        assertEquals(items.size, items.distinctBy { it.page to it.id }.size)
    }

    @Test fun mediaAcceptsOnlyExpectedEndpointsAndBestMp4() {
        val photo = "https://pbs.twimg.com/media/abc?format=png&name=small"
        assertEquals(SaveFile(photo.replace("small", "orig"), "png", 1), MediaSource.photo(photo, true, 1))
        assertEquals(photo, MediaSource.photo(photo, false, 1)?.url)
        for (url in listOf("http://pbs.twimg.com/media/abc", "https://pbs.twimg.com.example/media/a",
            "https://user@pbs.twimg.com/media/abc", "https://pbs.twimg.com:999/media/a.jpg",
            "https://pbs.twimg.com/media/../a.jpg", "https://pbs.twimg.com/media/a.exe",
            "https://pbs.twimg.com/media/%2E%2E/a.jpg", "https://pbs.twimg.com/media/",
            "https://pbs.twimg.com/profile_images/a.jpg", "file:///data/user", "")) {
            assertNull(url, MediaSource.photo(url, true, 0))
        }
        val clip = ClipVariant("https://video.twimg.com/ext_tw_video/1/480.mp4?tag=1", "video/mp4", 600)
        val hd = clip.copy(url = clip.url.replace("480", "720"), rate = 900)
        val invalid = listOf(hd.copy(mime = "text/html"), hd.copy(url = "https://example.org/1.mp4"),
            hd.copy(url = "https://video.twimg.com/a.m3u8"), hd.copy(rate = -1))
        assertNull(MediaSource.movie(invalid, 0))
        assertEquals(SaveFile(hd.url, "mp4", 2), MediaSource.movie(invalid + hd + clip, 2))
    }

    @Test fun sessionIsEphemeralAndRejectsInvalidPayloads() {
        val report = SessionReport()
        report.matched(Capability.FILTER, true)
        report.matched(Capability.MEDIA, false)
        report.hit(Metric.ADS)
        val snap = report.snapshot()
        report.hit(Metric.ADS)
        assertEquals(1, snap[Metric.ADS])
        assertEquals(0, SessionReport().snapshot()[Metric.ADS])
        assertEquals(Match.READY, snap[Capability.FILTER])
        assertEquals(Match.SKIPPED, snap[Capability.MEDIA])
        assertEquals(Match.OFF, snap[Capability.FEED])
        val states = IntArray(Capability.entries.size)
        val counts = IntArray(Metric.entries.size)
        assertNull(SessionSnapshot.parse(null, counts))
        assertNull(SessionSnapshot.parse(states, counts + 0))
        assertNull(SessionSnapshot.parse(states, counts.apply { this[0] = -1 }))
        assertNull(SessionSnapshot.parse(states.apply { this[0] = 99 }, IntArray(counts.size)))
    }
}
