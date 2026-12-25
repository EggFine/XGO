package com.eggfine.xgo

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.eggfine.shadow.ui.*
import com.eggfine.xgo.navigation.NavigationBarView
import com.eggfine.xgo.navigation.Tab
import kotlinx.coroutines.delay

@Composable
internal fun DetailPage(
    page: Section,
    rows: List<Setting>,
    settings: ModuleSettings,
    chinese: Boolean,
    enabled: Boolean,
    target: String?,
    note: Int,
    clearance: Dp,
    onBack: () -> Unit,
    onLink: (Setting) -> Unit,
    onChange: (ModuleSettings) -> Unit,
) {
    var confirm by remember(page) { mutableStateOf(false) }
    val menu = settings.drawer
    val me = page == Section.ME
    val targetExtra = rows.any { it.id == target && it.drawerItem in DrawerItem.extra }
    var expanded by remember(page, target) { mutableStateOf(targetExtra) }
    val nav = settings.navigation
    @Composable fun choice(row: Setting, hint: Int? = null, editable: Boolean = true) {
        val moved = row.id == Option.HIDE_SEARCH.key && nav.topSearch
        val subtitle = if (moved) R.string.search_moved else hint
        ShadowSwitchRow(
            row.label(chinese),
            checked = !moved && row.checked,
            enabled = enabled && editable && !moved,
            subtitle = subtitle?.let { stringResource(it) },
            modifier = Modifier.highlight(row.id == target),
            onCheckedChange = { onChange(row.update(it)) },
        )
    }
    @Composable fun menuRows(items: List<DrawerItem>) {
        rows.filter { it.drawerItem in items }.forEachIndexed { i, entry ->
            if (i > 0) ShadowDivider()
            choice(entry)
        }
    }
    Column(Modifier.fillMaxSize().padding(horizontal = ShadowDimensions.pageInset).padding(bottom = clearance)) {
        Row(
            Modifier.fillMaxWidth().padding(vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GlyphButton(Glyph.BACK, R.string.back_to_features, onBack)
            ShadowText(page.label(chinese), Modifier.weight(1f), style = Shadow.type.title)
            if (rows.any { it.changed } && enabled) {
                ShadowText(
                    stringResource(R.string.restore), Modifier.shadowAction { confirm = !confirm }
                        .heightIn(min = 48.dp).padding(horizontal = 6.dp, vertical = 14.dp),
                    style = Shadow.type.label, color = Shadow.colors.muted,
                )
            }
        }
        if (confirm) {
            Row(Modifier.fillMaxWidth().padding(bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                ShadowText(stringResource(if (page == Section.CHANGES) R.string.restore_everything else R.string.restore_this),
                    Modifier.weight(1f), style = Shadow.type.label)
                QuickAction(R.string.cancel_action) { confirm = false }
                QuickAction(R.string.confirm_action) { confirm = false; onChange(settings.resetPage(page)) }
            }
        }
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom = 10.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (note != R.string.apply_note) Caption(note)
            when (page) {
                Section.BAR -> {
                    ShadowSection(stringResource(R.string.bar_preview)) { NavigationPreview(nav) }
                    ShadowSection(stringResource(R.string.bar_title)) {
                        rows.filterNot { it.id == Option.CENTER_POST.key }.forEachIndexed { i, row ->
                            if (i > 0) ShadowDivider()
                            choice(row)
                        }
                    }
                    ShadowSection(stringResource(R.string.bar_post_title)) {
                        choice(rows.first { it.id == Option.CENTER_POST.key }, R.string.bar_compose_hint)
                    }
                    Caption(R.string.bar_availability)
                }
                Section.DRAWER -> {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        fun hide(entries: Set<DrawerItem>) {
                            if (enabled) onChange(settings.copy(drawer = menu.copy(hidden = entries)))
                        }
                        QuickAction(R.string.drawer_common, Modifier.weight(1f)) {
                            hide(DrawerItem.entries.toSet() - DrawerItem.essentials)
                        }
                        QuickAction(R.string.drawer_all, Modifier.weight(1f)) { hide(emptySet()) }
                        QuickAction(R.string.drawer_none, Modifier.weight(1f)) { hide(DrawerItem.entries.toSet()) }
                    }
                    ShadowSection(stringResource(R.string.drawer_caption)) { menuRows(DrawerItem.primary) }
                    Caption(R.string.drawer_tip)
                }
                Section.ME -> {
                    ShadowSection(stringResource(R.string.me_access)) {
                        choice(rows.first { it.id == Option.SHOW_ME.key }, R.string.me_access_description)
                    }
                    Surface {
                        ShadowRow(
                            stringResource(R.string.import_actions), subtitle = stringResource(R.string.import_description),
                            onClick = if (enabled && menu.hidden.isNotEmpty()) ({
                                onChange(settings.withShortcuts(menu.importHidden().pinned))
                            }) else null,
                        ) {
                            ShadowText(stringResource(R.string.count_items, menu.hidden.size), style = Shadow.type.label, color = Shadow.colors.muted)
                        }
                    }
                    if (menu.pinned.isNotEmpty()) {
                        ShadowSection(stringResource(R.string.me_preview)) {
                            Row(
                                Modifier.horizontalScroll(rememberScrollState()).padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(7.dp),
                            ) {
                                for (item in menu.pinned.sortedBy { it.ordinal }) {
                                    ShadowText(item.label(chinese), Modifier.background(Shadow.colors.selected, CircleShape)
                                        .padding(horizontal = 14.dp, vertical = 10.dp), style = Shadow.type.label)
                                }
                            }
                        }
                    }
                    Caption(R.string.me_tip)
                    ShadowSection(stringResource(R.string.me_caption)) { menuRows(DrawerItem.primary) }
                }
                Section.SEARCH -> {
                    ShadowSection(stringResource(R.string.search_location)) {
                        choice(rows.first { it.id == Option.TOP_SEARCH.key }, R.string.bar_search_hint)
                    }
                    ShadowSection(stringResource(R.string.search_destination)) {
                        Column(Modifier.selectableGroup()) {
                            rows.filter { it.destination != null }.forEachIndexed { index, row ->
                                if (index > 0) ShadowDivider()
                                val summary = when (row.destination) {
                                    SearchDestination.EXPLORE -> R.string.mode_trends
                                    SearchDestination.HISTORY -> R.string.mode_history
                                    else -> R.string.mode_direct
                                }
                                ShadowRow(
                                    row.label(chinese),
                                    Modifier.highlight(row.id == target).selectable(row.checked, enabled = enabled, role = Role.RadioButton) {
                                        onChange(row.update(true))
                                    },
                                    subtitle = stringResource(summary),
                                ) {
                                    val color = if (row.checked) Shadow.colors.ink else Shadow.colors.muted
                                    Canvas(Modifier.size(22.dp)) {
                                        drawCircle(color, size.minDimension * .44f, style = Stroke(1.6.dp.toPx()))
                                        if (row.checked) drawCircle(color, size.minDimension * .25f)
                                    }
                                }
                            }
                        }
                    }
                    if (!nav.topSearch && !nav.visible(Navigation.SEARCH)) Caption(R.string.search_missing)
                }
                Section.CHANGES -> {
                    Surface {
                        if (rows.isEmpty()) ShadowRow(stringResource(R.string.no_changes))
                        else SettingLinks(rows, chinese, onLink)
                    }
                }
                Section.HUB -> Unit
            }
            if (me || page == Section.DRAWER) {
                Surface {
                    ShadowRow(
                        stringResource(if (expanded) R.string.less_items else R.string.more_items),
                        onClick = { expanded = !expanded },
                    ) { GlyphIcon(Glyph.NEXT, muted = true, size = 16.dp) }
                    if (expanded) {
                        ShadowDivider()
                        menuRows(DrawerItem.extra)
                    }
                }
            }
            if (note == R.string.apply_note) Caption(note)
        }
    }
}

