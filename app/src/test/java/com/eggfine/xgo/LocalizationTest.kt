package com.eggfine.xgo

import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.*
import org.junit.Test
import org.w3c.dom.Element

class LocalizationTest {
    private val res = File("src/main/res")
    private val tags = listOf("en", "zh-Hans", "ja", "ko", "de", "fr", "ar")

    private fun elements(file: File, name: String): List<Element> {
        val nodes = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file).getElementsByTagName(name)
        return List(nodes.length) { nodes.item(it) as Element }
    }

    @Test fun languagePickerAndSystemListAgree() {
        val declared = elements(res.resolve("xml/locales_config.xml"), "locale").map { it.getAttribute("android:name") }
        assertEquals(tags, declared)
        assertEquals(tags.toSet(), AppLanguage.entries.mapNotNull { it.tag }.toSet())
        assertNull(AppLanguage.SYSTEM.tag)
        assertTrue(AppLanguage.entries.filterNot { it == AppLanguage.SYSTEM }.all { !it.autonym.isNullOrBlank() })
    }

    @Test fun eachTranslationHasTheFullKeySetAndFormattingArguments() {
        val arguments = Regex("""%[0-9]+[$][ds]""")
        fun index(directory: String, file: String): Map<String, List<String>> {
            val strings = elements(res.resolve("$directory/$file.xml"), "string")
            val keys = strings.associate { node ->
                val name = node.getAttribute("name")
                val copy = node.textContent
                assertTrue("$directory/$name is empty", copy.isNotBlank())
                assertFalse("$directory/$name contains unsupported punctuation", 0xb7.toChar() in copy)
                name to arguments.findAll(copy).map { it.value }.sorted().toList()
            }
            assertEquals(strings.size, keys.size)
            return keys
        }
        for (file in listOf("strings", "support")) {
            val base = index("values", file)
            for (lang in tags.drop(1)) {
                val folder = "values-" + lang.substringBefore('-')
                assertEquals("$folder/$file", base, index(folder, file))
            }
        }
    }

    @Test fun featureSearchAcceptsAllDisplayedNames() {
        val settings = ModuleSettings().catalog()
        for (language in tags.map { it.substringBefore('-') }) {
            assertTrue(Label.entries.all { it.text(language).isNotBlank() })
            for (row in settings) {
                val title = row.label(language)
                assertTrue("$language $title", row.matches(title))
            }
        }
        assertEquals("Search history", Label.RECENT.text("es"))
        assertEquals("سجل البحث", Label.RECENT.text("ar"))
    }
}
