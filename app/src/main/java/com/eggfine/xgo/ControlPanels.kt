package com.eggfine.xgo

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.eggfine.shadow.ui.*
import com.eggfine.xgo.feed.PostControl
import com.eggfine.xgo.feed.previewPosts

@Composable
internal fun Hint(label: Label, language: String) {
    ShadowText(label.text(language), Modifier.padding(horizontal = 6.dp),
        color = Shadow.colors.muted, style = Shadow.type.caption)
}

@Composable
private fun WordEditor(lane: Lane, key: Words, current: List<String>, language: String,
                       close: () -> Unit, save: (String) -> Unit) {
    val field = rememberTextFieldState(current.joinToString("\n"))
    val text = field.text.toString()
    val hint = when (key) {
        Words.AUTHORS, Words.EXEMPT -> "@islandpost\n@linshore"
        Words.DOMAINS -> "example.org"
        Words.TEXT -> if (language == "zh") "抽奖\n推广" else "giveaway\npromotion"
    }
    val count = key.parse(text).size
    ShadowSheet(key.title.text(language), Label.CLOSE_PREVIEW.text(language), close, Modifier.imePadding()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
            ShadowText(lane.title.text(language), style = Shadow.type.label, color = Shadow.colors.accent)
            val color = Shadow.colors
            BasicTextField(
                state = field,
                inputTransformation = InputTransformation {
                    if (length > 6464 || asCharSequence().split('\n').let { lines ->
                            lines.size > 64 || lines.any { it.length > 100 }
                        }) revertAllChanges()
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 125.dp, max = 210.dp)
                    .background(color.canvas, RoundedCornerShape(16.dp)).padding(14.dp),
                textStyle = Shadow.type.body.copy(color = color.ink),
                cursorBrush = SolidColor(color.accent),
                decorator = { input ->
                    Box {
                        if (text.isEmpty()) ShadowText(hint, color = color.muted)
                        input()
                    }
                },
            )
            Hint(Label.LIST_GUIDE, language)
            ShadowButton("${Label.APPLY.text(language)} ($count)", Modifier.fillMaxWidth(), primary = true) {
                save(text)
            }
        }
    }
}

