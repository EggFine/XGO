package com.eggfine.xgo.hook

import android.util.Log
import com.eggfine.xgo.DrawerItem
import com.eggfine.xgo.Capability
import com.eggfine.xgo.SessionReport
import com.eggfine.xgo.Navigation
import com.eggfine.xgo.SearchDestination
import com.eggfine.xgo.navigation.NavigationBarView
import com.eggfine.xgo.navigation.SearchTitle
import com.eggfine.xgo.navigation.Tab
import com.eggfine.xgo.navigation.night
import io.github.libxposed.api.XposedInterface
import io.github.libxposed.api.XposedModule
import java.lang.ref.WeakReference
import java.lang.reflect.Modifier
import java.util.concurrent.atomic.AtomicBoolean

/** Install feature groups independently. Never modify X's shared landing state. */
internal class XNavigation(
    private val module: XposedModule,
    requested: Navigation,
    loader: ClassLoader,
    adaptive: Boolean,
    private val immersive: Boolean = false,
    private val stats: SessionReport? = null,
) {
    private var options = requested
    private val host = HostCompose(loader, adaptive) { event("compatibility_matched site=${it.name}") }
    private val landing = LandingActions(host::type)
    private val state by lazy { host.type(STATE) }
    private val items by lazy { state.field("d", LinkedHashMap::class.java) }
    private val accounts by lazy { state.field("a", Map::class.java) }
    private val avatar by lazy { state.field("b", Integer.TYPE) }
    private val communities by lazy { state.field("c", java.lang.Boolean.TYPE) }
    private val copy by lazy {
        state.getDeclaredConstructor(
            Map::class.java, Integer.TYPE, java.lang.Boolean.TYPE, LinkedHashMap::class.java,
        ).apply { isAccessible = true }
    }
    private val badgeClass by lazy { host.type("com.x.main.api.landing.o1") }
    private val count by lazy { badgeClass.field("a", Integer.TYPE) }
    private val unread by lazy { badgeClass.field("b", java.lang.Boolean.TYPE) }
    private val tab by lazy { host.type(TAB) }
    private val explore by lazy {
        tab.enumConstants?.single { (it as Enum<*>).name == Navigation.SEARCH }
    }
    private var bridge = false
    private var bothLayouts = false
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

    private fun Class<*>.field(name: String, expected: Class<*>) = getDeclaredField(name).apply {
        check(type == expected && !Modifier.isStatic(modifiers))
        isAccessible = true
    }

    fun install() {
        val hidden = options.drawer.hidden
        if (hidden.isNotEmpty()) {
            val drawerReady = feature("drawer") { drawer(it).filter(hidden) }
            stats?.matched(Capability.DRAWER, drawerReady)
            if (drawerReady) event("drawer_installed")
            if (DrawerItem.THEME in hidden) feature("drawer_theme") { drawer(it).hideTheme() }
            if (DrawerItem.PREMIUM in hidden) feature("drawer_premium") { drawer(it).hidePremiumCard() }
        }
        if (options.needsNavigation || immersive) installNavigation()
        ready.set(true)
    }

    private fun drawer(register: RegisterHook) = DrawerHooks(host, landing, register, ::report)

    private fun installNavigation() {
        stats?.matched(Capability.NAVIGATION, false)
        val root = feature("landing") { register ->
            check(tab.isEnum && tab.getDeclaredField("HOME").isEnumConstant)
            check(items.declaringClass == state && count.declaringClass == badgeClass && unread.declaringClass == badgeClass)
            register(host.target(UiSite.LANDING), "landing") { chain ->
                binding = runCatching { prepare(chain) }.onFailure(::report).getOrNull()
                chain.proceed()
            }
        }
        if (!root) return

        // Classic and glass layouts have separate renderers. A missing one must not
        // prevent the other from working or discard the independent drawer hooks.
        val classic = feature("classic") { register ->
            check(copy.declaringClass == state && accounts.declaringClass == state)
            check(avatar.declaringClass == state && communities.declaringClass == state)
            register(host.target(UiSite.CLASSIC), "classic") { bar(it, glass = false) }
        }
        val glass = feature("glass", ::installGlass)
        if (!classic && !glass) return
        bothLayouts = classic && glass

        bridge = feature("android_view") { host.requireBridge() }
        val history = options.searchDestination == SearchDestination.HISTORY
        val surface = bridge && (options.showMe || history) && feature("surface") { register ->
            register(host.target(UiSite.SURFACE), "surface") { chain ->
                val screen = chain.getArg(10)
                landing.attach(chain.getArg(9), screen)
                onOwnProfile = landing.isProfile(screen)
                chain.proceed()
            }
        }
        val me = surface && options.showMe && feature("me") { landing.requireProfile() }
        if (me && options.drawer.pinned.isNotEmpty()) {
            if (host.adaptive && options.drawer.pinned.any { it == DrawerItem.THEME || it == DrawerItem.GROK_BOT }) {
                feature("drawer_actions") { register ->
                    landing.requireDrawerActions()
                    register(host.target(UiSite.DRAWER_ACTIONS), "drawerActions") { chain ->
                        runCatching { landing.bindDrawerActions(chain.getArg(20), chain.getArg(17)) }.onFailure(::report)
                        chain.proceed()
                    }
                }
            }
            feature("profile_shortcuts") { drawer(it).addProfileMenus(options.drawer.pinned) }
        }
        val search = when (options.searchDestination) {
            SearchDestination.EXPLORE -> true
            SearchDestination.DIRECT -> bridge
            SearchDestination.HISTORY -> surface && feature("history") { landing.requireHistory() }
        }
        val title = bridge && search && options.topSearch && feature("top_search", ::installTitle)
        val post = bridge && options.centerPost && feature("center_post", ::installPost)
        options = options.supported(post, me, title, search)
        stats?.matched(Capability.NAVIGATION, bridge)
        event("navigation_installed")
    }

    private fun installTitle(register: RegisterHook) {
        if (options.searchDestination == SearchDestination.EXPLORE) {
            check(tab.getDeclaredField(Navigation.SEARCH).isEnumConstant)
        }
        register(host.target(UiSite.TITLE), "title") { chain ->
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

    private fun installGlass(register: RegisterHook) {
        val surface = host.target(UiSite.GLASS)
        val row = host.target(UiSite.GLASS_ROW)
        val indicator = host.target(UiSite.INDICATOR)
        register(surface, "glassSurface") { chain ->
            if (customBinding()?.tabs?.isEmpty() == true) null
            else nativeRow(chain, glass = true)
        }
        register(row, "glassRow") { bar(it, glass = true) }
        register(indicator, "glassSelection") { chain ->
            val model = customBinding()
            if (model != null && model.keys.size == chain.getArg(4)) null else chain.proceed()
        }
    }

    private fun installPost(register: RegisterHook) {
        val home = host.target(UiSite.HOME)
        val fab = host.target(UiSite.FAB)
        check(home.parameterTypes[3] == fab.parameterTypes[0] && host.composePost.parameterCount == 0)
        register(home, "home") { chain ->
            homeFab = WeakReference(chain.getArg(3))
            chain.proceed()
        }
        register(fab, "fab") { chain ->
            val current = homeFab.get()
            // On a partial match, wait for the surviving renderer to actually run.
            if (current != null && current === chain.getArg(0) && (bothLayouts || mounted.get()) && customBinding() != null) null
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
            if (!tab.isInstance(key) || data == null || !badgeClass.isInstance(data)) return null
            keys[name] = key
            if (options.visible(name)) {
                badges[name] = Tab(name, count.getInt(data), unread.getBoolean(data)).styled(options.bar.badges)
            }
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
            selected, options.requiresOwnRow(slots, selected) || (immersive && selected == "HOME"),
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
        bridge && it.custom && it.tap.get() != null && (!options.centerPost || it.post.get() != null) &&
            it.tabs.all { tab -> Navigation.tabLabel(tab.id) != null }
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
                immersive = immersive && model.selected == "HOME",
            )
        }
        if (mounted.compareAndSet(false, true)) event(if (glass) "glass_rendered" else "classic_rendered")
        return null
    }

    private fun feature(name: String, bind: (RegisterHook) -> Unit): Boolean {
        val group = FeatureHooks<XposedInterface.HookHandle> { it.unhook() }
        return runCatching {
            group.install { record ->
                bind { method, id, apply ->
                    val handle = module.hook(method).setId("xgo.nav.$id")
                        .setExceptionMode(XposedInterface.ExceptionMode.DEFAULT)
                        .intercept { if (ready.get() && group.active) apply(it) else it.proceed() }
                    record(handle)
                }
            }
        }.onSuccess {
            event("feature_ready feature=$name")
        }.onFailure {
            val reason = if (it is NoUiMatch) "${it.reason} site=${it.site}" else it.javaClass.simpleName
            event("feature_skipped feature=$name reason=$reason")
        }.isSuccess
    }

    private fun event(value: String) {
        runCatching { module.log(Log.INFO, "XGO", "event=$value") }
    }

    private fun report(error: Throwable) {
        if (reported.compareAndSet(false, true)) event("navigation_fallback reason=${error.javaClass.simpleName}")
    }

    private companion object {
        const val STATE = "com.x.main.api.landing.z0"
        const val TAB = "com.x.navigation.ve"
    }
}
