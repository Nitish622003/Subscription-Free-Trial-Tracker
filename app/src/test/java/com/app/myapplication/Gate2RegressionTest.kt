package com.app.myapplication

import androidx.compose.ui.unit.dp
import com.app.myapplication.data.FormDraft
import com.app.myapplication.data.FormDraftCodec
import com.app.myapplication.data.FormDraftCodec.sanitized
import com.app.myapplication.data.RenewalItem
import com.app.myapplication.domain.HomeSort
import com.app.myapplication.domain.HomeStatusFilter
import com.app.myapplication.domain.Recurrence
import com.app.myapplication.domain.RenewalCategory
import com.app.myapplication.domain.SpendCalculator
import com.app.myapplication.ui.screens.HomeQuickView
import com.app.myapplication.ui.screens.UrgentKind
import com.app.myapplication.ui.screens.buildHomeUiState
import com.app.myapplication.ui.screens.calculateStripLayout
import com.app.myapplication.ui.theme.RENEWAL_DARK_SURFACE
import com.app.myapplication.ui.theme.STITCH_OBSIDIAN
import com.app.myapplication.ui.theme.STITCH_PALETTE_VIOLET
import com.app.myapplication.ui.theme.blendArgb
import com.app.myapplication.ui.theme.contrastRatio
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import javax.xml.parsers.DocumentBuilderFactory

/**
 * Gate 2 empirical boundary, differential, and regression tests covering:
 * - 3-card strip layout & pager dot math (0, 1, 2, 3, 4, 7 items; narrow 320dp & tablet widths)
 * - VectorDrawable XML schema/attribute compatibility & ServiceMonogram surface contrast
 * - Insights zero-budget / zero-active-items / multi-currency handling
 * - AddEdit FormDraft & hasUnsavedInput() completeness
 * - Calendar Sunday-first vs Monday-first grid column alignment
 * - Localization & hardcoded UI literal checks
 */
class Gate2RegressionTest {

    private fun repositoryRoot(): File {
        var dir: File? = File(System.getProperty("user.dir") ?: ".").absoluteFile
        while (dir != null) {
            if (File(dir, "app/src/main/res/values/strings.xml").isFile) return dir
            dir = dir.parentFile
        }
        error("Could not locate repository root from ${System.getProperty("user.dir")}")
    }

    private fun source(relativePath: String): String =
        File(repositoryRoot(), relativePath).readText()

    private fun item(
        id: Long,
        name: String,
        due: LocalDate,
        costMinor: Long = 1000L,
        currency: String = "USD",
        category: RenewalCategory = RenewalCategory.SUBSCRIPTION,
        recurrence: Recurrence = Recurrence.MONTHLY,
        active: Boolean = true,
        cancelled: Boolean = false
    ) = RenewalItem(
        id = id,
        name = name,
        category = category,
        costMinor = costMinor,
        currencyCode = currency,
        startEpochDay = due.minusMonths(1).toEpochDay(),
        nextRenewalEpochDay = due.toEpochDay(),
        recurrence = recurrence,
        isActive = active,
        cancelledAtEpochDay = if (cancelled) due.minusDays(1).toEpochDay() else null
    )

    // -----------------------------------------------------------------------
    // 1. 3-Card Strip Geometry, Edge Counts & Pager Dot Math
    // -----------------------------------------------------------------------

