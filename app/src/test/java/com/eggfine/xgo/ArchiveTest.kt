package com.eggfine.xgo

import com.eggfine.xgo.feed.Action
import org.junit.Assert.*
import org.junit.Test

class ArchiveTest {
    private val model = ModuleSettings(
        feed = FeedStyle.READER, options = setOf(Option.HIDE_GROK, Option.SHOW_ME, Option.TIMING),
        search = SearchDestination.HISTORY, diagnostics = true,
        filters = FeedFilters(
            FeedRule().use(Preset.ORIGINALS).edit(Words.TEXT, "neverexport\n航空").edit(Words.AUTHORS, "@private_account"),
            FeedRule(paused = true, keep = Keep.PHOTOS).edit(Words.DOMAINS, "private.example")
                .edit(Words.EXEMPT, "private_friend"),
        ),
        controls = ReaderControls(hideCounts = true, reading = Reading(TextScale.EXTRA, LineSpace.LOOSE, true))
            .move(Action.LIKE, 1).show(Action.LIKE, false),
        drawer = DrawerPreferences(setOf(DrawerItem.PREMIUM, DrawerItem.GROK_BOT), setOf(DrawerItem.LISTS)),
        bar = BarStyle.restore("DM,HOME", "DOT"), downloads = DownloadOptions(true, true, true, true),
    )
    private val file = SavedProfile(10, "Personal 旅行", model)
    private val portable = model.copy(options = model.options - Option.TIMING, diagnostics = false)
    private fun pack(lists: Boolean) = ProfileArchive.encode(listOf(file), lists)
    private fun read(bytes: ByteArray) = ProfileArchive.read(bytes.inputStream())

    @Test fun fullRoundTripExcludesDeviceStateAndUntrustedIds() {
        val bytes = pack(true)
        assertFalse(bytes.decodeToString().contains("TIMING"))
        val result = read(bytes).single()
        assertEquals(SavedProfile(0, file.name, portable), result)
        assertEquals(portable, result.resolve(ModuleSettings()))
        assertArrayEquals(bytes, ProfileArchive.encode(listOf(result), true))
    }

    @Test fun sanitizedRoundTripOmitsAllPrivateWordsAndKeepsTheRecipientsLists() {
        val bytes = pack(false)
        for (s in listOf("航空", "neverexport", "private_account", "private.example", "private_friend")) {
            assertFalse(bytes.decodeToString().contains(s))
        }
        val sanitized = read(bytes).single()
        assertFalse(sanitized.includesLists)
        assertEquals(portable.withoutLists(), sanitized.settings)
        val recipient = ModuleSettings(filters = FeedFilters(FeedRule().edit(Words.EXEMPT, "Local"),
            FeedRule().edit(Words.TEXT, "local keyword")))
        val applied = sanitized.resolve(recipient)
        for (lane in Lane.entries) {
            assertEquals(recipient.filters[lane].words, applied.filters[lane].words)
            assertEquals(model.filters[lane].hidden, applied.filters[lane].hidden)
            assertEquals(model.filters[lane].keep, applied.filters[lane].keep)
        }
        assertArrayEquals(bytes, ProfileArchive.encode(listOf(sanitized), true))
    }

    @Test fun planningAvoidsOverwritesIncludingDuplicatesInTheSameImport() {
        val source = listOf(file.copy(name = "a".repeat(32)), file.copy(name = "a".repeat(32)),
            file.copy(name = "personal 旅行"))
        val planned = planImport(listOf(file), source)
        assertEquals(listOf(0, 1, 2), planned.map { it.id })
        assertEquals("a".repeat(28) + " (2)", planned[1].name)
        assertEquals("personal 旅行 (2)", planned[2].name)
        assertThrows(IllegalArgumentException::class.java) {
            planImport(listOf(file), List(ProfileStore.LIMIT) { file })
        }
    }

