package com.eggfine.xgo

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.eggfine.shadow.ui.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class Proposal(val title: String, val settings: ModuleSettings)
private data class Confirmation(val profile: SavedProfile, val remove: Boolean)

@Composable
internal fun ProfilePanel(config: ModuleSettings, history: ProfileChange?, rememberChange: (ProfileChange?) -> Unit,
                          language: String, apply: (ModuleSettings) -> Unit) {
    val context = LocalContext.current
    val store = remember { ProfileStore { context.getSharedPreferences("local_profile_$it", 0) } }
    val scope = rememberCoroutineScope()
    var list by remember { mutableStateOf<List<SavedProfile>?>(null) }
    var busy by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<SavedProfile?>(null) }
    var confirm by remember { mutableStateOf<Confirmation?>(null) }
    var proposal by remember { mutableStateOf<Proposal?>(null) }
    val close = Label.CLOSE_PREVIEW.text(language)
    val failure = stringResource(R.string.save_failed)
    fun refresh(success: Label? = null, work: () -> Boolean) {
        if (busy) return
        busy = true
        scope.launch {
            try {
                val result = withContext(Dispatchers.IO) { runCatching {
                    check(work())
                    store.load()
                } }
                result.onSuccess {
                    list = it
                    if (success != null) Toast.makeText(context, success.text(language), Toast.LENGTH_SHORT).show()
                }.onFailure { Toast.makeText(context, failure, Toast.LENGTH_SHORT).show() }
            } finally {
                busy = false
            }
        }
    }
    LaunchedEffect(store) { refresh { true } }

    val saved = list.orEmpty()
    val free = (0 until ProfileStore.LIMIT).firstOrNull { id -> saved.none { it.id == id } }
    val prior = history?.undo(config)
    if (prior != null) {
        ShadowCard(emphasized = true) {
            ShadowRow(Label.UNDO_PROFILE.text(language), onClick = {
                rememberChange(null)
                apply(prior)
            }, leading = { GlyphIcon(Glyph.RESET) }) { GlyphIcon(Glyph.NEXT, true, 16.dp) }
        }
    }
    ShadowButton(Label.SAVE_PROFILE.text(language), Modifier.fillMaxWidth(), primary = true,
        enabled = list != null && free != null && !busy) {
        editing = SavedProfile(-1, "", config)
    }
    Hint(if (free == null) Label.PROFILE_LIMIT else Label.LOCAL_NOTE, language)
    ProfileTransfer(config, saved, language, enabled = list != null && !busy) { received ->
        refresh(Label.IMPORTED) { store.addCopies(received) }
    }
    if (saved.isNotEmpty()) ShadowSection(Label.LOCAL_PROFILES.text(language)) {
        saved.forEachIndexed { i, profile ->
            if (i > 0) ShadowDivider()
            val effective = profile.resolve(config)
            val same = config.differences(effective).isEmpty()
            val detail = (if (same) Label.UNCHANGED else effective.feed.title).text(language)
            ShadowRow(profile.name, subtitle = if (profile.includesLists) detail else detail + "  /  " + Label.NO_LISTS.text(language),
                onClick = if (same || busy) null else ({ proposal = Proposal(profile.name, effective) }),
                leading = { GlyphIcon(Glyph.LAYERS, muted = !same) }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ShadowIconButton(Label.EDIT_PROFILE.text(language) + "  " + profile.name,
                        { if (!busy) editing = profile }) { GlyphIcon(Glyph.EDIT, muted = true, size = 18.dp) }
                    if (!same) GlyphIcon(Glyph.NEXT, muted = true, size = 16.dp)
                }
            }
        }
    }
    ShadowSection(Label.STARTERS.text(language)) {
        Starter.entries.forEachIndexed { index, item ->
            if (index > 0) ShadowDivider()
            val next = item.make(config)
            val title = item.title.text(language)
            ShadowRow(title, subtitle = item.summary.text(language),
                onClick = { proposal = Proposal(title, next) },
                leading = { Box(Modifier.size(57.dp, 36.dp)) { Miniature(Section.FEED, next) } }) {
                GlyphIcon(Glyph.NEXT, true, 16.dp)
            }
        }
    }
    editing?.let { profile ->
        val creating = profile.id < 0
        val field = remember(profile) { TextFieldState(profile.name) }
        val name = field.text.toString().trim()
        val duplicate = saved.any { it.id != profile.id && it.name.equals(name, ignoreCase = true) }
        ShadowSheet((if (creating) Label.SAVE_PROFILE else Label.EDIT_PROFILE).text(language),
            close, { editing = null }, Modifier.imePadding()) {
            Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
                LocalField(field, Label.PROFILE_NAME.text(language), ProfileStore.NAME_LIMIT)
                if (duplicate) Hint(Label.PROFILE_DUPLICATE, language)
                ShadowButton((if (creating) Label.SAVE_LOCAL else Label.RENAME).text(language), Modifier.fillMaxWidth(),
                    primary = true, enabled = validProfileName(name) && !duplicate && name != profile.name && !busy) {
                    val id = if (creating) checkNotNull(free) else profile.id
                    refresh { store.save(id, name, profile.settings, profile.includesLists) }
                    editing = null
                }
                if (!creating) {
                    ShadowButton(Label.OVERWRITE.text(language), Modifier.fillMaxWidth(),
                        enabled = !profile.includesLists || config.differences(profile.settings).isNotEmpty()) {
                        editing = null
                        confirm = Confirmation(profile, false)
                    }
                    ShadowButton(Label.REMOVE.text(language), Modifier.fillMaxWidth()) {
                        editing = null
                        confirm = Confirmation(profile, true)
                    }
                }
            }
        }
    }
    confirm?.let { (profile, remove) ->
        ShadowConfirmation(
            title = profile.name,
            message = (if (remove) Label.REMOVE_CONFIRM else Label.OVERWRITE_CONFIRM).text(language),
            confirmLabel = (if (remove) Label.REMOVE else Label.SAVE_LOCAL).text(language),
            cancelLabel = stringResource(R.string.cancel_action),
            onDismiss = { confirm = null },
            onConfirm = {
                confirm = null
                refresh { if (remove) store.remove(profile.id) else store.save(profile.id, profile.name, config) }
            },
        )
    }
    proposal?.let { target ->
        val parts = config.differences(target.settings)
        val on = stringResource(R.string.flag_on)
        val off = stringResource(R.string.flag_off)
        val diff = remember(config, target, language) { ProfileDiff(config, target.settings, language, on, off) }
        var selected by remember(target, config) { mutableStateOf(parts.toSet()) }
        ShadowSheet(target.title, close, { proposal = null }) {
            if (parts.isEmpty()) ShadowRow(Label.UNCHANGED.text(language))
            else {
                ShadowText(Label.PROFILE_SCOPE.text(language), Modifier.padding(horizontal = 18.dp, vertical = 8.dp),
                    style = Shadow.type.caption, color = Shadow.colors.muted)
                parts.forEachIndexed { index, part ->
                    if (index > 0) ShadowDivider()
                    ShadowCheckboxRow(part.title.text(language), part in selected, { checked ->
                        selected = if (checked) selected + part else selected - part
                    }, subtitle = diff.describe(part))
                }
                ShadowButton("${Label.APPLY.text(language)} (${selected.size})", Modifier.fillMaxWidth().padding(horizontal = 14.dp),
                    primary = true, enabled = selected.isNotEmpty()) {
                    val next = config.loadParts(target.settings, selected)
                    proposal = null
                    rememberChange(ProfileChange(config, next))
                    apply(next)
                }
            }
        }
    }
}