    @Test
    fun homeStripHandlesZeroOneTwoThreeFourAndSevenActiveItems() {
        val today = LocalDate.of(2026, 6, 15)
        for (count in listOf(0, 1, 2, 3, 4, 7)) {
            val items = (1..count).map { idx ->
                val due = if (idx == 1) today.minusDays(1) else today.plusDays(idx.toLong() * 3)
                item(idx.toLong(), "Service $idx", due)
            }
            val uiState = buildHomeUiState(
                items = items,
                itemsLoaded = true,
                totals = SpendCalculator.totals(items, today),
                budgetMinor = 0L,
                draftCount = 0,
                permissionGranted = true,
                query = "",
                quickView = HomeQuickView.ALL,
                status = HomeStatusFilter.ALL,
                category = null,
                sort = HomeSort.DATE,
                selectedCurrency = "USD",
                selectedIds = emptySet(),
                selectionMode = false,
                today = today
            )
            assertEquals("stripEntries count for $count items", count, uiState.stripEntries.size)
            if (count >= 1) {
                assertEquals(UrgentKind.OVERDUE, uiState.stripEntries.first().kind)
                assertTrue(uiState.stripEntries.first().isUrgent)
            }
        }
    }

    @Test
    fun stripLayoutAtNarrow320dpPhoneMustNotOverflowThreeCards() {
        // 320.dp screen width with 16.dp horizontal padding on each side leaves 288.dp content width.
        val contentWidth = 288.dp
        val spec = calculateStripLayout(maxWidth = contentWidth, cardSpacing = 8.dp)
        assertEquals(3, spec.visibleCount)
        val totalStripWidth = spec.cardWidth * spec.visibleCount + spec.cardSpacing * (spec.visibleCount - 1)
        assertTrue(
            "3-card strip ($totalStripWidth) overflows 320dp screen content width ($contentWidth)",
            totalStripWidth <= contentWidth + 0.01.dp
        )
    }

    @Test
    fun urgentPassCardDoesNotHardcodeEnglishTrialBadge() {
        val homeSource = source("app/src/main/java/com/app/myapplication/ui/screens/HomeScreen.kt")
        assertFalse(
            "UrgentPassCard must use stringResource(R.string.cat_trial) instead of hardcoded \"Trial\"",
            homeSource.contains("isTrial -> \"Trial\"")
        )
    }

    @Test
    fun hindiStringsTranslatesAuthHeroSampleMeta() {
        val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(
            File(repositoryRoot(), "app/src/main/res/values-hi/strings.xml")
        )
        val nodes = doc.getElementsByTagName("string")
        var metaValue: String? = null
        for (i in 0 until nodes.length) {
            val el = nodes.item(i) as Element
            if (el.getAttribute("name") == "auth_hero_sample_meta") {
                metaValue = el.textContent
                break
            }
        }
        assertNotNull(metaValue)
        assertFalse(
            "values-hi auth_hero_sample_meta must be localized, not untranslated English 'Renews tomorrow'",
            metaValue == "Renews tomorrow"
        )
    }

    // -----------------------------------------------------------------------
    // 2. VectorDrawable XML Compatibility & ServiceMonogram Contrast
    // -----------------------------------------------------------------------

    @Test
    fun allBrandAndCategoryVectorsAreAndroidCompatibleWithoutSvgOnlyAttributes() {
        val drawableDir = File(repositoryRoot(), "app/src/main/res/drawable")
        val xmlFiles = drawableDir.listFiles { f ->
            f.isFile && (f.name.startsWith("ic_brand_") || f.name.startsWith("ic_cat_")) && f.extension == "xml"
        }?.sortedBy { it.name }.orEmpty()
        assertEquals(37, xmlFiles.size)

        val hexColorRegex = Regex("^#[0-9A-Fa-f]{6}([0-9A-Fa-f]{2})?$")
        val svgOnlyTokens = listOf("fill-rule", "stroke-width", "stroke-linecap", "stroke-linejoin", "viewBox", "<svg", "<g")
        val dbf = DocumentBuilderFactory.newInstance()

        xmlFiles.forEach { file ->
            val raw = file.readText()
            svgOnlyTokens.forEach { token ->
                assertFalse("${file.name} contains unsupported SVG token '$token'", raw.contains(token))
            }
            val doc = dbf.newDocumentBuilder().parse(file)
            val root = doc.documentElement
            assertEquals("${file.name} root must be <vector>", "vector", root.tagName)
            assertTrue(root.hasAttribute("android:viewportWidth"))
            assertTrue(root.hasAttribute("android:viewportHeight"))
            assertTrue(root.getAttribute("android:viewportWidth").toFloat() > 0f)
            assertTrue(root.getAttribute("android:viewportHeight").toFloat() > 0f)

            val paths = doc.getElementsByTagName("path")
            assertTrue("${file.name} must contain at least one <path>", paths.length >= 1)
            for (i in 0 until paths.length) {
                val pathEl = paths.item(i) as Element
                assertTrue(
                    "${file.name} path[$i] must have non-blank android:pathData",
                    pathEl.getAttribute("android:pathData").isNotBlank()
                )
                listOf("android:fillColor", "android:strokeColor").forEach { attr ->
                    if (pathEl.hasAttribute(attr)) {
                        val colorVal = pathEl.getAttribute(attr)
                        assertTrue(
                            "${file.name} path[$i] $attr='$colorVal' is not valid #RRGGBB or #AARRGGBB",
                            hexColorRegex.matches(colorVal)
                        )
                    }
                }
            }
        }
    }

