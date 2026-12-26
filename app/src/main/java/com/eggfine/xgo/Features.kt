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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.core.content.edit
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
    val context = LocalContext.current
    val display = remember(context) { context.getSharedPreferences("feature_hub", 0) }
    var quick by remember(display) {
        mutableStateOf(display.getString("quick", "").orEmpty().split(',').filter(String::isNotBlank))
    }
    var editingQuick by rememberSaveable { mutableStateOf(false) }
    var pinned by remember(display) {
        mutableStateOf(display.getString("pins", "").orEmpty().split(',').mapNotNull { name ->
            Section.entries.find { it != Section.HUB && it.name == name }
        }.distinct())
    }
    var page by rememberSaveable { mutableStateOf(Section.HUB) }
    val search = rememberTextFieldState()
    val query = search.text.toString()
    var target by rememberSaveable { mutableStateOf<String?>(null) }
    var fromChanges by rememberSaveable { mutableStateOf(false) }
    val focus = LocalFocusManager.current
    var switch by remember(live == null) { mutableStateOf<ProfileChange?>(null) }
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
        if (page != Section.PROFILES) switch = null
        if (live == null) preview = next else onSettings(next)
    }

    BackHandler(page != Section.HUB || query.isNotEmpty()) { back() }
    val shortcuts = remember(rows, quick) { quickRows(rows, quick) }
    if (editingQuick) QuickEditor(rows, shortcuts, language, { ids ->
        quick = ids
        display.edit { putString("quick", ids.joinToString(",")) }
    }) { editingQuick = false }
    ShadowPage(page.ordinal, Modifier.fillMaxSize().imePadding()) { shown ->
        val current = Section.entries[shown]
        if (current == Section.HUB) {
            Column(
                Modifier.fillMaxSize().verticalScroll(homeScroll)
                    .padding(horizontal = ShadowDimensions.pageInset).padding(top = 6.dp, bottom = clearance),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                BoxWithConstraints(Modifier.fillMaxWidth()) {
                    val measure = rememberTextMeasurer()
                    val quickLabel = Label.QUICK.text(language)
                    val profiles = Label.PROFILES.text(language)
                    val title = current.label(language)
                    val titleWidth = measure.measure(title, Shadow.type.title).size.width * 1.32f
                    val width = constraints.maxWidth - titleWidth - with(LocalDensity.current) { 72.dp.toPx() }
                    val profileWidth = measure.measure(profiles, Shadow.type.label).size.width
                    ShadowPageHeader(title) {
                        if (width >= profileWidth + measure.measure(quickLabel, Shadow.type.label).size.width) {
                            ShadowChip(quickLabel) { editingQuick = true }
                            Spacer(Modifier.width(8.dp))
                        } else ShadowIconButton(quickLabel, { editingQuick = true }) { GlyphIcon(Glyph.FEATURES) }
                        if (width >= profileWidth + with(LocalDensity.current) { 8.dp.toPx() }) {
                            ShadowChip(profiles, emphasized = true) { open(Section.PROFILES) }
                        } else ShadowIconButton(profiles, { open(Section.PROFILES) }) { GlyphIcon(Glyph.LAYERS) }
                    }
                }
                ShadowSearchField(search, stringResource(R.string.find_setting), stringResource(R.string.clear_query))
                if (query.isNotBlank()) {
                    val found = rows.filter { it.matches(query) }
                    ShadowSection(stringResource(R.string.results, found.size)) {
                        if (found.isEmpty()) ShadowRow(stringResource(R.string.empty_results))
                        SettingLinks(found, language, settings, ::apply) { open(it.page, it.id) }
                    }
                } else {
                    QuickSwitches(settings, shortcuts, language, pinned, { open(it) }, ::apply)
                    FeatureGroups(settings, rows, language) { open(it) }
                }
                Caption(note)
            }
        } else {
            DetailPage(
                current, snapshot, rows.filter { if (current == Section.CHANGES) it.changed else it.page == current },
                settings, language, target, note, clearance,
                profileChange = switch,
                onProfileChange = { switch = it },
                pinned = current in pinned,
                onPin = {
                    pinned = if (current in pinned) pinned - current else pinned + current
                    display.edit { putString("pins", pinned.joinToString(",") { it.name }) }
                },
                onBack = ::back, onLink = { open(it.page, it.id) }, onChange = ::apply,
            )
        }
    }
}

@Composable
internal fun SettingLinks(rows: List<Setting>, language: String, config: ModuleSettings? = null,
                          update: ((ModuleSettings) -> Unit)? = null, onOpen: (Setting) -> Unit) {
    rows.forEachIndexed { index, row ->
        if (index > 0) ShadowDivider()
        val block = config?.blockFor(row)
        ShadowRow(
            row.label(language),
            subtitle = block?.hint(language) ?:
                listOfNotNull(row.page.label(language), row.lane?.title?.text(language)).joinToString("  /  "),
            onClick = { onOpen(row) },
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                if (update != null && row.canQuickToggle) {
                    ShadowSwitch(row.checked && block != SwitchBlock.SEARCH_MOVED,
                        { update(row.update(it)) }, enabled = block == null)
                } else if (row.valueLabel != null) {
                    ShadowText(row.valueLabel.text(language), style = Shadow.type.label, color = Shadow.colors.muted)
                } else if (row.value != null) {
                    val label = if (row.id.endsWith("_format")) Label.valueOf(row.value).text(language) else row.value
                    ShadowText(label, style = Shadow.type.label, color = Shadow.colors.muted)
                } else if (!row.linkOnly && ((row.destination == null && row.feed == null) || row.checked)) {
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
