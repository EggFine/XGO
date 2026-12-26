package com.eggfine.xgo.hook

import com.eggfine.xgo.DrawerItem
import com.eggfine.xgo.navigation.ProfileMenuView
import java.lang.reflect.Modifier
import java.util.concurrent.ConcurrentHashMap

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

    // A renamed singleton may otherwise make a setting hide an unrelated menu.
    // Only inspect constant labels on stateless singleton types. Never stringify
    // the account-dependent arguments of Premium or Grok.
    private val markers = mapOf(
        "j0" to "Profile", "n0" to "UnderReview", "q" to "Calls", "r" to "Communities",
        "o" to "Bookmarks", "d0" to "Lists", "l0" to "Spaces", "t" to "CreatorStudio",
        "k0" to "Settings", "b0" to "HelpCenter", "n" to "Articles", "s" to "CommunityNotes",
        "m0" to "Sports", "m" to "Analytics", "y" to "FollowRequests", "f0" to "Monetization",
        "h0" to "OfflineHub", "p" to "Boost", "x" to "Feedback",
    )
    private val validated = ConcurrentHashMap<Class<*>, Boolean>()

    fun verifiedName(item: Any?): String {
        val cls = item?.javaClass ?: return ""
        if (cls.name !in types) return ""
        val valid = validated.getOrPut(cls) {
            runCatching {
                val field = cls.getDeclaredField("a")
                val id = cls.name.removePrefix(PREFIX)
                val parent = if (id == "a0" || id == "v") "o0" else "w"
                check(cls.interfaces.any { it.name == PREFIX + parent })
                when (id) {
                    "i0" -> field.type.name == PREFIX + "h1"
                    "a0" -> field.type.name == "com.x.main.api.o" &&
                        cls.getDeclaredField("b").type == java.lang.Boolean.TYPE
                    "v" -> field.type.name == "ai.x.grok.bots.data.x20"
                    else -> {
                        check(cls.declaredFields.all { Modifier.isStatic(it.modifiers) })
                        field.isAccessible = true
                        field.type == cls && field.get(null) === item && item.toString() == markers[id]
                    }
                }
            }.getOrDefault(false)
        }
        return if (valid) cls.name else ""
    }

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
    private val install: RegisterHook,
    private val report: (Throwable) -> Unit,
) {
    private val ownHeader = ThreadLocal<Boolean>()
    private val drawerType by lazy { host.type("com.x.main.landing.e0") }
    private val rawItems by lazy { drawerType.getDeclaredField("L").apply { isAccessible = true } }
    private val readItems by lazy { host.type("com.x.utils.c1").getMethod("getValue").apply { isAccessible = true } }

    private fun identify(item: Any?) =
        if (host.adaptive) DrawerTypes.verifiedName(item) else item?.javaClass?.name.orEmpty()

    fun filter(hidden: Set<DrawerItem>) {
        install(host.target(UiSite.DRAWER), "drawerItems") { chain ->
            val args = runCatching {
                val original = chain.getArg(1) as List<*>
                val filtered = DrawerTypes.filtered(original, hidden, ::identify)
                if (filtered.size == original.size) null else chain.args.toTypedArray().apply { this[1] = filtered }
            }.onFailure(report).getOrNull()
            if (args == null) chain.proceed() else chain.proceed(args)
        }
    }

    fun hideTheme() {
        install(host.target(UiSite.THEME), "drawerTheme") { null }
    }

    fun hidePremiumCard() {
        install(host.target(UiSite.PREMIUM), "drawerPremiumCard") { null }
    }

    fun addProfileMenus(pins: Set<DrawerItem>) {
        val header = host.target(UiSite.PROFILE)
        val body = host.target(UiSite.PROFILE_BODY)
        val state = header.parameterTypes[0]
        val isOwner = state.getDeclaredField("M").apply { isAccessible = true }
        check(isOwner.type == java.lang.Boolean.TYPE)
        check(state.getDeclaredField("L").type == java.lang.Boolean.TYPE)
        check(state.getDeclaredField("N").type == Boolean::class.javaObjectType)
        check(rawItems.type == readItems.declaringClass)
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
                    val visible = DrawerTypes.shortcuts(currentItems(), pins, ::identify).filter { entry ->
                        !host.adaptive || when (entry) {
                            DrawerItem.THEME -> landing.currentShortcut(isTheme = true) != null
                            DrawerItem.GROK_BOT -> landing.currentShortcut(isTheme = false) != null
                            else -> true
                        }
                    }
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
        if (host.adaptive && (entry == DrawerItem.THEME || entry == DrawerItem.GROK_BOT)) {
            val isTheme = entry == DrawerItem.THEME
            val action = checkNotNull(landing.currentShortcut(isTheme))
            if (isTheme) host.composePost.invoke(action) else host.click.invoke(action, false)
            return
        }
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
        val original = currentItems().first { DrawerTypes.identify(identify(it)) == entry }
        if (entry == DrawerItem.GROK_BOT) {
            val action = drawerType.getDeclaredMethod("g", java.lang.Boolean.TYPE).apply { isAccessible = true }
            action.invoke(landing.currentDrawer(), false)
        } else {
            landing.openDrawerItem(original)
        }
    }
}
