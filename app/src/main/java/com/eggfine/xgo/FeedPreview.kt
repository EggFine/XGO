package com.eggfine.xgo

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.ScrollableDefaults
import androidx.compose.foundation.gestures.snapping.SnapLayoutInfoProvider
import androidx.compose.foundation.gestures.snapping.SnapPosition
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import com.eggfine.shadow.ui.Shadow
import com.eggfine.shadow.ui.ShadowColors
import com.eggfine.shadow.ui.ShadowPage
import com.eggfine.shadow.ui.ShadowSection

@Composable
internal fun FeedIcon(style: FeedStyle) {
    val color = Shadow.colors.ink
    Canvas(Modifier.size(23.dp)) {
        val u = size.width / 24
        fun panel(x: Float, y: Float, w: Float, h: Float) {
            drawRoundRect(color, Offset(x*u, y*u), Size(w*u, h*u), CornerRadius(2.1f*u),
                style = Stroke(1.65f*u))
        }
        when (style) {
            FeedStyle.GRID -> for (x in listOf(2f, 13.5f)) {
                panel(x, 2f, 8.5f, 8.5f)
                panel(x, 13.5f, 8.5f, 8.5f)
            }
            FeedStyle.PAGES -> {
                panel(5f, 4.5f, 14f, 15f)
                for (y in listOf(1f, 23f)) drawLine(color, Offset(8f,y)*u, Offset(16f,y)*u, 1.4f*u, StrokeCap.Round)
            }
            else -> {
                panel(2f, 3f, 20f, 8f)
                panel(2f, 14.5f, 20f, 6.5f)
            }
        }
    }
}

