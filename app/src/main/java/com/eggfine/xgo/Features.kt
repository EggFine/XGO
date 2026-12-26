package com.eggfine.xgo

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.eggfine.shadow.ui.*

@Composable
internal fun Features(
    snapshot: ModuleSnapshot?,
    onSettings: (ModuleSettings) -> Unit,
    homeScroll: ScrollState,
    clearance: Dp,
) {
    val language = LocalConfiguration.current.locales[0].language
    val mode = XTarget.mode(snapshot?.build)
    val live = snapshot?.settings?.takeUnless { mode == XTarget.Mode.UNAVAILABLE }
    var preview by remember(live == null) { mutableStateOf(ModuleSettings()) }
    val settings = live ?: preview
    val rows = remember(settings) { settings.catalog() }
    var page by rememberSaveable { mutableStateOf(Section.HUB) }
    val search = rememberTextFieldState()
    val query = search.text.toString()
    var target by rememberSaveable { mutableStateOf<String?>(null) }
    var fromChanges by rememberSaveable { mutableStateOf(false) }
    val focus = LocalFocusManager.current
    val note = when {
        live == null -> R.string.bar_preview_note
        mode == XTarget.Mode.AUTOMATIC -> R.string.auto_compatibility
        else -> R.string.apply_note
    }
    fun open(section: Section, key: String? = null) {
        focus.clearFocus()
        fromChanges = page == Section.CHANGES
        target = key
        page = section
    }
    fun back() {
        focus.clearFocus()
        if (page == Section.HUB) search.edit { replace(0, length, "") }
        else page = if (fromChanges) Section.CHANGES else Section.HUB
        fromChanges = false
        target = null
    }
    fun apply(next: ModuleSettings) {
        if (settings == next) return
        if (live == null) preview = next else onSettings(next)
    }

    BackHandler(page != Section.HUB || query.isNotEmpty()) { back() }
    ShadowPage(page.ordinal, Modifier.fillMaxSize().imePadding()) { shown ->
        val current = Section.entries[shown]
        if (current == Section.HUB) {
            Column(
                Modifier.fillMaxSize().verticalScroll(homeScroll)
                    .padding(horizontal = ShadowDimensions.pageInset).padding(top = 6.dp, bottom = clearance),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                ShadowPageHeader(current.label(language))
                ShadowSearchField(search, stringResource(R.string.find_setting), stringResource(R.string.clear_query))
                if (query.isNotBlank()) {
                    val found = rows.filter { it.matches(query) }
                    ShadowSection(stringResource(R.string.results, found.size)) {
                        if (found.isEmpty()) ShadowRow(stringResource(R.string.empty_results))
                        SettingLinks(found, language) { open(it.page, it.id) }
                    }
                } else {
                    val sections = listOf(Section.BAR, Section.DRAWER, Section.SEARCH, Section.ME)
                    ShadowTileGrid(sections.size) { index, cell ->
                        val section = sections[index]
                        val count = rows.count { it.page == section && it.changed }
                        val subtitle = when (section) {
                            Section.BAR -> if (count > 0) stringResource(R.string.changed_count, count) else stringResource(R.string.bar_summary)
                            Section.DRAWER -> if (count > 0) stringResource(R.string.hidden_summary, count) else stringResource(R.string.sidebar_summary)
                            Section.SEARCH -> rows.first { it.destination == settings.search }.label(language)
                            Section.ME -> if (settings.navigation.showMe) {
                                stringResource(R.string.pinned_summary, settings.drawer.pinned.size)
                            } else stringResource(R.string.me_disabled)
                            else -> ""
                        }
                        ShadowCategoryTile(
                            section.label(language), subtitle, { open(section) }, cell, changed = count > 0,
                        ) { FeaturePicture(section, settings) }
                    }
                    val changed = rows.count { it.changed }
                    ShadowSurface {
                        ShadowRow(
                            title = Section.FEED.label(language),
                            onClick = { open(Section.FEED) },
                            leading = { FeedIcon(settings.feed) },
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                ShadowChip(settings.feed.title.text(language), emphasized = settings.feed != FeedStyle.ORIGINAL)
                                GlyphIcon(Glyph.NEXT, muted = true, size = 16.dp)
                            }
                        }
                        ShadowDivider()
                        ShadowRow(
                            title = Section.CHANGES.label(language),
                            onClick = { open(Section.CHANGES) },
                            leading = { GlyphIcon(Glyph.LAYERS) },
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                ShadowChip(stringResource(R.string.count_items, changed), emphasized = changed > 0)
                                GlyphIcon(Glyph.NEXT, muted = true, size = 16.dp)
                            }
                        }
                    }
                }
                Caption(note)
            }
        } else {
            DetailPage(
                current, rows.filter { if (current == Section.CHANGES) it.changed else it.page == current },
                settings, language, target, note, clearance,
                onBack = ::back, onLink = { open(it.page, it.id) }, onChange = ::apply,
            )
        }
    }
}

@Composable
internal fun SettingLinks(rows: List<Setting>, language: String, onOpen: (Setting) -> Unit) {
    rows.forEachIndexed { index, row ->
        if (index > 0) ShadowDivider()
        ShadowRow(
            row.label(language),
            subtitle = row.page.label(language),
            onClick = { onOpen(row) },
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                if ((row.destination == null && row.feed == null) || row.checked) {
                    val flag = if (row.checked) R.string.flag_on else R.string.flag_off
                    ShadowText(stringResource(flag), style = Shadow.type.label, color = Shadow.colors.muted)
                }
                GlyphIcon(Glyph.NEXT, muted = true, size = 16.dp)
            }
        }
    }
}

@Composable
internal fun Caption(id: Int) {
    ShadowText(stringResource(id), Modifier.padding(horizontal = 6.dp), style = Shadow.type.caption, color = Shadow.colors.muted)
}
