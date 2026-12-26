package com.eggfine.xgo.hook

import com.eggfine.xgo.FeedSlot
import com.eggfine.xgo.FeedStyle
import com.eggfine.xgo.feed.FeedNavigation
import com.eggfine.xgo.plan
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
internal class HomeFeed(private val host: HostCompose, private val style: FeedStyle) {
    private val list = host.target(UiSite.FEED)
    private val builder = host.type("com.x.urt.ui.o1")
    private val kind = builder.getDeclaredField("g").apply { isAccessible = true }
    private val scope = host.type("androidx.compose.foundation.lazy.e0")
    private val item = scope.getMethod("a", Any::class.java, Any::class.java, host.type(FUNCTION3))
    private val key = host.type("com.x.urt.ui.x1")
    private val itemClass = host.type("com.x.models.timelines.items.m1")
    private val standard = host.type("com.x.urt.ui.k0")
    private val renderer = FeedRenderer(host, style)
    private val pager = if (style == FeedStyle.PAGES) FeedSnap(host) else null
    private val reported = AtomicBoolean()
    private val fallback = AtomicBoolean()
    private class Cached(block: Any, owner: FeedNavigation?) {
        val wrapper = WeakReference(block)
        val navigation = WeakReference(owner)
    }
    private val wrappers = WeakHashMap<Any, Cached>()

    init {
        check(style != FeedStyle.ORIGINAL)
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

    fun install(module: XposedModule, log: (String) -> Unit) {
        fun report(t: Throwable) {
            if (fallback.compareAndSet(false, true)) log("event=feed_fallback reason=${t.javaClass.simpleName}")
        }
        renderer.install(module, log, ::report)
        val chrome = if (pager != null) runCatching {
            HomeChrome(host, ::report).also { it.install(module) }
        }.onFailure { log("event=feed_controls_skipped reason=${it.javaClass.simpleName}") }.getOrNull() else null
        module.hook(list).setId("xgo.feed.home")
            .setExceptionMode(XposedInterface.ExceptionMode.DEFAULT)
            .intercept { chain ->
                val block = chain.getArg(3)
                if (block?.javaClass != builder || !style.appliesTo((kind.get(block) as? Enum<*>)?.name)) {
                    return@intercept chain.proceed()
                }
                val args = runCatching {
                    chain.args.toTypedArray().also { a ->
                        a[3] = wrapped(checkNotNull(block), chrome?.forList(a[0]), log, ::report)
                        pager?.configure(a)
                    }
                }.onFailure(::report).getOrNull()
                if (args == null) chain.proceed() else chain.proceed(args)
            }
        log("event=feature_ready feature=feed style=$style")
    }

    // A fresh lambda on every recomposition invalidates the host's lazy item provider.
    // Neither the callbacks nor the backing list should be retained after the host drops them.
    @Synchronized
    private fun wrapped(block: Any, navigation: FeedNavigation?, log: (String) -> Unit, report: (Throwable) -> Unit): Any {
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
            val output = runCatching { decorate(events, navigation, report) }.onFailure(report).getOrDefault(events)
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

    private fun decorate(events: List<Emission>, navigation: FeedNavigation?, report: (Throwable) -> Unit): List<Emission> {
        val posts = BooleanArray(events.size) { i ->
            val call = events[i]
            if (call.method != item || !key.isInstance(call.args[0])) return@BooleanArray false
            // X also gives real posts specialized recycling types. Check the
            // original model before applying a page instead of guessing by key.
            runCatching {
                if (style == FeedStyle.PAGES) renderer.isPostContent(call.args[2], itemClass)
                else (call.args[1] === itemClass || standard.isInstance(call.args[1])) &&
                    renderer.isPostContent(call.args[2])
            }.onFailure(report).getOrDefault(false)
        }
        if (!posts.any { it }) return events
        val slots = style.plan(posts)
        return events.mapIndexed { index, call ->
            when (slots[index]) {
                FeedSlot.NATIVE -> call
                FeedSlot.COMPANION -> call.replacing(renderer.empty)
                FeedSlot.CARD -> call.replacing(renderer.row(call.args, null, report, navigation))
                FeedSlot.PAIR -> call.replacing(renderer.row(call.args, events[index + 1].args, report))
            }
        }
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
