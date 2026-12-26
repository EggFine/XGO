package com.eggfine.xgo

import com.eggfine.xgo.feed.*
import org.junit.Assert.*
import org.junit.Test

class PostTest {
    @Test fun firstParagraphIsNeverRepeatedInTheCaption() {
        assertEquals(Copy("夏天", "退潮了。\n\n该回家了。"), splitText(" 夏天\n退潮了。\n\n该回家了。 "))
        assertEquals(Copy("日落之前。", "帆船靠岸"), splitText("日落之前。帆船靠岸"))
        assertEquals(Copy("", ""), splitText(" "))
    }

    @Test fun unbrokenTitlesAreCutAtAUnicodeBoundary() {
        val text = "湖".repeat(29) + "🌅".repeat(5)
        val split = splitText(text)
        assertEquals(text, split.headline + split.body)
        assertFalse(split.headline.last().isHighSurrogate())
        assertFalse(split.body.first().isLowSurrogate())
    }

    @Test fun displayRangePreservesEmojiAndOnlyTrimsPhotoLinks() {
        val content = "🌅 夕阳 https://t.co/Pic123"
        assertEquals("🌅 夕阳", displayText(content, 0, 4, true))
        assertEquals("夕阳", displayText(content, 2, 4, false))
        assertEquals("🌅 夕阳", displayText(content, null, null, true))
        assertEquals(content, displayText(content, 7, 900, false))
        assertEquals("", displayText("https://t.co/Pic123", null, null, true))
        assertEquals("See https://t.co/test now", displayText("See https://t.co/test now", null, null, true))
    }

    @Test fun theHostActionIsTheSourceOfTruth() {
        for ((name, inverse, kind) in listOf(
            Triple("Favorite", "Unfavorite", Action.LIKE),
            Triple("AddToBookmarks", "RemoveFromBookmarks", Action.BOOKMARK),
            Triple("Retweet", "UndoRetweet", Action.REPOST),
        )) {
            assertEquals(kind, actionType(name))
            assertEquals(kind, actionType(inverse))
            assertFalse(isSelected(name))
            assertTrue(isSelected(inverse))
        }
        assertNull(actionType("MoneyLike"))
        assertNull(actionType("ViewCount"))
        assertEquals(Action.REPLY, actionType("Reply"))
        assertEquals(Action.SHARE, actionType("Share"))
    }

    @Test fun missingCountsStayUnknownAndLongOnesFitTheRail() {
        assertEquals("", compactNumber(null, "zh"))
        assertEquals("0", compactNumber(0, "zh"))
        assertEquals("1130", compactNumber(1130, "zh"))
        assertEquals("2.6万", compactNumber(26007, "zh"))
        assertEquals("1.3M", compactNumber(1299350, "en"))
    }
}
