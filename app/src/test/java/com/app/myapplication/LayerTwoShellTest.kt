package com.app.myapplication

import androidx.compose.ui.unit.dp
import com.app.myapplication.ui.components.epochDayToUtcMillis
import com.app.myapplication.ui.components.utcMillisToEpochDay
import com.app.myapplication.ui.shell.alwaysShowNavigationLabels
import com.app.myapplication.ui.shell.detailPaneWidth
import com.app.myapplication.ui.shell.showBottomNavigation
import com.app.myapplication.ui.shell.useNavigationRail
import com.app.myapplication.ui.shell.useTwoPane
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Layer 2 contracts: adaptive shell policy, stock Material picker conversions and
 * source guardrails for the new component catalog (tokens only, no iOS branches).
 */
class LayerTwoShellTest {

    private fun repositoryRoot(): File {
        var dir: File? = File(System.getProperty("user.dir") ?: ".").absoluteFile
        while (dir != null) {
            if (File(dir, "app/src/main/res/values/strings.xml").isFile) return dir
            dir = dir.parentFile
        }
        error("Could not locate repository root from ${System.getProperty("user.dir")}")
    }

    private fun sources(relative: String): List<File> =
        File(repositoryRoot(), relative)
            .walkTopDown()
            .filter { it.isFile && it.extension == "kt" }
            .toList()

    private fun textOf(files: List<File>): String = files.joinToString("\n") { it.readText() }

    @Test
    fun compactPhonesUseBottomNavigationAndNeverTheRail() {
        // 360dp compact phone: bottom bar on top-level destinations, never a rail.
        assertFalse(useNavigationRail(360.dp))
        assertTrue(showBottomNavigation(360.dp, topLevel = true))
        assertFalse("stacked routes hide the bar", showBottomNavigation(360.dp, topLevel = false))
        assertFalse(useTwoPane(360.dp))

        // Medium (>=600dp): rail, no bottom bar, still single pane.
        assertTrue(useNavigationRail(600.dp))
        assertFalse(showBottomNavigation(600.dp, topLevel = true))
        assertFalse(useTwoPane(600.dp))

        // Expanded (>=840dp): rail + two-pane detail.
        assertTrue(useNavigationRail(840.dp))
        assertTrue(useTwoPane(840.dp))
        assertTrue(useTwoPane(1200.dp))
    }

    @Test
    fun detailPaneWidthKeepsTheLockedFormula() {
        // ((maxWidth - 96dp) * 0.46).coerceIn(360dp, 520dp)
        assertEquals(360.dp, detailPaneWidth(360.dp))
        assertEquals(360.dp, detailPaneWidth(840.dp))
        assertEquals(((1200 - 96) * 0.46f).dp, detailPaneWidth(1200.dp))
        assertEquals(520.dp, detailPaneWidth(2000.dp))
    }

    @Test
    fun labelsStayVisibleUntilLargeFontScale() {
        assertTrue(alwaysShowNavigationLabels(1.0f))
        assertTrue(alwaysShowNavigationLabels(1.29f))
        assertTrue("all labels stay visible at 1.3x with auto-sizing", alwaysShowNavigationLabels(1.3f))
        assertTrue(alwaysShowNavigationLabels(1.5f))
        assertFalse("active-only labels beyond 1.5x", alwaysShowNavigationLabels(1.6f))
        assertFalse(alwaysShowNavigationLabels(2.0f))
    }

    @Test
    fun materialDatePickerMillisRoundTripEpochDays() {
        assertEquals(0L, epochDayToUtcMillis(0L))
        listOf(0L, 1L, 19_700L, 20_300L, -1L).forEach { epochDay ->
            assertEquals(epochDay, utcMillisToEpochDay(epochDayToUtcMillis(epochDay)))
        }
    }

    @Test
    fun layerTwoSourcesUseTokensOnly() {
        val layerTwo = sources("app/src/main/java/com/app/myapplication/ui/components") +
            sources("app/src/main/java/com/app/myapplication/ui/shell")
        assertTrue(layerTwo.isNotEmpty())
        val text = textOf(layerTwo)
        val rawHex = Regex("0x[0-9A-Fa-f]{8}")
        assertEquals("raw ARGB hex in Layer 2 sources", emptyList<String>(), rawHex.findAll(text).map { it.value }.toList())
        assertFalse("ad-hoc spring", Regex("spring\\(").containsMatchIn(text))
        assertFalse("ad-hoc tween duration", Regex("tween\\(").containsMatchIn(text))
    }

    @Test
    fun shellHasNoIosOrLegacyBranches() {
        val shell = textOf(sources("app/src/main/java/com/app/myapplication/ui/shell"))
        listOf(
            "SYSTEM_GLASS",
            "AppThemeFamily",
            "IosTabBar",
            "IosTabItem",
            "IosAddTab",
            "GlassSnackbar",
            "GlassDock",
            "GlassCard",
            "route.contains"
        ).forEach { forbidden ->
            assertFalse("shell still references $forbidden", shell.contains(forbidden))
        }
        listOf("Scaffold(", "NavigationBar(", "NavigationRail(", "SnackbarHost(", "AppFab(").forEach { required ->
            assertTrue("shell is missing $required", shell.contains(required))
        }
    }

    @Test
    fun catalogHasNoSystemGlassBranches() {
        val catalog = sources("app/src/main/java/com/app/myapplication/ui/components") +
            sources("app/src/main/java/com/app/myapplication/ui/screens") +
            sources("app/src/main/java/com/app/myapplication/ui/shell")
        val text = textOf(catalog)
        listOf(
            "SYSTEM_GLASS",
            "IosSwitch",
            "IosAlert",
            "IosTopBar",
            "IosRenewalRow",
            "AuroraBackdrop",
            "GlassCard(",
            "GlassTopBar(",
            "GlassSheet(",
            "ui.design",
            "0xFF34C759",
            "0xFFE9E9EA",
            "0xFF39393D"
        ).forEach { forbidden ->
            assertFalse("migrated UI still references $forbidden", text.contains(forbidden))
        }
    }

    @Test
    fun appSheetOwnsNavigationBarAndImePadding() {
        val dialogs = File(
            repositoryRoot(),
            "app/src/main/java/com/app/myapplication/ui/components/Dialogs.kt"
        ).readText()
        assertTrue(dialogs.contains("fun AppSheet("))
        assertTrue(dialogs.contains("navigationBarsPadding()"))
        assertTrue(dialogs.contains("imePadding()"))
        assertTrue(dialogs.contains("sheetShape"))
    }

    @Test
    fun normalizedIconsLiveInTheLayerTwoCatalog() {
        val normalized = File(
            repositoryRoot(),
            "app/src/main/java/com/app/myapplication/ui/components/AppIcons.kt"
        )
        assertTrue(normalized.isFile)
        val text = normalized.readText()
        assertTrue(text.startsWith("package com.app.myapplication.ui.components"))
        assertTrue(text.contains("object AppIcons"))
        assertTrue(text.contains("fun categoryIcon("))
        assertFalse("legacy design package must be removed", File(
            repositoryRoot(),
            "app/src/main/java/com/app/myapplication/ui/design"
        ).exists())
    }
}
