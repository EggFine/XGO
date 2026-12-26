package com.eggfine.xgo

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.eggfine.shadow.ui.*

@Composable
internal fun PinControl(pinned: Boolean, language: String, toggle: () -> Unit) {
    val color = if (pinned) Shadow.colors.accent else Shadow.colors.muted
    ShadowIconButton((if (pinned) Label.UNPIN else Label.FAVORITE).text(language), toggle) {
        Canvas(Modifier.size(21.dp)) {
            val u = size.width / 24
            val path = Path().apply {
                moveTo(7*u, 3*u); lineTo(17*u, 3*u); lineTo(16*u, 11*u)
                lineTo(20*u, 15*u); lineTo(4*u, 15*u); lineTo(8*u, 11*u); close()
            }
            if (pinned) drawPath(path, color)
            drawPath(path, color, style = Stroke(1.7f*u))
            drawLine(color, Offset(12*u, 15*u), Offset(12*u, 22*u), 1.8f*u, StrokeCap.Round)
        }
    }
}

@Composable
internal fun Miniature(section: Section, settings: ModuleSettings) {
    val colors = Shadow.colors
    Canvas(Modifier.fillMaxSize()) {
        val u = minOf(size.width / 132, size.height / 68)
        val left = (size.width - u * 132) / 2f
        fun p(x: Float, y: Float) = Offset(left + x*u, y*u)
        fun box(x: Float, y: Float, w: Float, h: Float, radius: Float, level: Float, blue: Boolean = false) {
            val ink = if (blue) colors.accent else colors.ink
            drawRoundRect(ink.copy(alpha = level), p(x,y), Size(w*u, h*u), CornerRadius(radius*u))
        }
        if (section == Section.FILTERS) {
            val both = listOf(settings.filters.forYou.active, settings.filters.following.active)
            repeat(3) { i ->
                val y = 11f + i * 21
                box(8f,y-1.5f,115f,3f,1.5f,.14f)
                val x = listOf(if (both[0]) 93f else 42f, 83f, if (both[1]) 103f else 58f)[i]
                box(8f,y-1.5f,x-8,3f,1.5f,.72f,true)
                drawCircle(colors.accent.copy(alpha = .16f), 10*u, p(x,y))
                drawCircle(colors.surface, 7*u, p(x,y))
                drawCircle(colors.accent, 7*u, p(x,y), style = Stroke(1.5f*u))
            }
        } else if (settings.feed == FeedStyle.READER) {
            box(6f, 1f, 120f, 63f, 10f, .055f)
            box(15f, 10f, 86f, 6f, 3f, .72f)
            box(15f, 23f, 66f, 3.8f, 2f, .32f)
            box(15f, 32f, 54f, 3.8f, 2f, .32f)
            box(88f, 22f, 28f, 24f, 5f, .23f, true)
            drawCircle(colors.accent.copy(alpha = .8f), 5f*u, p(20f, 52f))
            box(30f, 50f, 29f, 4f, 2f, .5f, true)
        } else if (settings.feed == FeedStyle.PAGES) {
            box(6f, 1f, 120f, 63f, 10f, .18f, true)
            box(10f, 5f, 112f, 55f, 8f, .13f, true)
            box(17f, 41f, 57f, 5f, 2.5f, .7f)
            box(17f, 51f, 30f, 3f, 1.5f, .46f)
            drawCircle(colors.accent, 6f*u, p(110f, 20f))
            repeat(3) { drawCircle(colors.ink.copy(alpha = .6f), 3.5f*u, p(110f, 32f + it * 10f)) }
            drawPath(Path().apply {
                moveTo(p(57f, 14f).x, 14*u)
                lineTo(p(72f, 24f).x, 24*u)
                lineTo(p(57f, 34f).x, 34*u)
                close()
            }, colors.accent)
        } else {
            val columns = if (settings.feed == FeedStyle.GRID) 2 else 1
            repeat(columns) { index ->
                val x = 6f + index * 63
                val w = if (columns == 1) 120f else 57f
                box(x, 2f, w, 59f, 10f, .062f)
                box(x + 6, 8f, w - 12, 25f, 6f, .19f, true)
                drawCircle(colors.accent.copy(alpha=.64f), 4f*u, p(x+w*.72f, 17f))
                val hill = Path().apply {
                    moveTo(p(x+6,30f).x,30*u)
                    quadraticTo(p(x+w*.29f,14f).x,14*u,p(x+w*.5f,27f).x,27*u)
                    quadraticTo(p(x+w*.76f,19f).x,19*u,p(x+w-6,29f).x,29*u)
                    lineTo(p(x+w-6,33f).x,33*u); lineTo(p(x+6,33f).x,33*u); close()
                }
                drawPath(hill, colors.accent.copy(alpha=.48f))
                box(x+8,39f,w*.61f,3f,2f,.47f)
                box(x+8,47f,w*.36f,3f,2f,.19f)
            }
        }
    }
}

