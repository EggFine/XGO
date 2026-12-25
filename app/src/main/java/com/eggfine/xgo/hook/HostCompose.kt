package com.eggfine.xgo.hook

import android.content.Context
import android.view.View
import java.lang.reflect.Method
import java.lang.reflect.Modifier
import java.lang.reflect.Proxy

/** X has its own Compose runtime. Use its AndroidView bridge, never the module's Composer. */
internal class HostCompose(private val loader: ClassLoader) {
    fun type(name: String): Class<*> = Class.forName(name, false, loader)

    fun target(owner: String, name: String, count: Int, vararg types: Pair<Int, String>): Method =
        type(owner).declaredMethods.single {
            it.name == name && it.parameterCount == count && Modifier.isStatic(it.modifiers) &&
                it.returnType == Void.TYPE && types.all { (index, expected) -> it.parameterTypes[index].name == expected }
        }.apply { isAccessible = true }

    private val function = type(FUNCTION1)
    private val unit = type("kotlin.Unit").getDeclaredField("a").apply { isAccessible = true }.get(null)
    private val empty = type("androidx.compose.ui.r").getDeclaredField("a").apply { isAccessible = true }.get(null)
    private val androidView = target(
        "androidx.compose.ui.viewinterop.g", "a", 6, 0 to FUNCTION1, 1 to MODIFIER,
        2 to FUNCTION1, 3 to COMPOSER, 4 to "int", 5 to "int",
    )
    val click = function.getMethod("invoke", Any::class.java)
    val composePost = type(FUNCTION0).getMethod("invoke")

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

    companion object {
        const val FUNCTION0 = "kotlin.jvm.functions.Function0"
        const val FUNCTION1 = "kotlin.jvm.functions.Function1"
        const val COMPOSER = "androidx.compose.runtime.Composer"
        const val MODIFIER = "androidx.compose.ui.Modifier"
    }
}
