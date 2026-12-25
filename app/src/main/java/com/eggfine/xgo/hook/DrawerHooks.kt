package com.eggfine.xgo.hook

import com.eggfine.xgo.DrawerItem
import com.eggfine.xgo.hook.HostCompose.Companion.COMPOSER
import com.eggfine.xgo.hook.HostCompose.Companion.FUNCTION0
import com.eggfine.xgo.hook.HostCompose.Companion.FUNCTION1
import com.eggfine.xgo.hook.HostCompose.Companion.MODIFIER
import com.eggfine.xgo.navigation.ProfileMenuView
import io.github.libxposed.api.XposedInterface
import java.lang.reflect.Method

/** The names here correspond to the 312542001 drawer item sealed hierarchy. */
internal object DrawerTypes {
    private const val PREFIX = "com.x.main.api.landing."
    private val types = mapOf(
        "j0" to DrawerItem.PROFILE,
        "i0" to DrawerItem.PREMIUM,
        "n0" to DrawerItem.PREMIUM,
        "q" to DrawerItem.CALLS,
        "r" to DrawerItem.COMMUNITIES,
        "o" to DrawerItem.HISTORY,
        "d0" to DrawerItem.LISTS,
        "l0" to DrawerItem.SPACES,
        "t" to DrawerItem.STUDIO,
        "a0" to DrawerItem.GROK_BOT,
        "v" to DrawerItem.GROK_BOT,
        "k0" to DrawerItem.SETTINGS,
        "b0" to DrawerItem.HELP,
        "n" to DrawerItem.ARTICLES,
        "s" to DrawerItem.NOTES,
        "m0" to DrawerItem.SPORTS,
        "m" to DrawerItem.ANALYTICS,
        "y" to DrawerItem.REQUESTS,
        "f0" to DrawerItem.MONETIZATION,
        "h0" to DrawerItem.OFFLINE,
        "p" to DrawerItem.BOOST,
        "x" to DrawerItem.FEEDBACK,
    ).mapKeys { PREFIX + it.key }

    fun identify(name: String): DrawerItem? = types[name]

    fun <T> filtered(items: List<T>, hidden: Set<DrawerItem>, classify: (T) -> String): List<T> =
        items.filterNot { identify(classify(it)) in hidden }

    fun <T> shortcuts(items: List<T>, pins: Set<DrawerItem>, classify: (T) -> String): List<DrawerItem> {
        val available = items.mapNotNull { identify(classify(it)) }.toSet()
        return pins.filter { it == DrawerItem.THEME || it in available }.sortedBy { it.ordinal }
    }
}

internal class DrawerHooks(
    private val host: HostCompose,
    private val landing: LandingActions,
    private val install: (Method, String, (XposedInterface.Chain) -> Any?) -> Unit,
    private val report: (Throwable) -> Unit,
) {
    private val ownHeader = ThreadLocal<Boolean>()
    private val drawerType by lazy { host.type("com.x.main.landing.e0") }
    private val rawItems by lazy { drawerType.getDeclaredField("L").apply { isAccessible = true } }
    private val readItems by lazy { host.type("com.x.utils.c1").getMethod("getValue").apply { isAccessible = true } }

    fun filter(hidden: Set<DrawerItem>) {
        val drawer = host.target(
            "com.x.main.drawer.k", "b", 36, 1 to "java.util.List", 2 to "com.x.main.drawer.d0",
            13 to "java.util.List", 19 to MODIFIER, 33 to COMPOSER, 35 to "int",
        )
        install(drawer, "drawerItems") { chain ->
            val args = runCatching {
                val original = chain.getArg(1) as List<*>
                val filtered = DrawerTypes.filtered(original, hidden) { it?.javaClass?.name.orEmpty() }
                if (filtered.size == original.size) null else chain.args.toTypedArray().apply { this[1] = filtered }
            }.onFailure(report).getOrNull()
            if (args == null) chain.proceed() else chain.proceed(args)
        }
        if (DrawerItem.THEME in hidden) {
            val theme = host.target(
                "com.x.main.drawer.k", "d", 4, 0 to "int", 1 to COMPOSER, 2 to MODIFIER, 3 to FUNCTION0,
            )
            install(theme, "drawerTheme") { null }
        }
        if (DrawerItem.PREMIUM in hidden) {
            // Some accounts also get a verification card above or below the menu.
            val card = host.target(
                "com.x.main.drawer.k", "e", 8, 0 to "com.x.main.api.j",
                4 to "com.x.main.api.landing.w0", 6 to COMPOSER, 7 to "int",
            )
            install(card, "drawerPremiumCard") { null }
        }
    }

    fun addProfileMenus(pins: Set<DrawerItem>) {
        val owner = "com.x.profile.header.q8"
        val state = "com.x.profile.header.r7"
        val header = host.target(owner, "k", 15, 0 to state, 1 to FUNCTION1, 13 to COMPOSER, 14 to "int")
        val body = host.target(owner, "m", 28, 0 to "com.x.models.l8", 4 to MODIFIER, 23 to COMPOSER)
        val isOwner = host.type(state).getDeclaredField("M").apply { isAccessible = true }
        check(isOwner.type == java.lang.Boolean.TYPE)
        install(header, "profileScope") { chain ->
            val previous = ownHeader.get()
            ownHeader.set(runCatching { isOwner.getBoolean(chain.getArg(0)) }.onFailure(report).getOrDefault(false))
            try {
                chain.proceed()
            } finally {
                if (previous == null) ownHeader.remove() else ownHeader.set(previous)
            }
        }
        // m() is a child of the profile Column. Add a sibling only within
        // k() for our own account, never in another user's header or mini-card.
        install(body, "profileShortcuts") { chain ->
            val result = chain.proceed()
            if (ownHeader.get() == true) {
                runCatching {
                    val visible = DrawerTypes.shortcuts(currentItems(), pins) { it.javaClass.name }
                    if (visible.isNotEmpty()) {
                        host.render(chain.getArg(23), null, ::ProfileMenuView) { view ->
                            (view as ProfileMenuView).bind(visible) { entry ->
                                runCatching { open(entry) }.onFailure(report).isSuccess
                            }
                        }
                    }
                }.onFailure(report)
            }
            result
        }
    }

    // Read the unfiltered list on demand, even if the drawer was never opened.
    // Resolve the action again on click to avoid caching another account's objects.
    private fun currentItems(): List<Any> {
        val source = rawItems.get(landing.currentDrawer())
        return (readItems.invoke(source) as List<*>).filterNotNull()
    }

    private fun open(entry: DrawerItem) {
        if (entry == DrawerItem.THEME) {
            // Same bound onThemeSettingsClicked function reference as the native footer.
            val constructor = host.type("com.x.main.a0").getDeclaredConstructor(
                Integer.TYPE, Any::class.java, Class::class.java, String::class.java, String::class.java,
                Integer.TYPE, java.lang.Byte.TYPE,
            ).apply { isAccessible = true }
            val action = constructor.newInstance(
                0, landing.currentDrawer(), host.type("com.x.main.api.landing.b"),
                "onThemeSettingsClicked", "onThemeSettingsClicked()V", 0, 3.toByte(),
            )
            host.composePost.invoke(action)
            return
        }
        val original = currentItems().first { DrawerTypes.identify(it.javaClass.name) == entry }
        if (entry == DrawerItem.GROK_BOT) {
            val action = drawerType.getDeclaredMethod("g", java.lang.Boolean.TYPE).apply { isAccessible = true }
            action.invoke(landing.currentDrawer(), false)
        } else {
            landing.openDrawerItem(original)
        }
    }
}
