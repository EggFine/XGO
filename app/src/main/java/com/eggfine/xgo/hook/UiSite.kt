package com.eggfine.xgo.hook

private const val COMPOSER = "androidx.compose.runtime.Composer"
private const val MODIFIER = "androidx.compose.ui.Modifier"
private const val F0 = "kotlin.jvm.functions.Function0"
private const val F1 = "kotlin.jvm.functions.Function1"
private const val F2 = "kotlin.jvm.functions.Function2"
private const val F3 = "kotlin.jvm.functions.Function3"
private const val INT = "int"
private const val BOOL = "boolean"
private const val LIST = "java.util.List"
private const val MAP = "java.util.Map"
private const val BADGES = "com.x.main.api.landing.z0"
private const val TAB = "com.x.navigation.ve"
private const val SELECTION = "com.x.ui.common.glass.t0"
private const val SLOT = "androidx.compose.runtime.internal.g"
private const val POST_BUTTON = "com.x.composer.fab.p"
private const val REFRESH = "com.x.home.tabbed.refresh.s"

/**
 * Parameter order matters: callbacks and state are read by index. These are the
 * complete declarations of the 312542001 UI entry points, not just their arity.
 */
internal enum class UiSite(val owner: String, val member: String, vararg types: String) {
    FEED(
        "com.x.urt.ui.t1", "c",
        "androidx.compose.foundation.lazy.q0", "androidx.compose.foundation.layout.a3",
        "androidx.compose.foundation.gestures.a3", F1, MODIFIER, MODIFIER, COMPOSER, INT,
    ),
    FEED_ITEM(
        "com.x.ui.common.media.e3", "h",
        "com.x.urt.scroll.y", BOOL, "androidx.compose.foundation.layout.a3", MODIFIER, BOOL,
        "com.x.urt.f4", COMPOSER, INT, INT,
    ),
    HOME_SCROLL(
        "com.x.ui.common.glass.u", "a",
        "androidx.compose.foundation.lazy.q0", "androidx.compose.material3.ve", COMPOSER, INT,
    ),
    ANDROID_VIEW(
        "androidx.compose.ui.viewinterop.g", "a",
        F1, MODIFIER, F1, COMPOSER, INT, INT,
    ),
    LANDING(
        "com.x.main.e0", "h",
        BADGES, SLOT, F3, BOOL, BOOL, BOOL, "com.x.main.largescreen.rail.b", BOOL, BOOL, BOOL, BOOL,
        "com.x.main.largescreen.e", MAP, TAB, "com.x.upload.e", F1, F1, F1, F0, F1, F1, F1, F0, F1, F0,
        "com.x.main.api.landing.i1", SLOT, "com.x.main.largescreen.y", "kotlinx.coroutines.flow.g3",
        "com.x.main.api.landing.y0", "kotlinx.coroutines.flow.k", LIST, "java.util.ArrayList",
        "com.x.main.largescreen.r0", SLOT, COMPOSER, INT,
    ),
    SURFACE(
        "com.x.main.e0", "g",
        SLOT, BOOL, BOOL, BOOL, BOOL, F1, F1, SLOT, TAB, "com.x.main.api.landing.a1", "com.x.navigation.xq",
        SLOT, COMPOSER, INT,
    ),
    DRAWER_ACTIONS(
        "com.x.main.e0", "i",
        BADGES, BOOL, "com.x.main.api.landing.y0", "kotlinx.coroutines.flow.k", BOOL, BOOL,
        "com.x.ui.common.drawer.l", BOOL, LIST, F1, F1, F1, F0, F1, MODIFIER, F0, F0, F1, F1,
        F0, F0, F1, F0, F0, F0, F0, F0, F0, F0, F1, F0, F1, SLOT, COMPOSER, INT,
    ),
    TITLE(
        "kotlinx.collections.immutable.a", "i",
        BOOL, REFRESH, MODIFIER, COMPOSER, INT,
    ),
    CLASSIC(
        "com.x.main.e0", "b",
        "androidx.compose.foundation.layout.o3", BADGES, MAP, TAB, F1, F1, COMPOSER, INT,
    ),
    GLASS_ROW(
        "com.x.ui.common.glass.c", "g",
        "androidx.compose.animation.core.p", SELECTION, "androidx.compose.foundation.interaction.m", BOOL,
        SLOT, LIST, BOOL, MAP, F1, F1, INT, "com.x.ui.common.glass.i1", "androidx.compose.runtime.o3",
        "com.x.ui.common.glass.q1", COMPOSER, INT, INT,
    ),
    INDICATOR(
        "com.x.ui.common.glass.c", "d",
        "long", "androidx.compose.animation.core.p", SELECTION, INT, INT, MODIFIER, COMPOSER, INT,
    ),
    GLASS(
        "com.x.ui.common.glass.c", "c",
        "com.x.ui.common.glass.k", "androidx.compose.animation.core.p", BOOL, "dev.chrisbanes.haze.g1", BOOL,
        SLOT, LIST, BOOL, MAP, F1, F1, F1, SLOT, TAB, "com.x.ui.common.glass.i1",
        "androidx.compose.runtime.o3", "com.x.ui.common.glass.q1", MODIFIER, COMPOSER, INT, INT,
    ),
    HOME(
        "com.x.subscriptions.k", "k",
        "com.x.compose.core.u3", "com.x.profilepicture.c", BOOL, POST_BUTTON,
        "com.arkivanov.decompose.router.pages.a", "com.x.home.tabbed.q1", BOOL, BOOL, BOOL, BOOL,
        "com.x.ui.common.tabs.b0", REFRESH, BOOL, BOOL, BOOL, BOOL, BOOL, BOOL, "com.x.home.g",
        "kotlinx.coroutines.flow.o2", "com.x.spaces.ui.home.a", BOOL, F0, F0, F0, F1, F1, F1, F0, F1, F1, F2,
        F2, F1, F1, F0, F0, F0, MODIFIER, COMPOSER, INT, INT, INT,
    ),
    FAB(
        "com.facebook.soloader.nativeloader.a", "a",
        POST_BUTTON, F0, MODIFIER, COMPOSER, INT,
    ),
    DRAWER(
        "com.x.main.drawer.k", "b",
        "com.x.models.l8", LIST, "com.x.main.drawer.d0", F1, F1, F0, F1, F1, F0, F0,
        "com.x.main.api.landing.w0", "com.x.main.api.landing.w0", BOOL, LIST, F1, "com.x.main.api.landing.g",
        F0, F0, F0, MODIFIER, BOOL, BOOL, MAP, "com.x.main.api.l", F0, F0, F0, BOOL, F0, F0, F1, F0, F0,
        COMPOSER, INT, INT,
    ),
    THEME(
        "com.x.main.drawer.k", "d",
        INT, COMPOSER, MODIFIER, F0,
    ),
    PREMIUM(
        "com.x.main.drawer.k", "e",
        "com.x.main.api.j", F0, F0, F0, "com.x.main.api.landing.w0", F0, COMPOSER, INT,
    ),
    PROFILE(
        "com.x.profile.header.q8", "k",
        "com.x.profile.header.r7", F1, BOOL, MODIFIER, BOOL, "float", "com.x.peoplediscovery.profile.e", LIST,
        LIST, BOOL, F1, F0, BOOL, COMPOSER, INT,
    ),
    PROFILE_BODY(
        "com.x.profile.header.q8", "m",
        "com.x.models.l8", F1, BOOL, BOOL, MODIFIER, F3, "com.x.ui.common.user.o", BOOL, "float",
        "com.x.models.a9", LIST, "com.x.repositories.profile.o0", "kotlinx.collections.immutable.d", BOOL,
        "com.x.profile.header.s", "com.x.profile.header.workexperience.n", BOOL, BOOL, BOOL, "com.x.models.i8",
        "com.x.peoplediscovery.profile.e", BOOL, BOOL, COMPOSER, INT, INT, INT, INT,
    );

    val parameters = types.toList()

    // A common shape (especially THEME) is meaningful only inside a proven component.
    val anchor: UiSite get() = when (this) {
        SURFACE, CLASSIC, DRAWER_ACTIONS -> LANDING
        GLASS_ROW, INDICATOR -> GLASS
        THEME, PREMIUM -> DRAWER
        PROFILE_BODY -> PROFILE
        else -> this
    }
}
