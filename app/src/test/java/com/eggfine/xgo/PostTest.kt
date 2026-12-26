package com.eggfine.xgo

import com.eggfine.xgo.feed.*
import org.junit.Assert.*
import org.junit.Test

class PostTest {
    @Test fun attachmentsLeaveRoomForTheBylineAndControlsOnSmallAndTallScreens() {
        for (px in listOf(1f, 2f, 3.25f)) for (h in listOf(375, 490, 645, 735, 900)) {
            val page = (h * px).toInt()
            val media = attachmentHeight(page, px)
            assertTrue(media in 1 until page)
            assertTrue(media >= page * .48f - 1)
            assertTrue(page - media >= minOf(268f * px, page * .52f) - 1)
        }
    }

    @Test fun articleSummaryKeepsTitleAndUsesThePostWhenTheArticleHasNoPreview() {
        assertEquals("标题\n摘要", articleText(" 标题 ", "摘要", "正文"))
        assertEquals("标题", articleText("标题", "标题", "正文"))
        assertEquals("正文", articleText(null, "   ", "正文"))
    }

    @Test fun previewRepresentsLinksNestedQuotesPhotosAndPromotedCards() {
        for (locale in listOf("zh", "en", "ko", "ja", "fr", "de", "ar")) {
            val posts = previewPosts(locale)
            val pages = previewPages(posts)
            assertNotNull(pages[0].videoAspect)
            assertFalse(pages[0].details.link.isNullOrEmpty())
            assertEquals(2, pages[1].details.quotes.map { it.id }.distinct().size)
            assertTrue(pages[2].photos.isNotEmpty())
            assertNotNull(pages[2].details.quotes.single().photo)
            assertEquals(Attachment.CARD, pages[3].details.attachment)
            assertTrue(pages[3].details.sponsored)
            assertEquals((pages + posts).size, (pages + posts).map { it.id }.distinct().size)
        }
    }

    @Test fun portraitVideoFillsTheScreenWithoutCuttingOffLandscapeFootage() {
        assertTrue(cropVideo(9f / 16, 1220f / 2421))
        assertTrue(cropVideo(9f / 16, 1220f / 1906))
        assertFalse(cropVideo(16f / 9, 1220f / 2421))
        assertFalse(cropVideo(1f, 1220f / 2421))
        assertFalse(cropVideo(1f / 5, 1220f / 2421))
        assertFalse(cropVideo(Float.NaN, .5f))
        assertFalse(cropVideo(.6f, Float.POSITIVE_INFINITY))
    }

    @Test fun navigationUsesTheMeasuredHeightAndSkipsUninitializedControllers() {
        for (limit in listOf(-Float.MAX_VALUE, 0f, Float.NaN, Float.NEGATIVE_INFINITY, 1f)) {
            assertNull(navigationOffset(limit, false))
            assertNull(navigationOffset(limit, true))
        }
        assertEquals(-331f, navigationOffset(-331f, false))
        assertEquals(0f, navigationOffset(-331f, true))
        assertEquals(-228f, navigationOffset(-228f, false))
    }

    @Test fun aVersionIsNotAPeriodAndIsNeverSplitBetweenHeadingAndBody() {
        val text = "突发！Claude Opus5.6 已发布，支持更多语言并提供更详细的示例。"
        val copy = splitText(text)
        assertTrue("Opus5.6" in copy.headline || "Opus5.6" in copy.body)
        for (word in listOf("Opus5.6", "GPT-6.3", "v12.54.3-prod.01", "https://example.test/one?a=3.1")) {
            val whole = "新版本 $word 发布"
            for (index in 1 until word.length) assertEquals(4, titleBoundary(whole, 4 + index))
        }
    }

    @Test fun textReflowsWithoutLosingTheLeadingWordOrASurrogate() {
        val raw = "湖".repeat(27) + "GPT-6.3" + "的功能".repeat(12)
        val copy = splitText(raw)
        assertEquals(raw, copy.headline + copy.body)
        assertTrue(copy.body.startsWith("GPT-6.3"))
        val link = "https://example.test/" + "x".repeat(80)
        assertEquals(Copy("", link), splitText(link))
    }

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
