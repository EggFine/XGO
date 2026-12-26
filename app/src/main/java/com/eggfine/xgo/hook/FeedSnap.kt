package com.eggfine.xgo.hook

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
            // Skip the ballistic approach that would fly over intervening posts.
            // The final offset is calculated by the host from its actual visible items.
            when (method) {
                approach -> 0f
                target -> {
                    val native = method.call(original, *args) as Float
                    val layout = layoutInfo.call(state)
                    val first = (visible.get(layout) as? List<*>)?.firstOrNull()
                    if (measured.isInstance(first)) {
                        pageSnapOffset(offset.getInt(first), size.getInt(first),
                            endOffset.getInt(layout) - afterContent.getInt(layout), native)
                    } else native
                }
                else -> method.call(original, *args)
            }
        }
        cache[state] = WeakReference(snap)
        return snap
    }

    fun behavior(state: Any?, composer: Any?): Any {
        check(stateType.isInstance(state) && composerType.isInstance(composer))
        val snap = forList(checkNotNull(state))
        begin.call(composer, 0x58474f11)
        return try {
            checkNotNull(remember.call(null, snap, composer))
        } finally {
            end.call(composer, false)
        }
    }
}
