package com.eggfine.xgo

import android.content.SharedPreferences
import com.eggfine.xgo.feed.Action
import java.util.Locale

internal enum class Lane(val title: Label) {
    FOR_YOU(Label.FOR_YOU), FOLLOWING(Label.FOLLOWING);

    companion object {
        fun from(id: String?) = entries.firstOrNull { it.name == id }
    }
}

internal enum class Hide(val title: Label) {
    PROMOTED(Label.HIDE_PROMOTION), REPOST(Label.HIDE_REPOST), QUOTE(Label.HIDE_QUOTE),
    REPLY(Label.HIDE_REPLY), LINKS(Label.HIDE_LINKS),
}

internal enum class Keep(val title: Label) {
    ALL(Label.UNRESTRICTED), MEDIA(Label.ONLY_MEDIA), PHOTOS(Label.ONLY_PHOTOS),
    VIDEO(Label.ONLY_VIDEO), TEXT(Label.ONLY_TEXT),
}

internal enum class Words(val title: Label) {
    TEXT(Label.KEYWORDS), AUTHORS(Label.MUTED_USERS), DOMAINS(Label.DOMAINS), EXEMPT(Label.EXEMPT);

    fun parse(input: String): List<String> = input.lineSequence()
        .map { it.trim().take(100).lowercase(Locale.ROOT) }
        .map { when (this) {
            AUTHORS, EXEMPT -> it.removePrefix("@")
            DOMAINS -> it.substringAfter("://").substringBefore('/').substringBefore(':').trim('.')
            TEXT -> it
        } }
        .filter(String::isNotBlank).distinct().take(64).toList()
}

internal enum class Preset(val title: Label, val hidden: Set<Hide>, val keep: Keep = Keep.ALL) {
    CLEAN(Label.CLEAN_PRESET, setOf(Hide.PROMOTED)),
    ORIGINALS(Label.ORIGINAL_PRESET, setOf(Hide.PROMOTED, Hide.REPOST, Hide.QUOTE, Hide.REPLY)),
    VISUAL(Label.MEDIA_PRESET, setOf(Hide.PROMOTED), Keep.MEDIA),
}

internal enum class FilterHit { AD, TYPE, TEXT, AUTHOR, DOMAIN }

/** The UI preview and the runtime share the exact same rule priority. */
internal enum class Decision(val reason: Label, val hit: FilterHit? = null) {
    OFF(Label.INACTIVE), PAUSED(Label.PAUSED), CLEAR(Label.NO_MATCH), EXEMPT(Label.EXEMPT),
    AD(Label.HIDE_PROMOTION, FilterHit.AD), AUTHOR(Label.MUTED_USERS, FilterHit.AUTHOR),
    REPOST(Label.HIDE_REPOST, FilterHit.TYPE), QUOTE(Label.HIDE_QUOTE, FilterHit.TYPE),
    REPLY(Label.HIDE_REPLY, FilterHit.TYPE), LINK(Label.HIDE_LINKS, FilterHit.TYPE),
    FORMAT(Label.KEEP_FORMAT, FilterHit.TYPE), KEYWORD(Label.KEYWORDS, FilterHit.TEXT),
    DOMAIN(Label.DOMAINS, FilterHit.DOMAIN),
}

internal data class PostFacts(
    val promoted: Boolean = false,
    val repost: Boolean = false,
    val quote: Boolean = false,
    val reply: Boolean = false,
    val photo: Boolean = false,
    val video: Boolean = false,
    val other: Boolean = false,
    val text: String = "",
    val handle: String = "",
    val hosts: List<String> = emptyList(),
)

