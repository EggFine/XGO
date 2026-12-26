package com.eggfine.xgo

import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.ScrollableDefaults
import androidx.compose.foundation.gestures.snapping.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.graphics.withClip
import androidx.core.graphics.withTranslation
import androidx.core.view.WindowCompat
import com.eggfine.shadow.ui.*
import com.eggfine.xgo.feed.*
import com.eggfine.xgo.navigation.NavigationBarView
import com.eggfine.xgo.navigation.Tab

@Composable
internal fun FeedIcon(style: FeedStyle) {
    val color = Shadow.colors.ink
    Canvas(Modifier.size(23.dp)) {
        val u = size.width / 24
        fun panel(x: Float, y: Float, w: Float, h: Float) {
            drawRoundRect(color, Offset(x*u, y*u), Size(w*u, h*u), CornerRadius(2.1f*u),
                style = Stroke(1.65f*u))
        }
        when (style) {
            FeedStyle.GRID -> for (x in listOf(2f, 13.5f)) {
                panel(x, 2f, 8.5f, 8.5f)
                panel(x, 13.5f, 8.5f, 8.5f)
            }
            FeedStyle.PAGES -> {
                panel(5f, 4.5f, 14f, 15f)
                for (y in listOf(1f, 23f)) drawLine(color, Offset(8f,y)*u, Offset(16f,y)*u, 1.4f*u, StrokeCap.Round)
            }
            else -> {
                panel(2f, 3f, 20f, 8f)
                panel(2f, 14.5f, 20f, 6.5f)
            }
        }
    }
}

@Composable
internal fun FeedPreview(style: FeedStyle, nav: Navigation, offline: Boolean, controls: ReaderControls) {
    val language = LocalConfiguration.current.locales[0].language
    val samples = remember(language) { previewPosts(language) }
    var expand by remember { mutableStateOf(false) }
    val dark = Shadow.colors.canvas.luminance() < .42f
    val full = Label.PREVIEW_FULL.text(language)
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Row(Modifier.fillMaxWidth().heightIn(min = 36.dp), verticalAlignment = Alignment.CenterVertically) {
            ShadowText(stringResource(R.string.feed_preview), Modifier.weight(1f).padding(start = 6.dp),
                style = Shadow.type.caption, color = Shadow.colors.muted)
            if (style != FeedStyle.ORIGINAL) ShadowChip(full, emphasized = true) { expand = true }
        }
        ShadowSurface {
            ShadowPage(style.ordinal, Modifier.fillMaxWidth().height(216.dp)) { page ->
                val mode = FeedStyle.entries[page]
                if (mode == FeedStyle.ORIGINAL) {
                    OriginalPreview()
                } else {
                    val narrow = mode != FeedStyle.READER
                    Box(Modifier.fillMaxSize().padding(9.dp)) {
                        Row(Modifier.fillMaxSize().clearAndSetSemantics {},
                            horizontalArrangement = Arrangement.spacedBy(7.dp, Alignment.CenterHorizontally)) {
                            repeat(if (narrow) 2 else 1) { i ->
                                val w = when (mode) {
                                    FeedStyle.GRID -> 177.dp
                                    FeedStyle.PAGES -> 360.dp
                                    else -> 382.dp
                                }
                                val slot = when (mode) {
                                    FeedStyle.GRID -> Modifier.width(118.dp)
                                    FeedStyle.PAGES -> Modifier.width(135.dp)
                                    else -> Modifier.weight(1f)
                                }
                                val modifier = slot.fillMaxHeight()
                                    .clip(RoundedCornerShape(11.dp))
                                    .layout { m, constraints ->
                                        val width = w.roundToPx()
                                        val scale = constraints.maxWidth.toFloat() / width
                                        val height = (constraints.maxHeight / scale.coerceAtLeast(.1f)).toInt()
                                        val item = m.measure(Constraints.fixed(width, height))
                                        layout(constraints.maxWidth, constraints.maxHeight) {
                                            item.placeWithLayer(0, 0) {
                                                transformOrigin = TransformOrigin(0f, 0f)
                                                scaleX = scale
                                                scaleY = scale
                                            }
                                        }
                                    }
                                SampleView(samples[if (mode == FeedStyle.GRID) i + 1 else i], mode, dark, modifier, controls = controls) {}
                            }
                        }
                        Box(Modifier.matchParentSize().clickable(onClickLabel = full) { expand = true })
                    }
                }
            }
        }
    }
    if (expand) {
        val preview = if (offline && !nav.needsNavigation) Navigation.from(setOf(
            Option.CENTER_POST, Option.TOP_SEARCH, Option.HIDE_GROK, Option.SHOW_ME,
        )) else nav
        FullPreview(style, language, dark, samples, preview, controls) { expand = false }
    }
}

