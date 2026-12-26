package com.eggfine.xgo

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import com.eggfine.shadow.ui.Shadow
import com.eggfine.shadow.ui.ShadowIconButton

internal enum class Glyph { HOME, FEATURES, ABOUT, REFRESH, ARROW, PHONE, LAYERS, SCOPE, TIMER, BACK, NEXT, HEART, UP, DOWN, DOWNLOAD, RESET, EDIT, TYPE, REMOVE }

@Composable
internal fun GlyphButton(icon: Glyph, description: Int, onClick: () -> Unit) {
    ShadowIconButton(stringResource(description), onClick) { GlyphIcon(icon) }
}

@Composable
internal fun GlyphIcon(icon: Glyph, muted: Boolean = false, size: Dp = if (muted) 20.dp else 23.dp) {
    val color = if (muted) Shadow.colors.muted else Shadow.colors.ink
    val mirror = LocalLayoutDirection.current == LayoutDirection.Rtl &&
        (icon == Glyph.BACK || icon == Glyph.NEXT || icon == Glyph.ARROW)
    Canvas(Modifier.size(size).graphicsLayer { scaleX = if (mirror) -1f else 1f }) {
        val line = Stroke(width = 1.65f, cap = StrokeCap.Round)
        fun edge(x1: Float, y1: Float, x2: Float, y2: Float) =
            drawLine(color, Offset(x1, y1), Offset(x2, y2), line.width, StrokeCap.Round)
        scale(this.size.width / 24f, pivot = Offset.Zero) {
            when (icon) {
                Glyph.REMOVE -> {
                    drawCircle(color, radius = 9f, center = Offset(12f, 12f), style = line)
                    edge(8f,12f,16f,12f)
                }
                Glyph.TYPE -> {
                    edge(1.5f, 19f, 7.5f, 4.5f)
                    edge(7.5f, 4.5f, 13.5f, 19f)
                    edge(3.7f, 14f, 11.3f, 14f)
                    drawPath(Path().apply {
                        moveTo(16f, 11f)
                        cubicTo(19f, 9f, 22f, 10f, 22f, 13f)
                        lineTo(22f, 19f)
                        moveTo(22f, 14f)
                        cubicTo(12f, 13f, 15f, 22f, 21.7f, 17.4f)
                    }, color, style = line)
                }
                Glyph.EDIT -> {
                    drawPath(Path().apply {
                        moveTo(4f, 16f); lineTo(16f, 4f); lineTo(20f, 8f); lineTo(8f, 20f)
                        lineTo(3f, 21f); close()
                    }, color, style = line)
                    edge(13f, 7f, 17f, 11f)
                }
                Glyph.RESET -> {
                    drawArc(color, -145f, 302f, false, Offset(4f, 4f), Size(16f, 16f), style = line)
                    edge(4f, 3f, 4f, 8.5f)
                    edge(4f, 8.5f, 9.5f, 8.5f)
                    edge(12f, 8f, 12f, 12f)
                    edge(12f, 12f, 15f, 14f)
                }
                Glyph.UP, Glyph.DOWN -> {
                    val delta = if (icon == Glyph.UP) 3.5f else -3.5f
                    edge(5f, 12f + delta, 12f, 12f - delta)
                    edge(12f, 12f - delta, 19f, 12f + delta)
                }
                Glyph.DOWNLOAD -> {
                    edge(12f, 3f, 12f, 15f)
                    edge(7.5f, 10.5f, 12f, 15f)
                    edge(12f, 15f, 16.5f, 10.5f)
                    edge(4f, 16f, 4f, 20f)
                    edge(4f, 20f, 20f, 20f)
                    edge(20f, 20f, 20f, 16f)
                }
                Glyph.HEART -> drawPath(Path().apply {
                    moveTo(12f, 20.7f)
                    cubicTo(10f, 19.2f, 2f, 13.5f, 2f, 8.6f)
                    cubicTo(2f, 3f, 8.9f, 1.3f, 12f, 6.4f)
                    cubicTo(15.1f, 1.3f, 22f, 3f, 22f, 8.6f)
                    cubicTo(22f, 13.5f, 14f, 19.2f, 12f, 20.7f)
                    close()
                }, color, style = line)
                Glyph.BACK -> {
                    edge(15.5f, 4.5f, 8f, 12f)
                    edge(8f, 12f, 15.5f, 19.5f)
                }
                Glyph.NEXT -> {
                    edge(9f, 5f, 16f, 12f)
                    edge(16f, 12f, 9f, 19f)
                }
                Glyph.HOME -> {
                    edge(3f, 10f, 12f, 2.8f)
                    edge(12f, 2.8f, 21f, 10f)
                    edge(3f, 10f, 4.5f, 20f)
                    edge(21f, 10f, 19.5f, 20f)
                    edge(4.5f, 20f, 19.5f, 20f)
                    edge(10f, 15.5f, 14f, 15.5f)
                }
                Glyph.FEATURES -> {
                    edge(2.5f, 7f, 6f, 7f)
                    drawCircle(color, 2.8f, Offset(9f, 7f), style = line)
                    edge(12f, 7f, 21.5f, 7f)
                    edge(2.5f, 17f, 12f, 17f)
                    drawCircle(color, 2.8f, Offset(15f, 17f), style = line)
                    edge(18f, 17f, 21.5f, 17f)
                }
                Glyph.ABOUT -> {
                    drawCircle(color, 9f, Offset(12f, 12f), style = line)
                    drawCircle(color, 1.1f, Offset(12f, 8f))
                    edge(12f, 11.5f, 12f, 16.5f)
                }
                Glyph.REFRESH -> {
                    drawArc(color, -21f, 335f, false, Offset(4f, 4f), Size(16f, 16f), style = line)
                    edge(17.8f, 2.1f, 17.8f, 6.6f)
                    edge(13.3f, 6.6f, 17.8f, 6.6f)
                }
                Glyph.ARROW -> {
                    edge(6f, 18f, 18f, 6f)
                    edge(8f, 6f, 18f, 6f)
                    edge(18f, 6f, 18f, 16f)
                }
                Glyph.PHONE -> {
                    drawRoundRect(
                        color, Offset(5f, 2f), Size(14f, 20f),
                        androidx.compose.ui.geometry.CornerRadius(3f), style = line,
                    )
                    edge(10.5f, 18.5f, 13.5f, 18.5f)
                }
                Glyph.LAYERS -> {
                    edge(12f, 2.5f, 2.5f, 8f)
                    edge(12f, 2.5f, 21.5f, 8f)
                    for (y in listOf(8f, 12f, 16f)) {
                        edge(2.5f, y, 12f, y + 5f)
                        edge(21.5f, y, 12f, y + 5f)
                    }
                }
                Glyph.SCOPE -> {
                    drawCircle(color, 8f, Offset(12f, 12f), style = line)
                    drawCircle(color, 3f, Offset(12f, 12f), style = line)
                    edge(12f, 1f, 12f, 4f)
                    edge(12f, 20f, 12f, 23f)
                    edge(1f, 12f, 4f, 12f)
                    edge(20f, 12f, 23f, 12f)
                }
                Glyph.TIMER -> {
                    drawCircle(color, 8.2f, Offset(12f, 13.5f), style = line)
                    edge(10f, 2f, 14f, 2f)
                    edge(12f, 9f, 12f, 13.5f)
                    edge(12f, 13.5f, 15f, 15f)
                }
            }
        }
    }
}
