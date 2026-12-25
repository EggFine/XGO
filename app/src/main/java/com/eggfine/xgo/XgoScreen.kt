package com.eggfine.xgo

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.eggfine.shadow.ui.GlassStroke
import com.eggfine.shadow.ui.Shadow
import com.eggfine.shadow.ui.ShadowDivider
import com.eggfine.shadow.ui.ShadowDisclosure
import com.eggfine.shadow.ui.ShadowDimensions
import com.eggfine.shadow.ui.ShadowGlass
import com.eggfine.shadow.ui.ShadowHero
import com.eggfine.shadow.ui.ShadowRow
import com.eggfine.shadow.ui.ShadowSection
import com.eggfine.shadow.ui.ShadowSurface
import com.eggfine.shadow.ui.ShadowSegments
import com.eggfine.shadow.ui.ShadowSwitchRow
import com.eggfine.shadow.ui.ShadowText
import com.eggfine.shadow.ui.ShadowNavigation
import com.eggfine.shadow.ui.ShadowPage
import com.eggfine.shadow.ui.ShadowPageHeader
import androidx.compose.ui.unit.Dp

@Composable
internal fun XgoScreen(
    snapshot: ModuleSnapshot?,
    saving: Boolean,
    page: Int,
    appearance: Int,
    onPage: (Int) -> Unit,
    onRefresh: () -> Unit,
    onOpenX: () -> Unit,
    onRepository: (String) -> Unit,
    onAppearance: (Int) -> Unit,
    onSettings: (ModuleSettings) -> Unit,
) {
    val mainScroll = rememberScrollState()
    val featureScroll = rememberScrollState()
    val aboutScroll = rememberScrollState()
    val labels = listOf(R.string.nav_home, R.string.nav_features, R.string.nav_about).map { stringResource(it) }
    val language = AppLanguage.current(LocalContext.current)
    var chooseLanguage by rememberSaveable { mutableStateOf(false) }
    if (chooseLanguage) LanguageSheet { chooseLanguage = false }
    Box(
        Modifier.fillMaxSize().background(Shadow.colors.canvas).safeDrawingPadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        ShadowNavigation(
            labels = labels,
            selectedIndex = page,
            onSelected = onPage,
            icon = { index, active ->
                GlyphIcon(listOf(Glyph.HOME, Glyph.FEATURES, Glyph.ABOUT)[index], muted = !active, size = 21.dp)
            },
            modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth(),
        ) { clearance ->
            ShadowPage(page, Modifier.fillMaxSize()) { visible ->
                when (visible) {
                    1 -> Features(snapshot, saving, onSettings, featureScroll, clearance)
                    2 -> About(Modifier.verticalScroll(aboutScroll), clearance, onRepository)
                    else -> {
                        Column(
                            Modifier.verticalScroll(mainScroll).padding(horizontal = ShadowDimensions.pageInset)
                                .padding(top = 8.dp, bottom = clearance),
                        ) {
                            ShadowPageHeader("XGO") {
                                GlyphButton(Glyph.REFRESH, R.string.refresh, onRefresh)
                            }
                            val (title, description) = when (snapshot?.status) {
                                null -> R.string.checking to null
                                ModuleStatus.DISCONNECTED -> R.string.disconnected to R.string.disconnected_help
                                ModuleStatus.INCOMPATIBLE -> R.string.incompatible to R.string.incompatible_help
                                ModuleStatus.UNKNOWN -> R.string.unknown to R.string.unknown_help
                                ModuleStatus.NO_SCOPE -> R.string.no_scope to R.string.no_scope_help
                                ModuleStatus.WAITING -> R.string.waiting to R.string.waiting_help
                                ModuleStatus.LOADED -> R.string.loaded to R.string.loaded_help
                                ModuleStatus.STALE -> R.string.stale to R.string.stale_help
                                ModuleStatus.RELOADING -> R.string.reloading to R.string.reloading_help
                                ModuleStatus.FAILED -> R.string.failed to R.string.failed_help
                            }
                            ShadowHero(
                                title = stringResource(title),
                                description = description?.let { stringResource(it) }.orEmpty(),
                                modifier = Modifier.padding(start = 4.dp, bottom = 6.dp),
                            ) { XMark() }
                            Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
                                Environment(snapshot, onOpenX) {
                                    ShadowSwitchRow(
                                        title = stringResource(R.string.timing),
                                        checked = snapshot?.settings?.options?.contains(Option.TIMING) == true,
                                        enabled = snapshot?.settings != null && !saving,
                                        onCheckedChange = { enabled ->
                                            snapshot?.settings?.let { onSettings(it.toggle(Option.TIMING, enabled)) }
                                        },
                                        subtitle = stringResource(
                                            if (snapshot?.settings == null) R.string.timing_unavailable else R.string.timing_help,
                                        ),
                                        leading = { GlyphIcon(Glyph.TIMER) },
                                    )
                                }
                                ShadowSection(stringResource(R.string.appearance)) {
                                    ShadowSegments(
                                        labels = listOf(R.string.system, R.string.light, R.string.dark).map { stringResource(it) },
                                        selectedIndex = appearance,
                                        onSelected = onAppearance,
                                    )
                                    ShadowDivider()
                                    ShadowRow(
                                        title = stringResource(R.string.language),
                                        onClick = { chooseLanguage = true },
                                    ) {
                                        Value(language.autonym ?: stringResource(R.string.follow_system))
                                        GlyphIcon(Glyph.NEXT, muted = true, size = 16.dp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun XMark(fraction: Float = .44f) {
    ShadowGlass(
        front = GlassStroke(Offset(.31f, .23f), Offset(.69f, .77f), .097f),
        back = GlassStroke(Offset(.23f, .77f), Offset(.77f, .23f), .084f),
        modifier = Modifier.fillMaxWidth(fraction).aspectRatio(1f),
    )
}

@Composable
private fun Environment(
    snapshot: ModuleSnapshot?,
    onOpenX: () -> Unit,
    diagnostics: @Composable () -> Unit,
) {
    val checking = stringResource(R.string.checking)
    val unknown = stringResource(R.string.unknown)
    ShadowSection(stringResource(R.string.environment)) {
        ShadowRow(
            title = stringResource(R.string.client),
            leading = { GlyphIcon(Glyph.PHONE) },
            onClick = if (snapshot?.targetVersion != null) onOpenX else null,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Value(if (snapshot == null) checking else snapshot.targetVersion ?: stringResource(R.string.missing))
                if (snapshot?.targetVersion != null) GlyphIcon(Glyph.ARROW, muted = true)
            }
        }
        ShadowDivider()
        ShadowRow(stringResource(R.string.framework), leading = { GlyphIcon(Glyph.LAYERS) }) {
            Value(when (snapshot?.status) {
                null -> checking
                ModuleStatus.DISCONNECTED -> stringResource(R.string.disconnected)
                else -> snapshot.framework ?: unknown
            })
        }
        ShadowDivider()
        ShadowRow(stringResource(R.string.scope), leading = { GlyphIcon(Glyph.SCOPE) }) {
            Value(when (snapshot?.inScope) {
                null -> if (snapshot == null) checking else unknown
                true -> stringResource(R.string.scoped)
                false -> stringResource(R.string.unscoped)
            })
        }
        ShadowDivider()
        diagnostics()
    }
}

@Composable
private fun Value(text: String) {
    ShadowText(text, Modifier.widthIn(max = 164.dp), style = Shadow.type.label, color = Shadow.colors.muted)
}

@Composable
private fun About(modifier: Modifier, clearance: Dp, onRepository: (String) -> Unit) {
    var support by rememberSaveable { mutableStateOf(false) }
    if (support) SupportSheet { support = false }
    Column(
        modifier.padding(horizontal = ShadowDimensions.pageInset).padding(top = 6.dp, bottom = clearance),
    ) {
        ShadowPageHeader(stringResource(R.string.about))
        ShadowHero("XGO", "v${BuildConfig.VERSION_NAME}", Modifier.padding(start = 4.dp, bottom = 4.dp)) { XMark(.35f) }
        ShadowSurface(Modifier.padding(bottom = 18.dp)) {
            ShadowRow(
                stringResource(R.string.support_xgo),
                subtitle = stringResource(R.string.wechat_alipay),
                onClick = { support = true },
                leading = { GlyphIcon(Glyph.HEART) },
            ) { GlyphIcon(Glyph.NEXT, muted = true, size = 16.dp) }
        }
        var openStep by rememberSaveable { mutableIntStateOf(0) }
        ShadowSection(stringResource(R.string.setup)) {
            val steps = listOf(
                R.string.step1 to R.string.step1_description,
                R.string.step2 to R.string.step2_description,
                R.string.step3 to R.string.step3_description,
            )
            steps.forEachIndexed { i, (title, body) ->
                if (i > 0) ShadowDivider()
                ShadowDisclosure(
                    title = stringResource(title),
                    expanded = openStep == i,
                    onExpandedChange = { openStep = if (it) i else -1 },
                ) {
                    ShadowText(
                        stringResource(body), Modifier.padding(horizontal = 18.dp).padding(bottom = 16.dp),
                        style = Shadow.type.label, color = Shadow.colors.muted,
                    )
                }
            }
        }
        ShadowSection(stringResource(R.string.source), Modifier.padding(top = 24.dp)) {
            ShadowRow("XGO", onClick = { onRepository("XGO") }) { GlyphIcon(Glyph.ARROW, muted = true) }
            ShadowDivider()
            ShadowRow("shadow-ui", onClick = { onRepository("shadow-ui") }) { GlyphIcon(Glyph.ARROW, muted = true) }
        }
    }
}