    @Test fun rejectCorruptTruncatedOversizeAndOutOfSchemaFiles() {
        val json = pack(false).decodeToString()
        val invalid = listOf(
            json.dropLast(1), json + " true", json.replace("xgo.profiles", "other.app"),
            json.replace("\"version\": 1", "\"version\": 7"),
            json.replace("\"version\": 1", "\"version\": 1, \"version\": 1"),
            json.replace("READER", "UNKNOWN"), json.replace("HIDE_GROK", "TIMING"),
            json.replace("HIDE_GROK", "INVALID"), json.replace("Personal 旅行", " "),
            json.replace("\"lists\": \"false\"", "\"lists\": true"),
            json.replace("\"lists\": \"false\"", "\"lists\": \"true\""),
            json.replace("\"name\":", "\"extra\": \"x\", \"name\":"),
            json.replace("\"name\":", "\"name\": \"other\", \"name\":"),
        )
        for (bad in invalid) {
            assertNotEquals(json, bad)
            assertTrue(runCatching { read(bad.encodeToByteArray()) }.isFailure)
        }
        assertThrows(IllegalArgumentException::class.java) { read(ByteArray(ProfileArchive.MAX_BYTES + 1)) }
        assertThrows(IllegalArgumentException::class.java) { ProfileArchive.encode(emptyList(), true) }
        assertThrows(IllegalArgumentException::class.java) { ProfileArchive.encode(List(13) { file }, true) }
    }

    @Test fun fullLibraryFitsTheFileLimitWithMultibyteLists() {
        val keywords = (1..64).joinToString("\n") { it.toString().padEnd(100, '文') }
        val rule = Words.entries.fold(FeedRule()) { r, w -> r.edit(w, keywords) }
        val files = List(ProfileStore.LIMIT) { file.copy(name = "slot $it", settings = model.copy(filters = FeedFilters(rule, rule))) }
        val bytes = ProfileArchive.encode(files, true)
        assertEquals(files.size, read(bytes).size)
        assertTrue(bytes.size < ProfileArchive.MAX_BYTES)
    }

    @Test fun appearanceAndActionsCanBeAppliedOrResetIndependently() {
        val old = ReaderControls.decode("LIKE,REPLY,BOOKMARK,SHARE,REPOST,-REPOST")
        assertEquals(ReaderControls(), old)
        assertEquals(model.controls, ReaderControls.decode(model.controls.encode()))
        val start = ModuleSettings()
        val text = start.loadParts(model, listOf(ProfilePart.READING))
        assertEquals(old.copy(reading = model.controls.reading), text.controls)
        assertEquals(start, text.resetPage(Section.READING))
        assertEquals(text, text.resetPage(Section.ACTIONS))
        assertEquals(model.controls.copy(reading = Reading()), model.resetPage(Section.READING).controls)
        val diff = ProfileDiff(start, text, "en", "On", "Off").describe(ProfilePart.READING)
        assertTrue(diff.contains(Label.LEFT_HAND.en) && diff.contains(Label.EXTRA_SIZE.en))
    }

    @Test fun shortcutListContainsOnlyActionableSwitchesAndRespectsDependencies() {
        val config = ModuleSettings(options = setOf(Option.TOP_SEARCH))
        val rows = config.catalog()
        val keys = listOf("order", "photos", "left_hand", "photos", "badges", "tab_order", "trial",
            "FOR_YOU_TEXT", "FOR_YOU_format", "profiles", "invalid", "text_size")
        val items = quickRows(rows, keys)
        assertEquals(listOf("photos", "left_hand"), items.map { it.id })
        fun blocked(id: String) = config.blockFor(rows.single { it.id == id })
        assertEquals(SwitchBlock.NO_PHOTOS, blocked("batch"))
        assertEquals(SwitchBlock.NO_FILTER, blocked("FOR_YOU_pause"))
        assertEquals(SwitchBlock.SEARCH_MOVED, blocked(Option.HIDE_SEARCH.key))
        assertNull(items.first().update(true).blockFor(rows.single { it.id == "batch" }))
        assertTrue(items.last().update(true).controls.reading.left)
        assertTrue(rows.filter { it.canQuickToggle }.all { it.update(!it.checked) != config })
    }
}
