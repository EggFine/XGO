package com.eggfine.xgo.hook

import android.content.Context
import android.content.res.Resources
import android.widget.ImageView
import com.eggfine.xgo.feed.*

/** Decide before pairing. A native media player, disclosure or ad must never be squeezed into a tile. */
internal class GridPolicy(host: HostCompose, callback: Class<*>) {
    private val item = callback.getField("b")
    private val timelinePost = host.type("com.x.models.timelines.items.m1")
    private val result = timelinePost.getField("a")
    private val sponsored = timelinePost.getField("e")
    private val preroll = timelinePost.getField("f")
    private val contextual = host.type("com.x.models.s1")
    private val original = contextual.getField("b")
    private val nativeContext = listOf("c", "d", "e", "g", "k").map(contextual::getField)
    private val canonical = host.type("com.x.models.w0")
    private val nativeAttachments = listOf("g", "m", "r", "B", "D").map(canonical::getField)
    private val media = canonical.getField("d")
    private val sensitive = canonical.getField("H")
    private val photo = host.type("com.x.models.v4")

    init {
        check(original.type == canonical && item.type.isAssignableFrom(timelinePost))
        check(result.type.isAssignableFrom(contextual) && sensitive.type == Boolean::class.javaPrimitiveType)
        check(List::class.java.isAssignableFrom(media.type))
    }

    fun canPair(callback: Any): Boolean {
        val model = item.get(callback)
        if (!timelinePost.isInstance(model) || sponsored.get(model) != null || preroll.get(model) != null) return false
        val context = result.get(model)
        if (!contextual.isInstance(context) || nativeContext.any { it.get(context) != null }) return false
        val post = original.get(context) ?: return false
        if (sensitive.getBoolean(post) || nativeAttachments.any { it.get(post) != null }) return false
        return (media.get(post) as? List<*>).orEmpty().all(photo::isInstance)
    }
}

/** Bind only the state X has already prepared for display. No requests, files or cross-process data. */
internal class PostAdapter(private val host: HostCompose) {
    private fun type(name: String) = host.type("com.x.$name")
    private fun Class<*>.field(name: String, expected: Class<*>) = getField(name).also {
        check(it.type == expected)
    }
    private val string = String::class.java
    private val bool = Boolean::class.javaPrimitiveType!!
    private val long = Long::class.javaPrimitiveType!!
    private val int = Int::class.javaPrimitiveType!!
    private val action = host.click.declaringClass
    private val state = type("urt.items.post.z6")
    private val authorType = type("models.zi")
    private val author = state.field("g", authorType)
    private val name = authorType.getMethod("getName")
    private val handle = authorType.getMethod("F")
    private val avatar = authorType.getMethod("e")
    private val id = state.field("c", type("models.h6"))
    private val number = id.type.field("a", long)
    private val instant = state.field("i", host.type("kotlin.time.Instant"))
    private val millis = instant.type.getMethod("e")
    private val text = state.field("j", string)
    private val more = state.field("k", bool)
    private val range = state.field("l", type("models.text.i"))
    private val start = range.type.field("a", int)
    private val end = range.type.field("b", int)
    private val sink = state.field("d0", action)
    private val open = type("urt.items.post.j4").getField("a").get(null)
    private val profileClick = type("urt.items.post.n4").getConstructor(authorType, bool, bool)
    private val photoClick = type("urt.items.post.m3").getConstructor(type("models.c5"), string, bool, bool)
    private val nativeOnly = listOf(
        "r" to "models.jf", "v0" to "urt.items.post.interstitial.g", "H" to "models.vc",
        "K" to "urt.items.post.communitynote.n", "J" to "urt.items.post.appeal.b",
        "C" to "urt.items.post.h", "D" to "models.articles.i", "w" to "urt.items.post.e7",
        "x" to "urt.items.post.quote.nested.r", "S0" to "urt.items.jetfuel.g",
    ).map { (field, expected) -> state.field(field, type(expected)) }
    private val media = state.field("v", type("urt.items.post.media.a1"))
    private val regular = type("urt.items.post.media.x0")
    private val images = regular.getField("a")
    private val sensitive = regular.field("m", type("urt.items.post.media.m0"))
    private val covered = sensitive.type.getField("a")
    private val photo = type("models.v4")
    private val url = photo.field("c", string)
    private val height = photo.field("d", long)
    private val width = photo.field("e", long)
    private val alt = photo.field("k", string)
    private val availability = photo.field("i", type("models.media.a2"))
    private val available = availability.type.field("a", bool)
    private val warning = photo.field("n", type("models.media.e4"))
    private val restricted = warning.type.getMethod("a")
    private val bar = state.field("n", type("inlineactionbar.x1"))
    private val entries = bar.type.getField("a")
    private val send = bar.type.field("i", action)
    private val entry = type("models.n4")
    private val actionType = entry.field("a", type("models.x5"))
    private val count = entry.field("b", Long::class.javaObjectType)
    private val enabled = entry.field("c", bool)
    private val click = type("inlineactionbar.f0").getConstructor(entry, Resources::class.java)

