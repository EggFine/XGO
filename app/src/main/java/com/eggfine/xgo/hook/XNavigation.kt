package com.eggfine.xgo.hook

import android.util.Log
import com.eggfine.xgo.Navigation
import com.eggfine.xgo.hook.HostCompose.Companion.COMPOSER
import com.eggfine.xgo.hook.HostCompose.Companion.FUNCTION0
import com.eggfine.xgo.hook.HostCompose.Companion.FUNCTION1
import com.eggfine.xgo.hook.HostCompose.Companion.MODIFIER
import com.eggfine.xgo.navigation.NavigationBarView
import com.eggfine.xgo.navigation.SearchTitle
import com.eggfine.xgo.navigation.Tab
import com.eggfine.xgo.navigation.night
import io.github.libxposed.api.XposedInterface
import io.github.libxposed.api.XposedModule
import java.lang.ref.WeakReference
import java.lang.reflect.Method
import java.util.concurrent.atomic.AtomicBoolean

/** Signatures below are for X 312542001 only. Never modify the shared landing state. */
internal class XNavigation(
    private val module: XposedModule,
    private val options: Navigation,
    loader: ClassLoader,
) {
    private val host = HostCompose(loader)
    private val state = host.type(STATE)
    private val copy = state.getDeclaredConstructor(
        Map::class.java, Integer.TYPE, java.lang.Boolean.TYPE, LinkedHashMap::class.java,
    ).apply { isAccessible = true }
    private val accounts = state.field("a")
    private val avatar = state.field("b")
    private val communities = state.field("c")
    private val items = state.field("d")
    private val count = host.type("com.x.main.api.landing.o1").field("a")
    private val unread = host.type("com.x.main.api.landing.o1").field("b")
    private var homeFab = WeakReference<Any>(null)
    private var binding: Binding? = null
    private val ready = AtomicBoolean()
    private val reported = AtomicBoolean()
    private val mounted = AtomicBoolean()
    private val renderedSearch = AtomicBoolean()

    private class Binding(
        val tabs: List<Tab>,
        val keys: Map<String, Any>,
        val tap: WeakReference<Any>,
        val hold: WeakReference<Any>,
        val post: WeakReference<Any>,
    )

    private fun Class<*>.field(name: String) = getDeclaredField(name).apply { isAccessible = true }

    fun install() {
        val root = host.target(
            MAIN, "h", 37, 0 to STATE, 13 to TAB, 15 to FUNCTION1, 16 to FUNCTION1,
            24 to FUNCTION0, 35 to COMPOSER, 36 to "int",
        )
        if (options.topSearch) {
            val logo = host.target(
                "kotlinx.collections.immutable.a", "i", 5, 0 to "boolean", 1 to "com.x.home.tabbed.refresh.s",
                2 to MODIFIER, 3 to COMPOSER, 4 to "int",
            )
            install(logo, "title") { chain ->
                host.render(chain.getArg(3), chain.getArg(2), ::SearchTitle) { }
                if (renderedSearch.compareAndSet(false, true)) event("title_rendered")
                null
            }
        }
        if (options.centerPost) installPost()
        install(root, "landing") { chain ->
            val change = runCatching { prepare(chain.args.toTypedArray()) }.getOrElse {
                report(it)
                null
            }
            if (change == null) chain.proceed() else chain.proceed(change)
        }
        // All hooks stay inert if any required lookup/registration fails partway through.
        ready.set(true)
        event("navigation_installed")
    }

    private fun installPost() {
        val classic = host.target(
            MAIN, "b", 8, 1 to STATE, 3 to TAB, 4 to FUNCTION1, 5 to FUNCTION1, 6 to COMPOSER,
        )
        // Keep the glass container c.c intact. It owns the backdrop, Haze and insets.
        val glassRow = host.target(
            GLASS, "g", 17, 1 to GLASS_SELECTION, 5 to "java.util.List", 10 to "int",
            14 to COMPOSER, 15 to "int", 16 to "int",
        )
        val glassIndicator = host.target(
            GLASS, "d", 8, 0 to "long", 2 to GLASS_SELECTION, 3 to "int",
            4 to "int", 5 to MODIFIER, 6 to COMPOSER, 7 to "int",
        )
        val home = host.target(
            "com.x.subscriptions.k", "k", 43, 3 to FAB, 38 to MODIFIER, 39 to COMPOSER,
        )
        val fab = host.target(
            "com.facebook.soloader.nativeloader.a", "a", 5, 0 to FAB, 1 to FUNCTION0,
            2 to MODIFIER, 3 to COMPOSER,
        )
        install(classic, "classic") { bar(it, glass = false) }
        install(glassRow, "glassRow") { bar(it, glass = true) }
        // X's original highlight divides by the number of destinations. Post is
        // an action, so only the replacement row knows the actual icon centers.
        install(glassIndicator, "glassSelection") { chain ->
            val model = binding
            if (model != null && model.available() && model.keys.size == chain.getArg(4)) null
            else chain.proceed()
        }
        install(home, "home") { chain ->
            homeFab = WeakReference(chain.getArg(3))
            chain.proceed()
        }
        install(fab, "fab") { chain ->
            val current = homeFab.get()
            if (current != null && current === chain.getArg(0) && binding?.post?.get() != null) null
            else chain.proceed()
        }
    }

    private fun prepare(args: Array<Any?>): Array<Any?>? {
        val original = args[0] ?: return null
        val all = items.get(original) as LinkedHashMap<*, *>
        val visible = LinkedHashMap<Any, Any>()
        val badges = linkedMapOf<String, Tab>()
        val keys = linkedMapOf<String, Any>()
        for ((key, data) in all) {
            val name = (key as? Enum<*>)?.name ?: return null
            if (!options.visible(name)) continue
            if (data == null) return null
            visible[key] = data
            keys[name] = key
            badges[name] = Tab(name, count.getInt(data), unread.getBoolean(data))
        }
        if ("HOME" !in keys || keys.size < 2) return null
        if (options.centerPost) {
            val tabs = options.slots(keys.keys.toList()).map { badges[it] ?: Tab(it) }
            binding = Binding(tabs, keys, WeakReference(args[15]), WeakReference(args[16]), WeakReference(args[24]))
        }
        if (visible.size == all.size) return null
        args[0] = copy.newInstance(accounts.get(original), avatar.getInt(original), communities.getBoolean(original), visible)
        // A deep link can select a destination which has no visual slot.
        if (args[13] !in visible) args[13] = keys.getValue("HOME")
        return args
    }

    private fun Binding.available() = tap.get() != null && hold.get() != null && post.get() != null

    private fun bar(chain: XposedInterface.Chain, glass: Boolean): Any? {
        val model = binding ?: return chain.proceed()
        val click = model.tap.get() ?: return chain.proceed()
        val hold = model.hold.get() ?: return chain.proceed()
        val post = model.post.get() ?: return chain.proceed()
        val selected = if (glass) {
            val destinations = chain.getArg(5) as? List<*> ?: return chain.proceed()
            val index = chain.getArg(10) as? Int ?: return chain.proceed()
            destinations.getOrNull(index)
        } else chain.getArg(3)
        val current = selected as? Enum<*> ?: return chain.proceed()
        if (current.name !in model.keys) return chain.proceed()
        val composer = chain.getArg(if (glass) 14 else 6)
        host.render(composer, null, ::NavigationBarView) { view ->
            (view as NavigationBarView).bind(
                model.tabs, current.name, view.context.night, glass,
                onTap = { id ->
                    runCatching {
                        if (id == Navigation.POST) host.composePost.invoke(post)
                        else host.click.invoke(click, model.keys.getValue(id))
                    }.onFailure(::report)
                },
                onHold = { id ->
                    runCatching { host.click.invoke(hold, model.keys.getValue(id)) }.onFailure(::report)
                },
            )
        }
        if (mounted.compareAndSet(false, true)) event(if (glass) "glass_rendered" else "classic_rendered")
        return null
    }

    private fun install(method: Method, id: String, apply: (XposedInterface.Chain) -> Any?) {
        module.hook(method).setId("xgo.nav.$id")
            .setExceptionMode(XposedInterface.ExceptionMode.DEFAULT)
            .intercept { if (ready.get()) apply(it) else it.proceed() }
    }

    private fun event(value: String) {
        runCatching { module.log(Log.INFO, "XGO", "event=$value") }
    }

    private fun report(error: Throwable) {
        if (reported.compareAndSet(false, true)) event("navigation_fallback reason=${error.javaClass.simpleName}")
    }

    private companion object {
        const val MAIN = "com.x.main.e0"
        const val GLASS = "com.x.ui.common.glass.c"
        const val GLASS_SELECTION = "com.x.ui.common.glass.t0"
        const val STATE = "com.x.main.api.landing.z0"
        const val TAB = "com.x.navigation.ve"
        const val FAB = "com.x.composer.fab.p"
    }
}
