package com.eggfine.xgo

import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import com.eggfine.shadow.ui.*

@Composable
internal fun ReadingPanel(config: ModuleSettings, language: String, target: String?, update: (ModuleSettings) -> Unit) {
    val reading = config.controls.reading
    val modes = listOf(FeedStyle.GRID, FeedStyle.READER, FeedStyle.PAGES)
    var sample by rememberSaveable(target) {
        mutableStateOf(when {
            target == "left_hand" || reading.left -> FeedStyle.PAGES
            config.feed == FeedStyle.ORIGINAL -> FeedStyle.READER
            else -> config.feed
        })
    }
    fun change(value: Reading) = update(config.copy(controls = config.controls.copy(reading = value)))
    val close = Label.CLOSE_PREVIEW.text(language)
    ShadowSegments(modes.map { it.title.text(language) }, modes.indexOf(sample), { sample = modes[it] })
    FeedPreview(sample, config.navigation, false, config.controls)
    Hint(Label.READ_HELP, language)
    ShadowSurface {
        ShadowSelectRow(Label.TEXT_SIZE.text(language), TextScale.entries.map { it.title.text(language) },
            reading.scale.ordinal, close, { change(reading.copy(scale = TextScale.entries[it])) },
            Modifier.highlight(target == "text_size"))
        ShadowDivider()
        ShadowSelectRow(Label.LINE_SPACE.text(language), LineSpace.entries.map { it.title.text(language) },
            reading.spacing.ordinal, close, { change(reading.copy(spacing = LineSpace.entries[it])) },
            Modifier.highlight(target == "line_space"))
    }
    ShadowSurface {
        ShadowSwitchRow(Label.LEFT_HAND.text(language), reading.left, {
            sample = FeedStyle.PAGES
            change(reading.copy(left = it))
        }, Modifier.highlight(target == "left_hand"), subtitle = Label.LEFT_HELP.text(language))
    }
}
