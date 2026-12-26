package com.eggfine.xgo.feed

import android.graphics.*
import androidx.core.graphics.withTranslation
import android.graphics.drawable.Drawable
import android.widget.ImageView
import kotlin.math.*
import kotlin.random.Random

/** Local illustrations for settings. The real timeline never uses these. */
internal object PreviewPictures : PostImages {
    fun scene(index: Int): Drawable = Horizon(index)

    override fun load(target: ImageView, url: String): () -> Unit {
        target.setImageDrawable(Horizon(url.toInt()))
        return { target.setImageDrawable(null) }
    }
}

internal class Horizon(private val scene: Int) : Drawable() {
    var phase: Float? = null
    override fun getIntrinsicWidth() = 900
    override fun getIntrinsicHeight() = 810
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val sky = when (scene % 4) {
        0 -> intArrayOf(0xff112338.toInt(), 0xff627e97.toInt(), 0xfff3b787.toInt(), 0xffffdcc2.toInt())
        1 -> intArrayOf(0xff03232e.toInt(), 0xff1c7783.toInt(), 0xff92cfc1.toInt(), 0xfffaefd5.toInt())
        2 -> intArrayOf(0xff37284b.toInt(), 0xffac606f.toInt(), 0xfff1a871.toInt(), 0xffffdfae.toInt())
        else -> intArrayOf(0xff10152a.toInt(), 0xff29365e.toInt(), 0xff4d6ca6.toInt(), 0xffedafaa.toInt())
    }

    override fun draw(canvas: Canvas) {
        val rnd = Random(scene)
        canvas.withTranslation(bounds.left.toFloat(), bounds.top.toFloat()) {
            canvas.scale(bounds.width() / 900f, bounds.height() / 810f)
            p.shader = LinearGradient(0f, 0f, 0f, 480f, sky, null, Shader.TileMode.CLAMP)
            canvas.drawRect(0f, 0f, 900f, 810f, p)
            p.shader = null
            repeat(94) {
                p.color = Color.argb(rnd.nextInt(45, 188), 236, 248, 255)
                canvas.drawCircle(rnd.nextFloat() * 900, rnd.nextFloat() * 230, rnd.nextFloat() * 1.65f, p)
            }
            val x = listOf(603f, 293f, 428f, 534f)[scene % 4]
            val time = phase?.times(2f * PI.toFloat())
            val y = if (time != null) 280f + 22f * sin(time) else if (scene % 2 == 0) 280f else 215f
            p.shader = RadialGradient(x, y, 210f, 0x88ffe5b7.toInt(), 0x00ffd099, Shader.TileMode.CLAMP)
            canvas.drawCircle(x, y, 210f, p)
            p.shader = null
            p.color = 0xfffff0cf.toInt()
            canvas.drawCircle(x, y, if (scene % 2 == 0) 49f else 35f, p)
            repeat(4) { n ->
                val path = Path()
                path.moveTo(0f, 500f)
                for (i in 0..900 step 3) {
                    val side = abs(i - x) / 560f
                    val ridge = 414 + 25 * n - side * (160 - 12 * n) +
                        29 * sin(i / 80f + n * 1.8f + scene) + 11 * sin(i / 27f + n) + 4 * sin(i / 7f)
                    path.lineTo(i.toFloat(), ridge + rnd.nextFloat() * 6)
                }
                path.lineTo(900f, 515f)
                path.close()
                p.color = Color.argb(65 + n * 58, 8, 24, 36)
                canvas.drawPath(path, p)
            }
            p.shader = LinearGradient(0f, 497f, 0f, 810f, intArrayOf(sky[2], sky[1], sky[0]), null, Shader.TileMode.CLAMP)
            canvas.drawRect(0f, 497f, 900f, 810f, p)
            p.shader = null
            repeat(560) {
                val px = rnd.nextFloat() * 970 - 65 + if (time == null) 0f else 9f * sin(time * 3 + it * .72f)
                val py = 497f + rnd.nextFloat() * 312 + if (time == null) 0f else 2f * cos(it + time * 4)
                p.color = if (abs(px - x) < 38f + rnd.nextFloat() * 65f) 0x9dffe8bd.toInt() else 0x2806182b
                canvas.drawRect(px, py, px + rnd.nextFloat() * 86f, py + rnd.nextFloat() * 2.8f, p)
            }
            if (time != null) {
                p.color = 0xff231d31.toInt()
                p.strokeWidth = 1.25f
                repeat(7) { i ->
                    val bx = 250f + 550 * ((phase!! + i * .035f) % 1f)
                    val by = 197f + 24 * cos(i * .8f + time)
                    val dy = 3.4f * sin(time * 8 + i)
                    canvas.drawLine(bx - 6, by - dy, bx, by + 1, p)
                    canvas.drawLine(bx, by + 1, bx + 6, by - dy, p)
                }
                canvas.translate(410f - 68f * cos(time), 550f + 2f * sin(time * 5))
                canvas.rotate(2.5f * sin(time * 4))
            } else canvas.translate(if (x > 460) 281f else 628f, 561f)
            p.color = 0xff0f202b.toInt()
            canvas.drawPath(Path().apply {
                moveTo(-45f, 0f); lineTo(41f, 0f); lineTo(25f, 12f); lineTo(-32f, 10f); close()
            }, p)
            p.color = 0xfff9e6cc.toInt()
            canvas.drawPath(Path().apply {
                moveTo(1f, -94f); lineTo(-32f, -10f); lineTo(1f, -9f); close()
                moveTo(6f, -73f); lineTo(34f, -13f); lineTo(6f, -10f); close()
            }, p)
        }
    }

    @Deprecated("Drawable opacity is ignored on recent Android versions")
    override fun getOpacity() = PixelFormat.OPAQUE
    override fun setAlpha(alpha: Int) { p.alpha = alpha }
    override fun setColorFilter(filter: ColorFilter?) { p.colorFilter = filter }
}
