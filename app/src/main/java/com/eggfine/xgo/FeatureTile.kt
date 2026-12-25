package com.eggfine.xgo

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import com.eggfine.shadow.ui.Shadow

/** Miniature screens use only the chosen settings, never profile or search data. */
@Composable
internal fun FeaturePicture(section: Section, settings: ModuleSettings) {
    val palette = Shadow.colors
    val accent = palette.accent
    val ink = palette.ink
    val frame = lerp(palette.surface, palette.muted, .54f)
    val line = lerp(palette.surface, ink, .18f)
    val blue = lerp(palette.surface, accent, .18f)
    val paper = palette.surface
    val nav = settings.navigation
    Canvas(Modifier.fillMaxSize().graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }) {
        val factor = minOf(size.width / 136f, size.height / 68f)
        translate((size.width - 136f * factor) * .5f, (size.height - 68f * factor) * .5f) {
            scale(factor, pivot = Offset.Zero) {
                fun rect(x: Float, y: Float, w: Float, h: Float, radius: Float, color: Color) =
                    drawRoundRect(color, Offset(x, y), Size(w, h), CornerRadius(radius))
                fun stroke(x: Float, y: Float, right: Float, bottom: Float, color: Color, width: Float = 1.65f) =
                    drawLine(color, Offset(x, y), Offset(right, bottom), width, StrokeCap.Round)
                fun bar(x: Float, y: Float, width: Float, color: Color = line) = rect(x, y, width, 3f, 1.5f, color)
                fun avatar(x: Float, y: Float, r: Float) {
                    drawCircle(blue, r, Offset(x,y))
                    drawCircle(accent, r * .31f, Offset(x, y - r * .26f))
                    drawArc(accent, 180f, 180f, true, Offset(x-r*.65f, y+r*.14f), Size(r*1.3f, r*.91f))
                }
                fun search(x: Float, y: Float, zoom: Float, color: Color) {
                    drawCircle(color, zoom, Offset(x,y), style = Stroke(1.5f))
                    stroke(x+zoom*.72f,y+zoom*.72f,x+zoom*1.48f,y+zoom*1.48f,color)
                }
                val bottom = section == Section.BAR
                val topY = if (bottom) -32f else 2f
                clipRect(0f,0f,136f,68f) {
                    drawRoundRect(frame, Offset(1f,topY), Size(134f,97f), CornerRadius(19f), style = Stroke(1.45f))
                    when (section) {
                        Section.BAR -> {
                            avatar(20f,10f,8f)
                            bar(33f, 4f, 47f)
                            bar(33f, 13f, 66f)
                            stroke(3f,25f,133f,25f,line,1f)
                            val tabs = nav.slots(listOf("HOME","EXPLORE","GROK","NOTIFICATIONS","DM"))
                            val centers = slotCenters(tabs)
                            tabs.forEachIndexed { i, id ->
                                val x = 9f + centers[i]*118
                                val tone = if (id == "HOME") accent else palette.muted
                                when (id) {
                                    "HOME" -> drawPath(Path().apply {
                                        moveTo(x-6f,39f); lineTo(x,34f); lineTo(x+6f,39f)
                                        lineTo(x+5f,46f); lineTo(x-5f,46f); close()
                                    }, tone)
                                    Navigation.SEARCH -> search(x-1f,39f,4.3f,tone)
                                    "GROK" -> {
                                        drawArc(tone,-25f,291f,false,Offset(x-5,35f),Size(10f,10f),style=Stroke(1.5f))
                                        stroke(x-5,45f,x+5,35f,tone)
                                    }
                                    "NOTIFICATIONS" -> {
                                        drawPath(Path().apply {
                                            moveTo(x-5,43f); cubicTo(x-4f,41f,x-4f,40f,x-4f,39f)
                                            cubicTo(x-4f,33f,x+4f,33f,x+4f,39f)
                                            cubicTo(x+4f,40f,x+4f,41f,x+5f,43f); close()
                                        },tone,style=Stroke(1.5f))
                                        stroke(x-1,46f,x+1,46f,tone)
                                    }
                                    "DM" -> {
                                        drawRoundRect(tone,Offset(x-5.6f,35.5f),Size(11.2f,9f),CornerRadius(2.3f),style=Stroke(1.5f))
                                        stroke(x-5,38f,x,41f,tone,1.25f); stroke(x,41f,x+5,38f,tone,1.25f)
                                    }
                                    Navigation.ME -> avatar(x,40f,7f)
                                    Navigation.POST -> {
                                        drawCircle(accent,8f,Offset(x,40f))
                                        stroke(x-3.4f,40f,x+3.4f,40f,palette.onAccent)
                                        stroke(x,36.6f,x,43.4f,palette.onAccent)
                                    }
                                }
                            }
                            rect(46f,56.5f,44f,3.2f,1.6f,ink)
                        }
                        Section.DRAWER -> {
                            stroke(91f,4f,91f,68f,frame,1f)
                            avatar(23f,20f,9f)
                            bar(38f,15f,34f,palette.muted)
                            bar(38f,23f,19f)
                            stroke(12f,34f,80f,34f,line,1f)
                            val available = DrawerItem.primary.count { it !in settings.drawer.hidden }
                            repeat(minOf(3,available)) { i ->
                                rect(15f,40f+i*10,5f,5f,1.5f,if (i==0) accent else frame)
                                bar(26f,41f+i*10,42f-6*i,if (i==0) accent else frame)
                            }
                            rect(99f,15f,27f,18f,4f,line)
                            bar(99f,39f,26f)
                            bar(99f,47f,18f)
                        }
                        Section.SEARCH -> {
                            rect(11f,12f,114f,23f,11.5f,lerp(paper,ink,.063f))
                            search(23f,23f,4.4f,palette.muted)
                            bar(36f,22f,32f,frame)
                            stroke(73f,18f,73f,28f,accent)
                            if (settings.search != SearchDestination.DIRECT) {
                                repeat(2) { i ->
                                    val y = 46f+13*i
                                    if (settings.search == SearchDestination.HISTORY) {
                                        drawCircle(accent,4.2f,Offset(21f,y),style=Stroke(1.4f))
                                        stroke(21f,y-2f,21f,y,accent,1.2f)
                                        stroke(21f,y,22.8f,y+1f,accent,1.2f)
                                    } else {
                                        stroke(15f,y+2,19f,y-2,accent)
                                        stroke(19f,y-2,22f,y+1,accent)
                                        stroke(22f,y+1,27f,y-4,accent)
                                    }
                                    bar(33f,y-1,if (i==0) 63f else 40f)
                                }
                            }
                        }
                        Section.ME -> {
                            rect(9f,10f,118f,24f,9f,blue)
                            drawCircle(paper,15f,Offset(30f,34f))
                            avatar(30f,34f,12.5f)
                            bar(50f,39f,33f,palette.muted)
                            if (settings.drawer.pinned.isEmpty()) {
                                bar(17f,52f,82f)
                                bar(17f,60f,51f)
                            } else {
                                repeat(minOf(settings.drawer.pinned.size,4)) {
                                    rect(14f+28*it,51f,24f,10f,5f,if (it==0) accent else frame)
                                }
                            }
                        }
                        else -> Unit
                    }
                    val mask = if (bottom) Brush.verticalGradient(
                        0f to Color.Transparent, .36f to Color.Black, startY=0f, endY=68f,
                    ) else Brush.verticalGradient(.62f to Color.Black, 1f to Color.Transparent, startY=0f, endY=68f)
                    drawRect(mask, size = Size(136f,68f), blendMode = BlendMode.DstIn)
                }
            }
        }
    }
}