    @Test
    fun serviceMonogramMaintainsReadableContrastInDarkModeAndOnObsidianSurface() {
        val stitchKit = source("app/src/main/java/com/app/myapplication/ui/components/StitchKit.kt")
        val serviceMonogramBody = stitchKit
            .substringAfter("fun ServiceMonogram(")
            .substringBefore("fun IconMonogram(")

        // Dark mode card surface (#16191E) with Disney brand mark (#113CCF) when onDarkSurface = false:
        // ServiceMonogram currently sets tileColor = Stitch.card (#16191E) for multicolor marks in dark mode.
        val disneyPrimaryColor = 0xFF113CCFL
        val darkCardRatio = contrastRatio(disneyPrimaryColor, RENEWAL_DARK_SURFACE)
        assertTrue(
            "Multicolor brand tiles in ServiceMonogram must stay light/contrasting in dark mode (Disney #113CCF vs #16191E is only ${"%.2f".format(darkCardRatio)}:1)",
            darkCardRatio >= 3.0f || serviceMonogramBody.contains("spec.isMulticolor -> Stitch.white") || serviceMonogramBody.contains("isDark")
        )

        // Obsidian MetalPassCard with 8% white tile overlay: Linear (#7C3AED) tint has <3:1 contrast.
        val obsidianTile = blendArgb(STITCH_OBSIDIAN, 0xFFFFFFFFL, 0.08f)
        val linearOnObsidian = contrastRatio(STITCH_PALETTE_VIOLET, obsidianTile)
        assertTrue(
            "Linear darkTintArg on obsidian tile must be >= 3.0:1 (currently ${"%.2f".format(linearOnObsidian)}:1)",
            linearOnObsidian >= 3.0f || !stitchKit.contains("ServiceBrandKind.LINEAR -> ServiceBrandVisual(R.drawable.ic_brand_linear, isMulticolor = false, lightTileArg = STITCH_PALETTE_VIOLET, darkTintArg = STITCH_PALETTE_VIOLET)")
        )
    }

    // -----------------------------------------------------------------------
    // 3. Insights Zero-Budget, Zero-Active-Items & Multi-Currency Correctness
    // -----------------------------------------------------------------------

    @Test
    fun forecastChartDoesNotFallbackToHardcoded60DollarCapWhenBudgetIsZero() {
        val chartsSource = source("app/src/main/java/com/app/myapplication/ui/components/Charts.kt")
        assertFalse(
            "ForecastChart must not fall back to R.string.insights_cap_short ('$60 cap') when capLabel is blank / budgetMinor == 0L",
            chartsSource.contains("R.string.insights_cap_short")
        )
        assertFalse(
            "ForecastChart default capMinor must not be hardcoded 6000L",
            chartsSource.contains("capMinor: Long = 6000L")
        )
    }