internal data class FeedRule(
    val paused: Boolean = false,
    val hidden: Set<Hide> = emptySet(),
    val keep: Keep = Keep.ALL,
    val words: Map<Words, List<String>> = emptyMap(),
) {
    val needsContent = hidden.any { it != Hide.PROMOTED } || keep != Keep.ALL ||
        words.any { it.key != Words.EXEMPT && it.value.isNotEmpty() }
    val configured get() = Hide.PROMOTED in hidden || needsContent
    val active get() = !paused && configured

    fun set(key: Hide, enable: Boolean) = copy(hidden = if (enable) hidden + key else hidden - key)

    fun edit(key: Words, input: String): FeedRule {
        val items = key.parse(input)
        return copy(words = if (items.isEmpty()) words - key else words + (key to items))
    }

    // Presets only change structural filters. Keep the user's own word lists.
    fun use(preset: Preset) = copy(paused = false, hidden = preset.hidden, keep = preset.keep)

    fun match(post: PostFacts) = decide(post).hit

    fun decide(post: PostFacts): Decision {
        if (paused) return Decision.PAUSED
        if (!configured) return Decision.OFF
        if (post.promoted && Hide.PROMOTED in hidden) return Decision.AD
        val author = post.handle.removePrefix("@").lowercase(Locale.ROOT)
        if (author.isNotEmpty() && author in words[Words.EXEMPT].orEmpty()) return Decision.EXEMPT
        if (author.isNotEmpty() && author in words[Words.AUTHORS].orEmpty()) return Decision.AUTHOR
        if (post.repost && Hide.REPOST in hidden) return Decision.REPOST
        if (post.quote && Hide.QUOTE in hidden) return Decision.QUOTE
        if (post.reply && Hide.REPLY in hidden) return Decision.REPLY
        if (post.hosts.isNotEmpty() && Hide.LINKS in hidden) return Decision.LINK
        val accepted = when (keep) {
            Keep.ALL -> true
            Keep.MEDIA -> post.photo || post.video
            Keep.PHOTOS -> post.photo
            Keep.VIDEO -> post.video
            Keep.TEXT -> !post.video && !post.photo && !post.other && post.text.isNotBlank()
        }
        if (!accepted) return Decision.FORMAT
        if (words[Words.TEXT].orEmpty().any { post.text.contains(it, ignoreCase = true) }) return Decision.KEYWORD
        if (words[Words.DOMAINS].orEmpty().any { domain ->
                post.hosts.any { it.equals(domain, true) || it.endsWith(".$domain", true) }
            }) return Decision.DOMAIN
        return Decision.CLEAR
    }
}

internal data class FeedFilters(val forYou: FeedRule = FeedRule(), val following: FeedRule = FeedRule()) {
    val active get() = forYou.active || following.active
    val ads get() = Lane.entries.any { get(it).active && Hide.PROMOTED in get(it).hidden }
    val content get() = Lane.entries.any { get(it).active && get(it).needsContent }
    operator fun get(lane: Lane) = if (lane == Lane.FOR_YOU) forYou else following
    fun set(lane: Lane, rule: FeedRule) = if (lane == Lane.FOR_YOU) copy(forYou = rule) else copy(following = rule)

    fun write(writer: SharedPreferences.Editor) {
        for (lane in Lane.entries) {
            val key = "feed_filter_${lane.name}_"
            val rule = get(lane)
            writer.putBoolean(key + "pause", rule.paused)
            writer.putString(key + "skip", rule.hidden.joinToString(",") { it.name })
            writer.putString(key + "keep", rule.keep.name)
            for (type in Words.entries) writer.putString(key + type.name, rule.words[type].orEmpty().joinToString("\n"))
        }
    }

    companion object {
        fun read(prefs: SharedPreferences): FeedFilters {
            fun readRule(lane: Lane): FeedRule {
                val key = "feed_filter_${lane.name}_"
                val skip = prefs.getString(key + "skip", null).orEmpty().split(',')
                val keep = prefs.getString(key + "keep", null)
                val words = Words.entries.mapNotNull { type ->
                    val items = type.parse(prefs.getString(key + type.name, null).orEmpty())
                    if (items.isEmpty()) null else type to items
                }.toMap()
                return FeedRule(prefs.getBoolean(key + "pause", false), Hide.entries.filterTo(mutableSetOf()) { it.name in skip },
                    Keep.entries.firstOrNull { it.name == keep } ?: Keep.ALL, words)
            }
            return FeedFilters(readRule(Lane.FOR_YOU), readRule(Lane.FOLLOWING))
        }
    }
}