@Composable
private fun OriginalPreview() {
    val ink = Shadow.colors.ink
    val colors = Shadow.colors
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(horizontal = 13.dp, vertical = 11.dp)) {
        items(5) { i ->
            Canvas(Modifier.fillMaxWidth().height(102.dp)) {
                val left = 25.dp.toPx()
                val width = size.width - left
                val avatar = 9.dp.toPx()
                drawCircle(colors.accent.copy(.55f), avatar, Offset(avatar, avatar))
                repeat(3) { line ->
                    drawRoundRect(ink.copy(if (line == 0) .48f else .20f),
                        Offset(left, (3 + line * 10).dp.toPx()),
                        Size(width * listOf(.39f, .91f, .63f)[line], 3.5.dp.toPx()), CornerRadius(5f))
                }
                val photo = PreviewPictures.scene(i)
                val c = drawContext.canvas.nativeCanvas
                c.withTranslation(left, 34.dp.toPx()) {
                    val height = 55.dp.roundToPx()
                    val scaled = (width * photo.intrinsicHeight / photo.intrinsicWidth).toInt()
                    val top = (height - scaled) / 2
                    c.withClip(0, 0, width.toInt(), height) {
                        photo.setBounds(0, top, width.toInt(), top + scaled)
                        photo.draw(c)
                    }
                }
            }
        }
    }
}

private class PreviewNavigation : FeedNavigation {
    override var visible by mutableStateOf(false)
        private set
    override fun toggle() { visible = !visible }
    override fun attach(button: NavigationHandle) = Unit
    override fun detach(button: NavigationHandle) = Unit
    override fun onFrame(button: NavigationHandle) = Unit
}

/** Only style the preview dialog. A dialog has a separate window from the settings activity. */
@Composable
private fun PreviewBarContrast(dark: Boolean) {
    val view = LocalView.current
    val window = (view.parent as? DialogWindowProvider)?.window ?: return
    DisposableEffect(window, dark) {
        val controller = WindowCompat.getInsetsController(window, view)
        val previousStatus = controller.isAppearanceLightStatusBars
        val previousNavigation = controller.isAppearanceLightNavigationBars
        controller.isAppearanceLightStatusBars = !dark
        controller.isAppearanceLightNavigationBars = !dark
        onDispose {
            controller.isAppearanceLightStatusBars = previousStatus
            controller.isAppearanceLightNavigationBars = previousNavigation
        }
    }
}

@Composable
private fun FullPreview(mode: FeedStyle, language: String, dark: Boolean, posts: List<Post>,
                        nav: Navigation, controls: ReaderControls, close: () -> Unit) {
    val pages = mode == FeedStyle.PAGES
    val grid = mode == FeedStyle.GRID
    val navigation = remember { PreviewNavigation() }
    val feed = remember(mode, posts) {
        when (mode) {
            FeedStyle.PAGES -> previewPages(posts) + posts
            FeedStyle.READER -> previewPages(posts).subList(1, 3) + posts
            else -> posts
        }
    }
    val tabs = remember(nav) {
        nav.slots(listOf("HOME", Navigation.SEARCH, "GROK", "NOTIFICATIONS", "DM"))
            .map { Tab(it, if (it == "DM") 2 else 0).styled(nav.bar.badges) }
    }
    var detail by remember { mutableStateOf<Post?>(null) }
    var photo by remember { mutableStateOf<Post?>(null) }
    val positions = remember { PhotoPositions() }
    val reactions = remember { mutableStateMapOf<Long, Post>() }
    Dialog(onDismissRequest = close,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        PreviewBarContrast(pages || dark)
        val bg = if (pages) Color.Black else Shadow.colors.canvas
        Column(Modifier.fillMaxSize().background(bg).windowInsetsPadding(WindowInsets.safeDrawing)) {
            if (!pages || navigation.visible) Row(Modifier.fillMaxWidth().height(48.dp).padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                GlyphButton(Glyph.BACK, R.string.back_to_features, close)
                ShadowText(mode.title.text(language), style = Shadow.type.body, color = if (pages) Color.White else Shadow.colors.ink)
                Spacer(Modifier.weight(1f))
                ShadowText(Label.PREVIEW_FULL.text(language), style = Shadow.type.caption,
                    color = if (pages) Color(0xffb8b8bd) else Shadow.colors.muted)
            }
            val state = rememberLazyListState()
            val fling = if (pages) {
                val provider = remember(state) {
                    val native = SnapLayoutInfoProvider(state, SnapPosition.Start)
                    object : SnapLayoutInfoProvider by native {
                        override fun calculateApproachOffset(velocity: Float, decayOffset: Float) = 0f
                    }
                }
                rememberSnapFlingBehavior(provider)
            } else ScrollableDefaults.flingBehavior()
            LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f),
                state = state,
                flingBehavior = fling,
                contentPadding = PaddingValues(if (pages) 0.dp else 9.dp),
                verticalArrangement = Arrangement.spacedBy(if (pages) 0.dp else 8.dp),
            ) {
                items(if (grid) feed.size / 2 else feed.size) { i ->
                    val size = if (pages) Modifier.fillParentMaxSize() else Modifier.fillMaxWidth()
                    Row(size, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        repeat(if (grid) 2 else 1) { col ->
                            val post = feed[if (grid) (2*i + col + 1) % feed.size else i]
                            SampleView(reactions[post.id] ?: post, mode, dark, Modifier.weight(1f).then(
                                if (pages) Modifier.fillMaxHeight() else Modifier
                            ), if (pages) navigation else null, positions, controls,
                                react = { reactions[it.id] = it }, enlarge = { photo = it }) { detail = it }
                        }
                    }
                }
            }
            if (pages && tabs.isNotEmpty()) {
                AndroidView(factory = ::NavigationBarView, modifier = Modifier.fillMaxWidth().height(56.dp)) {
                    it.bind(tabs, "HOME", dark = true, glass = false, onTap = null, immersive = true)
                }
            }
        }
    }
    photo?.let { post ->
        Dialog(onDismissRequest = { photo = null },
            properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
            PreviewBarContrast(dark = true)
            Box(Modifier.fillMaxSize().background(Color.Black).windowInsetsPadding(WindowInsets.safeDrawing)) {
                AndroidView(factory = { PostPhotos(it) }, modifier = Modifier.fillMaxSize()) {
                    it.bind(post, PreviewPictures, true, {}, positions)
                    it.onPhoto = { photo = null }
                }
                ShadowTheme(dark = true) {
                    Box(Modifier.align(Alignment.TopStart).padding(12.dp)) {
                        GlyphButton(Glyph.BACK, R.string.back_to_features) { photo = null }
                    }
                }
            }
        }
    }
    detail?.let { post ->
        Dialog(onDismissRequest = { detail = null }) {
            ShadowTheme(dark = pages || dark) {
                ShadowSurface {
                    Column(Modifier.padding(18.dp).verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        ShadowText(post.author, style = Shadow.type.body, color = Shadow.colors.muted)
                        ShadowText(post.text, style = Shadow.type.body)
                        ShadowChip(Label.CLOSE_PREVIEW.text(language)) { detail = null }
                    }
                }
            }
        }
    }
}

