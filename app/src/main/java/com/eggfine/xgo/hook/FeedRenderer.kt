package com.eggfine.xgo.hook

import com.eggfine.xgo.FeedStyle
import java.lang.reflect.Modifier

/**
 * Compose runs in X's class loader. The original LazyItemScope, post lambda and
 * composer stay in that runtime. No post text, media URLs or account data cross
 * into XGO's settings app.
 */
internal class FeedRenderer(private val host: HostCompose, private val style: FeedStyle) {
    private fun type(name: String) = host.type(name)
    private val ui = "androidx.compose.ui."
    private val runtime = "androidx.compose.runtime."
    private val foundation = "androidx.compose.foundation."
    private val layout = foundation + "layout."
    private val int = Integer.TYPE
    private val float = java.lang.Float.TYPE
    private val bool = java.lang.Boolean.TYPE
    private val obj = Any::class.java
    private val modifier = type(ui + "Modifier")
    private val plain = type(ui + "r").getField("a").get(null)
    private val unit = checkNotNull(type("kotlin.Unit").getField("a").get(null))
    private val f2 = type("kotlin.jvm.functions.Function2")
    private val f3 = type(FUNCTION3)
    private val invoke = f3.getMethod("invoke", obj, obj, obj)
    private val composer = type(runtime + "Composer")
    private val impl = type(runtime + "r0")
    private val read = impl.getMethod("m", type(runtime + "l2"))
    private val startKey = impl.getMethod("k0", int, obj)
    private val endKey = impl.getMethod("u", bool)
    private val lambda = type(runtime + "internal.g")
    private val block = lambda.getConstructor(int, bool, obj)
    private val blockBody = lambda.getField("c")
    private val post = type("com.x.urt.ui.r1")
    private val density = type(ui + "unit.d")
    private val localDensity = type(ui + "platform.s1").getField("e").get(null)
    private val densityValue = density.getMethod("b")
    private val fontScale = density.getMethod("e1")
    private val densityOf = type(ui + "unit.e").getConstructor(float, float)
    private val provided = type(runtime + "l2").getMethod("a", obj)
    private val provide = type(runtime + "i").getMethod("c", type(runtime + "m2"), f2, composer, int)
    private val measurePolicy = type(ui + "layout.e1")
    private val node = type(ui + "layout.n").getMethod("b", modifier, lambda, measurePolicy, composer, int)
    private val column = checkNotNull(type(layout + "d0").getField("a").get(null))
    private val row = if (style == FeedStyle.GRID) type(layout + "l3").getField("a").get(null) else null
    private val center = if (style == FeedStyle.PAGES) {
        val alignment = type(ui + "b").getField("e").get(null)
        type(layout + "u").getMethod("c", type(ui + "d"), bool).call(null, alignment, false)
    } else null
    private val pageHeight = if (center != null) type(foundation + "lazy.g").getField("b") else null
    private val stateValue = pageHeight?.let { type(runtime + "o3").getMethod("getValue") }
    private val minHeight = pageHeight?.let { type(layout + "s3").getMethod("j", modifier, float, float) }
    private val width = type(layout + "s3").getMethod("g", modifier, float)
    private val padding = type(layout + "c").getMethod("F", modifier, float, float)
    private val background = type(foundation + "p").getMethod("k", java.lang.Long.TYPE, modifier)
    private val shape = type(ui + "graphics.g1")
    private val round = type(foundation + "shape.j").getMethod("c", float)
    private val clip = type(ui + "draw.k").getMethod("c", modifier, shape)
    private val border = type(foundation + "p").getMethod("m", modifier, float, java.lang.Long.TYPE, shape)
    private val palette = type("com.x.xds.core.c").getField("a").get(null)
    private val paper = type("com.x.xds.core.a").getField("b")
    private val light = type("com.x.xds.core.a").getField("a")

    init {
        check(modifier.isInstance(plain) && f3.isAssignableFrom(post) && f2.isAssignableFrom(lambda))
        check(measurePolicy.isInstance(column))
        if (style == FeedStyle.GRID) check(measurePolicy.isInstance(row))
        if (style == FeedStyle.PAGES) {
            check(measurePolicy.isInstance(center))
            check(checkNotNull(stateValue).declaringClass.isAssignableFrom(checkNotNull(pageHeight).type))
        }
        check(listOfNotNull(width, padding, background, clip, border, minHeight).all {
            Modifier.isStatic(it.modifiers) && it.returnType == modifier
        })
        check(light.type == bool && paper.type == java.lang.Long.TYPE && shape.isAssignableFrom(round.returnType))
        check(read.parameterTypes[0].isInstance(localDensity) && read.parameterTypes[0].isInstance(palette))
        check(density.isAssignableFrom(densityOf.declaringClass))
        check(listOf(node, provide).all { Modifier.isStatic(it.modifiers) && it.returnType == Void.TYPE })
        check(f2.isInterface && f3.isInterface && composer.isAssignableFrom(impl))
        check(fontScale.returnType == float && densityValue.returnType == float)
    }

