package com.eggfine.xgo

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.eggfine.shadow.ui.*

/** Keep links, multi-value settings and destructive resets out of the shortcut picker. */
internal val Setting.canQuickToggle: Boolean get() = !linkOnly && valueLabel == null && value == null &&
    feed == null && destination == null && id != "order"

internal fun quickRows(rows: List<Setting>, ids: List<String>): List<Setting> {
    val lookup = rows.filter { it.canQuickToggle }.associateBy { it.id }
    return ids.distinct().mapNotNull(lookup::get)
}

internal enum class SwitchBlock { SEARCH_MOVED, NO_PHOTOS, NO_FILTER }

internal fun ModuleSettings.blockFor(row: Setting): SwitchBlock? = when {
    row.id == Option.HIDE_SEARCH.key && navigation.topSearch -> SwitchBlock.SEARCH_MOVED
    row.page == Section.MEDIA && row.id in listOf("batch", "original") && !downloads.photos -> SwitchBlock.NO_PHOTOS
    row.lane != null && row.id.endsWith("_pause") && !filters[row.lane].configured && !row.checked -> SwitchBlock.NO_FILTER
    else -> null
}

@Composable
internal fun SwitchBlock.hint(language: String) = when (this) {
    SwitchBlock.SEARCH_MOVED -> stringResource(R.string.search_moved)
    SwitchBlock.NO_PHOTOS -> Label.QUICK_NEEDS_PHOTO.text(language)
    SwitchBlock.NO_FILTER -> Label.QUICK_NEEDS_FILTER.text(language)
}

internal fun Setting.location(language: String) = (lane?.title ?: page.title).text(language)

@Composable
internal fun QuickSwitches(config: ModuleSettings, selected: List<Setting>, language: String,
                           pins: List<Section>, open: (Section) -> Unit, update: (ModuleSettings) -> Unit) {
    if (pins.isNotEmpty()) Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        pins.forEach { page -> ShadowChip(page.label(language), emphasized = true) { open(page) } }
    }
    if (selected.isNotEmpty()) ShadowSurface {
        selected.forEachIndexed { index, row ->
            if (index > 0) ShadowDivider()
            val blocked = config.blockFor(row)
            ShadowSwitchRow(row.label(language), row.checked && blocked != SwitchBlock.SEARCH_MOVED,
                { update(row.update(it)) }, enabled = blocked == null,
                subtitle = blocked?.hint(language) ?: row.location(language))
        }
    }
}

@Composable
internal fun QuickEditor(rows: List<Setting>, selected: List<Setting>, language: String,
                        save: (List<String>) -> Unit, dismiss: () -> Unit) {
    val search = rememberTextFieldState()
    val candidates = remember(rows) { rows.filter(Setting::canQuickToggle) }
    val pages = remember(candidates) { candidates.map { it.page }.distinct().sortedBy { it.ordinal } }
    var page by rememberSaveable { mutableStateOf(Section.FILTERS) }
    var arranging by rememberSaveable { mutableStateOf(false) }
    val ids = selected.map { it.id }
    val query = search.text.toString()
    val close = Label.CLOSE_PREVIEW.text(language)
    ShadowSheet(Label.QUICK_EDIT.text(language), close, dismiss, Modifier.imePadding()) {
        Column(Modifier.padding(horizontal = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Hint(Label.QUICK_GUIDE, language)
            ShadowSegments(listOf(Label.QUICK_ADD.text(language), Label.QUICK_PICKED.text(language) + " (" + ids.size + ")"),
                if (arranging) 1 else 0, { arranging = it == 1 })
            if (!arranging) {
                ShadowSearchField(search, stringResource(R.string.find_setting), stringResource(R.string.clear_query))
                if (query.isBlank()) ShadowSelectRow(Label.QUICK_CATEGORY.text(language), pages.map { it.label(language) },
                    pages.indexOf(page), close, { page = pages[it] })
                val found = candidates.filter { if (query.isBlank()) it.page == page else it.matches(query) }
                ShadowSurface {
                    if (found.isEmpty()) ShadowRow(stringResource(R.string.empty_results))
                    found.forEachIndexed { index, row ->
                        if (index > 0) ShadowDivider()
                        ShadowCheckboxRow(row.label(language), row.id in ids, { chosen ->
                            save(if (chosen) ids + row.id else ids - row.id)
                        }, subtitle = if (query.isNotBlank() || row.lane != null) row.location(language) else null)
                    }
                }
            } else ShadowSurface {
                if (selected.isEmpty()) ShadowRow(Label.NO_SWITCHES.text(language))
                selected.forEachIndexed { index, row ->
                    key(row.id) {
                        if (index > 0) ShadowDivider()
                        ShadowRow(row.label(language), subtitle = row.location(language)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                MoveButtons(row.label(language), index, selected.size, language) { by ->
                                    save(ids.toMutableList().apply { add(index + by, removeAt(index)) })
                                }
                                ShadowIconButton(Label.QUICK_REMOVE.text(language) + " " + row.label(language),
                                    { save(ids - row.id) }) { GlyphIcon(Glyph.REMOVE, true, 19.dp) }
                            }
                        }
                    }
                }
            }
        }
    }
}
