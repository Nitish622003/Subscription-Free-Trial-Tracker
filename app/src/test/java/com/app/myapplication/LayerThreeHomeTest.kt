package com.app.myapplication

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Layer 3 (Home flow) contracts: the migrated files consume only `ui/theme` + `ui/components`,
 * carry no iOS row or raw separator/currency concatenation, and gate loading explicitly.
 */
class LayerThreeHomeTest {

    private val migrated = listOf(
        "app/src/main/java/com/app/myapplication/ui/screens/HomeScreen.kt",
        "app/src/main/java/com/app/myapplication/ui/screens/RenewalCards.kt",
        "app/src/main/java/com/app/myapplication/ui/screens/BulkActions.kt",
        "app/src/main/java/com/app/myapplication/ui/screens/DraftsScreen.kt"
    )

    private val locales = listOf("values", "values-es", "values-hi", "values-pt-rBR")

    private fun repositoryRoot(): File {
        var dir: File? = File(System.getProperty("user.dir") ?: ".").absoluteFile
        while (dir != null) {
            if (File(dir, "app/src/main/res/values/strings.xml").isFile) return dir
            dir = dir.parentFile
        }
        error("Could not locate repository root from ${System.getProperty("user.dir")}")
    }

    private fun source(path: String): String = File(repositoryRoot(), path).readText()

    @Test
    fun migratedHomeFlowUsesLayerOneTokensAndComponentsOnly() {
        migrated.forEach { path ->
            val text = source(path)
            listOf(
                "ui.design.components",
                "ui.design.icons",
                "ui.design.effects",
                "ui.design.theme"
            ).forEach { legacy ->
                assertFalse(
                    "$path still imports legacy $legacy",
                    text.contains("import com.app.myapplication.$legacy")
                )
            }
            val rawHex = Regex("0x[0-9A-Fa-f]{8}")
            assertEquals(
                "$path has raw ARGB hex",
                emptyList<String>(),
                rawHex.findAll(text).map { it.value }.toList()
            )
            assertFalse("$path builds a raw Color(0x...)", Regex("Color\\(0x").containsMatchIn(text))
        }
    }

    @Test
    fun homeFlowHasNoIosRowOrRawSeparatorOrCurrencyFallback() {
        val text = migrated.joinToString("\n") { source(it) }
        listOf(
            "IosRenewalRow",
            "SYSTEM_GLASS",
            "AppThemeFamily",
            "\" · \"",
            "\" \\u00B7 \"",
            "\" ·  \"",
            "\"USD\""
        ).forEach { forbidden ->
            assertFalse("Home flow still contains $forbidden", text.contains(forbidden))
        }
    }

    @Test
    fun homeAndDraftsGateLoadingWithLifecycleCollection() {
        listOf(migrated[0], migrated[3]).forEach { path ->
            val text = source(path)
            assertTrue("$path must collect with lifecycle", text.contains("collectAsStateWithLifecycle"))
            assertTrue("$path must show a skeleton while loading", text.contains("SkeletonList"))
            assertTrue("$path must read Room's authoritative flow", text.contains("vm.repo."))
        }
    }

    @Test
    fun renewalCardKeepsPeekFloorAndExplicitMarkPaidTarget() {
        val text = source(migrated[1])
        assertTrue(text.contains("RenewalCardPeek = 80.dp"))
        assertTrue(text.contains("heightIn(min = RenewalCardPeek)"))
        assertTrue(text.contains("R.string.mark_paid"))
        assertTrue(text.contains("R.string.meta_pair"))
        // Name and amount lines wrap instead of ellipsizing.
        val nameLine = text.lines().first { it.contains("text = item.name") }
        assertFalse(nameLine.contains("overflow"))
    }

    @Test
    fun formattedPairResourcesExistInEveryLocale() {
        val root = repositoryRoot()
        locales.forEach { locale ->
            val xml = File(root, "app/src/main/res/$locale/strings.xml").readText()
            listOf("meta_pair", "currency_amount_pair").forEach { name ->
                assertTrue("$locale is missing $name", xml.contains("name=\"$name\""))
            }
        }
    }
}