@Composable
private fun SampleView(post: Post, mode: FeedStyle, dark: Boolean, modifier: Modifier,
                       navigation: FeedNavigation? = null, positions: PhotoPositions? = null,
                       controls: ReaderControls = ReaderControls(),
                       react: (Post) -> Unit = {}, enlarge: (Post) -> Unit = {}, open: (Post) -> Unit) {
    val sample = post
    Box(modifier, propagateMinConstraints = false) {
        if (post.videoAspect != null) AndroidView(factory = { PreviewClip(it) }, modifier = Modifier.matchParentSize())
        if (post.details.attachment == Attachment.CARD) SampleCard { open(post) }
        AndroidView(
            factory = { PostView(it) },
            modifier = if (mode == FeedStyle.PAGES) Modifier.fillMaxSize() else Modifier.fillMaxWidth(),
            update = { view ->
                view.bind(sample, mode, dark, 0, PreviewPictures, PostEvents { action, index, _ ->
                    val counter = sample.counters[action]
                    if (action in listOf(Action.LIKE, Action.BOOKMARK, Action.REPOST) && counter != null) {
                        val changed = counter.copy(active = !counter.active,
                            value = counter.value?.plus(if (counter.active) -1 else 1))
                        react(sample.copy(counters = sample.counters + (action to changed)))
                    } else if (action == Action.PHOTO) {
                        enlarge(sample)
                    } else if (action == Action.QUOTE) {
                        sample.details.quotes.getOrNull(index)?.let { ref ->
                            open(sample.copy(id = ref.id, author = ref.author, text = ref.text))
                        }
                    } else open(sample)
                }, hasNavigation = navigation != null, positions = positions, options = controls)
            },
        )
        if (navigation != null) {
            AndroidView(factory = { NavigationHandle(it) }, modifier = Modifier.size(50.dp)) {
                it.bind(navigation)
                it.update(navigation.visible)
            }
        }
    }
}

@Composable
private fun SampleCard(open: () -> Unit) {
    val language = LocalConfiguration.current.locales[0].language
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val panelHeight = maxHeight - minOf(maxHeight * .52f, 268.dp)
        Column(
            Modifier.fillMaxWidth().height(panelHeight).padding(horizontal = 18.dp, vertical = 14.dp)
                .clip(RoundedCornerShape(16.dp)).background(Color(0xff1c1d20)).clickable(onClick = open),
        ) {
            AndroidView(factory = { context ->
                android.widget.ImageView(context).apply {
                    scaleType = android.widget.ImageView.ScaleType.CENTER_CROP
                    setImageDrawable(PreviewPictures.scene(3))
                }
            }, modifier = Modifier.weight(1f).fillMaxWidth().clipToBounds())
            Row(Modifier.fillMaxWidth().height(49.dp).padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically) {
                ShadowText(Label.LEARN_MORE.text(language), color = Color.White,
                    style = Shadow.type.body, modifier = Modifier.weight(1f))
                ShadowText("›", color = Color.White, style = Shadow.type.body)
            }
        }
    }
}