@Composable
internal fun FeatureGroups(settings: ModuleSettings, rows: List<Setting>, language: String,
                           pins: List<Section>, open: (Section) -> Unit) {
    fun count(section: Section) = rows.count { it.page == section && it.changed }
    @Composable fun groupTitle(label: Label) {
        ShadowText(label.text(language), Modifier.padding(start = 6.dp),
            style = Shadow.type.caption, color = Shadow.colors.muted)
    }
    @Composable fun link(page: Section, icon: Glyph, value: String, emphasis: Boolean) {
        ShadowRow(page.label(language), leading = { GlyphIcon(icon) }, onClick = { open(page) }) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ShadowChip(value, emphasized = emphasis)
                GlyphIcon(Glyph.NEXT, muted = true, size = 16.dp)
            }
        }
    }
    if (pins.isNotEmpty()) {
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            pins.forEach { section -> ShadowChip(section.label(language), emphasized = true) { open(section) } }
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
        groupTitle(Label.BROWSE_GROUP)
        val content = listOf(Section.FEED, Section.FILTERS)
        ShadowTileGrid(2) { index, mod ->
            val section = content[index]
            val active = Lane.entries.filter { settings.filters[it].active }
            val subtitle = if (section == Section.FEED) settings.feed.title.text(language)
                else when (active.size) {
                    0 -> Label.INACTIVE.text(language)
                    1 -> active.first().title.text(language)
                    else -> Label.ACTIVE_RULES.text(language)
                }
            ShadowCategoryTile(section.label(language), subtitle, { open(section) }, mod, changed = count(section) > 0) {
                Miniature(section, settings)
            }
        }
        ShadowSurface {
            link(Section.ACTIONS, Glyph.FEATURES, stringResource(R.string.count_items, settings.controls.order.count {
                it !in settings.controls.hidden
            }), count(Section.ACTIONS) > 0)
            ShadowDivider()
            val media = settings.downloads.enabled
            link(Section.MEDIA, Glyph.DOWNLOAD, (if (media) Label.RUNNING else Label.INACTIVE).text(language), media)
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
        groupTitle(Label.NAV_GROUP)
        val sections = listOf(Section.BAR, Section.DRAWER, Section.SEARCH, Section.ME)
        ShadowTileGrid(sections.size) { index, cell ->
            val section = sections[index]
            val n = count(section)
            val subtitle = when (section) {
                Section.BAR -> if (n > 0) stringResource(R.string.changed_count, n) else stringResource(R.string.bar_summary)
                Section.DRAWER -> if (n > 0) stringResource(R.string.hidden_summary, n) else stringResource(R.string.sidebar_summary)
                Section.SEARCH -> rows.first { it.destination == settings.search }.label(language)
                else -> if (settings.navigation.showMe) stringResource(R.string.pinned_summary, settings.drawer.pinned.size)
                    else stringResource(R.string.me_disabled)
            }
            ShadowCategoryTile(section.label(language), subtitle, { open(section) }, cell, changed = n > 0) {
                FeaturePicture(section, settings)
            }
        }
    }
    ShadowSection(Label.MANAGE_GROUP.text(language)) {
        link(Section.DIAGNOSTICS, Glyph.SCOPE, (if (settings.diagnostics) Label.RUNNING else Label.INACTIVE).text(language), settings.diagnostics)
        ShadowDivider()
        val total = rows.count { it.changed }
        link(Section.CHANGES, Glyph.LAYERS, stringResource(R.string.count_items, total), total > 0)
    }
}
