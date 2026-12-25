package com.eggfine.xgo

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.eggfine.shadow.ui.Shadow
import com.eggfine.shadow.ui.ShadowDivider
import com.eggfine.shadow.ui.ShadowDimensions
import com.eggfine.shadow.ui.ShadowSection
import com.eggfine.shadow.ui.ShadowSwitchRow
import com.eggfine.shadow.ui.ShadowText
import com.eggfine.xgo.navigation.NavigationBarView
import com.eggfine.xgo.navigation.Tab

@Composable
internal fun Features(
    snapshot: ModuleSnapshot?,
    saving: Boolean,
    onOption: (Option, Boolean) -> Unit,
    modifier: Modifier,
    clearance: Dp,
) {
    val compatible = snapshot?.build == XTarget.SUPPORTED_BUILD
    val previewOnly = !compatible || snapshot.options == null
    var demo by remember(previewOnly) { mutableStateOf(emptySet<Option>()) }
    val active = if (previewOnly) demo else snapshot.options.orEmpty()
    val navigation = Navigation.from(active)
    val note = when {
        snapshot?.build != null && !compatible -> R.string.bar_unsupported
        previewOnly -> R.string.bar_preview_note
        else -> R.string.bar_note
    }
    fun toggle(key: Option, checked: Boolean) {
        if (previewOnly) demo = if (checked) demo + key else demo - key
        else onOption(key, checked)
    }

    Column(
        modifier.fillMaxWidth().padding(horizontal = ShadowDimensions.pageInset).padding(top = 18.dp, bottom = clearance),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        ShadowText(stringResource(R.string.nav_features), Modifier.padding(start = 4.dp), style = Shadow.type.title)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ShadowSection(stringResource(R.string.bar_preview)) {
                NavigationPreview(navigation)
            }
            Caption(note)
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ShadowSection(stringResource(R.string.bar_title)) {
                VisibilityOptions(navigation, !saving, ::toggle)
            }
            Caption(R.string.bar_availability)
        }
        ShadowSection(stringResource(R.string.bar_actions)) {
            ShadowSwitchRow(
                stringResource(R.string.bar_compose), navigation.centerPost, { toggle(Option.CENTER_POST, it) },
                subtitle = stringResource(R.string.bar_compose_hint), enabled = !saving,
            )
            ShadowDivider()
            ShadowSwitchRow(
                stringResource(R.string.bar_search), navigation.topSearch, { toggle(Option.TOP_SEARCH, it) },
                subtitle = stringResource(R.string.bar_search_hint), enabled = !saving,
            )
            ShadowDivider()
            ShadowSwitchRow(
                stringResource(R.string.hide_trends), navigation.hideTrends, { toggle(Option.HIDE_TRENDS, it) },
                subtitle = stringResource(R.string.hide_trends_hint), enabled = !saving,
            )
        }
    }
}

@Composable
private fun Caption(id: Int) {
    ShadowText(
        stringResource(id), Modifier.padding(horizontal = 6.dp),
        style = Shadow.type.caption, color = Shadow.colors.muted,
    )
}

private val destinations = listOf(
    "HOME" to R.string.nav_home,
    Navigation.SEARCH to R.string.tab_search,
    "GROK" to R.string.tab_grok,
    "NOTIFICATIONS" to R.string.tab_notifications,
    "DM" to R.string.tab_messages,
    "COMMUNITIES" to R.string.tab_communities,
    "SPACES" to R.string.tab_spaces,
    Navigation.ME to R.string.tab_me,
)

@Composable
private fun VisibilityOptions(options: Navigation, enabled: Boolean, toggle: (Option, Boolean) -> Unit) {
    BoxWithConstraints {
        val columns = if (maxWidth.value / LocalDensity.current.fontScale >= 320f) 2 else 1
        Column {
            destinations.chunked(columns).forEachIndexed { index, entries ->
                if (index > 0) ShadowDivider()
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    for ((id, label) in entries) {
                        val moved = id == Navigation.SEARCH && options.topSearch
                        val me = id == Navigation.ME
                        ShadowSwitchRow(
                            title = stringResource(label),
                            modifier = Modifier.weight(1f),
                            checked = if (me) options.showMe else options.visible(id),
                            enabled = enabled && !moved,
                            subtitle = if (moved) stringResource(R.string.search_moved) else null,
                            onCheckedChange = { show ->
                                if (me) toggle(Option.SHOW_ME, show)
                                else toggle(Navigation.hideOptions.getValue(id), !show)
                            },
                        )
                    }
                }
            }
        }
    }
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
