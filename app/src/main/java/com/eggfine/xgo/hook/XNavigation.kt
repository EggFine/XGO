package com.eggfine.xgo.hook

import android.util.Log
import com.eggfine.xgo.Navigation
import com.eggfine.xgo.SearchDestination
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
    private val landing = LandingActions(host::type)
    private val state = host.type(STATE)
    private val items = state.field("d")
    private val accounts by lazy { state.field("a") }
    private val avatar by lazy { state.field("b") }
    private val communities by lazy { state.field("c") }
    private val copy by lazy {
        state.getDeclaredConstructor(
            Map::class.java, Integer.TYPE, java.lang.Boolean.TYPE, LinkedHashMap::class.java,
        ).apply { isAccessible = true }
    }
    private val count = host.type("com.x.main.api.landing.o1").field("a")
    private val unread = host.type("com.x.main.api.landing.o1").field("b")
    private val explore by lazy {
        host.type(TAB).enumConstants?.single { (it as Enum<*>).name == Navigation.SEARCH }
    }
    private var homeFab = WeakReference<Any>(null)
    private var binding: Binding? = null
    private var onOwnProfile = false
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
        val hasSearchGesture: Boolean,
        val selected: String,
        val custom: Boolean,
    )

    private fun Class<*>.field(name: String) = getDeclaredField(name).apply { isAccessible = true }

    fun install() {
        val drawer = DrawerHooks(host, landing, ::install, ::report)
        if (options.drawer.hidden.isNotEmpty()) {
            runCatching { drawer.filter(options.drawer.hidden) }.onFailure(::report)
        }
        if (!options.needsNavigation) {
            ready.set(true)
            event("drawer_installed")
            return
        }
        val root = host.target(
            MAIN, "h", 37, 0 to STATE, 13 to TAB, 15 to FUNCTION1, 16 to FUNCTION1,
            24 to FUNCTION0, 35 to COMPOSER, 36 to "int",
        )
        if (options.showMe || options.customSearch) {
            val surface = host.target(
                MAIN, "g", 14, 8 to TAB, 9 to "com.x.main.api.landing.a1",
                10 to "com.x.navigation.xq", 12 to COMPOSER,
            )
            install(surface, "surface") { chain ->
                val screen = chain.getArg(10)
                landing.attach(chain.getArg(9), screen)
                onOwnProfile = landing.isProfile(screen)
                chain.proceed()
            }
        }
        if (options.topSearch) {
            val logo = host.target(
                "kotlinx.collections.immutable.a", "i", 5, 0 to "boolean", 1 to "com.x.home.tabbed.refresh.s",
                2 to MODIFIER, 3 to COMPOSER, 4 to "int",
            )
            install(logo, "title") { chain ->
                host.render(chain.getArg(3), chain.getArg(2), ::SearchTitle) { view ->
                    (view as SearchTitle).setEntryAction(
                        when (options.searchDestination) {
                            SearchDestination.EXPLORE -> ::openExplore
                            SearchDestination.HISTORY -> ::openHistory
                            SearchDestination.DIRECT -> null
                        },
                    )
                }
                if (renderedSearch.compareAndSet(false, true)) event("title_rendered")
                null
            }
        }
        if (options.showMe && options.drawer.pinned.isNotEmpty()) {
            runCatching { drawer.addProfileMenus(options.drawer.pinned) }.onFailure(::report)
        }
        installRows()
        if (options.centerPost) installPost()
        install(root, "landing") { chain ->
            binding = runCatching { prepare(chain) }.onFailure(::report).getOrNull()
            // Leave X's destinations and current selection untouched. Even a hidden
            // Explore tab must remain reachable from the home search field.
            chain.proceed()
        }
        ready.set(true)
        event("navigation_installed")
    }

    private fun openExplore(): Boolean = runCatching {
        val model = checkNotNull(binding)
        val destination = checkNotNull(model.keys[Navigation.SEARCH] ?: explore)
        landing.leaveProfile()
        host.click.invoke(checkNotNull(model.tap.get()), destination)
        true
    }.onFailure(::report).getOrDefault(false)

    private fun openHistory(): Boolean = runCatching {
        landing.leaveProfile()
        val model = binding
        val callback = model?.hold?.get()
        val destination = model?.keys?.get(Navigation.SEARCH)
        val nativeAction: (() -> Unit)? = if (model?.hasSearchGesture == true && callback != null && destination != null) {
            { host.click.invoke(callback, destination) }
        } else null
        landing.openHistory(fromTop = options.topSearch, tabSearch = nativeAction)
        true
    }.onFailure { event("history_unavailable reason=${it.javaClass.simpleName}") }.getOrDefault(false)

    private fun installRows() {
        val classic = host.target(
            MAIN, "b", 8, 1 to STATE, 3 to TAB, 4 to FUNCTION1, 5 to FUNCTION1, 6 to COMPOSER,
        )
        val glassRow = host.target(
            GLASS, "g", 17, 1 to GLASS_SELECTION, 5 to "java.util.List", 10 to "int",
            14 to COMPOSER, 15 to "int", 16 to "int",
        )
        val glassIndicator = host.target(
            GLASS, "d", 8, 0 to "long", 2 to GLASS_SELECTION, 3 to "int",
            4 to "int", 5 to MODIFIER, 6 to COMPOSER, 7 to "int",
        )
        val glassSurface = host.target(
            GLASS, "c", 21, 6 to "java.util.List", 13 to TAB, 17 to MODIFIER, 18 to COMPOSER,
        )
        // Keep the host's backdrop unless the user has removed every control.
        install(glassSurface, "glassSurface") { chain ->
            if (customBinding()?.tabs?.isEmpty() == true) null
            else nativeRow(chain, glass = true)
        }
        install(classic, "classic") { bar(it, glass = false) }
        install(glassRow, "glassRow") { bar(it, glass = true) }
        install(glassIndicator, "glassSelection") { chain ->
            val model = customBinding()
            if (model != null && model.keys.size == chain.getArg(4)) null else chain.proceed()
        }
    }

    private fun installPost() {
        val home = host.target(
            "com.x.subscriptions.k", "k", 43, 3 to FAB, 38 to MODIFIER, 39 to COMPOSER,
        )
        val fab = host.target(
            "com.facebook.soloader.nativeloader.a", "a", 5, 0 to FAB, 1 to FUNCTION0,
            2 to MODIFIER, 3 to COMPOSER,
        )
        install(home, "home") { chain ->
            homeFab = WeakReference(chain.getArg(3))
            chain.proceed()
        }
        install(fab, "fab") { chain ->
            val current = homeFab.get()
            if (current != null && current === chain.getArg(0) && customBinding() != null) null
            else chain.proceed()
        }
    }

    private fun prepare(chain: XposedInterface.Chain): Binding? {
        val all = items.get(chain.getArg(0)) as LinkedHashMap<*, *>
        if (all.isEmpty()) return null
        val badges = linkedMapOf<String, Tab>()
        val keys = linkedMapOf<String, Any>()
        for ((key, data) in all) {
            val name = (key as? Enum<*>)?.name ?: return null
            if (data == null) return null
            keys[name] = key
            if (options.visible(name)) badges[name] = Tab(name, count.getInt(data), unread.getBoolean(data))
        }
        val original = keys.keys.toList()
        val slots = options.slots(original)
        val ownProfile = options.showMe &&
            (onOwnProfile || chain.getArg(27)?.javaClass?.name == "com.x.main.largescreen.x")
        val selected = if (ownProfile) Navigation.ME else (chain.getArg(13) as Enum<*>).name
        return Binding(
            slots.map { badges[it] ?: Tab(it) }, keys,
            WeakReference(chain.getArg(15)), WeakReference(chain.getArg(16)), WeakReference(chain.getArg(24)),
            keys[Navigation.SEARCH]?.let { (chain.getArg(12) as? Map<*, *>)?.containsKey(it) } == true,
            selected, options.requiresOwnRow(slots, selected),
        )
    }

    /** For simple visibility changes, filter just the arguments of X's row renderer. */
    private fun nativeRow(chain: XposedInterface.Chain, glass: Boolean): Any? {
        val model = binding ?: return chain.proceed()
        if (model.custom || model.keys.size == model.tabs.size) return chain.proceed()
        val args = runCatching {
            val changed = chain.args.toTypedArray()
            if (glass) {
                val tabs = changed[6] as List<*>
                changed[6] = tabs.filter { options.visible((it as Enum<*>).name) }
            } else {
                val data = changed[1]
                val tabs = items.get(data) as LinkedHashMap<*, *>
                val filtered = LinkedHashMap<Any, Any>()
                for ((key, value) in tabs) {
                    if (value != null && options.visible((key as Enum<*>).name)) filtered[key] = value
                }
                changed[1] = copy.newInstance(
                    accounts.get(data), avatar.getInt(data), communities.getBoolean(data), filtered,
                )
            }
            changed
        }.onFailure(::report).getOrNull()
        return if (args == null) chain.proceed() else chain.proceed(args)
    }

    private fun customBinding(): Binding? = binding?.takeIf {
        it.custom && it.tap.get() != null && (!options.centerPost || it.post.get() != null)
    }

    private fun tap(id: String, view: NavigationBarView) {
        val model = binding ?: return
        if (id == Navigation.ME && model.selected == Navigation.ME) return
        runCatching {
            if (id != Navigation.ME) landing.leaveProfile()
            when {
                id == Navigation.ME -> landing.openProfile()
                id == Navigation.POST -> host.composePost.invoke(checkNotNull(model.post.get()))
                id == Navigation.SEARCH -> when (options.searchDestination) {
                    SearchDestination.EXPLORE -> openExplore()
                    SearchDestination.HISTORY -> if (!openHistory()) SearchTitle.unavailable(view.context) else Unit
                    SearchDestination.DIRECT -> SearchTitle.showDirectInput(view.context)
                }
                else -> host.click.invoke(checkNotNull(model.tap.get()), model.keys.getValue(id))
            }
        }.onFailure(::report)
    }

    private fun hold(id: String) {
        val model = binding ?: return
        val key = model.keys[id] ?: return
        val handler = model.hold.get() ?: return
        runCatching { host.click.invoke(handler, key) }.onFailure(::report)
    }

    private fun bar(chain: XposedInterface.Chain, glass: Boolean): Any? {
        val model = customBinding() ?: return if (glass) chain.proceed() else nativeRow(chain, glass = false)
        if (model.tabs.isEmpty()) return null
        val composer = chain.getArg(if (glass) 14 else 6)
        host.render(composer, null, ::NavigationBarView) { view ->
            (view as NavigationBarView).bind(
                model.tabs, model.selected, view.context.night, glass, onTap = { tap(it, view) }, onHold = ::hold,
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