    init {
        check(actionType.type.isEnum && listOf(name, handle, avatar).all { it.returnType == string })
        check(millis.returnType == long && restricted.returnType == bool)
        check(listOf(images, entries, covered).all { Iterable::class.java.isAssignableFrom(it.type) })
        check(media.type.isAssignableFrom(regular))
    }

    fun accepts(candidate: Any?) = state.isInstance(candidate)

    /** Leave protected media, ads, notices, polls and quote chains in X's renderer. */
    fun bind(value: Any, video: HostVideo? = null): Pair<Post, PostEvents>? {
        if (nativeOnly.any { it.get(value) != null }) return null
        val user = author.get(value) ?: return null
        val regularMedia = media.get(value)
        val originals: List<*> = if (regularMedia == null) emptyList<Any>() else {
            if (!regular.isInstance(regularMedia)) return null
            val protection = sensitive.get(regularMedia)
            if (protection != null && (covered.get(protection) as Collection<*>).isNotEmpty()) return null
            images.get(regularMedia) as List<*>
        }
        val clip = if (video != null && regularMedia != null && originals.size == 1) {
            video.aspect(regularMedia, originals.single())
        } else null
        val photos = if (clip != null) emptyList() else originals.map {
            if (!photo.isInstance(it)) return null
            if (!available.getBoolean(availability.get(it) ?: return null)) return null
            val restriction = warning.get(it)
            if (restriction != null && restricted.call(restriction) == true) return null
            val src = url.get(it) as? String ?: return null
            if (!src.startsWith("https://")) return null
            Photo(src, width.getLong(it).toInt(), height.getLong(it).toInt(), alt.get(it) as? String ?: "")
        }
        val bounds = range.get(value)
        val copy = displayText(text.get(value) as? String ?: "", bounds?.let(start::getInt),
            bounds?.let(end::getInt), originals.isNotEmpty())
        if (photos.isEmpty() && clip == null && copy.isBlank()) return null
        val buttons = bar.get(value)
        val selected = mutableMapOf<Action, Any>()
        val counters = mutableMapOf<Action, Counter>()
        if (buttons != null) for (item in entries.get(buttons) as Iterable<*>) {
            if (!entry.isInstance(item)) continue
            val raw = (actionType.get(item) as Enum<*>).name
            val kind = com.eggfine.xgo.feed.actionType(raw) ?: continue
            selected[kind] = checkNotNull(item)
            counters[kind] = Counter(count.get(item) as? Long, isSelected(raw), enabled.getBoolean(item))
        }
        val screenName = handle.call(user) as? String ?: ""
        val post = Post(
            number.getLong(id.get(value)), (name.call(user) as? String).orEmpty().ifBlank { screenName },
            screenName, avatar.call(user) as? String, instant.get(value)?.let { millis.call(it) as Long } ?: 0,
            copy, more.getBoolean(value), photos, counters, clip,
        )
        val events = sink.get(value) ?: return null
        val interactions = buttons?.let(send::get)
        val dispatch = PostEvents { kind, index, source ->
            when (kind) {
                Action.OPEN -> host.click.call(events, open)
                Action.AUTHOR -> host.click.call(events, profileClick.newInstance(user, false, false))
                Action.PHOTO -> originals.getOrNull(index)?.let {
                    host.click.call(events, photoClick.newInstance(it, null, false, false))
                }
                else -> if (interactions != null && counters[kind]?.enabled == true) {
                    host.click.call(interactions, click.newInstance(selected[kind], source.resources))
                }
            }
        }
        return post to dispatch
    }
}

/** Use the same Coil singleton, lifecycle and memory cache as X. */
internal class TimelineImages(host: HostCompose) : PostImages {
    private val builder = host.type("coil3.request.e")
    private val newRequest = builder.getConstructor(Context::class.java)
    private val data = builder.getField("c")
    private val targetField = builder.getField("d")
    private val targetType = host.type("coil3.target.ImageViewTarget").getConstructor(ImageView::class.java)
    private val build = builder.getMethod("a")
    private val global = host.type("coil3.u").getMethod("a", Context::class.java)
    private val enqueue = global.returnType.getMethod("a", build.returnType)
    private val dispose = enqueue.returnType.getMethod("dispose")

    init {
        check(data.type == Any::class.java && targetField.type.isAssignableFrom(targetType.declaringClass))
        check(build.returnType == host.type("coil3.request.i"))
    }

    override fun load(target: ImageView, url: String): () -> Unit {
        val request = newRequest.newInstance(target.context)
        data.set(request, url)
        targetField.set(request, targetType.newInstance(target))
        val ticket = enqueue.call(global.call(null, target.context), build.call(request))
        return { dispose.call(ticket) }
    }
}