@Composable
internal fun FilterPanel(config: ModuleSettings, lane: Lane, selectLane: (Lane) -> Unit, language: String, target: String?,
                         update: (ModuleSettings) -> Unit) {
    var editing by rememberSaveable(lane) { mutableStateOf<Words?>(null) }
    var copying by remember { mutableStateOf(false) }
    var testing by rememberSaveable(target) { mutableStateOf(target == "trial") }
    val rule = config.filters[lane]
    val other = if (lane == Lane.FOR_YOU) Lane.FOLLOWING else Lane.FOR_YOU
    fun change(next: FeedRule) = update(config.copy(filters = config.filters.set(lane, next)))
    ShadowSegments(Lane.entries.map { it.title.text(language) }, lane.ordinal, { selectLane(Lane.entries[it]) })
    ShadowSection(Label.PRESETS.text(language)) {
        BoxWithConstraints(Modifier.padding(10.dp)) {
            val labels = Preset.entries.map { it.title.text(language) }
            val selected = Preset.entries.indexOfFirst { it.hidden == rule.hidden && it.keep == rule.keep }
            val measure = rememberTextMeasurer()
            val style = Shadow.type.label.copy(fontWeight = FontWeight.Medium)
            val available = with(LocalDensity.current) {
                (constraints.maxWidth - 16.dp.roundToPx()) / labels.size - 20.dp.roundToPx()
            }
            if (labels.all { measure.measure(it, style).size.width <= available }) {
                ShadowButtonGroup(labels, { change(rule.use(Preset.entries[it])) },
                    primaryIndex = selected.takeIf { it >= 0 })
            } else Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                labels.forEachIndexed { i, label ->
                    ShadowButton(label, Modifier.fillMaxWidth(), primary = selected == i) {
                        change(rule.use(Preset.entries[i]))
                    }
                }
            }
        }
        ShadowDivider()
        ShadowSwitchRow(Label.PAUSE.text(language), rule.paused, { change(rule.copy(paused = it)) },
            modifier = Modifier.highlight(target == "${lane.name}_pause"), enabled = rule.configured || rule.paused)
    }
    ShadowSurface {
        ShadowRow(Label.TEST_RULES.text(language), Modifier.highlight(target == "trial"),
            leading = { GlyphIcon(Glyph.SCOPE) }, onClick = { testing = true }) {
            GlyphIcon(Glyph.NEXT, muted = true)
        }
    }
    Hint(Label.FILTER_GUIDE, language)
    ShadowSection(Label.SKIP_TYPES.text(language)) {
        Hide.entries.forEachIndexed { i, type ->
            if (i > 0) ShadowDivider()
            ShadowSwitchRow(type.title.text(language), type in rule.hidden, { change(rule.set(type, it)) },
                modifier = Modifier.highlight(target == "${lane.name}_${type.name}"))
        }
    }
    ShadowSurface {
        ShadowSelectRow(Label.KEEP_FORMAT.text(language), Keep.entries.map { it.title.text(language) },
            rule.keep.ordinal, Label.CLOSE_PREVIEW.text(language),
            { change(rule.copy(keep = Keep.entries[it])) }, Modifier.highlight(target == "${lane.name}_format"))
    }
    ShadowSection(Label.LISTS_TITLE.text(language)) {
        Words.entries.forEachIndexed { i, key ->
            if (i > 0) ShadowDivider()
            val n = rule.words[key].orEmpty().size
            ShadowRow(key.title.text(language), Modifier.highlight(target == "${lane.name}_${key.name}"),
                onClick = { editing = key }) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    ShadowChip(stringResource(R.string.count_items, n), emphasized = n > 0)
                    GlyphIcon(Glyph.NEXT, muted = true, size = 16.dp)
                }
            }
        }
    }
    ShadowSurface {
        ShadowRow(Label.COPY_RULES.text(language), subtitle = "${lane.title.text(language)} → ${other.title.text(language)}",
            onClick = { copying = true }) { GlyphIcon(Glyph.NEXT, muted = true) }
    }
    editing?.let { key ->
        WordEditor(lane, key, rule.words[key].orEmpty(), language, { editing = null }) {
            change(rule.edit(key, it))
            editing = null
        }
    }
    if (testing) FilterTrial(config.filters, language) { testing = false }
    if (copying) ShadowConfirmation(
        title = Label.COPY_CONFIRM.text(language),
        confirmLabel = Label.COPY.text(language), cancelLabel = stringResource(R.string.cancel_action),
        onDismiss = { copying = false },
        onConfirm = {
            copying = false
            update(config.copy(filters = config.filters.set(other, rule)))
        },
    )
}

@Composable
internal fun ActionPanel(config: ModuleSettings, rows: List<Setting>, language: String, target: String?,
                         update: (ModuleSettings) -> Unit) {
    val controls = config.controls
    val active = controls.order.filterNot { it in controls.hidden }
    val demo = remember(language) { previewPosts(language).first().counters }
    ShadowSection(Label.SAMPLE.text(language)) {
        Row(Modifier.fillMaxWidth().background(Color(0xff151619)).padding(11.dp),
            horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
            if (active.isEmpty()) ShadowText(Label.EMPTY_ACTIONS.text(language),
                Modifier.padding(13.dp), color = Color.White, style = Shadow.type.caption)
            active.forEach { action ->
                key(action) {
                    AndroidView(factory = { PostControl(it, action) }, modifier = Modifier.weight(1f).height(62.dp)) {
                        it.bind(demo[action], true, android.graphics.Color.WHITE, language, !controls.hideCounts)
                    }
                }
            }
        }
    }
    Hint(Label.ACTION_GUIDE, language)
    ShadowSection((if (controls.reading.left) Label.LEFT_RAIL else Label.RAIL).text(language), Modifier.highlight(target == "order")) {
        controls.order.forEachIndexed { index, action ->
            key(action) {
                if (index > 0) ShadowDivider()
                val row = rows.first { it.id == action.name }
                ShadowRow(row.label(language), Modifier.highlight(target == row.id)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        MoveButtons(row.label(language), index, controls.order.size, language) { step ->
                            update(config.copy(controls = controls.move(action, step)))
                        }
                        ShadowSwitch(row.checked, { update(row.update(it)) })
                    }
                }
            }
        }
    }
    ShadowSection(Label.DISPLAY.text(language)) {
        rows.filter { it.id in listOf("counts", "reply", "avatar") }.forEachIndexed { index, row ->
            if (index > 0) ShadowDivider()
            ShadowSwitchRow(row.label(language), row.checked, { update(row.update(it)) },
                modifier = Modifier.highlight(row.id == target))
        }
    }
}

