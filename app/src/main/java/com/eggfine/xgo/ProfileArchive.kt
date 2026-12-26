package com.eggfine.xgo

import com.google.gson.Strictness
import com.google.gson.stream.JsonReader
import com.google.gson.stream.JsonToken
import com.google.gson.stream.JsonWriter
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.io.StringReader
import java.io.StringWriter

/** A portable allowlist, independent of preference paths, class names and R8. */
internal object ProfileArchive {
    const val MAX_BYTES = 4 * 1024 * 1024
    private const val VERSION = 1
    private const val TYPE = "xgo.profiles"

    private fun Collection<Enum<*>>.ids() = map { it.name }.sorted().joinToString(",")

    private fun fields(profile: SavedProfile, includeLists: Boolean): Map<String, String> = buildMap {
        val lists = includeLists && profile.includesLists
        val config = ModuleSettings().loadParts(profile.settings)
        put("name", profile.name)
        put("lists", lists.toString())
        put("feed", config.feed.name)
        put("options", config.options.ids())
        put("search", config.search.name)
        put("tabs", config.bar.order.joinToString(","))
        put("badges", config.bar.badges.name)
        put("sidebar", config.drawer.hidden.ids())
        put("shortcuts", config.drawer.pinned.ids())
        val controls = config.controls
        put("reader", controls.copy(hidden = ReaderControls.defaults.filterTo(linkedSetOf()) { it in controls.hidden }).encode())
        put("downloads", config.downloads.encode())
        for (lane in Lane.entries) {
            val rule = config.filters[lane]
            val prefix = lane.name + "."
            put(prefix + "pause", rule.paused.toString())
            put(prefix + "hide", rule.hidden.ids())
            put(prefix + "keep", rule.keep.name)
            if (lists) for (type in Words.entries) {
                put(prefix + type.name, rule.words[type].orEmpty().joinToString("\n"))
            }
        }
    }

    private fun parse(id: Int, data: Map<String, String>): SavedProfile {
        val name = data.getValue("name")
        require(validProfileName(name) && name.trim() == name)
        val lists = data.getValue("lists").toBooleanStrict()
        fun rule(lane: Lane): FeedRule {
            val key = lane.name + "."
            val skip = data.getValue(key + "hide").split(',').filter(String::isNotEmpty).map(Hide::valueOf).toSet()
            var result = FeedRule(data.getValue(key + "pause").toBooleanStrict(), skip, Keep.valueOf(data.getValue(key + "keep")))
            if (lists) for (type in Words.entries) result = result.edit(type, data.getValue(key + type.name))
            return result
        }
        val flags = data.getValue("options").split(',').filter(String::isNotEmpty).map(Option::valueOf).toSet()
        val config = ModuleSettings(
            options = flags, feed = FeedStyle.valueOf(data.getValue("feed")),
            search = SearchDestination.valueOf(data.getValue("search")),
            bar = BarStyle.restore(data.getValue("tabs"), data.getValue("badges")),
            drawer = DrawerPreferences(DrawerItem.decode(data.getValue("sidebar")), DrawerItem.decode(data.getValue("shortcuts"))),
            controls = ReaderControls.decode(data.getValue("reader")),
            downloads = DownloadOptions.decode(data.getValue("downloads")),
            filters = FeedFilters(rule(Lane.FOR_YOU), rule(Lane.FOLLOWING)),
        )
        val profile = SavedProfile(id, name, config, lists)
        // Reject unknown fields, gated flags, ignored enum tokens and silently truncated lists.
        require(fields(profile, lists) == data)
        return profile
    }

    fun encode(selected: List<SavedProfile>, includeLists: Boolean): ByteArray {
        require(selected.size in 1..ProfileStore.LIMIT)
        val output = StringWriter()
        JsonWriter(output).use { writer ->
            writer.setIndent("  ")
            writer.beginObject().name("format").value(TYPE).name("version").value(VERSION.toLong())
            writer.name("profiles").beginArray()
            selected.forEachIndexed { index, profile ->
                val values = fields(profile, includeLists)
                parse(index, values)
                writer.beginObject()
                values.forEach { (key, value) -> writer.name(key).value(value) }
                writer.endObject()
            }
            writer.endArray().endObject()
        }
        return output.toString().encodeToByteArray(throwOnInvalidSequence = true).also { require(it.size <= MAX_BYTES) }
    }

    fun read(input: InputStream): List<SavedProfile> {
        val bytes = ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        while (true) {
            val n = input.read(buffer)
            if (n < 0) break
            require(n > 0 && bytes.size() + n <= MAX_BYTES)
            bytes.write(buffer, 0, n)
        }
        val json = bytes.toByteArray().decodeToString(throwOnInvalidSequence = true)
        val result = mutableListOf<SavedProfile>()
        JsonReader(StringReader(json)).use { reader ->
            reader.strictness = Strictness.STRICT
            reader.beginObject()
            val keys = mutableSetOf<String>()
            while (reader.hasNext()) {
                val key = reader.nextName()
                require(keys.add(key))
                when (key) {
                    "format" -> require(reader.peek() == JsonToken.STRING && reader.nextString() == TYPE)
                    "version" -> require(reader.peek() == JsonToken.NUMBER && reader.nextString() == VERSION.toString())
                    "profiles" -> {
                        reader.beginArray()
                        while (reader.hasNext()) {
                            require(result.size < ProfileStore.LIMIT)
                            val raw = mutableMapOf<String, String>()
                            reader.beginObject()
                            while (reader.hasNext()) {
                                val field = reader.nextName()
                                require(field.length <= 48 && field !in raw && raw.size < 32 && reader.peek() == JsonToken.STRING)
                                val value = reader.nextString()
                                require(value.length <= 6464 && value.none { it.isISOControl() && it != '\n' })
                                value.encodeToByteArray(throwOnInvalidSequence = true)
                                raw[field] = value
                            }
                            reader.endObject()
                            result.add(parse(result.size, raw))
                        }
                        reader.endArray()
                    }
                    else -> throw IllegalArgumentException()
                }
            }
            reader.endObject()
            require(keys.size == 3 && result.isNotEmpty() && reader.peek() == JsonToken.END_DOCUMENT)
        }
        return result
    }
}
