package com.eggfine.xgo.hook

import com.eggfine.xgo.*
import java.lang.reflect.Field
import java.net.URI
import java.util.WeakHashMap

/** Match post registrations, never headers, carousels, ads guessed from words or loading sentinels. */
internal class TimelineSource(host: HostCompose) {
    private val lambda = host.type("androidx.compose.runtime.internal.g")
    private val body = lambda.getField("c")
    private val normal = host.type("com.x.urt.ui.r1").getField("b")
    private val timeline = host.type("com.x.models.timelines.items.m1")
    private val thread = runCatching {
        val row = host.type("com.x.urt.ui.module.l")
        check(host.type(FUNCTION3).isAssignableFrom(row))
        check(row.getField("m").type == host.type("com.x.models.timelines.items.d1"))
        check(row.getField("l").type == host.type("com.x.urt.ui.x1"))
        row.getField("b").also { check(it.type == normal.type) }
    }.getOrNull()
    init { check(normal.type.isAssignableFrom(timeline)) }

    fun model(content: Any?): Any? {
        if (!lambda.isInstance(content)) return null
        val callback = body.get(content) ?: return null
        val field: Field = when {
            normal.declaringClass.isInstance(callback) -> normal
            thread?.declaringClass?.isInstance(callback) == true -> thread
            else -> return null
        }
        return field.get(callback)?.takeIf(timeline::isInstance)
    }
}

/** Per-process, immutable rules. Cache only the decision for each weakly held post. */
internal class TimelineFilter(private val host: HostCompose, private val rules: FeedFilters,
                              private val report: SessionReport?) {
    private val source = TimelineSource(host)
    private val promoted = if (rules.ads) runCatching {
        host.type("com.x.models.timelines.items.m1").getField("e").also {
            check(it.type == host.type("com.x.models.jf"))
        }
    }.getOrNull() else null
    private val facts = if (rules.content) runCatching { TimelineFacts(host) }.getOrNull() else null
    val adsReady get() = promoted != null
    val contentReady get() = facts != null
    private val decisions = Lane.entries.associateWith { WeakHashMap<Any, Boolean>() }

    init { check(adsReady || contentReady) }

    @Synchronized
    fun hidden(content: Any?, lane: Lane): Boolean {
        val rule = rules[lane]
        if (!rule.active) return false
        val item = source.model(content) ?: return false
        val cache = decisions.getValue(lane)
        cache[item]?.let { return it }
        val match = when {
            Hide.PROMOTED in rule.hidden && promoted?.get(item) != null -> FilterHit.AD
            rule.needsContent -> facts?.classify(item, rule)
            else -> null
        }
        if (match != null) report?.hit(if (match == FilterHit.AD) Metric.ADS else Metric.FILTERED)
        return (match != null).also { cache[item] = it }
    }
}

/** A changed post schema must not disable the independent sponsored marker check. */
private class TimelineFacts(private val host: HostCompose) {
    private fun type(relative: String) = host.type("com.x.models.$relative")
    private val timeline = type("timelines.items.m1")
    private val data = timeline.getField("a").also { check(it.type == type("p6")) }
    private val post = type("s1")
    private val canonical = post.getField("b").also { check(it.type == type("w0")) }
    private val quote = post.getField("c").also { check(it.type == data.type) }
    private val repost = post.getField("d").also { check(it.type == type("u8")) }
    private val author = canonical.type.getField("f")
    private val handle = type("zi").getMethod("F")
    private val text = canonical.type.getField("b")
    private val reply = canonical.type.getField("i")
    private val quotedId = canonical.type.getField("B")
    private val card = canonical.type.getField("g")
    private val article = canonical.type.getField("r")
    private val media = canonical.type.getField("d")
    private val picture = type("v4")
    private val video = type("y4")
    private val gif = type("s4")
    private val entities = canonical.type.getField("e")
    private val urls = entities.type.getField("a")
    private val expanded = type("text.m1").getField("b")

    init {
        check(text.type == String::class.java && handle.returnType == text.type)
        check(handle.declaringClass.isAssignableFrom(author.type))
        check(List::class.java.isAssignableFrom(media.type) && List::class.java.isAssignableFrom(urls.type))
        check(reply.type == Long::class.javaObjectType && quotedId.type == type("h6"))
    }

    fun classify(item: Any, rule: FeedRule): FilterHit? {
        val context = data.get(item)?.takeIf(post::isInstance) ?: return null
        val value = canonical.get(context) ?: return null
        val files = (media.get(value) as? List<*>).orEmpty()
        val links = if (Hide.LINKS in rule.hidden || Words.DOMAINS in rule.words) {
            val list = entities.get(value)?.let(urls::get) as? List<*>
            list.orEmpty().mapNotNull {
                if (!expanded.declaringClass.isInstance(it)) null
                else (expanded.get(it) as? String)?.let { address -> runCatching { URI(address).host }.getOrNull() }
            }
        } else emptyList()
        val name = if (Words.AUTHORS in rule.words || Words.EXEMPT in rule.words) {
            author.get(value)?.let { handle.call(it) as? String }.orEmpty()
        } else ""
        return rule.match(PostFacts(
            repost = repost.get(context) != null, quote = quote.get(context) != null || quotedId.get(value) != null,
            reply = reply.get(value) != null, photo = files.any(picture::isInstance),
            video = files.any { video.isInstance(it) || gif.isInstance(it) },
            other = files.isNotEmpty() || card.get(value) != null || article.get(value) != null,
            text = (text.get(value) as? String).orEmpty(), handle = name, hosts = links,
        ))
    }
}
