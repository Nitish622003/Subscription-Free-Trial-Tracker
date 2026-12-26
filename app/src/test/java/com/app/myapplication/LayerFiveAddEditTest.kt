package com.app.myapplication

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Layer 3 (Add/Edit flow) contracts: the migrated form consumes only `ui/theme` +
 * `ui/components`, uses Material controls/pickers/sheets, and keeps draft, OCR and
 * template logic intact.
 */
class LayerFiveAddEditTest {

    private val addEdit = "app/src/main/java/com/app/myapplication/ui/screens/AddEditScreen.kt"

    private fun repositoryRoot(): File {
        var dir: File? = File(System.getProperty("user.dir") ?: ".").absoluteFile
        while (dir != null) {
            if (File(dir, "app/src/main/res/values/strings.xml").isFile) return dir
            dir = dir.parentFile
        }
        error("Could not locate repository root from ${System.getProperty("user.dir")}")
    }

    private fun source(): String = File(repositoryRoot(), addEdit).readText()

    @Test
    fun addEditUsesLayerOneTokensAndComponentsOnly() {
        val text = source()
        listOf(
            "ui.design.components",
            "ui.design.icons",
            "ui.design.effects",
            "ui.design.theme"
        ).forEach { legacy ->
            assertFalse("AddEdit still imports legacy $legacy", text.contains("import com.app.myapplication.$legacy"))
        }
        val rawHex = Regex("0x[0-9A-Fa-f]{8}")
        assertEquals("raw ARGB hex in AddEdit", emptyList<String>(), rawHex.findAll(text).map { it.value }.toList())
        assertFalse("raw Color(0x...) in AddEdit", Regex("Color\\(0x").containsMatchIn(text))
        assertFalse("raw separator concatenation", text.contains("\" \\u00B7 \""))
    }

    @Test
    fun addEditHasNoIosOrLegacyFormControls() {
        val text = source()
        listOf(
            "SYSTEM_GLASS",
            "AppThemeFamily",
            "IosSwitch",
            "GlassSheet",
            "GlassTopBar",
            "GlassCard",
            "HeroSurface",
            "TimeInput(",
            "AppChip(",
            "private fun PickerField(",
            "private fun CurrencyRow("
        ).forEach { forbidden ->
            assertFalse("AddEdit still contains $forbidden", text.contains(forbidden))
        }
    }

    @Test
    fun addEditUsesMaterialControlsPickersAndInsets() {
        val text = source()
        listOf(
            "AppTopBar(",
            "AppCard(",
            "AppSheet(",
            "AppTimePicker(",
            "StitchDatePickerDialog(",
            "AppTextField(",
            "AppFilterChip(",
            "SwitchRow(",
            "MultiLeadDaysPicker(",
            "collectAsStateWithLifecycle",
            "navigationBarsPadding()",
            "imePadding()"
        ).forEach { required ->
            assertTrue("AddEdit is missing $required", text.contains(required))
        }
    }

    @Test
    fun formDraftOcrAndTemplateLogicArePreserved() {
        val text = source()
        listOf(
            "vm.loadFormDraft()",
            "vm.saveFormDraft(",
            "vm.discardFormDraft()",
            "DisposableEffect",
            "draftRestored",
            "formFinished",
            "photoPicker.launch(",
            "MlKitTextRecognizer",
            "BitmapLoader.load",
            "applyTemplate(",
            "applyCustomTemplate(",
            "saveItem()"
        ).forEach { required ->
            assertTrue("AddEdit lost $required", text.contains(required))
        }
    }

    @Test
    fun notesCounterExistsInEveryLocale() {
        val root = repositoryRoot()
        listOf("values", "values-es", "values-hi", "values-pt-rBR").forEach { locale ->
            val xml = File(root, "app/src/main/res/$locale/strings.xml").readText()
            assertTrue("$locale is missing notes_counter", xml.contains("name=\"notes_counter\""))
        }
    }
}
