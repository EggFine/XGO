package com.eggfine.xgo

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.eggfine.shadow.ui.*

@Composable
internal fun Features(
    snapshot: ModuleSnapshot?,
    saving: Boolean,
    onSettings: (ModuleSettings) -> Unit,
    homeScroll: ScrollState,
    clearance: Dp,
) {
    val chinese = LocalConfiguration.current.locales[0].language == "zh"
    val compatible = snapshot?.build == XTarget.SUPPORTED_BUILD
    val live = snapshot?.settings?.takeIf { compatible }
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
        snapshot?.build != null && !compatible -> R.string.bar_unsupported
        live == null -> R.string.bar_preview_note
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
        if (saving || settings == next) return
        if (live == null) preview = next else onSettings(next)
    }

    BackHandler(page != Section.HUB || query.isNotEmpty()) { back() }
    ShadowPage(page.ordinal, Modifier.fillMaxSize().imePadding()) { shown ->
        val current = Section.entries[shown]
        if (current == Section.HUB) {
            Column(
                Modifier.fillMaxSize().verticalScroll(homeScroll)
                    .padding(horizontal = ShadowDimensions.pageInset).padding(top = 18.dp, bottom = clearance),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                ShadowText(current.label(chinese), Modifier.padding(start = 4.dp), style = Shadow.type.title)
                Finder(search)
                if (query.isNotBlank()) {
                    val found = rows.filter { it.matches(query) }
                    ShadowSection(stringResource(R.string.results, found.size)) {
                        if (found.isEmpty()) ShadowRow(stringResource(R.string.empty_results))
                        SettingLinks(found, chinese) { open(it.page, it.id) }
                    }
                } else {
                    for (pair in listOf(Section.BAR to Section.DRAWER, Section.SEARCH to Section.ME)) {
                        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            for (section in listOf(pair.first, pair.second)) {
                                val subtitle = when (section) {
                                    Section.BAR -> stringResource(R.string.bar_summary, settings.navigation.slots(Navigation.hideOptions.keys.toList()).size)
                                    Section.DRAWER -> stringResource(R.string.hidden_summary, settings.drawer.hidden.size)
                                    Section.SEARCH -> rows.first { it.destination == settings.search }.label(chinese)
                                    Section.ME -> if (settings.navigation.showMe) {
                                        stringResource(R.string.pinned_summary, settings.drawer.pinned.size)
                                    } else stringResource(R.string.me_disabled)
                                    else -> ""
                                }
                                FeatureTile(section, section.label(chinese), subtitle, Modifier.weight(1f).fillMaxHeight()) {
                                    open(section)
                                }
                            }
                        }
                    }
                    val changed = rows.count { it.changed }
                    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(ShadowDimensions.surfaceRadius))
                        .background(Shadow.colors.surface)) {
                        ShadowRow(
                            title = Section.CHANGES.label(chinese),
                            onClick = { open(Section.CHANGES) },
                            leading = { GlyphIcon(Glyph.LAYERS) },
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                ShadowText(stringResource(R.string.count_items, changed), color = Shadow.colors.muted, style = Shadow.type.label)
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
                settings, chinese, !saving, target, note, clearance,
                onBack = ::back, onLink = { open(it.page, it.id) }, onChange = ::apply,
            )
        }
    }
}

@Composable
private fun Finder(search: TextFieldState) {
    val colors = Shadow.colors
    val focus = LocalFocusManager.current
    BasicTextField(
        state = search,
        lineLimits = TextFieldLineLimits.SingleLine,
        textStyle = Shadow.type.body.copy(color = colors.ink),
        cursorBrush = SolidColor(colors.ink),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        onKeyboardAction = { focus.clearFocus() },
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            .background(colors.surface, RoundedCornerShape(18.dp)),
        decorator = { input ->
            Row(
                Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(start = 16.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp),
            ) {
                GlyphIcon(Glyph.FIND, muted = true)
                Box(Modifier.weight(1f)) {
                    if (search.text.isEmpty()) ShadowText(stringResource(R.string.find_setting), style = Shadow.type.label, color = colors.muted)
                    input()
                }
                if (search.text.isNotEmpty()) GlyphButton(Glyph.CLEAR, R.string.clear_query) {
                    search.edit { replace(0, length, "") }
                }
            }
        },
    )
}

@Composable
internal fun SettingLinks(rows: List<Setting>, chinese: Boolean, onOpen: (Setting) -> Unit) {
    rows.forEachIndexed { index, row ->
        if (index > 0) ShadowDivider()
        ShadowRow(
            row.label(chinese),
            subtitle = row.page.label(chinese),
            onClick = { onOpen(row) },
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                if (row.destination == null || row.checked) {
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
