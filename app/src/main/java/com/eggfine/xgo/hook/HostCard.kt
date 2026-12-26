package com.eggfine.xgo.hook

import com.eggfine.xgo.feed.Attachment

/** Render X's actual card content and CTA in the upper part of the page. */
internal class HostCard(private val host: HostCompose) {
    private val state = host.type("com.x.urt.items.post.z6")
    private val card = state.getField("C")
    private val preview = state.getField("I0")
    private val events = state.getField("d0")
    private val supplement = state.getField("S0")
    private val composer = host.type("androidx.compose.runtime.Composer")
    private val modifier = host.type("androidx.compose.ui.Modifier")
    private val empty = checkNotNull(host.type("androidx.compose.ui.r").getField("a").get(null))
    private val render by lazy {
        host.type("com.x.ui.common.post.c").getMethod(
            "d", card.type, preview.type, events.type, modifier, modifier,
            java.lang.Boolean.TYPE, composer, Integer.TYPE, Integer.TYPE,
        ).also { check(it.returnType == Void.TYPE) }
    }
    private val renderSupplement by lazy { supplement.type.getMethod("a", composer, Integer.TYPE) }

    fun prepare(value: Any, kind: Attachment, video: HostVideo?): (Any) -> Unit = when (kind) {
        Attachment.CARD -> {
            val data = checkNotNull(card.get(value))
            val action = preview.get(value)
            val sink = checkNotNull(events.get(value))
            val call = render
            // Same optional arguments as the timeline attachment renderer.
            { parent -> call.call(null, data, action, sink, empty, empty, false, parent, 0, 0x28) }
        }
        Attachment.SUPPLEMENT -> {
            val data = checkNotNull(supplement.get(value))
            val call = renderSupplement
            { parent -> call.call(data, parent, 0) }
        }
        Attachment.MEDIA -> checkNotNull(video).prepareAlbum(value)
    }
}
