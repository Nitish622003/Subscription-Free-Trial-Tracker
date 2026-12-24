package com.app.myapplication

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/**
 * The app ships four maintained locales. Every UI rework step must update all of them
 * together and keep format arguments intact.
 */
class LocalizationParityTest {

    private data class LocaleStrings(
        val strings: Map<String, String>,
        val plurals: Map<String, Map<String, String>>
    )

    private val locales = listOf("values", "values-es", "values-hi", "values-pt-rBR")
    private val formatSpecifier = Regex("%(?:\\d+\\$)?[A-Za-z]")

    private fun repositoryRoot(): File {
        var dir: File? = File(System.getProperty("user.dir") ?: ".").absoluteFile
        while (dir != null) {
            if (File(dir, "app/src/main/res/values/strings.xml").isFile) return dir
            dir = dir.parentFile
        }
        error("Could not locate repository root from ${System.getProperty("user.dir")}")
    }

    private fun parse(localeDir: String): LocaleStrings {
        val file = File(repositoryRoot(), "app/src/main/res/$localeDir/strings.xml")
        assertTrue("Missing $file", file.isFile)
        val document = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file)
        val strings = LinkedHashMap<String, String>()
        val plurals = LinkedHashMap<String, Map<String, String>>()

        val stringNodes = document.getElementsByTagName("string")
        for (index in 0 until stringNodes.length) {
            val element = stringNodes.item(index) as Element
            val name = element.getAttribute("name")
            assertTrue("Duplicate string $name in $localeDir", strings.put(name, element.textContent) == null)
        }

        val pluralNodes = document.getElementsByTagName("plurals")
        for (index in 0 until pluralNodes.length) {
            val plural = pluralNodes.item(index) as Element
            val name = plural.getAttribute("name")
            val items = LinkedHashMap<String, String>()
            val children = plural.childNodes
            for (childIndex in 0 until children.length) {
                val child = children.item(childIndex)
                if (child is Element && child.tagName == "item") {
                    val quantity = child.getAttribute("quantity")
                    assertTrue(
                        "Duplicate quantity $quantity in $localeDir/$name",
                        items.put(quantity, child.textContent) == null
                    )
                }
            }
            assertTrue("Plural $name has no items in $localeDir", items.isNotEmpty())
            assertTrue("Duplicate plural $name in $localeDir", plurals.put(name, items) == null)
        }

        assertTrue("$localeDir has no strings", strings.isNotEmpty())
        assertTrue("$localeDir has no plurals", plurals.isNotEmpty())
        return LocaleStrings(strings, plurals)
    }

    private fun arguments(text: String): Set<String> =
        formatSpecifier.findAll(text).map { it.value }.toSet()

    @Test
    fun allMaintainedLocalesShareStringAndPluralNames() {
        val base = parse(locales.first())
        locales.drop(1).forEach { locale ->
            val translated = parse(locale)
            assertEquals("$locale string names differ from values", base.strings.keys, translated.strings.keys)
            assertEquals("$locale plural names differ from values", base.plurals.keys, translated.plurals.keys)
            val validQuantities = setOf("zero", "one", "two", "few", "many", "other")
            base.plurals.forEach { (name, quantities) ->
                val translatedQuantities = translated.plurals.getValue(name).keys
                assertTrue(
                    "$locale/$name has unknown plural quantity ${translatedQuantities - validQuantities}",
                    translatedQuantities.all { it in validQuantities }
                )
                // Locales may add CLDR-only forms (es/pt-BR add `many` for 1,000,000),
                // but every quantity used by the base locale must be translated.
                assertTrue(
                    "$locale/$name is missing base quantities ${quantities.keys - translatedQuantities}",
                    translatedQuantities.containsAll(quantities.keys)
                )
                assertTrue("$locale/$name has no `other` form", "other" in translatedQuantities)
            }
        }
    }

    @Test
    fun translationsStayNonEmptyAndKeepFormatArguments() {
        locales.forEach { locale ->
            val parsed = parse(locale)
            parsed.strings.forEach { (name, value) ->
                assertTrue("Empty string $locale/$name", value.isNotBlank())
            }
            parsed.plurals.forEach { (name, quantities) ->
                quantities.forEach { (quantity, value) ->
                    assertTrue("Empty plural $locale/$name/$quantity", value.isNotBlank())
                }
            }
        }

        val base = parse(locales.first())
        locales.drop(1).forEach { locale ->
            val translated = parse(locale)
            base.strings.forEach { (name, value) ->
                assertEquals(
                    "$locale/$name format arguments differ from values",
                    arguments(value),
                    arguments(translated.strings.getValue(name))
                )
            }
            base.plurals.forEach { (name, quantities) ->
                quantities.forEach { (quantity, value) ->
                    val translatedPlural = translated.plurals.getValue(name)
                    // Base quantities are required by the parity test above.
                    assertEquals(
                        "$locale/$name[$quantity] format arguments differ from values",
                        arguments(value),
                        arguments(translatedPlural.getValue(quantity))
                    )
                }
            }
        }
    }
}
