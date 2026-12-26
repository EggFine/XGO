package com.eggfine.xgo.hook

import com.eggfine.xgo.pageBottomInset
import com.eggfine.xgo.pageApproach
import com.eggfine.xgo.pageSnapOffset
import java.lang.ref.WeakReference
import java.util.WeakHashMap

/** Use X's own Compose animation clock, scroll state and suspendable fling behavior. */
internal class FeedSnap(host: HostCompose) {
    private val stateType = host.type("androidx.compose.foundation.lazy.q0")
    private val layoutInfo = stateType.getMethod("h")
    private val info = host.type("androidx.compose.foundation.lazy.y")
    private val visible = info.getField("n")
    private val endOffset = info.getField("p")
    private val afterContent = info.getField("t")
    private val measured = host.type("androidx.compose.foundation.lazy.z")
    private val offset = measured.getField("p")
    private val size = measured.getField("q")
    private val prefix = "androidx.compose.foundation.gestures.snapping."
    private val provider = host.type(prefix + "n")
    private val alignment = host.type(prefix + "o")
    private val start = checkNotNull(alignment.getField("c").get(null))
    private val constructor = host.type(prefix + "c").getConstructor(stateType, alignment)
    private val target = provider.getMethod("a", Float::class.javaPrimitiveType)
    private val approach = provider.getMethod("b", Float::class.javaPrimitiveType, Float::class.javaPrimitiveType)
    private val remember = host.type(prefix + "m").getMethod(
        "e", provider, host.type("androidx.compose.runtime.Composer"),
    )
    private val composerType = host.type("androidx.compose.runtime.r0")
    private val begin = composerType.getMethod("n0", Integer.TYPE)
    private val end = composerType.getMethod("u", java.lang.Boolean.TYPE)
    private val cache = WeakHashMap<Any, WeakReference<Any>>()
    private val insets = HomeInsets(host)

    init {
        check(start.toString() == "Start" && provider.isInterface)
        check(layoutInfo.returnType == info && visible.type == List::class.java)
        check(listOf(endOffset, afterContent, offset, size).all { it.type == Integer.TYPE })
        check(provider.isAssignableFrom(constructor.declaringClass))
        check(target.returnType == Float::class.javaPrimitiveType && approach.returnType == target.returnType)
        check(host.type("androidx.compose.foundation.gestures.a3").isAssignableFrom(remember.returnType))
    }

    @Synchronized
    private fun forList(state: Any): Any {
        cache[state]?.get()?.let { return it }
        val original = constructor.newInstance(state, start)
        val snap = hostProxy(provider) { method, args ->
            if (method != approach && method != target) return@hostProxy method.call(original, *args)
            val layout = layoutInfo.call(state)
            val viewport = endOffset.getInt(layout) - afterContent.getInt(layout)
            // Before-content padding may keep a completely scrolled-out item in the visible list.
            val first = (visible.get(layout) as? List<*>)?.firstOrNull {
                measured.isInstance(it) && size.getInt(it) > 0 && offset.getInt(it) + size.getInt(it) > 0
            }
            if (method == approach) {
                if (first == null) 0f else pageApproach(offset.getInt(first), size.getInt(first),
                    viewport, args[1] as Float)
            } else {
                val native = method.call(original, *args) as Float
                if (first == null) native else pageSnapOffset(offset.getInt(first), size.getInt(first), viewport, native)
            }
        }
        cache[state] = WeakReference(snap)
        return snap
    }

    fun configure(args: Array<Any?>) {
        val state = args[0]
        val composer = args[6]
        check(stateType.isInstance(state) && composerType.isInstance(composer))
        val snap = forList(checkNotNull(state))
        begin.call(composer, 0x58474f11)
        try {
            args[1] = insets.wrap(checkNotNull(args[1]), checkNotNull(composer))
            args[2] = checkNotNull(remember.call(null, snap, composer))
        } finally {
            end.call(composer, false)
        }
    }
}

/** The padding getters are evaluated at measurement time as X hides and reveals its bars. */
private class HomeInsets(host: HostCompose) {
    private val padding = host.type("androidx.compose.foundation.layout.a3")
    private val bottom = padding.getMethod("a")
    private val top = padding.getMethod("d")
    private val status = runCatching { StatusInset(host) }.getOrNull()
    private val bar = host.type("com.x.ui.common.g4").getMethod(
        "b", java.lang.Float.TYPE, Integer.TYPE, Integer.TYPE, host.type("androidx.compose.runtime.Composer"),
    )
    private val allowance = host.type("com.x.ui.common.y4").getField("c").getFloat(null)
    private val wrappers = WeakHashMap<Any, Padding>()
    private class Padding(base: Any, proxy: Any, val safeTop: Float) {
        val base = WeakReference(base)
        val proxy = WeakReference(proxy)
    }

    init {
        check(padding.isInterface && bottom.returnType == java.lang.Float.TYPE)
        check(padding.isAssignableFrom(bar.returnType) && allowance.isFinite() && allowance > 0f)
    }

    fun wrap(original: Any, composer: Any): Any {
        // Ask X for the same bottom insets without the optional FAB contribution.
        val base = checkNotNull(bar.call(null, 0f, 6, 0, composer))
        val safeTop = status?.read(composer, base) ?: 0f
        return withNavigation(original, base, safeTop)
    }

    @Synchronized
    private fun withNavigation(original: Any, base: Any, safeTop: Float): Any {
        wrappers[original]?.takeIf { it.base.get() === base && it.safeTop == safeTop }?.proxy?.get()?.let { return it }
        val proxy = hostProxy(padding) { method, args ->
            val value = method.call(original, *args)
            when (method) {
                bottom -> pageBottomInset(value as Float, bottom.call(base) as Float, allowance)
                top -> maxOf(value as Float, safeTop)
                else -> value
            }
        }
        wrappers[original] = Padding(base, proxy, safeTop)
        return proxy
    }
}

/** X's collapsing header can report a zero inset while the status bar is still drawn. */
private class StatusInset(host: HostCompose) {
    private val insets = host.type("androidx.compose.foundation.layout.z2")
        .getMethod("d", host.type("androidx.compose.runtime.Composer"))
    private val status = insets.returnType.getField("f")
    private val current = status.type.getMethod("e")
    private val pixels = current.returnType.getField("b")
    private val density = host.type("com.x.ui.common.e").getField("b")
    private val toDp = density.type.getMethod("f0", Integer.TYPE)

    init {
        check(pixels.type == Integer.TYPE && toDp.returnType == java.lang.Float.TYPE)
    }

    fun read(composer: Any, base: Any): Float {
        val bars = insets.call(null, composer)
        val top = pixels.getInt(current.call(status.get(bars)))
        return (toDp.call(density.get(base), top) as Float).coerceAtLeast(0f)
    }
}
