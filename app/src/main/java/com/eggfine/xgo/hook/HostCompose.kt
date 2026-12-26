package com.eggfine.xgo.hook

import android.content.Context
import android.view.View
import java.lang.reflect.Method
import java.lang.reflect.Modifier
import java.lang.reflect.Proxy

/** X has its own Compose runtime. Use its AndroidView bridge, never the module's Composer. */
internal class HostCompose(
    private val loader: ClassLoader,
    val adaptive: Boolean,
    relocated: (UiSite) -> Unit,
) {
    fun type(name: String): Class<*> = Class.forName(name, false, loader)

    // Resolution runs once per process at installation, never in a Compose callback.
    private val resolver = UiResolver(adaptive, ::declarations, relocated)

    private fun declarations(owner: String): List<UiMethod<Method>> =
        type(owner).declaredMethods.mapNotNull { method ->
            val flags = method.modifiers
            if (Modifier.isPublic(flags) && Modifier.isStatic(flags) && Modifier.isFinal(flags) &&
                !method.isSynthetic && method.returnType == Void.TYPE
            ) UiMethod(method.name, method.parameterTypes.map { it.name }, method) else null
        }

    fun target(site: UiSite): Method = resolver.target(site).apply { isAccessible = true }

    // Filtering drawer items doesn't require X's AndroidView bridge.
    private val function by lazy { type("kotlin.jvm.functions.Function1") }
    private val unit by lazy { type("kotlin.Unit").getDeclaredField("a").apply { isAccessible = true }.get(null) }
    private val empty by lazy { type("androidx.compose.ui.r").getDeclaredField("a").apply { isAccessible = true }.get(null) }
    private val androidView by lazy { target(UiSite.ANDROID_VIEW) }
    val click by lazy { function.getMethod("invoke", Any::class.java) }
    val composePost by lazy { type("kotlin.jvm.functions.Function0").getMethod("invoke") }

    fun requireBridge() {
        check(function.isInterface && type("kotlin.Unit").isInstance(unit))
        check(type("androidx.compose.ui.Modifier").isInstance(empty))
        check(androidView.parameterTypes[0] == click.declaringClass)
    }

    private fun function1(action: (Any) -> Any?): Any =
        Proxy.newProxyInstance(loader, arrayOf(function)) { proxy, method, args ->
            when (method.name) {
                "invoke" -> action(requireNotNull(args?.firstOrNull()))
                "equals" -> proxy === args?.firstOrNull()
                "hashCode" -> System.identityHashCode(proxy)
                "toString" -> "XGO.ViewBinding"
                else -> null
            }
        }

    fun render(
        composer: Any,
        modifier: Any?,
        factory: (Context) -> View,
        update: (View) -> Unit,
    ) {
        val create = function1 { factory(it as Context) }
        val bind = function1 { update(it as View); unit }
        androidView.invoke(null, create, modifier ?: empty, bind, composer, 0, 0)
    }
}
