package com.app.myapplication

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Layer 3 (Detail flow) contracts: the migrated detail screen consumes only
 * `ui/theme` + `ui/components`, keeps the two-pane contract and routes every
 * confirmation through the Material 3 dialog.
 */
class LayerFourDetailTest {

    private val detail = "app/src/main/java/com/app/myapplication/ui/screens/DetailScreen.kt"

    private fun repositoryRoot(): File {
        var dir: File? = File(System.getProperty("user.dir") ?: ".").absoluteFile
        while (dir != null) {
            if (File(dir, "app/src/main/res/values/strings.xml").isFile) return dir
            dir = dir.parentFile
        }
        error("Could not locate repository root from ${System.getProperty("user.dir")}")
    }

    private fun detailSource(): String = File(repositoryRoot(), detail).readText()

    @Test
    fun detailUsesLayerOneTokensAndComponentsOnly() {
        val text = detailSource()
        listOf(
            "ui.design.components",
            "ui.design.icons",
            "ui.design.effects",
            "ui.design.theme"
        ).forEach { legacy ->
            assertFalse("Detail still imports legacy $legacy", text.contains("import com.app.myapplication.$legacy"))
        }
        // Custom charts live in the Layer 2 component catalog.
        assertTrue(text.contains("import com.app.myapplication.ui.components.PriceSparkline"))

        val rawHex = Regex("0x[0-9A-Fa-f]{8}")
        assertEquals("raw ARGB hex in Detail", emptyList<String>(), rawHex.findAll(text).map { it.value }.toList())
        assertFalse("raw Color(0x...) in Detail", Regex("Color\\(0x").containsMatchIn(text))
    }

    @Test
    fun detailHasNoIosBranchesOrRawSeparators() {
        val text = detailSource()
        listOf(
            "SYSTEM_GLASS",
            "AppThemeFamily",
            "IosAlert",
            "IosSwitch",
            "IosTopBar",
            "GlassCard",
            "GlassTopBar",
            "\" · \"",
            "\" \\u00B7 \""
        ).forEach { forbidden ->
            assertFalse("Detail still contains $forbidden", text.contains(forbidden))
        }
    }

    @Test
    fun detailUsesMaterialDialogsCardsAndLifecycleCollection() {
        val text = detailSource()
        listOf(
            "AppTopBar(",
            "AppCard(",
            "ListRow(",
            "AppDialog(",
            "AppFilterChip(",
            "collectAsStateWithLifecycle"
        ).forEach { required ->
            assertTrue("Detail is missing $required", text.contains(required))
        }
        // Both confirmations (cancel + delete) go through the M3 dialog.
        assertTrue(text.contains("if (showCancelDialog)"))
        assertTrue(text.contains("if (confirmDelete)"))
    }

    @Test
    fun detailKeepsTwoPaneContractAndMoneyStyle() {
        val text = detailSource()
        assertTrue(text.contains("inPane: Boolean = false"))
        assertTrue(text.contains("if (inPane) Spacing.md else Layout.edge"))
        assertTrue(text.contains("money"))
        assertTrue(text.contains("withTnum()"))
    }

    @Test
    fun paymentTimestampFormatterApiIsUnchanged() {
        // InsightsScreen (not migrated yet) still calls this shared helper.
        assertTrue(
            detailSource().contains("internal fun rememberPaymentTimestampFormatter(): (Long) -> String")
        )
    }
}
