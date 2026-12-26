package com.eggfine.xgo.hook

import android.os.Handler
import android.os.Looper
import com.eggfine.xgo.feed.FeedNavigation
import com.eggfine.xgo.feed.NavigationHandle
import com.eggfine.xgo.feed.navigationOffset
import io.github.libxposed.api.XposedInterface
import io.github.libxposed.api.XposedModule
import java.lang.ref.WeakReference
import java.util.Collections
import java.util.WeakHashMap

/**
 * Pair the home app bar with its lazy state. Only the exact controllers of a
 * visible immersive page are eligible. Never change Android system bar flags.
 */
internal class HomeChrome(host: HostCompose, private val report: (Throwable) -> Unit) {
    private val scroll = host.target(UiSite.HOME_SCROLL)
    private val home = host.type("com.x.home.tabbed.q1")
    private val header = home.getMethod("d")
    private val top = host.type("androidx.compose.material3.we")
    private val limit = top.getField("a")
    private val collapsed = top.getMethod("a")
    private val position = top.getMethod("c", java.lang.Float.TYPE)
    private val local = host.type("com.x.ui.common.g4").getField("b").get(null)
    private val read = host.type("androidx.compose.runtime.r0").getMethod("m", host.type("androidx.compose.runtime.l2"))
    private val lower = host.type("com.x.ui.common.f4").getField("d")
    private val shown = lower.type.getMethod("isVisible")
    private val show = lower.type.getMethod("setVisible", java.lang.Boolean.TYPE)
    private val sessions = WeakHashMap<Any, Session>()
    private val tabs = runCatching { host.type("com.x.main.tabs.i0") }.getOrNull()
    private val delegate = runCatching { tabs?.getField("a")?.takeIf { it.type == lower.type } }.getOrNull()
    private val barTypes = listOfNotNull(tabs,
        runCatching { host.type("com.x.ui.common.glass.e1") }.getOrNull(),
        runCatching { host.type("com.x.ui.common.i4") }.getOrNull(),
    ).filter(lower.type::isAssignableFrom)
    private var active = WeakReference<Session>(null)
    private val main by lazy { Handler(Looper.getMainLooper()) }

    init {
        check(header.returnType == top && scroll.parameterTypes[1].isAssignableFrom(home))
        check(limit.type == java.lang.Float.TYPE && collapsed.returnType == limit.type)
        check(position.returnType == Void.TYPE && shown.returnType == java.lang.Boolean.TYPE)
        check(lower.type == host.type("com.x.ui.common.e4") && show.returnType == Void.TYPE)
    }

    fun install(module: XposedModule) {
        module.hook(scroll).setId("xgo.feed.controls")
            .setExceptionMode(XposedInterface.ExceptionMode.DEFAULT)
            .intercept { chain ->
                val state = chain.getArg(0)
                val behavior = chain.getArg(1)
                if (state != null && home.isInstance(behavior)) {
                    runCatching {
                        val bar = read.call(chain.getArg(2), local)?.let(lower::get)
                        bind(state, checkNotNull(header.call(behavior)), bar)
                    }.onFailure(report)
                }
                chain.proceed()
            }
        // Prevent a one-frame flash before layout when a reverse scroll or
        // fling requests expansion. The observer still handles inlined calls.
        runCatching {
            module.hook(position).setId("xgo.feed.headerOffset")
                .setExceptionMode(XposedInterface.ExceptionMode.DEFAULT)
                .intercept { chain ->
                    val session = active.get()
                    val receiver = chain.thisObject
                    if (session != null && receiver != null && session.topBar.get() === receiver &&
                        session.blockOffset(chain.getArg(0) as Float)) null else chain.proceed()
                }
        }.onFailure(report)
        barTypes.forEachIndexed { index, type ->
            runCatching {
                val setter = type.getDeclaredMethod("setVisible", java.lang.Boolean.TYPE)
                check(setter.returnType == Void.TYPE)
                module.hook(setter).setId("xgo.feed.barVisibility$index")
                    .setExceptionMode(XposedInterface.ExceptionMode.DEFAULT)
                    .intercept { chain ->
                        val session = active.get()
                        val receiver = chain.thisObject
                        if (session != null && receiver != null && session.ownsLower(receiver) &&
                            chain.getArg(0) == false) null else chain.proceed()
                    }
            }.onFailure(report)
        }
    }

    @Synchronized
    private fun bind(state: Any, appBar: Any, bottom: Any?) {
        val session = sessions.getOrPut(state) { Session() }
        session.topBar = WeakReference(appBar)
        session.bottomBar = WeakReference(bottom)
        session.actualBar = WeakReference(if (tabs?.isInstance(bottom) == true) delegate?.get(bottom) else null)
    }

    @Synchronized
    fun forList(state: Any?): FeedNavigation? = sessions[state]

    private inner class Session : FeedNavigation {
        var topBar = WeakReference<Any>(null)
        var bottomBar = WeakReference<Any>(null)
        var actualBar = WeakReference<Any>(null)
        override var visible = false
            private set
        private val buttons = Collections.newSetFromMap(WeakHashMap<NavigationHandle, Boolean>())
        private var owned = false
        private var failed = false
        private var lastFrame = -1L
        private val restore = Runnable {
            if (buttons.isEmpty() && owned) {
                owned = false
                visible = false
                // A neighboring home tab may already own the same bars.
                if (active.get() == null) runCatching { applyVisibility(true) }.onFailure(report)
            }
        }

        fun ownsLower(bar: Any) = bottomBar.get() === bar || actualBar.get() === bar

        fun blockOffset(requested: Float): Boolean {
            val min = topBar.get()?.let(limit::getFloat) ?: return false
            return requested != (navigationOffset(min, visible) ?: return false)
        }

        override fun attach(button: NavigationHandle) {
            main.removeCallbacks(restore)
            buttons.add(button)
            button.update(visible)
        }

        override fun detach(button: NavigationHandle) {
            buttons.remove(button)
            // Do not expose the controls between recycling two consecutive rows.
            if (buttons.isEmpty()) {
                if (active.get() === this) active.clear()
                if (owned) main.postDelayed(restore, 150)
            }
        }

        override fun toggle() {
            if (failed) return
            visible = !visible
            buttons.forEach { it.update(visible) }
            sync()
        }

        override fun onFrame(button: NavigationHandle) {
            if (failed || button.drawingTime == lastFrame) return
            lastFrame = button.drawingTime
            sync()
        }

        private fun sync() {
            if (active.get() !== this) active = WeakReference(this)
            runCatching { applyVisibility(visible) }.onSuccess { owned = true }.onFailure {
                failed = true
                active.clear()
                runCatching { applyVisibility(true) }
                report(it)
            }
        }

        private fun applyVisibility(expanded: Boolean) {
            // A reverse scroll or a top-bar toggle must not move the bottom bar.
            bottomBar.get()?.let { lowerBar ->
                if (shown.call(lowerBar) != true) show.call(lowerBar, true)
            }
            val bar = topBar.get() ?: return
            val minimum = limit.getFloat(bar)
            val offset = navigationOffset(minimum, expanded) ?: return
            val target = if (expanded) 0f else 1f
            if ((collapsed.call(bar) as Float) != target) position.call(bar, offset)
        }
    }
}