internal enum class TextScale(val title: Label, val factor: Float) {
    SMALL(Label.SMALL_SIZE, .9f), NORMAL(Label.STANDARD, 1f),
    LARGE(Label.LARGE_SIZE, 1.13f), EXTRA(Label.EXTRA_SIZE, 1.26f),
}

internal enum class LineSpace(val title: Label, val extra: Float) {
    TIGHT(Label.TIGHT, -.09f), NORMAL(Label.STANDARD, 0f), LOOSE(Label.LOOSE, .16f),
}

internal data class Reading(
    val scale: TextScale = TextScale.NORMAL,
    val spacing: LineSpace = LineSpace.NORMAL,
    val left: Boolean = false,
)

internal data class ReaderControls(
    val order: List<Action> = defaults,
    val hidden: Set<Action> = initiallyHidden,
    val hideCounts: Boolean = false,
    val hideReply: Boolean = false,
    val hideAvatar: Boolean = false,
    val reading: Reading = Reading(),
) {
    fun move(action: Action, by: Int): ReaderControls {
        val from = order.indexOf(action)
        if (from < 0 || from + by !in order.indices) return this
        return copy(order = order.toMutableList().apply { add(from + by, removeAt(from)) })
    }

    fun show(action: Action, enabled: Boolean) = copy(hidden = if (enabled) hidden - action else hidden + action)
    fun encode() = buildList {
        order.forEach { add(it.name) }
        hidden.forEach { add("-" + it.name) }
        if (hideCounts) add("counts")
        if (hideReply) add("reply")
        if (hideAvatar) add("avatar")
        if (reading.left) add("left")
        if (reading.scale != TextScale.NORMAL) add("size=" + reading.scale.name)
        if (reading.spacing != LineSpace.NORMAL) add("spacing=" + reading.spacing.name)
    }.joinToString(",")

    companion object {
        val defaults = listOf(Action.LIKE, Action.REPLY, Action.BOOKMARK, Action.SHARE, Action.REPOST)
        val initiallyHidden = setOf(Action.REPOST)
        fun decode(raw: String?): ReaderControls {
            if (raw.isNullOrBlank()) return ReaderControls()
            val parts = raw.split(',')
            val order = parts.mapNotNull { key -> defaults.firstOrNull { it.name == key } }.distinct()
            if (order.isEmpty()) return ReaderControls()
            return ReaderControls(order + (defaults - order.toSet()),
                defaults.filterTo(mutableSetOf()) { "-" + it.name in parts },
                "counts" in parts, "reply" in parts, "avatar" in parts,
                Reading(
                    TextScale.entries.firstOrNull { "size=" + it.name in parts } ?: TextScale.NORMAL,
                    LineSpace.entries.firstOrNull { "spacing=" + it.name in parts } ?: LineSpace.NORMAL,
                    "left" in parts,
                ))
        }
    }
}

internal data class DownloadOptions(
    val photos: Boolean = false,
    val videos: Boolean = false,
    val batch: Boolean = false,
    val original: Boolean = false,
) {
    val enabled get() = photos || videos
    fun encode() = listOfNotNull("photos".takeIf { photos }, "videos".takeIf { videos },
        "all".takeIf { batch }, "orig".takeIf { original }).joinToString(",")
    companion object {
        fun decode(value: String?): DownloadOptions {
            val items = value.orEmpty().split(',')
            return DownloadOptions("photos" in items, "videos" in items, "all" in items, "orig" in items)
        }
    }
}
