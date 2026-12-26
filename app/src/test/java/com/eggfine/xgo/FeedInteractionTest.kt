package com.eggfine.xgo

import com.eggfine.xgo.feed.*
import org.junit.Assert.*
import org.junit.Test

class FeedInteractionTest {
    @Test fun headingsBreakAtAPauseOnlyWhenBothLinesFit() {
        val text = "等一场日落，需要多少耐心？"
        assertEquals("等一场日落，\n需要多少耐心？", balancedTitle(text, 8) { it.length.toFloat() })
        assertEquals(text, balancedTitle(text, 14) { it.length.toFloat() })
        assertEquals(text, balancedTitle(text, 6) { it.length.toFloat() })
        val link = "https://example.test/one?t=10.0"
        assertEquals(link, balancedTitle(link, 22) { it.length.toFloat() })
    }

    @Test fun aCardWithQuotesReservesRoomForEachReference() {
        for (screen in listOf(375, 520, 640, 900)) {
            val plain = attachmentHeight(screen, 1f)
            val quoted = attachmentHeight(screen, 1f, 2)
            assertTrue(quoted in 1 until plain)
            assertTrue(screen - quoted >= minOf(screen * .65f, 360f))
        }
    }

    @Test fun draggingDuringSettleDoesNotJumpOrSkipAPhoto() {
        val strip = PhotoScroll()
        strip.reset(4)
        strip.begin()
        strip.drag(.28f)
        strip.commit(strip.destination(1.7f, false))
        assertEquals(1, strip.index)
        strip.animate(.64f)
        strip.begin()
        strip.drag(-.12f)
        assertEquals(.52f, strip.position, .001f)
        assertEquals(0, strip.destination(-2f, false))
        assertEquals(1, strip.destination(4f, true))
        strip.drag(.96f)
        assertEquals(2, strip.destination(6f, false))
    }

    @Test fun edgeResistanceAndSlowReleaseAreBounded() {
        val strip = PhotoScroll()
        strip.reset(3)
        strip.begin()
        strip.drag(-1.2f)
        assertTrue(strip.position in -.1f..0f)
        assertEquals(0, strip.destination(-5f, false))
        strip.drag(.08f)
        assertEquals(0, strip.destination(.04f, false))
        assertEquals(1, strip.destination(3f, false))
        strip.reset(3, 2)
        strip.begin()
        strip.drag(1f)
        assertEquals(2, strip.destination(3f, false))
        strip.drag(-.28f)
        assertEquals(1, strip.destination(0f, false))
    }

    @Test fun returningToTheSameGalleryRestoresAnInRangeIndexOnly() {
        val positions = PhotoPositions()
        positions.save(601, 2)
        assertEquals(2, positions.read(601, 3))
        assertEquals(0, positions.read(601, 2))
        assertEquals(0, positions.read(602, 3))
        repeat(50) { positions.save(it.toLong(), 1) }
        assertEquals(0, positions.read(601, 3))
        positions.save(49, 0)
        assertEquals(0, positions.read(49, 3))
    }

    @Test fun bothReferencesFitBeforeMediaExpands() {
        for (room in 0..1060 step 5) for (density in listOf(1f, 2f, 3.25f)) {
            for (count in 0..2) for (media in listOf(true, false)) {
                val space = planPageSpace(room, density, media, 600, listOf(300, 220).take(count))
                assertEquals(room, space.text + space.media + space.quotes.sum())
                assertEquals(count, space.quotes.size)
                assertTrue(space.text >= 0 && space.media >= 0 && space.quotes.all { it >= 0 })
                if (!media) assertEquals(0, space.media)
                if (room >= 300 * density) {
                    assertTrue(space.quotes.all { it >= 60 * density })
                    assertTrue(space.text > 0)
                }
            }
        }
        assertFalse(canFitReply(320, 1f, true, 2, 145))
        assertTrue(canFitReply(500, 1f, false, 1, 80))
    }

    @Test fun aTallNativePostCanFlingInsideButNeverThroughItsBoundaries() {
        assertEquals(0f, pageApproach(-400, 780, 780, 2800f))
        assertEquals(320f, pageApproach(-400, 1500, 780, 2800f))
        assertEquals(-400f, pageApproach(-400, 1500, 780, -1000f))
        assertEquals(78f, pageApproach(-400, 1500, 780, 78f))
        assertEquals(0f, pageApproach(-400, 1500, 780, Float.NaN))
        assertEquals(0f, pageApproach(10, 1500, 780, 100f))
    }

    @Test fun linkChipOnlyReplacesItsOwnTrailingToken() {
        val url = "https://t.co/Abcd"
        assertEquals("Read", captionWithoutLink("Read $url", url))
        assertEquals("Read $url", captionWithoutLink("Read $url", null))
        assertEquals("Read $url", captionWithoutLink("Read $url", "https://t.co/Other"))
        assertEquals("$url here", captionWithoutLink("$url here", url))
        assertEquals("", captionWithoutLink(url, url))
    }
}