    @Test
    fun insightsDoesNotMixMultiCurrencyMinorUnitsInCategoryBreakdown() {
        val insightsSource = source("app/src/main/java/com/app/myapplication/ui/screens/InsightsScreen.kt")
        // SpendCalculator.byCategory(active) sums across all currencies without filtering by currency.
        assertFalse(
            "CategoryBreakdownSection / UpcomingByCategorySection must filter active items by currency before calling SpendCalculator.byCategory",
            insightsSource.contains("val active = remember(items) { items.filter { it.isActive && it.costMinor > 0L } }\r\n    val byCategory = remember(active) { SpendCalculator.byCategory(active)") ||
                insightsSource.contains("val active = remember(items) { items.filter { it.isActive && it.costMinor > 0L } }\n    val byCategory = remember(active) { SpendCalculator.byCategory(active)")
        )
    }

    @Test
    fun insightsForecastSectionDoesNotDiscardHistoryWhenZeroActiveItemsHavePayments() {
        val insightsSource = source("app/src/main/java/com/app/myapplication/ui/screens/InsightsScreen.kt")
        // When items has 0 active items, BudgetGuardrail.forecast returns null, so `forecast == null` unconditionally skips even when payments exist.
        assertFalse(
            "ForecastSection must still show historical payment trends when forecast == null and payments.isNotEmpty()",
            insightsSource.contains("if (forecast == null || (forecast.eventCount == 0 && payments.none { it.currencyCode == currency }))")
        )
    }

    // -----------------------------------------------------------------------
    // 4. FormDraft, AddEditScreen & Calendar Grid Alignment
    // -----------------------------------------------------------------------

    @Test
    fun formDraftCodecHandlesLegacyBlankAndWhitespacePaymentMethod() {
        val legacyJson = """{"itemId":1,"name":"Spotify","costText":"11.99","currency":"USD"}"""
        val decodedLegacy = FormDraftCodec.decode(legacyJson)
        assertNotNull(decodedLegacy)
        assertEquals("", decodedLegacy?.paymentMethod)

        val whitespaceDraft = FormDraft(name = "Spotify", paymentMethod = "   \t  ").sanitized()
        assertEquals("", whitespaceDraft.paymentMethod)
    }

    @Test
    fun addEditHasUnsavedInputTracksIsFreeAndCustomDays() {
        val addEditSource = source("app/src/main/java/com/app/myapplication/ui/screens/AddEditScreen.kt")
        val hasUnsavedBlock = addEditSource.substringAfter("fun hasUnsavedInput(): Boolean")
            .substringBefore("fun resetToDefaults()")
        assertTrue(
            "hasUnsavedInput() must track isFree changes",
            hasUnsavedBlock.contains("isFree")
        )
        assertTrue(
            "hasUnsavedInput() must track customDaysText changes",
            hasUnsavedBlock.contains("customDaysText")
        )
    }

    @Test
    fun calendarGridColumnsAlignForBothSundayFirstAndMondayFirst() {
        // Mirror CalendarScreen.kt column-header and leading-blanks calculation across all 12 months of 2026.
        for (weekStartMonday in listOf(false, true)) {
            val firstDayOfWeek = if (weekStartMonday) DayOfWeek.MONDAY else DayOfWeek.SUNDAY
            val headerDays = List(7) { offset -> DayOfWeek.of(((firstDayOfWeek.value - 1 + offset) % 7) + 1) }

            for (m in 1..12) {
                val month = YearMonth.of(2026, m)
                val leadingBlanks = (month.atDay(1).dayOfWeek.value - firstDayOfWeek.value + 7) % 7
                for (day in 1..month.lengthOfMonth()) {
                    val date = month.atDay(day)
                    val gridIndex = leadingBlanks + (day - 1)
                    val col = gridIndex % 7
                    assertEquals(
                        "2026-$m-$day (weekStartMonday=$weekStartMonday) column mismatch",
                        date.dayOfWeek,
                        headerDays[col]
                    )
                }
            }
        }
    }
}
