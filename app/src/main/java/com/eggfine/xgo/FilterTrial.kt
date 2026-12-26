package com.eggfine.xgo

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.maxLengthTrim
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.unit.dp
import com.eggfine.shadow.ui.*
import java.net.URI

internal enum class TrialType(val title: Label) {
    POST(Label.PLAIN), REPOST(Label.POST_REPOST), QUOTE(Label.QUOTED_TYPE), REPLY(Label.REPLY_TYPE),
}

internal enum class TrialMedia(val title: Label) {
    NONE(Label.NO_MEDIA), PHOTO(Label.PHOTO), VIDEO(Label.MOVIE), BOTH(Label.BOTH_MEDIA),
}

private val webAddress = Regex("""https?://[^\s<>"，。！？；、（）]+""", RegexOption.IGNORE_CASE)

internal fun trialPost(text: String, author: String, kind: TrialType, media: TrialMedia, promoted: Boolean): PostFacts {
    val hosts = webAddress.findAll(text).mapNotNull { address ->
        runCatching { URI(address.value.trimEnd('.', ',', ':', ')', ']', '!')).host }.getOrNull()
    }.toList()
    return PostFacts(promoted, kind == TrialType.REPOST, kind == TrialType.QUOTE, kind == TrialType.REPLY,
        photo = media == TrialMedia.PHOTO || media == TrialMedia.BOTH,
        video = media == TrialMedia.VIDEO || media == TrialMedia.BOTH,
        text = text, handle = author.trim(), hosts = hosts)
}

@Composable
internal fun LocalField(state: TextFieldState, hint: String, limit: Int, multiline: Boolean = false) {
    val colors = Shadow.colors
    BasicTextField(state = state,
        inputTransformation = InputTransformation.maxLengthTrim(limit),
        lineLimits = if (multiline) TextFieldLineLimits.MultiLine(2, 5) else TextFieldLineLimits.SingleLine,
        modifier = Modifier.fillMaxWidth().background(colors.canvas, RoundedCornerShape(15.dp)).padding(14.dp),
        textStyle = Shadow.type.body.copy(color = colors.ink),
        cursorBrush = SolidColor(colors.accent),
        decorator = { input -> Box {
            if (state.text.isEmpty()) ShadowText(hint, color = colors.muted)
            input()
        } })
}

@Composable
internal fun FilterTrial(filters: FeedFilters, language: String, dismiss: () -> Unit) {
    // Never put these fields in saved state or the remote configuration.
    val body = remember { TextFieldState() }
    val author = remember { TextFieldState() }
    var kind by remember { mutableStateOf(TrialType.POST) }
    var media by remember { mutableStateOf(TrialMedia.NONE) }
    var ad by remember { mutableStateOf(false) }
    val post = trialPost(body.text.toString(), author.text.toString(), kind, media, ad)
    val close = Label.CLOSE_PREVIEW.text(language)
    ShadowSheet(Label.TEST_RULES.text(language), close, dismiss, Modifier.imePadding()) {
        Column(Modifier.padding(horizontal = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Hint(Label.TEST_HELP, language)
            ShadowSurface {
                Lane.entries.forEachIndexed { index, lane ->
                    if (index > 0) ShadowDivider()
                    val result = filters[lane].decide(post)
                    val hide = result.hit != null
                    val reason = if (result == Decision.FORMAT) filters[lane].keep.title else result.reason
                    ShadowRow(lane.title.text(language), subtitle = reason.text(language)) {
                        ShadowChip((if (hide) Label.FILTERED else Label.VISIBLE).text(language), emphasized = hide)
                    }
                }
            }
            LocalField(body, Label.SAMPLE_TEXT.text(language), 2000, multiline = true)
            LocalField(author, "@ " + Label.AUTHOR.text(language), 100)
            ShadowSurface {
                ShadowSelectRow(Label.POST_KIND.text(language), TrialType.entries.map { it.title.text(language) },
                    kind.ordinal, close, { kind = TrialType.entries[it] })
                ShadowDivider()
                ShadowSelectRow(Label.ATTACHMENT.text(language), TrialMedia.entries.map { it.title.text(language) },
                    media.ordinal, close, { media = TrialMedia.entries[it] })
                ShadowDivider()
                ShadowSwitchRow(Label.SPONSORED.text(language), ad, { ad = it })
            }
        }
    }
}
