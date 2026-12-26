package com.eggfine.xgo.hook

import com.eggfine.xgo.feed.Photo
import com.eggfine.xgo.feed.QuotedPost
import com.eggfine.xgo.feed.articleText
import com.eggfine.xgo.feed.displayText

/** Resolve the extra fields separately so a new card type cannot disable ordinary text posts. */
internal class PageDetails(private val host: HostCompose) {
    private fun type(name: String) = host.type("com.x.$name")
    private val state = type("urt.items.post.z6")
    private val entities = state.getField("m")
    private val urls = entities.type.getField("a")
    private val entity by lazy { type("models.text.m1") }
    private val display by lazy { entity.getField("a") }
    private val target by lazy { entity.getField("b") }
    private val shortUrl by lazy { entity.getField("c") }
    private val linkClick by lazy { type("urt.items.post.h3").getConstructor(type("models.text.d0")) }
    private val card by lazy { state.getField("C") }
    private val wrapper by lazy { type("urt.items.post.f") }
    private val payload by lazy { wrapper.getField("a") }
    private val summaryCard by lazy { type("cards.impl.summary.h") }
    private val translation by lazy { runCatching { Translation(host) }.getOrNull() }

    /** Show only translations X has already completed and selected for this item. */
    fun translated(post: Any): String? = translation?.read(post)

    private class Translation(host: HostCompose) {
        private val state = host.type("com.x.urt.items.post.z6").getField("w0")
        private val show = state.type.getField("a")
        private val result = state.type.getField("b")
        private val done = host.type("com.x.groktranslate.p")
        private val content = done.getField("a")
        private val translated = host.type("com.x.groktranslate.o")
        private val copy = translated.getField("a")

        init {
            check(show.type == java.lang.Boolean.TYPE && result.type.isAssignableFrom(done))
            check(copy.type == String::class.java)
        }

        fun read(post: Any): String? {
            val current = state.get(post) ?: return null
            if (!show.getBoolean(current)) return null
            val complete = result.get(current)?.takeIf(done::isInstance) ?: return null
            val value = content.get(complete)?.takeIf(translated::isInstance) ?: return null
            return (copy.get(value) as? String)?.trim()?.takeIf(String::isNotEmpty)
        }
    }

    fun isLinkPreview(post: Any): Boolean {
        val value = card.get(post)
        return wrapper.isInstance(value) && summaryCard.isInstance(payload.get(value))
    }

    private val video by lazy { type("models.y4") }
    private val poster by lazy { video.getField("d") }
    private val allowed by lazy { video.getField("l") }
    private val ready by lazy { allowed.type.getField("a") }
    private val warning by lazy { video.getField("o") }
    private val restrict by lazy { warning.type.getMethod("a") }

    fun thumbnail(item: Any): Any? {
        if (!video.isInstance(item)) return item
        if (!ready.getBoolean(allowed.get(item) ?: return null)) return null
        if (warning.get(item)?.let { restrict.call(it) == true } == true) return null
        return poster.get(item)
    }

    /** Pass X the original URL entity. Don't open arbitrary URLs from plain text. */
    class Link(val label: String, val token: String?, val open: () -> Unit)

    fun link(post: Any, receiver: Any): Link? {
        val data = entities.get(post) ?: return null
        val links = urls.get(data) as? List<*> ?: return null
        for (item in links) {
            if (!entity.isInstance(item)) continue
            val url = target.get(item) as? String ?: continue
            if (!url.startsWith("https://") && !url.startsWith("http://")) continue
            val label = (display.get(item) as? String).orEmpty().ifBlank { url.substringAfter("://") }
            val event = linkClick.newInstance(item)
            return Link(label, shortUrl.get(item) as? String) { host.click.call(receiver, event) }
        }
        return null
    }

    private val title by lazy { type("models.articles.i").getField("b") }
    private val summary by lazy { type("models.articles.i").getField("c") }
    fun article(value: Any, fallback: String) =
        articleText(title.get(value) as? String, summary.get(value) as? String, fallback)

    private val nested by lazy { type("urt.items.post.quote.nested.r").getField("e") }
    private val byline by lazy { nested.type.getField("a") }
    private val user by lazy { type("models.zi") }
    private val name by lazy { user.getMethod("getName") }
    private val handle by lazy { user.getMethod("F") }
    private val avatar by lazy { user.getMethod("e") }
    private val range by lazy { nested.type.getField("b") }
    private val start by lazy { range.type.getField("a") }
    private val end by lazy { range.type.getField("b") }
    private val text by lazy { nested.type.getField("i") }
    private val media by lazy { nested.type.getField("e") }
    private val postId by lazy { nested.type.getField("g") }
    private val number by lazy { postId.type.getField("a") }
    private val nestedClick by lazy { type("urt.items.post.q3").getConstructor(postId.type) }

    fun nested(thread: Any, receiver: Any, photo: (Any) -> Photo?): Pair<QuotedPost, () -> Unit>? {
        val item = nested.get(thread) ?: return null
        val id = postId.get(item) ?: return null
        val author = byline.get(item) ?: return null
        val bounds = range.get(item)
        val original = media.get(item)
        val caption = displayText(text.get(item) as? String ?: "", bounds?.let(start::getInt),
            bounds?.let(end::getInt), original != null)
        val image = original?.let(::thumbnail)?.let(photo)
        if (caption.isBlank() && image == null) return null
        val ref = QuotedPost(number.getLong(id), (name.call(author) as? String).orEmpty()
            .ifBlank { handle.call(author) as? String ?: "" }, avatar.call(author) as? String, caption, image)
        val event = nestedClick.newInstance(id)
        return ref to { host.click.call(receiver, event) }
    }
}