@Composable
internal fun MediaPanel(config: ModuleSettings, rows: List<Setting>, language: String, target: String?,
                        update: (ModuleSettings) -> Unit) {
    fun row(id: String) = rows.first { it.id == id }
    @Composable fun switch(id: String, enabled: Boolean = true, hint: String? = null) {
        val item = row(id)
        ShadowSwitchRow(item.label(language), item.checked, { update(item.update(it)) }, Modifier.highlight(id == target),
            subtitle = hint, enabled = enabled)
    }
    ShadowSection(Label.SAVE_PHOTO.text(language)) {
        switch("photos")
        ShadowDivider()
        switch("original", config.downloads.photos)
        ShadowDivider()
        switch("batch", config.downloads.photos)
    }
    ShadowSection(Label.SAVE_MOVIE.text(language)) { switch("videos", hint = Label.VIDEO_GUIDE.text(language)) }
    Hint(Label.MEDIA_GUIDE, language)
}

@Composable
internal fun DiagnosticsPanel(snapshot: ModuleSnapshot?, config: ModuleSettings, language: String,
                              update: (ModuleSettings) -> Unit) {
    val context = LocalContext.current
    var report by remember { mutableStateOf<SessionSnapshot?>(null) }
    var refresh by remember { mutableIntStateOf(0) }
    var running by remember { mutableStateOf(false) }
    val request = config.diagnostics && snapshot?.settings != null
    LaunchedEffect(request, refresh) {
        report = null
        if (request) {
            running = true
            try { report = SessionReport.request(context) } finally { running = false }
        }
    }
    @Composable fun info(label: Label, text: String, highlight: Boolean = false) {
        ShadowRow(label.text(language)) { ShadowChip(text, emphasized = highlight) }
    }
    ShadowSection(Label.CURRENT_CONFIG.text(language)) {
        info(Label.CLIENT, snapshot?.targetVersion ?: "—")
        ShadowDivider()
        info(Label.ENGINE, snapshot?.framework ?: "—")
        ShadowDivider()
        val mode = when (XTarget.mode(snapshot?.build)) {
            XTarget.Mode.UNAVAILABLE -> Label.UNAVAILABLE
            XTarget.Mode.AUTOMATIC -> Label.AUTO
            XTarget.Mode.REFERENCE -> Label.EXACT
        }
        info(Label.MATCH, mode.text(language))
    }
    ShadowSurface {
        ShadowSwitchRow(Label.SESSION.text(language), config.diagnostics,
            { update(config.copy(diagnostics = it)) }, subtitle = Label.REPORT_GUIDE.text(language))
    }
    if (config.diagnostics) {
        val live = report
        ShadowSection(Label.FEATURE_MATCHES.text(language)) {
            if (live == null) ShadowRow(Label.WAIT.text(language), subtitle = Label.NO_REPORT.text(language))
            else Capability.entries.forEachIndexed { i, feature ->
                if (i > 0) ShadowDivider()
                val match = live[feature]
                info(feature.title, match.title.text(language), match == Match.READY)
            }
        }
        if (live != null) ShadowSection(Label.SESSION.text(language)) {
            Metric.entries.forEachIndexed { i, metric ->
                if (i > 0) ShadowDivider()
                info(metric.title, live[metric].toString())
            }
        }
        ShadowButton(Label.CHECK.text(language), Modifier.fillMaxWidth(), primary = true, enabled = request && !running) {
            refresh++
        }
    }
}
