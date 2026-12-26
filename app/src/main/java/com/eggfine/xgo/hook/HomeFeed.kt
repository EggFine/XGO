package com.eggfine.xgo.hook

import com.eggfine.xgo.*
import com.eggfine.xgo.feed.FeedNavigation
import io.github.libxposed.api.XposedInterface
import io.github.libxposed.api.XposedModule
import java.lang.ref.WeakReference
import java.lang.reflect.InvocationTargetException
import java.lang.reflect.Method
import java.lang.reflect.Proxy
import java.util.WeakHashMap
import java.util.concurrent.atomic.AtomicBoolean

/**
 * X builds its home timeline in a scoped LazyList DSL. Intercept only this list,
 * not LazyColumn, the post renderer or any global scroll/gesture implementation.
 */
internal class HomeFeed @JvmOverloads constructor(
    private val host: HostCompose, private val style: FeedStyle,
    private val settings: ModuleSettings = ModuleSettings(feed = style),
    private val stats: SessionReport? = null,
) {
    private val list = host.target(UiSite.FEED)
    private val builder = host.type("com.x.urt.ui.o1")
    private val kind = builder.getDeclaredField("g").apply { isAccessible = true }
    private val scope = host.type("androidx.compose.foundation.lazy.e0")
    private val item = scope.getMethod("a", Any::class.java, Any::class.java, host.type(FUNCTION3))
    private val key = host.type("com.x.urt.ui.x1")
    private val itemClass = host.type("com.x.models.timelines.items.m1")
    private val standard = host.type("com.x.urt.ui.k0")
    private val filter = if (settings.filters.active) runCatching {
        TimelineFilter(host, settings.filters, stats)
    }.getOrNull() else null
    private val blank by lazy {
        val unit = host.type("kotlin.Unit").getField("a").get(null)
        hostProxy(host.type(FUNCTION3)) { _, _ -> unit }
    }
    private var renderer = if (style != FeedStyle.ORIGINAL || settings.downloads.enabled) runCatching {
        FeedRenderer(host, style, settings, stats)
    }.getOrNull() else null
    private val pager = if (style == FeedStyle.PAGES && renderer != null) runCatching { FeedSnap(host) }.getOrNull() else null
    private val reported = AtomicBoolean()
    private val fallback = AtomicBoolean()
    private class Cached(block: Any, owner: FeedNavigation?) {
        val wrapper = WeakReference(block)
        val navigation = WeakReference(owner)
    }
    private val wrappers = WeakHashMap<Any, Cached>()

    init {
        check(style != FeedStyle.ORIGINAL || settings.filters.active || settings.downloads.enabled)
        check(kind.type == host.type("com.x.models.timelines.u") && kind.type.isEnum)
        check(kind.type.getDeclaredField("FOR_YOU").isEnumConstant)
        check(kind.type.getDeclaredField("FOLLOWING").isEnumConstant)
        check(list.parameterTypes[3].isAssignableFrom(builder))
        check(list.parameterTypes[3] == host.click.declaringClass)
        check(scope.isInterface && item.returnType == Void.TYPE)
        check(scope.methods.filterNot { java.lang.reflect.Modifier.isStatic(it.modifiers) }
            .all { it.returnType == Void.TYPE })
        check(standard.getDeclaredField("d").type == host.type("com.x.urt.ui.q"))
        check(key.interfaces.contains(host.type("com.x.urt.ui.y1")))
    }

    fun install(module: XposedModule, log: (String) -> Unit): Boolean {
        fun report(t: Throwable) {
            stats?.hit(Metric.ERRORS)
            if (fallback.compareAndSet(false, true)) log("event=feed_fallback reason=${t.javaClass.simpleName}")
        }
        if (style == FeedStyle.PAGES && pager == null) renderer = null
        runCatching { renderer?.install(module, log, ::report) }.onFailure { renderer = null; report(it) }
        if (renderer == null && filter == null) return false
        val chrome = if (pager != null && renderer != null) runCatching {
            HomeChrome(host, ::report).also { it.install(module) }
        }.onFailure { log("event=feed_controls_skipped reason=${it.javaClass.simpleName}") }.getOrNull() else null
        module.hook(list).setId("xgo.feed.home")
            .setExceptionMode(XposedInterface.ExceptionMode.DEFAULT)
            .intercept { chain ->
                val block = chain.getArg(3)
                if (block?.javaClass != builder) return@intercept chain.proceed()
                val lane = Lane.from((kind.get(block) as? Enum<*>)?.name) ?: return@intercept chain.proceed()
                if (renderer == null && !settings.filters[lane].active) return@intercept chain.proceed()
                val args = runCatching {
                    chain.args.toTypedArray().also { a ->
                        a[3] = wrapped(checkNotNull(block), lane, chrome?.forList(a[0]), log, ::report)
                        if (renderer != null) pager?.configure(a)
                    }
                }.onFailure(::report).getOrNull()
                if (args == null) chain.proceed() else chain.proceed(args)
            }
        if (settings.filters.ads) stats?.matched(Capability.ADS, filter?.adsReady == true)
        if (settings.filters.content) stats?.matched(Capability.FILTER, filter?.contentReady == true)
        if (style != FeedStyle.ORIGINAL) stats?.matched(Capability.FEED, renderer != null)
        if (settings.downloads.enabled) stats?.matched(Capability.MEDIA, renderer?.canSave == true)
        log("event=feature_ready feature=feed style=$style filter=${filter != null}")
        return renderer != null
    }

    // A fresh lambda on every recomposition invalidates the host's lazy item provider.
    // Neither the callbacks nor the backing list should be retained after the host drops them.
    @Synchronized
    private fun wrapped(block: Any, lane: Lane, navigation: FeedNavigation?, log: (String) -> Unit, report: (Throwable) -> Unit): Any {
        wrappers[block]?.takeIf { it.navigation.get() === navigation }?.wrapper?.get()?.let { return it }
        val wrapper = hostProxy(list.parameterTypes[3]) { _, params ->
            val target = checkNotNull(params[0])
            val events = ArrayList<Emission>()
            val recorder = hostProxy(scope) { method, args ->
                events.add(Emission(method, args))
                null
            }
            // The collector never writes to X's scope. If planning fails the original
            // registrations can be used unchanged, without duplicate keys.
            val result = try {
                host.click.call(block, recorder)
            } catch (e: ClassCastException) {
                report(e)
                return@hostProxy host.click.call(block, target)
            }
            val output = runCatching { decorate(events, lane, navigation, report) }.onFailure(report).getOrDefault(events)
            if (output !== events && reported.compareAndSet(false, true)) log("event=feed_rendered style=$style")
            output.forEach { it.method.call(target, *it.args) }
            result
        }
        wrappers[block] = Cached(wrapper, navigation)
        return wrapper
    }

    private class Emission(val method: Method, val args: Array<out Any?>) {
        fun replacing(content: Any) = Emission(method, arrayOf(args[0], args[1], content))
    }

    private fun decorate(events: List<Emission>, lane: Lane, navigation: FeedNavigation?, report: (Throwable) -> Unit): List<Emission> {
        val render = renderer
        val classifier = filter
        val output = events.toMutableList()
        val visible = ArrayList<Int>(events.size)
        val posts = BooleanArray(events.size)
        for ((i, call) in events.withIndex()) {
            val eligible = call.method == item && key.isInstance(call.args[0])
            if (eligible && classifier != null && runCatching { classifier.hidden(call.args[2], lane) }
                    .onFailure(report).getOrDefault(false)) {
                output[i] = call.replacing(blank)
                continue
            }
            if (eligible && render != null) posts[visible.size] = runCatching {
                if (style != FeedStyle.GRID) render.isPostContent(call.args[2], itemClass)
                else (call.args[1] === itemClass || standard.isInstance(call.args[1])) && render.isPostContent(call.args[2])
            }.onFailure(report).getOrDefault(false)
            visible.add(i)
        }
        if (render == null) return output
        val slots = (if (style == FeedStyle.ORIGINAL) FeedStyle.READER else style).plan(posts.copyOf(visible.size))
        for ((i, index) in visible.withIndex()) {
            val call = events[index]
            output[index] = when (slots[i]) {
                FeedSlot.NATIVE -> call
                FeedSlot.COMPANION -> call.replacing(render.empty)
                FeedSlot.CARD -> call.replacing(render.row(call.args, null, report, navigation))
                FeedSlot.PAIR -> call.replacing(render.row(call.args, events[visible[i+1]].args, report))
            }
        }
        return output
    }
}

internal const val FUNCTION3 = "kotlin.jvm.functions.Function3"

internal fun Method.call(receiver: Any?, vararg args: Any?): Any? = try {
    invoke(receiver, *args)
} catch (exception: InvocationTargetException) {
    throw exception.targetException
}

internal fun hostProxy(type: Class<*>, body: (Method, Array<out Any?>) -> Any?): Any {
    require(type.isInterface)
    return Proxy.newProxyInstance(type.classLoader, arrayOf(type)) { proxy, method, args ->
        when (method.name) {
            "equals" -> proxy === args?.firstOrNull()
            "hashCode" -> System.identityHashCode(proxy)
            "toString" -> "XGO.Feed"
            else -> body(method, args ?: emptyArray())
        }
    }
}
