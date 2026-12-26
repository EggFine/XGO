package com.eggfine.xgo.hook

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

/** Small stand-ins for the public signatures used by the two host commands. */
class LandingActionsTest {
    interface Destination
    class Search(
        val query: String?, val kind: Any?, val result: String?, val source: Any?,
        val inPlace: Boolean, val mask: Int,
    ) : Destination
    class Router {
        var opened: Destination? = null
        fun i(destination: Destination, replace: Boolean) {
            assertFalse(replace)
            opened = destination
        }
    }
    object Profile { @JvmField val a = Profile }
    class Drawer {
        var opened = 0
        fun m(command: Profile) {
            assertEquals(Profile, command)
            opened++
        }
    }
    class Surface {
        @JvmField val f = Router()
        val drawer = Drawer()
        fun p() = drawer
    }
    // The object passed to e0.g by the normal tab layout delegates to j0.
    // Deliberately no f field here: reading it on this object was the regression.
    class Tabs(@JvmField val K: Surface)
    class BoundAction(val signature: String, val boundReceiver: Any)
    private val routes = LandingActions { name ->
        when (name) {
            "kotlin.jvm.internal.CallableReference" -> BoundAction::class.java
            "com.x.main.api.landing.a1", "com.x.main.landing.j0" -> Surface::class.java
            "com.x.main.tabs.b0" -> Tabs::class.java
            "com.x.main.api.landing.j0", "com.x.main.api.landing.w" -> Profile::class.java
            "com.x.main.landing.e0" -> Drawer::class.java
            "com.x.main.tabs.d0" -> Router::class.java
            "com.x.navigation.zf" -> Destination::class.java
            "com.x.navigation.rr" -> Search::class.java
            "com.x.navigation.qr", "com.x.models.search.t0" -> Any::class.java
            else -> error("Unexpected class $name")
        }
    }

    @Test fun profileUsesTheCurrentSessionAfterAnAccountSwitch() {
        val first = Surface()
        val next = Surface()
        routes.attach(first, null)
        routes.openProfile()
        routes.attach(next, null)
        routes.openProfile()
        assertEquals(1, first.drawer.opened)
        assertEquals(1, next.drawer.opened)
        assertNull(next.f.opened)
    }

    @Test fun historyUsesAnEmptyNativeQueryAndNoProfileCommand() {
        val target = Surface()
        routes.attach(target, null)
        routes.openHistory(fromTop = true)
        val opened = target.f.opened as Search
        assertNull(opened.query)
        assertNull(opened.kind)
        assertNull(opened.source)
        assertNull(opened.result)
        assertFalse(opened.inPlace)
        assertEquals(15, opened.mask)
        assertEquals(0, target.drawer.opened)
    }

    @Test fun historyResolvesTheInnerRouterOnTheRealTabControllerShape() {
        val tabs = Tabs(Surface())
        routes.attach(tabs, null)
        routes.openHistory(fromTop = false)
        assertEquals(15, (tabs.K.f.opened as Search).mask)
        assertEquals(0, tabs.K.drawer.opened)
    }

    @Test fun historyUsesTheNewRouterAfterSwitchingAccounts() {
        val old = Tabs(Surface())
        val current = Tabs(Surface())
        routes.attach(old, null)
        routes.attach(current, null)
        routes.openHistory(fromTop = true)
        assertNull(old.K.f.opened)
        assertEquals(15, (current.K.f.opened as Search).mask)
    }

    @Test fun nativeHistoryGestureDoesNotPushASecondScreen() {
        val tabs = Tabs(Surface())
        routes.attach(tabs, null)
        var calls = 0
        routes.openHistory(fromTop = false) { calls++ }
        assertEquals(1, calls)
        assertNull(tabs.K.f.opened)
    }

    @Test fun missingLandingIsReportedInsteadOfEnteringDirectMode() {
        org.junit.Assert.assertThrows(IllegalStateException::class.java) { routes.openHistory(fromTop = false) }
    }

    @Test fun topHistoryStaysInHomeEvenWhenExploreHasALongPressAction() {
        val home = Tabs(Surface())
        val explore = Tabs(Surface())
        var active = home
        routes.attach(active, null)
        routes.openHistory(fromTop = true) {
            active = explore
            routes.attach(active, null)
        }
        assertEquals(home, active)
        assertEquals(15, (home.K.f.opened as Search).mask)
        assertNull(explore.K.f.opened)
    }

    @Test fun topHistoryNeverSwitchesTabsWhenNoRouterIsAvailable() {
        var switched = false
        org.junit.Assert.assertThrows(IllegalStateException::class.java) {
            routes.openHistory(fromTop = true) { switched = true }
        }
        assertFalse(switched)
    }

    @Test fun shortcutCallbacksNeedBothTheRightSignatureAndTheLiveDrawer() {
        val home = Surface()
        val theme = BoundAction("onThemeSettingsClicked()V", home.drawer)
        val grok = BoundAction("onGrokClicked(Z)V", home.drawer)
        routes.requireDrawerActions()
        routes.attach(home, null)
        routes.bindDrawerActions(grok, theme)
        assertNull(routes.currentShortcut(isTheme = true))
        assertNull(routes.currentShortcut(isTheme = false))
        routes.bindDrawerActions(theme, grok)
        assertEquals(theme, routes.currentShortcut(isTheme = true))
        assertEquals(grok, routes.currentShortcut(isTheme = false))
        val next = Surface()
        routes.attach(next, null)
        assertNull(routes.currentShortcut(isTheme = true))
        assertNull(routes.currentShortcut(isTheme = false))
    }
}
