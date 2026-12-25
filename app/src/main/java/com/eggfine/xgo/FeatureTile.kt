package com.eggfine.xgo

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.eggfine.shadow.ui.*

@Composable
internal fun FeatureTile(
    section: Section,
    name: String,
    summary: String,
    modifier: Modifier = Modifier,
    onOpen: () -> Unit,
) {
    Column(
        modifier.clip(RoundedCornerShape(ShadowDimensions.surfaceRadius))
            .background(Shadow.colors.surface).shadowAction(onOpen).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Picture(section)
        Row(verticalAlignment = Alignment.CenterVertically) {
            ShadowText(name, Modifier.weight(1f), style = Shadow.type.body.copy(fontSize = 17.sp))
            GlyphIcon(Glyph.NEXT, muted = true, size = 15.dp)
        }
        ShadowText(summary, style = Shadow.type.caption, color = Shadow.colors.muted, maxLines = 2)
    }
}

/** Draw representations of the four places in X with one set of proportions. */
@Composable
private fun Picture(section: Section) {
    val colors = Shadow.colors
    val frame = lerp(colors.ink, colors.surface, .86f)
    val line = lerp(colors.ink, colors.surface, .61f)
    val face = lerp(colors.ink, colors.surface, .942f)
    val accent = Color(0xFF419BDF)
    val wash = lerp(colors.surface, accent, .16f)
    Canvas(Modifier.fillMaxWidth().height(79.dp)) {
        val factor = minOf(size.width / 136f, size.height / 79f)
        translate((size.width - 136f * factor) / 2f, 0f) {
            scale(factor, pivot = Offset.Zero) {
                fun box(x: Float, y: Float, w: Float, h: Float, r: Float, color: Color) {
                    drawRoundRect(color, Offset(x,y), Size(w,h), CornerRadius(r))
                }
                fun line(x: Float, y: Float, w: Float, color: Color = frame) = box(x, y, w, 3f, 1.5f, color)
                fun panel(x: Float, y: Float, w: Float, h: Float, r: Float) {
                    drawRoundRect(
                        Brush.linearGradient(listOf(wash, face, colors.surface), Offset(x,y), Offset(x+w,y+h)),
                        Offset(x,y), Size(w,h), CornerRadius(r),
                    )
                    drawRoundRect(frame, Offset(x,y), Size(w,h), CornerRadius(r), style = Stroke(1f))
                }
                when (section) {
                    Section.BAR -> {
                        line(21f, 10f, 58f)
                        line(21f, 18f, 88f)
                        panel(4f, 30f, 128f, 37f, 18.5f)
                        for (x in listOf(21f, 43f, 93f, 115f)) {
                            drawCircle(line, 4.6f, Offset(x,48.5f), style = Stroke(1.6f))
                        }
                        drawCircle(accent, 11.5f, Offset(68f,48.5f))
                        drawLine(Color.White, Offset(63.5f,48.5f), Offset(72.5f,48.5f), 1.8f, StrokeCap.Round)
                        drawLine(Color.White, Offset(68f,44f), Offset(68f,53f), 1.8f, StrokeCap.Round)
                    }
                    Section.DRAWER -> {
                        box(28f, 10f, 98f, 57f, 10f, face)
                        line(83f, 25f, 32f)
                        line(83f, 35f, 22f)
                        line(83f, 45f, 30f)
                        panel(13f, 4f, 63f, 67f, 10f)
                        drawCircle(accent, 6f, Offset(27f,17f))
                        line(37f, 15f, 24f, line)
                        for (i in 0..2) {
                            val y = 32f + i * 12
                            box(22f, y, 6f, 6f, 2f, if (i == 0) accent else line)
                            line(34f, y + 1.5f, 31f - i * 4, if (i == 0) accent else frame)
                        }
                    }
                    Section.SEARCH -> {
                        panel(8f, 8f, 120f, 29f, 14.5f)
                        drawCircle(accent, 5.6f, Offset(24f,21f), style = Stroke(1.8f))
                        drawLine(accent, Offset(28f,25f), Offset(32f,29f), 1.9f, StrokeCap.Round)
                        line(41f, 21f, 35f, line)
                        box(80f, 16f, 1.5f, 13f, .75f, accent)
                        for (i in 0..1) {
                            val y = 48f + i * 13
                            drawCircle(frame, 3f, Offset(24f,y))
                            line(35f, y-1.5f, 66f-i*25)
                        }
                    }
                    Section.ME -> {
                        panel(14f, 4f, 108f, 67f, 11f)
                        drawCircle(wash, 14f, Offset(40f,28f))
                        drawCircle(accent, 5f, Offset(40f,24f))
                        drawArc(accent, 180f, 180f, true, Offset(31f,31f), Size(18f,14f))
                        line(63f, 21f, 36f, line)
                        line(63f, 31f, 23f)
                        for (x in listOf(25f,55f,85f)) box(x,50f,25f,10f,5f, if (x==25f) wash else frame)
                    }
                    else -> Unit
                }
            }
        }
    }
}
