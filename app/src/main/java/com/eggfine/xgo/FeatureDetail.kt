package com.eggfine.xgo

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.rememberTextMeasurer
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
    snapshot: ModuleSnapshot?,
    rows: List<Setting>,
    settings: ModuleSettings,
    language: String,
    target: String?,
    note: Int,
    clearance: Dp,
    pinned: Boolean,
    onPin: () -> Unit,
    onBack: () -> Unit,
    onLink: (Setting) -> Unit,
    onChange: (ModuleSettings) -> Unit,
) {
    var confirm by remember(page) { mutableStateOf(false) }
    var lane by rememberSaveable(page, target) {
        mutableStateOf(rows.find { it.id == target }?.lane ?: Lane.FOR_YOU)
    }
    val filters = page == Section.FILTERS
    val menu = settings.drawer
    val me = page == Section.ME
    val targetExtra = rows.any { it.id == target && it.drawerItem in DrawerItem.extra }
    var expanded by remember(page, target) { mutableStateOf(targetExtra) }
    val nav = settings.navigation
    @Composable fun choice(row: Setting, hint: Int? = null) {
        val moved = row.id == Option.HIDE_SEARCH.key && nav.topSearch
        val subtitle = if (moved) R.string.search_moved else hint
        ShadowSwitchRow(
            row.label(language),
            checked = !moved && row.checked,
            enabled = !moved,
            subtitle = subtitle?.let { stringResource(it) },
            modifier = Modifier.highlight(row.id == target),
            onCheckedChange = { onChange(row.update(it)) },
        )
    }
    @Composable fun menuRows(items: List<DrawerItem>) {
        rows.filter { it.drawerItem in items }.forEachIndexed { i, entry ->
            if (i > 0) ShadowDivider()
            if (me) {
                ShadowCheckboxRow(
                    entry.label(language), entry.checked, { onChange(entry.update(it)) },
                    modifier = Modifier.highlight(entry.id == target),
                )
            } else choice(entry)
        }
    }
    Column(Modifier.fillMaxSize().padding(horizontal = ShadowDimensions.pageInset).padding(bottom = clearance)) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val measure = rememberTextMeasurer()
            val reset = stringResource(R.string.restore)
            val title = page.label(language)
            val compact = measure.measure(title, Shadow.type.title).size.width +
                measure.measure(reset, Shadow.type.label).size.width > constraints.maxWidth -
                with(LocalDensity.current) { 132.dp.roundToPx() }
            ShadowPageHeader(
                title,
                modifier = Modifier.padding(vertical = 5.dp),
                navigation = { GlyphButton(Glyph.BACK, R.string.back_to_features, onBack) },
            ) {
                PinControl(pinned, language, onPin)
                if (rows.any { it.changed && (!filters || it.lane == lane) }) {
                    if (compact) GlyphButton(Glyph.RESET, R.string.restore) { confirm = true }
                    else ShadowChip(reset, emphasized = true) { confirm = true }
                }
            }
        }
        if (confirm) {
            ShadowConfirmation(
                title = if (filters) lane.title.text(language) + "\n" + Label.RESET_LANE.text(language)
                    else stringResource(if (page == Section.CHANGES) R.string.restore_everything else R.string.restore_this),
                confirmLabel = stringResource(R.string.confirm_action),
                cancelLabel = stringResource(R.string.cancel_action),
                onDismiss = { confirm = false },
                onConfirm = {
                    confirm = false
                    onChange(settings.resetPage(page, lane))
                },
            )
        }
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom = 10.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (note != R.string.apply_note) Caption(note)
            when (page) {
                Section.FEED -> {
                    FeedPreview(settings.feed, nav, note == R.string.bar_preview_note, settings.controls)
                    ShadowSection(stringResource(R.string.feed_layout)) {
                        ShadowOptionGroup(
                            labels = rows.map { it.label(language) },
                            selectedIndex = rows.indexOfFirst { it.checked },
                            onSelected = { onChange(rows[it].update(true)) },
                            subtitles = rows.map {
                                stringResource(when (it.feed) {
                                    FeedStyle.GRID -> R.string.feed_grid
                                    FeedStyle.READER -> R.string.feed_reader
                                    FeedStyle.PAGES -> R.string.feed_pages
                                    else -> R.string.feed_original
                                })
                            },
                            itemModifier = { Modifier.highlight(rows[it].id == target) },
                        )
                    }
                    Caption(R.string.feed_scope)
                }
                Section.FILTERS -> FilterPanel(settings, lane, { lane = it }, language, target, onChange)
                Section.ACTIONS -> ActionPanel(settings, rows, language, target, onChange)
                Section.MEDIA -> MediaPanel(settings, rows, language, target, onChange)
                Section.DIAGNOSTICS -> DiagnosticsPanel(snapshot, settings, language, onChange)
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
                    ShadowButtonGroup(
                        labels = listOf(R.string.drawer_common, R.string.drawer_all, R.string.drawer_none)
                            .map { stringResource(it) },
                        onClick = { action ->
                            val all = DrawerItem.entries.toSet()
                            val hidden = when (action) {
                                0 -> all - DrawerItem.essentials
                                1 -> emptySet()
                                else -> all
                            }
                            onChange(settings.copy(drawer = menu.copy(hidden = hidden)))
                        },
                    )
                    ShadowSection(stringResource(R.string.drawer_caption)) { menuRows(DrawerItem.primary) }
                    Caption(R.string.drawer_tip)
                }
                Section.ME -> {
                    ShadowSection(stringResource(R.string.me_access)) {
                        choice(rows.first { it.id == Option.SHOW_ME.key }, R.string.me_access_description)
                    }
                    ShadowSurface {
                        ShadowRow(
                            stringResource(R.string.import_actions), subtitle = stringResource(R.string.import_description),
                            onClick = if (menu.hidden.isNotEmpty()) ({
                                onChange(settings.withShortcuts(menu.importHidden().pinned))
                            }) else null,
                        ) {
                            ShadowChip(stringResource(R.string.count_items, menu.hidden.size))
                        }
                    }
                    if (menu.pinned.isNotEmpty()) {
                        ShadowSection(stringResource(R.string.me_preview)) {
                            Row(
                                Modifier.horizontalScroll(rememberScrollState()).padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(7.dp),
                            ) {
                                for (item in menu.pinned.sortedBy { it.ordinal }) {
                                    ShadowChip(item.label(language))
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
                        val modes = rows.filter { it.destination != null }
                        ShadowOptionGroup(
                            labels = modes.map { it.label(language) },
                            selectedIndex = modes.indexOfFirst { it.checked },
                            onSelected = { onChange(modes[it].update(true)) },
                            subtitles = modes.map { row ->
                                stringResource(when (row.destination) {
                                    SearchDestination.EXPLORE -> R.string.mode_trends
                                    SearchDestination.HISTORY -> R.string.mode_history
                                    else -> R.string.mode_direct
                                })
                            },
                            itemModifier = { Modifier.highlight(modes[it].id == target) },
                        )
                    }
                    if (!nav.topSearch && !nav.visible(Navigation.SEARCH)) Caption(R.string.search_missing)
                }
                Section.CHANGES -> {
                    ShadowSurface {
                        if (rows.isEmpty()) ShadowRow(stringResource(R.string.no_changes))
                        else SettingLinks(rows, language, onLink)
                    }
                }
                Section.HUB -> Unit
            }
            if (me || page == Section.DRAWER) {
                ShadowSurface {
                    ShadowDisclosure(
                        title = stringResource(if (expanded) R.string.less_items else R.string.more_items),
                        expanded = expanded,
                        onExpandedChange = { expanded = it },
                    ) {
                        Column {
                            ShadowDivider()
                            menuRows(DrawerItem.extra)
                        }
                    }
                }
            }
            if (note == R.string.apply_note) Caption(note)
        }
    }
}

@Composable
internal fun Modifier.highlight(active: Boolean): Modifier {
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
                    Modifier.fillMaxWidth(.78f).height(34.dp).shadowInset()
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
                modifier = Modifier.fillMaxWidth().height(52.dp).shadowInset(26.dp),
                update = { it.bind(items, "HOME", dark, glass = true, onTap = null) },
            )
        }
    }
}