@Composable
private fun Surface(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(ShadowDimensions.surfaceRadius))
            .background(Shadow.colors.surface),
        content = content,
    )
}

@Composable
private fun QuickAction(title: Int, modifier: Modifier = Modifier, action: () -> Unit) {
    Box(modifier.clip(RoundedCornerShape(15.dp)).background(Shadow.colors.surface)
        .shadowAction(action).heightIn(min = 48.dp).padding(horizontal = 8.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center,
    ) { ShadowText(stringResource(title), style = Shadow.type.label) }
}

@Composable
private fun Modifier.highlight(active: Boolean): Modifier {
    if (!active) return this
    val requester = remember { BringIntoViewRequester() }
    var lit by remember { mutableStateOf(true) }
    LaunchedEffect(requester) {
        delay(240)
        requester.bringIntoView()
        delay(1250)
        lit = false
    }
    val color by animateColorAsState(
        if (lit) Shadow.colors.selected else Color.Transparent, tween(420), label = "Located setting",
    )
    return bringIntoViewRequester(requester).background(color)
}

@Composable
private fun NavigationPreview(options: Navigation) {
    val colors = Shadow.colors
    val dark = colors.surface.luminance() < .4f
    val items = options.slots(Navigation.hideOptions.keys.toList()).map { Tab(it) }
    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 5.dp).height(42.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Box(Modifier.size(26.dp).background(colors.track, CircleShape))
            if (options.topSearch) {
                Row(
                    Modifier.fillMaxWidth(.78f).height(34.dp).background(colors.selected, CircleShape)
                        .padding(horizontal = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Canvas(Modifier.size(15.dp)) {
                        drawCircle(colors.muted, size.width * .36f, center * .84f, style = Stroke(1.5.dp.toPx()))
                        drawLine(colors.muted, center * 1.35f, Offset(size.width, size.height), 1.5.dp.toPx(), StrokeCap.Round)
                    }
                    ShadowText(stringResource(R.string.bar_search_preview), style = Shadow.type.label, color = colors.muted)
                }
            } else ShadowText("X", style = Shadow.type.title)
            GlyphIcon(Glyph.FEATURES, muted = true)
        }
        ShadowDivider()
        Row(
            Modifier.fillMaxWidth().height(40.dp).padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Box(Modifier.width(116.dp).height(6.dp).background(colors.stroke, CircleShape))
                Box(Modifier.width(78.dp).height(6.dp).background(colors.stroke, CircleShape))
            }
            if (!options.centerPost) {
                Canvas(Modifier.size(36.dp)) {
                    drawCircle(androidx.compose.ui.graphics.Color(0xFF1D9BF0))
                    val arm = Offset(6.dp.toPx(), 0f)
                    val cross = Offset(0f, arm.x)
                    drawLine(androidx.compose.ui.graphics.Color.White, center - arm, center + arm, 2.dp.toPx(), StrokeCap.Round)
                    drawLine(androidx.compose.ui.graphics.Color.White, center - cross, center + cross, 2.dp.toPx(), StrokeCap.Round)
                }
            }
        }
        if (items.isEmpty()) {
            Box(Modifier.fillMaxWidth().height(48.dp), contentAlignment = Alignment.Center) {
                Caption(R.string.bar_empty)
            }
        } else {
            AndroidView(
                factory = ::NavigationBarView,
                modifier = Modifier.fillMaxWidth().height(52.dp)
                    .background(colors.selected.copy(alpha = .36f), CircleShape)
                    .border(.75.dp, colors.stroke, CircleShape),
                update = { it.bind(items, "HOME", dark, glass = true, onTap = null) },
            )
        }
    }
}
