package com.eggfine.xgo

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.eggfine.shadow.ui.*
import com.eggfine.xgo.navigation.NavigationBarView
import com.eggfine.xgo.navigation.Tab

@Composable
internal fun MoveButtons(title: String, index: Int, count: Int, language: String, move: (Int) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        for (step in listOf(-1, 1)) {
            if (index + step in 0 until count) {
                val direction = if (step == -1) Label.UP else Label.DOWN
                ShadowIconButton("${direction.text(language)} $title", { move(step) }) {
                    GlyphIcon(if (step == -1) Glyph.UP else Glyph.DOWN, muted = true, size = 16.dp)
                }
            } else Spacer(Modifier.size(48.dp))
        }
    }
}

@Composable
internal fun PreviewTabs(nav: Navigation) {
    val dark = Shadow.colors.surface.luminance() < .4f
    val tabs = nav.slots(Navigation.hideOptions.keys.toList()).map {
        Tab(it, if (it == "DM") 2 else 0, it == "NOTIFICATIONS").styled(nav.bar.badges)
    }
    if (tabs.isEmpty()) {
        Box(Modifier.fillMaxWidth().height(48.dp), contentAlignment = Alignment.Center) {
            Caption(R.string.bar_empty)
        }
    } else {
        AndroidView(factory = ::NavigationBarView,
            modifier = Modifier.fillMaxWidth().height(52.dp).shadowInset(26.dp),
            update = { it.bind(tabs, "HOME", dark, glass = true, onTap = null) })
    }
}

@Composable
internal fun BarOptions(config: ModuleSettings, language: String, target: String?, update: (ModuleSettings) -> Unit) {
    val bar = config.bar
    var editing by rememberSaveable { mutableStateOf(false) }
    val orderTitle = Label.TAB_ORDER.text(language)
    val close = Label.CLOSE_PREVIEW.text(language)
    ShadowSurface {
        ShadowRow(orderTitle, Modifier.highlight(target == "tab_order"), onClick = { editing = true }) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                val custom = bar.order.isNotEmpty()
                ShadowChip((if (custom) Label.CUSTOM else Label.BADGE_DEFAULT).text(language), emphasized = custom)
                GlyphIcon(Glyph.NEXT, muted = true, size = 16.dp)
            }
        }
        ShadowDivider()
        ShadowSelectRow(Label.BADGES.text(language), BadgeMode.entries.map { it.title.text(language) },
            bar.badges.ordinal, close, { update(config.copy(bar = bar.copy(badges = BadgeMode.entries[it]))) },
            Modifier.highlight(target == "badges"))
    }
    if (editing) {
        var draft by rememberSaveable(bar.order) { mutableStateOf(bar.order.joinToString(",")) }
        val style = BarStyle.restore(draft, bar.badges.name)
        val nav = config.navigation.copy(bar = style)
        val visible = nav.slots(Navigation.hideOptions.keys.toList()) - Navigation.POST
        ShadowSheet(orderTitle, close, { editing = false }) {
            Column(Modifier.padding(horizontal = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                PreviewTabs(nav)
                Hint(Label.BAR_GUIDE, language)
                Column {
                    visible.forEachIndexed { index, id ->
                        key(id) {
                            if (index > 0) ShadowDivider()
                            val title = requireNotNull(Navigation.tabLabel(id)).text(language)
                            Row(Modifier.fillMaxWidth().heightIn(min = 50.dp).padding(start = 12.dp),
                                verticalAlignment = Alignment.CenterVertically) {
                                ShadowText(title, Modifier.weight(1f))
                                MoveButtons(title, index, visible.size, language) { step ->
                                    draft = style.move(id, step, visible).order.joinToString(",")
                                }
                            }
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ShadowButton(Label.BADGE_DEFAULT.text(language), Modifier.weight(1f), enabled = draft.isNotEmpty()) {
                        draft = ""
                    }
                    ShadowButton(Label.APPLY.text(language), Modifier.weight(1f), primary = true) {
                        update(config.copy(bar = style))
                        editing = false
                    }
                }
            }
        }
    }
}
