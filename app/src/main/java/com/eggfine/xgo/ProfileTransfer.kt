package com.eggfine.xgo

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.eggfine.shadow.ui.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
internal fun ProfileTransfer(current: ModuleSettings, saved: List<SavedProfile>, language: String,
                             enabled: Boolean, add: (List<SavedProfile>) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var exporting by remember { mutableStateOf(false) }
    var pending by remember { mutableStateOf<ByteArray?>(null) }
    var received by remember { mutableStateOf<List<SavedProfile>?>(null) }
    var working by remember { mutableStateOf(false) }
    val free = ProfileStore.LIMIT - saved.size
    val close = Label.CLOSE_PREVIEW.text(language)
    fun notice(label: Label) = Toast.makeText(context, label.text(language), Toast.LENGTH_SHORT).show()
    val create = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        val bytes = pending
        pending = null
        if (uri != null) {
            working = true
            scope.launch {
                try {
                    val ok = withContext(Dispatchers.IO) { runCatching {
                        require(uri.scheme == "content")
                        val payload = checkNotNull(bytes)
                        checkNotNull(context.contentResolver.openOutputStream(uri, "wt")).use { it.write(payload) }
                    }.isSuccess }
                    notice(if (ok) Label.EXPORTED else Label.WRITE_ERROR)
                } finally { working = false }
            }
        }
    }
    val open = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            working = true
            scope.launch {
                try {
                    val result = withContext(Dispatchers.IO) { runCatching {
                        require(uri.scheme == "content")
                        checkNotNull(context.contentResolver.openInputStream(uri)).use(ProfileArchive::read)
                    } }
                    result.onSuccess { received = it }.onFailure { notice(Label.BAD_FILE) }
                } finally { working = false }
            }
        }
    }
    val available = enabled && !working && pending == null
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        ShadowButton(Label.IMPORT.text(language), Modifier.weight(1f).fillMaxHeight(), enabled = available && free > 0) {
            runCatching { open.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) }
                .onFailure { notice(Label.BAD_FILE) }
        }
        ShadowButton(Label.EXPORT.text(language), Modifier.weight(1f).fillMaxHeight(), enabled = available) {
            exporting = true
        }
    }
    if (exporting) {
        val choices = listOf(SavedProfile(-1, Label.CURRENT_CONFIG.text(language), current)) + saved
        var selected by remember { mutableStateOf(if (saved.isEmpty()) setOf(-1) else saved.map { it.id }.toSet()) }
        var include by remember { mutableStateOf(false) }
        ShadowSheet(Label.EXPORT.text(language), close, { exporting = false }) {
            Hint(Label.EXPORT_HELP, language)
            ShadowSwitchRow(Label.INCLUDE_LISTS.text(language), include, { include = it },
                subtitle = Label.LIST_PRIVACY.text(language))
            choices.forEach { item ->
                ShadowDivider()
                ShadowCheckboxRow(item.name, item.id in selected, { value ->
                    selected = if (value) selected + item.id else selected - item.id
                }, subtitle = item.settings.feed.title.text(language),
                    enabled = item.id in selected || selected.size < ProfileStore.LIMIT)
            }
            ShadowButton("${Label.EXPORT.text(language)} (${selected.size})",
                Modifier.fillMaxWidth().padding(horizontal = 14.dp), primary = true, enabled = selected.isNotEmpty()) {
                val files = choices.filter { it.id in selected }
                val lists = include
                exporting = false
                working = true
                scope.launch {
                    try {
                        runCatching {
                            pending = withContext(Dispatchers.IO) { ProfileArchive.encode(files, lists) }
                            create.launch("XGO-profiles.json")
                        }.onFailure { pending = null; notice(Label.WRITE_ERROR) }
                    } finally { working = false }
                }
            }
        }
    }
    received?.let { profiles ->
        var selected by remember(profiles) { mutableStateOf(profiles.take(free).map { it.id }.toSet()) }
        val chosen = profiles.filter { it.id in selected }
        val plan = if (chosen.size <= free) planImport(saved, chosen) else emptyList()
        val renamed = chosen.zip(plan).associate { (file, item) -> file.id to item.name }
        ShadowSheet(Label.IMPORT.text(language), close, { received = null }) {
            Hint(Label.IMPORT_HELP, language)
            ShadowRow(Label.FREE_SLOTS.text(language)) { ShadowChip(free.toString()) }
            profiles.forEach { item ->
                ShadowDivider()
                val privacy = if (item.includesLists) Label.INCLUDE_LISTS else Label.NO_LISTS
                ShadowCheckboxRow(renamed[item.id] ?: item.name, item.id in selected, { value ->
                    selected = if (value) selected + item.id else selected - item.id
                }, subtitle = item.settings.feed.title.text(language) + "  /  " + privacy.text(language),
                    enabled = item.id in selected || selected.size < free)
            }
            ShadowButton("${Label.IMPORT.text(language)} (${chosen.size})",
                Modifier.fillMaxWidth().padding(horizontal = 14.dp), primary = true,
                enabled = enabled && plan.isNotEmpty()) {
                received = null
                add(chosen)
            }
        }
    }
}
