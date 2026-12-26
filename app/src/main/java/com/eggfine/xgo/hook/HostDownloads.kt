package com.eggfine.xgo.hook

import com.eggfine.xgo.DownloadOptions
import com.eggfine.xgo.SessionReport
import com.eggfine.xgo.feed.*

/** Accept only visible, public media with a known representation. Never load a network model. */
internal class HostDownloads(private val host: HostCompose, private val options: DownloadOptions, private val stats: SessionReport?) {
    private fun type(name: String) = host.type("com.x.$name")
    private val post = type("urt.items.post.z6")
    private val owner = post.getField("g")
    private val privateUser = type("models.zi").getMethod("q")
    private val media = post.getField("v")
    private val regular = type("urt.items.post.media.x0")
    private val contents = regular.getField("a")
    private val sensitive = regular.getField("m")
    private val covered = sensitive.type.getField("a")
    private val preroll = regular.getField("h")
    private val disclosures = post.getField("H0").also { check(List::class.java.isAssignableFrom(it.type)) }
    private val photo = type("models.v4")
    private val address = photo.getField("c")
    private val video = type("models.y4")
    private val allowed = video.getField("j")
    private val streams = video.getField("e")
    private val variant = type("models.media.e3")
    private val url = variant.getField("a")
    private val rate = variant.getField("b")
    private val mime = variant.getField("c")
    private val item = type("models.c5")
    private val access = item.getMethod("i")
    private val available = access.returnType.getField("a")
    private val restriction = item.getMethod("j")
    private val flagged = restriction.returnType.getMethod("a")
    private val excluded = listOf("r", "v0", "H", "J", "K", "K0", "L0").map(post::getField)

    init {
        check(privateUser.returnType == java.lang.Boolean.TYPE && allowed.type == privateUser.returnType)
        check(media.type.isAssignableFrom(regular) && item.isAssignableFrom(video) && item.isAssignableFrom(photo))
        check(address.type == String::class.java && url.type == address.type && mime.type == url.type)
        check(rate.type == Int::class.javaObjectType && List::class.java.isAssignableFrom(streams.type))
    }

    fun files(value: Any): List<SaveFile> {
        if (!post.isInstance(value) || excluded.any { it.get(value) != null } ||
            !(disclosures.get(value) as? List<*>).isNullOrEmpty()) return emptyList()
        val data = media.get(value)?.takeIf(regular::isInstance) ?: return emptyList()
        if (preroll.get(data) != null || privateUser.call(owner.get(value) ?: return emptyList()) != false) return emptyList()
        val protection = sensitive.get(data)
        if (protection != null && (covered.get(protection) as Collection<*>).isNotEmpty()) return emptyList()
        return (contents.get(data) as List<*>).mapIndexedNotNull { index, model ->
            if (!item.isInstance(model)) return@mapIndexedNotNull null
            if (!available.getBoolean(access.call(model) ?: return@mapIndexedNotNull null)) return@mapIndexedNotNull null
            if (restriction.call(model)?.let { flagged.call(it) } == true) return@mapIndexedNotNull null
            when {
                options.photos && photo.isInstance(model) ->
                    MediaSource.photo(address.get(model) as String, options.original, index)
                options.videos && video.isInstance(model) && allowed.getBoolean(model) -> {
                    val choices = (streams.get(model) as List<*>).filter(variant::isInstance).mapNotNull {
                        val link = url.get(it) as? String ?: return@mapNotNull null
                        ClipVariant(link, mime.get(it) as? String ?: "", rate.get(it) as? Int ?: 0)
                    }
                    MediaSource.movie(choices, index)
                }
                else -> null
            }
        }
    }

    fun menu(value: Any): SaveMenu? = files(value).takeIf { it.isNotEmpty() }?.let {
        SaveMenu(it, options.batch, stats)
    }
}
