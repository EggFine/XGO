package com.eggfine.xgo.hook

import com.eggfine.xgo.*
import com.eggfine.xgo.feed.SaveButton
import com.eggfine.xgo.feed.FeedNavigation
import com.eggfine.xgo.feed.NavigationHandle
import com.eggfine.xgo.feed.PhotoPositions
import com.eggfine.xgo.feed.PostView
import com.eggfine.xgo.feed.attachmentHeight
import io.github.libxposed.api.XposedInterface
import io.github.libxposed.api.XposedModule
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Keep X's presenter and lazy keys. A CompositionLocal marks only the ordinary
 * home items emitted by HomeFeed, even when Compose restarts a child directly.
 * Details, search, threads, quotes and other lists receive no such marker.
 */
internal class FeedRenderer @JvmOverloads constructor(
    private val host: HostCompose, private val style: FeedStyle,
    private val settings: ModuleSettings = ModuleSettings(feed = style),
    private val stats: SessionReport? = null,
) {
    private fun type(name: String) = host.type(name)
    private val ui = "androidx.compose.ui."
    private val runtime = "androidx.compose.runtime."
    private val foundation = "androidx.compose.foundation."
    private val layout = foundation + "layout."
    private val int = Integer.TYPE
    private val float = java.lang.Float.TYPE
    private val bool = java.lang.Boolean.TYPE
    private val obj = Any::class.java
    private val modifier = type(ui + "Modifier")
    private val plain = checkNotNull(type(ui + "r").getField("a").get(null))
    private val unit = checkNotNull(type("kotlin.Unit").getField("a").get(null))
    private val f0 = type("kotlin.jvm.functions.Function0")
    private val f2 = type("kotlin.jvm.functions.Function2")
    private val f3 = type(FUNCTION3)
    private val invoke = f3.getMethod("invoke", obj, obj, obj)
    private val composer = type(runtime + "Composer")
    private val impl = type(runtime + "r0")
    private val read = impl.getMethod("m", type(runtime + "l2"))
    private val startKey = impl.getMethod("k0", int, obj)
    private val endKey = impl.getMethod("u", bool)
    private val lambda = type(runtime + "internal.g")
    private val block = lambda.getConstructor(int, bool, obj)
    private val blockBody = lambda.getField("c")
    private val post = type("com.x.urt.ui.r1")
    private val source = if (style == FeedStyle.GRID) null else TimelineSource(host)
    private val saving = if (settings.downloads.enabled) runCatching {
        HostDownloads(host, settings.downloads, stats)
    }.getOrNull() else null
    val canSave get() = saving != null
    private val gridPolicy = if (style == FeedStyle.GRID) GridPolicy(host, post) else null
    private val provided = type(runtime + "l2").getMethod("a", obj)
    private val provide = type(runtime + "i").getMethod("c", type(runtime + "m2"), f2, composer, int)
    private val marker = type(runtime + "i").getMethod("m", f0).call(null, hostProxy(f0) { _, _ -> null })
    private val measurePolicy = type(ui + "layout.e1")
    private val node = type(ui + "layout.n").getMethod("b", modifier, lambda, measurePolicy, composer, int)
    private val column = checkNotNull(type(layout + "d0").getField("a").get(null))
    // Place the optional native download action in the unused avatar gutter at the bottom.
    private val nativeOverlay = if (style == FeedStyle.ORIGINAL) {
        val bottomStart = type(ui + "b").getField("g").get(null)
        type(layout + "u").getMethod("c", type(ui + "d"), bool).call(null, bottomStart, false)
    } else null
    private val row = if (style == FeedStyle.GRID) type(layout + "l3").getField("a").get(null) else null
    private val pageHeight = if (style == FeedStyle.PAGES) type(foundation + "lazy.g").getField("b") else null
    private val pageWidth = pageHeight?.declaringClass?.getField("a")
    private val box = if (pageHeight != null) {
        val origin = type(ui + "b").getField("a").get(null)
        type(layout + "u").getMethod("c", type(ui + "d"), bool).call(null, origin, false)
    } else null
    private val center = if (pageHeight != null) {
        val align = type(ui + "b").getField("e").get(null)
        type(layout + "u").getMethod("c", type(ui + "d"), bool).call(null, align, false)
    } else null
    private val stateValue = pageHeight?.let { type(runtime + "o3").getMethod("getValue") }
    private val heightIn = pageHeight?.let { type(layout + "s3").getMethod("j", modifier, float, float) }
    private val localDensity = pageHeight?.let { type(ui + "platform.s1").getField("e").get(null) }
    private val density = pageHeight?.let { type(ui + "unit.d").getMethod("b") }
    private val width = type(layout + "s3").getMethod("g", modifier, float)
    private val padding = type(layout + "c").getMethod("F", modifier, float, float)
    private val background = type(foundation + "p").getMethod("k", java.lang.Long.TYPE, modifier)
    private val palette = type("com.x.xds.core.c").getField("a").get(null)
    private val light = type("com.x.xds.core.a").getField("a")
    // Supply X's own dark foreground + background pair only inside this item.
    // Fail open to the current theme if either color contract has drifted.
    private val night = if (pageHeight == null) null else runCatching {
        val colors = light.declaringClass
        val candidate = colors.getField("P").get(null)
        val surface = colors.getField("b").getLong(candidate) ushr 32
        check(!light.getBoolean(candidate) && surface ushr 24 == 255L && (surface and 0xffffffL) < 0x303030)
        candidate
    }.getOrNull()
    private val item = host.target(UiSite.FEED_ITEM)
    private val adapter = if (style == FeedStyle.ORIGINAL) null else PostAdapter(host)
    private val images by lazy { TimelineImages(host) }
    private val positions = PhotoPositions()
    private data class Frame(
        val width: Int, val height: Int, val dark: Boolean, val pageDp: Float, val hasNavigation: Boolean,
    )

    init {
        host.requireBridge()
        check(modifier.isInstance(plain) && f3.isAssignableFrom(post) && f2.isAssignableFrom(lambda))
        check(measurePolicy.isInstance(column))
        if (style == FeedStyle.GRID) check(measurePolicy.isInstance(row))
        if (pageHeight != null) {
            check(checkNotNull(stateValue).declaringClass.isAssignableFrom(pageHeight.type))
            check(pageWidth?.type == pageHeight.type && measurePolicy.isInstance(box))
        }
        check(listOf(width, padding, background).all { it.returnType == modifier })
        check(light.type == bool && read.parameterTypes[0].isInstance(palette))
        check(read.parameterTypes[0].isInstance(marker))
        check(f2.isInterface && f3.isInterface && composer.isAssignableFrom(impl))
    }

    fun install(module: XposedModule, log: (String) -> Unit, report: (Throwable) -> Unit) {
        val reported = AtomicBoolean()
        val video = if (style == FeedStyle.PAGES) runCatching { HostVideo(host) }
            .onFailure { log("event=video_skipped reason=${it.javaClass.simpleName}") }.getOrNull() else null
        val cards = if (style == FeedStyle.PAGES) runCatching { HostCard(host) }
            .onFailure(report).getOrNull() else null
        if (style == FeedStyle.PAGES) stats?.matched(Capability.VIDEO, video != null)
        if (adapter != null) checkNotNull(images)
        val videoReported = AtomicBoolean()
        module.hook(item).setId("xgo.feed.post")
            .setExceptionMode(XposedInterface.ExceptionMode.DEFAULT)
            .intercept { chain ->
                val state = chain.getArg(5) ?: return@intercept chain.proceed()
                if (adapter != null && !adapter.accepts(state)) return@intercept chain.proceed()
                val c = chain.getArg(6) ?: return@intercept chain.proceed()
                val frame = runCatching { read.call(c, marker) as? Frame }
                    .onFailure(report).getOrNull() ?: return@intercept chain.proceed()
                val save = runCatching { saving?.menu(state) }.onFailure(report).getOrNull()
                val bound = runCatching {
                    adapter?.bind(state, video, style == FeedStyle.PAGES, style == FeedStyle.READER)
                }.onFailure(report).getOrNull()
                if (bound == null) {
                    if (adapter != null && stats != null) {
                        val special = runCatching { adapter?.special(state) == true }.getOrDefault(false)
                        stats.hit(if (special) Metric.SPECIAL else Metric.NATIVE)
                    }
                    val result = chain.proceed()
                    if (save != null && style != FeedStyle.GRID) {
                        runCatching {
                            host.render(c, null, { SaveButton(it) }) { view ->
                                view.setOnClickListener { save.show(view, null) }
                            }
                        }.onFailure(report)
                    }
                    return@intercept result
                }
                val (model, events) = bound
                if (reported.compareAndSet(false, true)) log("event=post_layout style=$style")
                fun chrome(parent: Any, mod: Any?) {
                    host.render(parent, mod, { PostView(it) }) { view ->
                        (view as PostView).bind(model, style, frame.dark, frame.height, images, events, report,
                            frame.hasNavigation, positions, settings.controls, save)
                    }
                }
                val ratio = model.videoAspect
                val attachment = model.details.attachment
                if (attachment != null) {
                    val draw = runCatching {
                        check(frame.height > 0 && frame.pageDp > 0f)
                        checkNotNull(cards).prepare(checkNotNull(state), attachment, video)
                    }.onFailure(report).getOrNull() ?: return@intercept chain.proceed()
                    val density = frame.height / frame.pageDp
                    val h = attachmentHeight(frame.height, density, model.details.quotes.size) / density
                    val limit = checkNotNull(heightIn)
                    val whole = limit.call(null, width.call(null, chain.getArg(3) ?: plain, 1f), frame.pageDp, frame.pageDp)
                    val region = limit.call(null, width.call(null, plain, 1f), h, h)
                    val panel = padding.call(null, region, 12f, 12f)
                    layout(c, checkNotNull(whole), checkNotNull(box), 0x58474f41) { parent ->
                        layout(parent, checkNotNull(panel), checkNotNull(center), 0x58474f42) { holder ->
                            layout(holder, plain, column, 0x58474f43, draw)
                        }
                        chrome(parent, plain)
                    }
                } else if (ratio == null) chrome(c, chain.getArg(3))
                else {
                    val playback = runCatching {
                        checkNotNull(video).prepare(checkNotNull(state), ratio, frame.width, frame.height)
                    }.onFailure(report).getOrNull() ?: return@intercept chain.proceed()
                    val mod = chain.getArg(3) ?: plain
                    val page = heightIn!!.call(null, width.call(null, mod, 1f), frame.pageDp, frame.pageDp)
                    val backdrop = checkNotNull(background.call(null, 0xff000000L shl 32, page))
                    layout(c, backdrop, checkNotNull(box), 0x58474f30) { parent ->
                        playback(parent)
                        chrome(parent, plain)
                    }
                    if (videoReported.compareAndSet(false, true)) log("event=post_video_layout")
                }
                stats?.hit(Metric.RENDERED)
                null
            }
    }

    fun isPostContent(content: Any?, expected: Class<*>? = null): Boolean {
        if (expected != null) return expected.isInstance(source?.model(content))
        if (!lambda.isInstance(content)) return false
        val callback = blockBody.get(content) ?: return false
        if (!post.isInstance(callback)) return false
        return gridPolicy?.canPair(callback) != false
    }

    val empty = hostProxy(f3) { _, _ -> unit }

    private fun content(key: Int, draw: (Any) -> Unit): Any {
        val callback = hostProxy(f2) { _, args ->
            draw(checkNotNull(args[0]))
            unit
        }
        return block.newInstance(key, false, callback)
    }

    private fun layout(composer: Any, mod: Any, policy: Any, key: Int, children: (Any) -> Unit) {
        node.call(null, mod, content(key, children), policy, composer, 1)
    }

    fun row(first: Array<out Any?>, second: Array<out Any?>?, report: (Throwable) -> Unit,
            navigation: FeedNavigation? = null): Any =
        hostProxy(f3) { _, args ->
            val scope = checkNotNull(args[0])
            val composer = checkNotNull(args[1])
            val frame = runCatching {
                val colors = read.call(composer, palette)
                val height = if (pageHeight == null) 0 else {
                    (checkNotNull(stateValue).call(pageHeight.get(scope)) as Number).toInt()
                        .takeIf { it in 1 until Int.MAX_VALUE } ?: 0
                }
                val scale = if (density != null) density.call(read.call(composer, localDensity)) as Float else 1f
                check(scale.isFinite() && scale > 0f)
                val pixels = if (pageWidth == null) 0 else
                    (checkNotNull(stateValue).call(pageWidth.get(scope)) as Number).toInt()
                Frame(pixels, height, !light.getBoolean(colors), height / scale, navigation != null)
            }.getOrElse {
                report(it)
                invoke.call(first[2], *args)
                if (second != null) invoke.call(second[2], *args)
                return@hostProxy unit
            }
            draw(first, second, scope, composer, frame, navigation)
            unit
        }

    private fun draw(first: Array<out Any?>, second: Array<out Any?>?, scope: Any, c: Any, frame: Frame,
                     navigation: FeedNavigation?) {
        val fill = width.call(null, plain, 1f)
        val full = if (heightIn != null) {
            val page = heightIn.call(null, fill, frame.pageDp, Float.NaN)
            if (night == null) page else background.call(null, 0xff030303L shl 32, page)
        } else {
            val surface = (if (frame.dark) 0xff101418L else 0xfff1f3f6L) shl 32
            background.call(null, surface, fill)
        }

        fun post(slot: Array<out Any?>, target: Any) {
            startKey.call(target, 0x58474f21, slot[0])
            try {
                val value = provided.call(marker, frame)
                val native = content(0x58474f22) { inner -> invoke.call(slot[2], scope, inner, 1) }
                if (night == null) provide.call(null, value, native, target, 1)
                else {
                    val dark = provided.call(palette, night)
                    val marked = content(0x58474f40) { inner -> provide.call(null, value, native, inner, 1) }
                    provide.call(null, dark, marked, target, 1)
                }
            } finally {
                endKey.call(target, false)
            }
        }

        if (style == FeedStyle.ORIGINAL) {
            layout(c, plain, checkNotNull(nativeOverlay), 0x58474f50) { post(first, it) }
        } else if (second != null) {
            val pair = checkNotNull(padding.call(null, full, 5f, 4f))
            layout(c, pair, checkNotNull(row), 0x58474f23) { parent ->
                fun cell(slot: Array<out Any?>, fraction: Float, key: Int) {
                    val half = width.call(null, plain, fraction)
                    val tile = checkNotNull(padding.call(null, half, 4f, 0f))
                    layout(parent, tile, column, key) { post(slot, it) }
                }
                cell(first, .5f, 0x58474f24)
                cell(second, 1f, 0x58474f25)
            }
        } else {
            val padded = when (style) {
                FeedStyle.PAGES -> full
                FeedStyle.READER -> padding.call(null, full, 10f, 5f)
                else -> padding.call(null, full, 9f, 4f)
            }
            if (heightIn == null) {
                layout(c, checkNotNull(padded), column, 0x58474f28) { post(first, it) }
            } else {
                layout(c, checkNotNull(padded), checkNotNull(box), 0x58474f31) { parent ->
                    val viewport = heightIn.call(null, fill, frame.pageDp, Float.NaN)
                    layout(parent, checkNotNull(viewport), checkNotNull(center), 0x58474f39) { body ->
                        layout(body, plain, column, 0x58474f32) { post(first, it) }
                    }
                    if (navigation != null) {
                        host.render(parent, plain, { NavigationHandle(it) }) { (it as NavigationHandle).bind(navigation) }
                    }
                }
            }
        }
    }
}
