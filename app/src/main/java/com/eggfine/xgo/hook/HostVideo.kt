package com.eggfine.xgo.hook

import com.eggfine.xgo.feed.cropVideo

/**
 * Use the composable X calls for a timeline media row. Keep its presenter,
 * player, autoplay registration, audio preferences and media click callbacks.
 * No stream URLs, secondary player or independent playback lifecycle.
 */
internal class HostVideo(private val host: HostCompose) {
    private val obj = Any::class.java
    private val bool = java.lang.Boolean.TYPE
    private val float = java.lang.Float.TYPE
    private val post = host.type("com.x.urt.items.post.z6")
    private val state = post.getField("v")
    private val events = post.getField("d0")
    private val regular = host.type("com.x.urt.items.post.media.x0")
    private val preroll = regular.getField("h")
    private val clip = host.type("com.x.models.y4")
    private val item = host.type("com.x.models.c5")
    private val gif by lazy { host.type("com.x.models.s4") }
    private val picture by lazy { host.type("com.x.models.v4") }
    private val mediaAvailable by lazy { item.getMethod("i") }
    private val mediaWarning by lazy { item.getMethod("j") }
    private val availability = clip.getField("l")
    private val available = availability.type.getField("a")
    private val warning = clip.getField("o")
    private val blocked = warning.type.getMethod("a")
    private val size = clip.getField("g")
    private val ratio = size.type.getMethod("a")
    private val scale = host.type("androidx.compose.ui.layout.r")
    private val scales = host.type("androidx.compose.ui.layout.q")
    private val crop = checkNotNull(scales.getField("b").get(null))
    private val fit = checkNotNull(scales.getField("c").get(null))
    private val fixed = host.type("com.x.ui.common.media.u1").getConstructor(float, scale)
    private val gallery by lazy { host.type("com.x.ui.common.media.t1").getField("a").get(null) }
    private val media = host.type("com.x.composer.ui.f2")
    private val create = media.getConstructor(obj, bool, obj, bool, obj, obj, obj, java.lang.Byte.TYPE)
    private val invoke = host.type("kotlin.jvm.functions.Function2").getMethod("invoke", obj, obj)

    init {
        check(state.type.isAssignableFrom(regular) && events.type == host.click.declaringClass)
        check(clip.superclass == host.type("com.x.models.c5"))
        check(availability.type == host.type("com.x.models.media.a2") && available.type == bool)
        check(warning.type == host.type("com.x.models.media.e4") && blocked.returnType == bool)
        check(size.type == host.type("com.x.models.media.b") && ratio.returnType == float)
        check(scale.isInstance(fit) && scale.isInstance(crop) && crop !== fit)
        check(host.type("com.x.ui.common.media.z1").isAssignableFrom(fixed.declaringClass))
        check(invoke.declaringClass.isAssignableFrom(media) && media.getField("a").type == java.lang.Byte.TYPE)
        // R8 merges several lambdas into f2. Verify its media entry point as well as its constructor.
        val row = host.type("com.x.ui.common.post.e").declaredMethods.single {
            it.name == "a" && it.parameterCount == 30 && it.returnType == Void.TYPE
        }.parameterTypes
        check(row[0] == host.type("com.x.media.playback.ui.y0") && row[4] == state.type)
        check(row[21] == host.type("com.x.urt.items.post.l") && row[22].isAssignableFrom(fixed.declaringClass))
        check(row[25] == host.type("androidx.compose.runtime.Composer"))
    }

    fun aspect(mediaState: Any, item: Any?): Float? {
        if (!clip.isInstance(item) || !regular.isInstance(mediaState) || preroll.get(mediaState) != null) return null
        if (!available.getBoolean(availability.get(item) ?: return null)) return null
        if (warning.get(item)?.let { blocked.call(it) == true } == true) return null
        return (ratio.call(size.get(item) ?: return null) as Float).takeIf { it.isFinite() && it > 0f }
    }

    fun supportsAlbum(items: List<*>): Boolean = items.isNotEmpty() && items.all { media ->
        (clip.isInstance(media) || gif.isInstance(media) || picture.isInstance(media)) &&
            mediaAvailable.call(media)?.let(available::getBoolean) == true &&
            mediaWarning.call(media)?.let { blocked.call(it) } != true
    }

    fun prepareAlbum(value: Any): (Any) -> Unit {
        val draw = create.newInstance(value, false, checkNotNull(events.get(value)), true,
            checkNotNull(state.get(value)), null, checkNotNull(gallery), 4.toByte())
        return { composer -> invoke.call(draw, composer, 1) }
    }
    /** Resolve everything before opening a Compose group so an incompatible post can stay native. */
    fun prepare(value: Any, aspect: Float, width: Int, height: Int): (Any) -> Unit {
        require(width > 0 && height > 0)
        val page = width.toFloat() / height
        val mode = fixed.newInstance(page, if (cropVideo(aspect, page)) crop else fit)
        // Same media branch as the timeline, with no text padding or expandable card container.
        val draw = create.newInstance(value, false, checkNotNull(events.get(value)), true,
            checkNotNull(state.get(value)), null, mode, 4.toByte())
        return { composer -> invoke.call(draw, composer, 1) }
    }
}
