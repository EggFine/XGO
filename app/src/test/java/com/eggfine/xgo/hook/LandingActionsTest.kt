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
    private val routes = LandingActions { name ->
        when (name) {
            "com.x.main.api.landing.a1", "com.x.main.landing.j0" -> Surface::class.java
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

    @Test fun directSearchUsesAnEmptyNativeQueryAndNoProfileCommand() {
        val target = Surface()
        routes.attach(target, null)
        routes.openDirectSearch()
        val opened = target.f.opened as Search
        assertNull(opened.query)
        assertNull(opened.kind)
        assertNull(opened.source)
        assertNull(opened.result)
        assertFalse(opened.inPlace)
        assertEquals(15, opened.mask)
        assertEquals(0, target.drawer.opened)
    }
}