/** A bounded, interactive illustration. It never needs access to X or a signed-in account. */
@Composable
internal fun FeedPreview(style: FeedStyle) {
    ShadowSection(stringResource(R.string.feed_preview)) {
        ShadowPage(style.ordinal, Modifier.fillMaxWidth().height(184.dp)) { page ->
            val mode = FeedStyle.entries[page]
            val state = rememberLazyListState()
            val snap = mode == FeedStyle.PAGES
            val grid = mode == FeedStyle.GRID
            val palette = Shadow.colors
            val fling = if (snap) {
                val provider = remember(state) {
                    val native = SnapLayoutInfoProvider(state, SnapPosition.Start)
                    object : SnapLayoutInfoProvider by native {
                        override fun calculateApproachOffset(velocity: Float, decayOffset: Float) = 0f
                    }
                }
                rememberSnapFlingBehavior(provider)
            } else ScrollableDefaults.flingBehavior()
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                state = state,
                flingBehavior = fling,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = if (snap) 0.dp else 10.dp),
                verticalArrangement = Arrangement.spacedBy(if (snap) 0.dp else 8.dp),
            ) {
                items(if (grid) 5 else 10) { index ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                        val columns = if (grid) 2 else 1
                        repeat(columns) { col ->
                            val height = when (mode) {
                                FeedStyle.ORIGINAL -> 107.dp
                                FeedStyle.GRID -> if ((index + col) % 2 == 0) 140.dp else 127.dp
                                FeedStyle.READER -> 136.dp
                                FeedStyle.PAGES -> 184.dp
                            }
                            Canvas(Modifier.weight(1f).height(height).clearAndSetSemantics {}) {
                                miniPost(index * columns + col, mode, palette)
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun DrawScope.miniPost(index: Int, mode: FeedStyle, palette: ShadowColors) {
    val w = size.width
    val h = size.height
    val page = mode == FeedStyle.PAGES
    val compact = mode == FeedStyle.GRID
    val original = mode == FeedStyle.ORIGINAL
    val reading = mode == FeedStyle.READER
    val dark = palette.canvas.luminance() < .42f
    val top = if (page) 9.dp.toPx() else 0f
    val card = if (original) 0f else 8.dp.toPx()
    val left = card + if (original) 21.dp.toPx() else 0f
    val width = w - card - left
    val ink = palette.ink
    fun line(x: Float, y: Float, width: Float, thick: Float, alpha: Float) =
        drawRoundRect(ink.copy(alpha = alpha), Offset(x,y), Size(width,thick), CornerRadius(thick / 2))

    if (!original) {
        drawRoundRect(if (dark) Color(0xff222b36) else Color(0xffeef3f8),
            Offset(0f, top), Size(w, h - 2*top), CornerRadius(11.dp.toPx()))
    }
    val avatar = if (original) 8.dp.toPx() else 5.dp.toPx()
    val y = top + if (original) avatar + 2.dp.toPx() else 14.dp.toPx()
    val x = if (original) avatar else card + avatar
    drawCircle(if (index % 2 == 0) Color(0xff559abe) else Color(0xffe5a37c), avatar, Offset(x,y))
    drawCircle(Color.White.copy(.80f), avatar * .31f, Offset(x, y-avatar*.22f))
    drawArc(Color.White.copy(.80f), 180f, 180f, true,
        Offset(x-avatar*.6f,y+avatar*.16f),Size(avatar*1.2f,avatar*.8f))
    val byline = if (original) left else left + avatar*2 + 4.dp.toPx()
    line(byline,y-1.5.dp.toPx(),width * .25f,3.dp.toPx(),.55f)
    line(byline+width*.29f,y-1.5.dp.toPx(),width*.13f,3.dp.toPx(),.16f)
    val thickness = if (reading) 4.5.dp.toPx() else 3.dp.toPx()
    val start = y+10.dp.toPx()
    line(left, start, width * .91f, thickness, if (reading) .64f else .33f)
    line(left, start+thickness+4.dp.toPx(), width * (.52f + .06f*(index%4)), thickness, .20f)
    val pictureTop = start + 2*thickness + 10.dp.toPx()
    val pictureBottom = h - top - 19.dp.toPx()
    val rect = Rect(left, pictureTop, left + width, pictureBottom)
    clipPath(Path().apply { addRoundRect(RoundRect(rect, CornerRadius(6.dp.toPx()))) }) {
        translate(rect.left, rect.top) { landscape(index, rect.width, rect.height) }
    }
    val actionY = pictureBottom + 9.dp.toPx()
    repeat(if (compact) 3 else 5) { action ->
        val centerX = left + 4.dp.toPx() + width * action / (if (compact) 3.2f else 5.2f)
        drawCircle(ink.copy(.36f), 2.3.dp.toPx(), Offset(centerX,actionY), style = Stroke(.95.dp.toPx()))
        line(centerX + 5.dp.toPx(), actionY - 1.dp.toPx(), 8.dp.toPx(), 2.dp.toPx(), .17f)
    }
    if (original) line(0f,h-1f,w,1f,.10f)
}

private class Scene(val sky: List<Color>, val far: Color, val near: Color, val shore: Color, val sunX: Float)

private val scenes = listOf(
    Scene(listOf(Color(0xff6196cc), Color(0xffa5d9e9), Color(0xfff3efd5)),
        Color(0xff5996ae), Color(0xff287488), Color(0xff185166), .70f),
    Scene(listOf(Color(0xffbc91b6), Color(0xffffc49d), Color(0xffffeacf)),
        Color(0xffba7683), Color(0xff875c7e), Color(0xff493e62), .26f),
    Scene(listOf(Color(0xff86bbbf), Color(0xffd7eacc), Color(0xffffe7a9)),
        Color(0xff76ad98), Color(0xff387c74), Color(0xff175455), .48f),
    Scene(listOf(Color(0xff313662), Color(0xff978bce), Color(0xffe4c5dc)),
        Color(0xff8170a5), Color(0xff545581), Color(0xff2b3051), .78f),
)

private fun DrawScope.landscape(index: Int, w: Float, h: Float) {
    val scene = scenes[index % scenes.size]
    val sky = scene.sky
    drawRect(Brush.verticalGradient(sky, endY = h * .78f), size = Size(w,h))
    val sun = Offset(w * scene.sunX, h * (.29f + (index % 3) * .045f))
    drawCircle(Brush.radialGradient(listOf(Color(0xaffff2cb),Color.Transparent),sun,h*.46f),h*.46f,sun)
    drawCircle(Color(0xfffff6d9),h*.123f,sun)
    fun ridge(offset: Float, color: Color) {
        val path = Path().apply {
            moveTo(0f,h)
            lineTo(0f,h * (.32f + offset))
            cubicTo(.14f*w, (.7f + offset)*h, .21f*w, (.1f + offset)*h, .37f*w, (.49f + offset)*h)
            cubicTo(.53f*w, (.82f + offset)*h, .72f*w, (.16f + offset)*h, w, (.41f + offset)*h)
            lineTo(w,h)
            close()
        }
        drawPath(path,color)
    }
    ridge(.04f + .03f * (index % 3), scene.far)
    scale(-1f, 1f, Offset(w/2,h/2)) {
        ridge(.16f + .04f * (index % 2), scene.near)
    }
    drawRect(Brush.verticalGradient(listOf(sky[1],sky[0]), startY=h*.72f,endY=h),
        Offset(0f,h*.72f),Size(w,h*.28f))
    for (i in 0..4) {
        val span = (.12f-.014f*i)*h
        val y = h*(.755f+.049f*i)
        drawLine(Color.White.copy(.72f), Offset(sun.x-span,y), Offset(sun.x+span,y), .85.dp.toPx())
    }
    drawPath(Path().apply {
        moveTo(0f,h*.63f); quadraticTo(w*.14f,h*.72f,w*.34f,h)
        lineTo(0f,h); close()
        moveTo(w,h*.52f); quadraticTo(w*.89f,h*.8f,w*.73f,h)
        lineTo(w,h); close()
    }, scene.shore)
}
