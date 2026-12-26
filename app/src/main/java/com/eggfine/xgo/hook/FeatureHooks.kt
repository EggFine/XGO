package com.eggfine.xgo.hook

import io.github.libxposed.api.XposedInterface
import java.lang.reflect.Method

internal typealias RegisterHook = (Method, String, (XposedInterface.Chain) -> Any?) -> Unit

/** Each capability is all-or-nothing, even if the framework fails on its last registration. */
internal class FeatureHooks<H>(private val unhook: (H) -> Unit) {
    @Volatile var active = false
        private set

    fun install(register: ((H) -> Unit) -> Unit) {
        val handles = mutableListOf<H>()
        try {
            register { handles.add(it) }
            active = true
        } finally {
            if (!active) {
                // An interceptor still in flight stays a pass-through if removal itself fails.
                for (handle in handles.asReversed()) runCatching { unhook(handle) }
            }
        }
    }
}