    fun isPostContent(content: Any?): Boolean =
        lambda.isInstance(content) && post.isInstance(blockBody.get(content))

    // The second key in a pair still occupies its old index, but draws no duplicate post.
    val empty = hostProxy(f3) { _, _ -> unit }

    private fun content(key: Int, draw: (Any) -> Unit): Any {
        val callback = hostProxy(f2) { _, args ->
            draw(checkNotNull(args[0]))
            unit
        }
        return block.newInstance(key, false, callback)
    }

    private fun layout(composer: Any, mod: Any, policy: Any, key: Int, children: (Any) -> Unit) {
        node.call(null, mod, content(key, children), policy, composer, 1)
    }

    private fun card(base: Any, paperColor: Long, dark: Boolean, radius: Float, inset: Float): Any {
        val corners = round.call(null, radius)
        val edge = (if (dark) 0x26d8ebffL else 0x120b1f32L) shl 32
        val outline = border.call(null, base, .6f, edge, corners)
        val surface = background.call(null, paperColor, clip.call(null, outline, corners))
        return checkNotNull(padding.call(null, surface, 0f, inset))
    }

    fun row(first: Array<out Any?>, second: Array<out Any?>?, report: (Throwable) -> Unit): Any =
        hostProxy(f3) { _, args ->
            val scope = args[0]
            val composer = args[1]
            // Check host locals before opening a group. Never retry a partially drawn post.
            val inputs = runCatching {
                check(impl.isInstance(composer))
                val colors = read.call(composer, palette)
                val local = read.call(composer, localDensity)
                val dp = densityValue.call(local) as Float
                check(dp.isFinite() && dp > 0f)
                val height = if (pageHeight == null) 0 else {
                    (checkNotNull(stateValue).call(pageHeight.get(scope)) as Number).toInt()
                }
                Inputs(!light.getBoolean(colors), paper.getLong(colors), dp, fontScale.call(local) as Float, height)
            }.getOrElse {
                report(it)
                invoke.call(first[2], *args)
                if (second != null) invoke.call(second[2], *args)
                return@hostProxy unit
            }
            draw(first, second, checkNotNull(scope), checkNotNull(composer), inputs)
            unit
        }

    private data class Inputs(val dark: Boolean, val surface: Long, val dp: Float, val text: Float, val height: Int)

    private fun draw(first: Array<out Any?>, second: Array<out Any?>?, scope: Any, c: Any, inputs: Inputs) {
        val (dark, surface, dp, text, height) = inputs
        val canvas = (if (dark) 0xff101418L else 0xfff1f3f6L) shl 32
        val full = background.call(null, canvas, width.call(null, plain, 1f))

        fun post(slot: Array<out Any?>, target: Any, compact: Boolean) {
            // Key both children independently. Pairing can change after a refresh.
            startKey.call(target, 0x58474f21, slot[0])
            try {
                if (compact || style == FeedStyle.READER) {
                    val scale = if (compact) .74f else 1f
                    val font = if (compact) 1.16f else 1.10f
                    val adjusted = densityOf.newInstance(dp * scale, text * font)
                    val value = provided.call(localDensity, adjusted)
                    val native = content(0x58474f22) { inner -> invoke.call(slot[2], scope, inner, 1) }
                    provide.call(null, value, native, target, 1)
                } else invoke.call(slot[2], scope, target, 1)
            } finally {
                endKey.call(target, false)
            }
        }

        if (second != null) {
            val pair = checkNotNull(padding.call(null, full, 4f, 4f))
            layout(c, pair, checkNotNull(row), 0x58474f23) { parent ->
                fun cell(slot: Array<out Any?>, fraction: Float, key: Int) {
                    val half = width.call(null, plain, fraction)
                    val tile = card(checkNotNull(padding.call(null, half, 4f, 0f)), surface, dark, 14f, 3f)
                    layout(parent, tile, column, key) { post(slot, it, true) }
                }
                // Compose Row measures the second child against the remaining width.
                cell(first, .5f, 0x58474f24)
                cell(second, 1f, 0x58474f25)
            }
        } else if (style == FeedStyle.PAGES) {
            // A minimum height, not a forced height. Long posts can still reach their actions.
            val minimum = if (height in 1 until Int.MAX_VALUE) height / dp else 0f
            val page = checkNotNull(checkNotNull(minHeight).call(null, full, minimum, Float.NaN))
            layout(c, page, checkNotNull(center), 0x58474f26) { parent ->
                val inset = padding.call(null, width.call(null, plain, 1f), 8f, 10f)
                val tile = card(checkNotNull(inset), surface, dark, 20f, 5f)
                layout(parent, tile, column, 0x58474f27) { post(first, it, false) }
            }
        } else {
            val reader = style == FeedStyle.READER
            val padded = padding.call(null, full, if (reader) 12f else 8f, if (reader) 6f else 4f)
            val tile = card(checkNotNull(padded), surface, dark, if (reader) 17f else 14f, if (reader) 8f else 3f)
            layout(c, tile, column, 0x58474f28) { post(first, it, false) }
        }
    }
}
