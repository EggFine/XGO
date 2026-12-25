package com.eggfine.xgo.hook

import java.lang.ref.WeakReference

/**
 * X 312542001. The drawer's Profile command resolves the signed-in user when
 * invoked. Never cache an account, reconstruct a profile URL or read its fields.
 */
internal class LandingActions(private val type: (String) -> Class<*>) {
    private var landing = WeakReference<Any>(null)
    private var awaitingProfile = false
    private var profileScreen = WeakReference<Any>(null)

    private val surface by lazy { type("com.x.main.api.landing.a1") }
    private val drawer by lazy { surface.getMethod("p").apply { isAccessible = true } }
    private val profileCommand by lazy {
        type("com.x.main.api.landing.j0").getDeclaredField("a").apply { isAccessible = true }.get(null)
    }
    private val drawerClick by lazy {
        type("com.x.main.landing.e0").getDeclaredMethod("m", type("com.x.main.api.landing.w"))
            .apply { isAccessible = true }
    }

    private val landingType by lazy { type("com.x.main.landing.j0") }
    private val tabType by lazy { type("com.x.main.tabs.b0") }
    private val delegate by lazy { tabType.getDeclaredField("K").apply { isAccessible = true } }
    private val router by lazy { landingType.getDeclaredField("f").apply { isAccessible = true } }
    private val openScreen by lazy {
        type("com.x.main.tabs.d0").getDeclaredMethod("i", type("com.x.navigation.zf"), java.lang.Boolean.TYPE)
            .apply { isAccessible = true }
    }
    private val searchArgs by lazy {
        type("com.x.navigation.rr").getDeclaredConstructor(
            String::class.java, type("com.x.navigation.qr"), String::class.java,
            type("com.x.models.search.t0"), java.lang.Boolean.TYPE, Integer.TYPE,
        ).apply { isAccessible = true }
    }

    fun attach(current: Any, screen: Any?) {
        if (landing.get() !== current) {
            landing = WeakReference(current)
            awaitingProfile = false
            profileScreen.clear()
        }
        if (awaitingProfile && screen?.javaClass?.name == "com.x.navigation.pu") {
            profileScreen = WeakReference(screen)
            awaitingProfile = false
        }
    }

    fun isProfile(screen: Any?): Boolean = screen != null && screen === profileScreen.get()

    fun leaveProfile() {
        awaitingProfile = false
        profileScreen.clear()
    }

    fun currentDrawer(): Any = checkNotNull(drawer.invoke(checkNotNull(landing.get())))

    fun openDrawerItem(item: Any) {
        drawerClick.invoke(currentDrawer(), item)
    }

    fun openProfile() {
        val current = checkNotNull(landing.get())
        val component = drawer.invoke(current)
        awaitingProfile = true
        try {
            drawerClick.invoke(component, profileCommand)
        } catch (error: ReflectiveOperationException) {
            awaitingProfile = false
            throw error
        }
    }

    /**
     * X's tab long-press switches to Explore before b0.h0 opens the query. The
     * Home header must push the same query on the active tab's own stack.
     */
    fun openHistory(fromTop: Boolean, tabSearch: (() -> Unit)? = null) {
        if (!fromTop && tabSearch != null) {
            tabSearch()
            return
        }
        val current = checkNotNull(landing.get())
        // Both controllers implement a1. Only the inner landing controller owns f.
        val owner = when {
            landingType.isInstance(current) -> current
            tabType.isInstance(current) -> checkNotNull(delegate.get(current))
            else -> error("Unsupported landing surface")
        }
        check(landingType.isInstance(owner))
        val args = searchArgs.newInstance(null, null, null, null, false, 0x0f)
        openScreen.invoke(router.get(owner), args, false)
    }
}
