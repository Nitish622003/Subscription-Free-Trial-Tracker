package com.app.myapplication

import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.app.myapplication.data.FormDraft
import com.app.myapplication.data.FormDraftCodec
import com.app.myapplication.data.FormDraftCodec.sanitized
import com.app.myapplication.data.RenewalItem
import com.app.myapplication.domain.Recurrence
import com.app.myapplication.domain.RenewalCategory
import com.app.myapplication.domain.SpendCalculator
import com.app.myapplication.ui.components.Ms
import com.app.myapplication.ui.components.categoryDrawableRes
import com.app.myapplication.ui.screens.HomeQuickView
import com.app.myapplication.ui.screens.buildHomeUiState
import com.app.myapplication.ui.screens.calculateStripLayout
import com.app.myapplication.ui.theme.AutoSizePresets
import com.app.myapplication.ui.theme.InterFamily
import com.app.myapplication.ui.theme.ManropeFamily
import com.app.myapplication.ui.theme.renewalTypography
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.time.LocalDate
import javax.xml.parsers.DocumentBuilderFactory

/**
 * Milestone 4 black-box acceptance tests covering R1 (typography hygiene & 21 semantic roles),
 * R2 (clean defaults, FormDraft paymentMethod, zero banned dummy literals),
 * R3 (vector XML drawables, categoryDrawableRes mapping, Ms icons), and
 * R4 (3-card horizontal renewal strip geometry & stripEntries ordering).
 */
class R1TypographyAndAssetsTest {

    private val uiDirs = listOf(
        "app/src/main/java/com/app/myapplication/ui/screens",
        "app/src/main/java/com/app/myapplication/ui/components",
        "app/src/main/java/com/app/myapplication/ui/shell"
    )

    private fun repositoryRoot(): File {
        var dir: File? = File(System.getProperty("user.dir") ?: ".").absoluteFile
        while (dir != null) {
            if (File(dir, "app/src/main/res/values/strings.xml").isFile) return dir
            dir = dir.parentFile
        }
        error("Could not locate repository root from ${System.getProperty("user.dir")}")
    }

    private fun kotlinFilesUnder(relativeDir: String): List<File> =
        File(repositoryRoot(), relativeDir)
            .walkTopDown()
            .filter { it.isFile && it.extension == "kt" }
            .sortedBy { it.path }
            .toList()

    private fun stripKotlinComments(source: String): String {
        val out = StringBuilder(source.length)
        var i = 0
        var blockDepth = 0
        var inLineComment = false
        var inString = false
        var inTripleString = false
        while (i < source.length) {
            val c = source[i]
            val next = if (i + 1 < source.length) source[i + 1] else '\u0000'
            when {
                inLineComment -> {
                    if (c == '\n') {
                        inLineComment = false
                        out.append(c)
                    }
                    i++
                }
                blockDepth > 0 -> {
                    if (c == '/' && next == '*') {
                        blockDepth++
                        i += 2
                    } else if (c == '*' && next == '/') {
                        blockDepth--
                        i += 2
                    } else {
                        if (c == '\n') out.append('\n')
                        i++
                    }
                }
                inTripleString -> {
                    out.append(c)
                    if (c == '"' && i + 2 < source.length && source[i + 1] == '"' && source[i + 2] == '"') {
                        out.append("\"\"")
                        inTripleString = false
                        i += 3
                    } else {
                        i++
                    }
                }
                inString -> {
                    out.append(c)
                    if (c == '\\' && i + 1 < source.length) {
                        out.append(next)
                        i += 2
                    } else if (c == '"') {
                        inString = false
                        i++
                    } else {
                        i++
                    }
                }
                c == '/' && next == '/' -> {
                    inLineComment = true
                    i += 2
                }
                c == '/' && next == '*' -> {
                    blockDepth = 1
                    i += 2
                }
                c == '"' && i + 2 < source.length && source[i + 1] == '"' && source[i + 2] == '"' -> {
                    out.append("\"\"\"")
                    inTripleString = true
                    i += 3
                }
                c == '"' -> {
                    out.append(c)
                    inString = true
                    i++
                }
                else -> {
                    out.append(c)
                    i++
                }
            }
        }
        return out.toString()
    }

    // -----------------------------------------------------------------------
    // R1: Typography Hygiene & Semantic Roles
    // -----------------------------------------------------------------------

    @Test
    fun uiScreensComponentsAndShellContainNoAdHocTypographyOrInlineSizing() {
        val stitchTypeCall = Regex("""StitchType\.(display|sans)\(""")
        val inlineFontSize = Regex("""fontSize\s*=\s*\d""")
        val inlineAutoSize = Regex("""TextAutoSize\.StepBased\(""")

        val files = uiDirs.flatMap { kotlinFilesUnder(it) }
        assertTrue("Expected UI Kotlin files to scan", files.isNotEmpty())

        files.forEach { file ->
            val code = stripKotlinComments(file.readText())
            val rel = file.relativeTo(repositoryRoot()).path
            assertFalse("$rel must not call StitchType.display/sans", stitchTypeCall.containsMatchIn(code))
            assertFalse("$rel must not hardcode inline fontSize = <digit>", inlineFontSize.containsMatchIn(code))
            assertFalse("$rel must use AutoSizePresets instead of TextAutoSize.StepBased(", inlineAutoSize.containsMatchIn(code))
        }
    }

    @Test
    fun all21SemanticTypographyRolesHaveIntentionalSizingWeightsAndAutoSizePresets() {
        val t = renewalTypography()

        val roles = linkedMapOf(
            "screenTitle" to t.screenTitle,
            "subScreenTitle" to t.subScreenTitle,
            "heroFigureWhole" to t.heroFigureWhole,
            "heroFigureDecimal" to t.heroFigureDecimal,
            "amountInput" to t.amountInput,
            "sectionHeading" to t.sectionHeading,
            "rowTitle" to t.rowTitle,
            "rowSubtitle" to t.rowSubtitle,
            "rowAmount" to t.rowAmount,
            "rowMetaBadge" to t.rowMetaBadge,
            "pillText" to t.pillText,
            "microBadge" to t.microBadge,
            "compactCardTitle" to t.compactCardTitle,
            "compactCardAmount" to t.compactCardAmount,
            "compactCardMeta" to t.compactCardMeta,
            "navLabel" to t.navLabel,
            "fieldLabel" to t.fieldLabel,
            "fieldValue" to t.fieldValue,
            "modalTitle" to t.modalTitle,
            "modalBody" to t.modalBody,
            "buttonLabel" to t.buttonLabel
        )
        assertEquals(21, roles.size)

        roles.forEach { (name, style) ->
            assertTrue("$name fontSize must be positive", style.fontSize.value > 0f)
            assertTrue("$name lineHeight must be >= fontSize", style.lineHeight.value >= style.fontSize.value)
            assertTrue(
                "$name fontFamily must be Inter or Manrope",
                style.fontFamily == InterFamily || style.fontFamily == ManropeFamily
            )
            assertNotNull("$name fontWeight must be specified", style.fontWeight)
        }

        // Intentional visual hierarchy across hero, headers, rows, cards and micro labels.
        assertTrue(t.heroFigureWhole.fontSize > t.amountInput.fontSize)
        assertTrue(t.amountInput.fontSize > t.heroFigureDecimal.fontSize)
        assertEquals(t.screenTitle.fontSize, t.heroFigureDecimal.fontSize)
        assertTrue(t.screenTitle.fontSize > t.subScreenTitle.fontSize)
        assertTrue(t.subScreenTitle.fontSize > t.modalTitle.fontSize)
        assertTrue(t.modalTitle.fontSize > t.rowTitle.fontSize)
        assertTrue(t.rowTitle.fontSize > t.rowSubtitle.fontSize)
        assertTrue(t.rowSubtitle.fontSize > t.rowMetaBadge.fontSize)
        assertTrue(t.rowMetaBadge.fontSize > t.microBadge.fontSize)
        assertTrue(t.compactCardAmount.fontSize > t.compactCardTitle.fontSize)
        assertTrue(t.compactCardTitle.fontSize > t.compactCardMeta.fontSize)
        assertTrue(t.fieldValue.fontSize > t.fieldLabel.fontSize)

        // Distinct weights reinforce role separation.
        assertEquals(FontWeight.ExtraBold, t.heroFigureWhole.fontWeight)
        assertEquals(FontWeight.Bold, t.screenTitle.fontWeight)
        assertEquals(FontWeight.SemiBold, t.rowTitle.fontWeight)
        assertEquals(FontWeight.Normal, t.rowSubtitle.fontWeight)
        assertEquals(FontWeight.SemiBold, t.buttonLabel.fontWeight)
        assertEquals(FontWeight.Normal, t.modalBody.fontWeight)
        assertEquals(FontWeight.Medium, t.navLabel.fontWeight)

        // Tabular figures pinned on all numeric/money/badge roles.
        listOf(
            "heroFigureWhole" to t.heroFigureWhole,
            "heroFigureDecimal" to t.heroFigureDecimal,
            "amountInput" to t.amountInput,
            "rowAmount" to t.rowAmount,
            "rowMetaBadge" to t.rowMetaBadge,
            "microBadge" to t.microBadge,
            "compactCardAmount" to t.compactCardAmount,
            "compactCardMeta" to t.compactCardMeta
        ).forEach { (name, style) ->
            assertEquals("$name must pin tabular figures", "tnum", style.fontFeatureSettings)
        }

        // Centralized AutoSizePresets exist for bounded scaling without inline sp literals.
        val presets: List<TextAutoSize> = listOf(
            AutoSizePresets.compactTitle,
            AutoSizePresets.compactAmount,
            AutoSizePresets.microBadge,
            AutoSizePresets.screenTitle,
            AutoSizePresets.subScreenTitle,
            AutoSizePresets.pill,
            AutoSizePresets.navLabel,
            AutoSizePresets.chartAxis,
            AutoSizePresets.rowTitle,
            AutoSizePresets.rowTrailing,
            AutoSizePresets.modalHighlight,
            AutoSizePresets.button
        )
        assertEquals(12, presets.size)
        presets.forEach { assertNotNull(it) }
    }

    // -----------------------------------------------------------------------
    // R2: Clean Defaults & Zero Banned Dummy Data
    // -----------------------------------------------------------------------

    @Test
    fun mainSourceContainsNoBannedDummyOrHardcodedDemoLiterals() {
        val bannedLiterals = listOf(
            "Nitish Rao",
            "nitish.rao@gmail.com",
            "renewals12",
            "Apple Pay ··4821",
            "4820L",
            "5580L",
            "0.8871",
            "\$60 cap"
        )
        val mainFiles = kotlinFilesUnder("app/src/main/java")
        assertTrue(mainFiles.isNotEmpty())

        mainFiles.forEach { file ->
            val code = stripKotlinComments(file.readText())
            val rel = file.relativeTo(repositoryRoot()).path
            bannedLiterals.forEach { literal ->
                assertFalse("$rel still contains banned literal '$literal'", code.contains(literal))
            }
        }
    }

    @Test
    fun formDraftCodecPreservesSanitizesAndDefaultsPaymentMethod() {
        val roundTrip = FormDraft(
            name = "Netflix",
            paymentMethod = "  Visa Debit  "
        )
        val decoded = FormDraftCodec.decode(FormDraftCodec.encode(roundTrip))
        assertEquals("Visa Debit", decoded?.paymentMethod)

        val oversized = FormDraft(paymentMethod = "  ${"A".repeat(80)}  ").sanitized()
        assertEquals(60, oversized.paymentMethod.length)
        assertEquals("A".repeat(60), oversized.paymentMethod)

        val legacyJson = """{"itemId":3,"name":"iCloud+","costText":"2.99","currency":"USD"}"""
        val legacyDecoded = FormDraftCodec.decode(legacyJson)
        assertNotNull(legacyDecoded)
        assertEquals("", legacyDecoded?.paymentMethod)
    }

    @Test
    fun settingsRepositoryDefaultsWeekStartToSundayFirst() {
        val settingsSource = File(
            repositoryRoot(),
            "app/src/main/java/com/app/myapplication/data/SettingsRepository.kt"
        ).readText()
        assertTrue(
            "SettingsRepository.weekStartMonday must default to false (Sunday-first)",
            settingsSource.contains("KEY_WEEK_START_MONDAY] ?: false")
        )
    }

    // -----------------------------------------------------------------------
    // R3: Vector / SVG Drawables & Icons
    // -----------------------------------------------------------------------

    @Test
    fun allBrandAndCategoryDrawablesAreValidVectorXmls() {
        val drawableDir = File(repositoryRoot(), "app/src/main/res/drawable")
        val brandFiles = drawableDir.listFiles { f ->
            f.isFile && f.name.startsWith("ic_brand_") && f.extension == "xml"
        }?.sortedBy { it.name }.orEmpty()
        val catFiles = drawableDir.listFiles { f ->
            f.isFile && f.name.startsWith("ic_cat_") && f.extension == "xml"
        }?.sortedBy { it.name }.orEmpty()

        assertEquals("Expected all 25 ic_brand_*.xml drawables on disk", 25, brandFiles.size)
        assertEquals("Expected all 12 ic_cat_*.xml drawables on disk", 12, catFiles.size)

        val dbf = DocumentBuilderFactory.newInstance()
        (brandFiles + catFiles).forEach { file ->
            val xmlText = file.readText()
            assertTrue("${file.name} must contain <vector", xmlText.contains("<vector"))
            assertTrue("${file.name} must contain <path", xmlText.contains("<path"))
            val doc = dbf.newDocumentBuilder().parse(file)
            assertEquals("${file.name} root element must be <vector>", "vector", doc.documentElement.tagName)
            assertTrue(
                "${file.name} must have at least one <path> element",
                doc.getElementsByTagName("path").length >= 1
            )
        }
    }

    @Test
    fun everyRenewalCategoryMapsToValidDrawableResAndMsIconsExist() {
        RenewalCategory.entries.forEach { category ->
            val resId = categoryDrawableRes(category)
            assertNotEquals("categoryDrawableRes($category) must be non-zero", 0, resId)
        }
        assertNotEquals("categoryDrawableRes(null) must be non-zero", 0, categoryDrawableRes(null))

        assertNotNull(Ms.Remove)
        assertEquals(24.dp, Ms.Remove.defaultWidth)
        assertEquals(24.dp, Ms.Remove.defaultHeight)

        assertNotNull(Ms.ArrowForward)
        assertEquals(24.dp, Ms.ArrowForward.defaultWidth)
        assertEquals(24.dp, Ms.ArrowForward.defaultHeight)
    }

    // -----------------------------------------------------------------------
    // R4: 3-Card Strip Geometry & Strip Entries
    // -----------------------------------------------------------------------

    @Test
    fun stripLayoutFitsThreeCardsOnPhonesAndFourCardsOnWideScreens() {
        listOf(328.dp, 360.dp, 380.dp, 396.dp).forEach { width ->
            val spec = calculateStripLayout(maxWidth = width)
            assertEquals("visibleCount at $width", 3, spec.visibleCount)
            val totalWidth = spec.cardWidth * 3 + spec.cardSpacing * 2
            assertTrue(
                "3 cards ($totalWidth) must fit within $width",
                totalWidth <= width + 0.01.dp
            )
            assertTrue("cardWidth must respect 80.dp floor", spec.cardWidth >= 80.dp)
        }

        listOf(560.dp, 600.dp, 840.dp).forEach { width ->
            val spec = calculateStripLayout(maxWidth = width)
            assertEquals("visibleCount at $width", 4, spec.visibleCount)
            val totalWidth = spec.cardWidth * 4 + spec.cardSpacing * 3
            assertTrue(
                "4 cards ($totalWidth) must fit within $width",
                totalWidth <= width + 0.01.dp
            )
        }

        // Narrow width clamps cardWidth at the 80.dp minimum floor so 320dp phones do not overflow.
        val narrow = calculateStripLayout(maxWidth = 240.dp)
        assertEquals(3, narrow.visibleCount)
        assertEquals(80.dp, narrow.cardWidth)
    }

    @Test
    fun buildHomeUiStatePopulatesStripEntriesWithUrgentFirstThenRemainingActive() {
        val today = LocalDate.of(2026, 6, 15)
        fun sub(id: Long, name: String, due: LocalDate, active: Boolean = true, cancelled: Boolean = false) = RenewalItem(
            id = id,
            name = name,
            category = RenewalCategory.SUBSCRIPTION,
            costMinor = 999L,
            currencyCode = "USD",
            startEpochDay = today.minusMonths(2).toEpochDay(),
            nextRenewalEpochDay = due.toEpochDay(),
            recurrence = Recurrence.MONTHLY,
            isActive = active,
            cancelledAtEpochDay = if (cancelled) today.minusDays(1).toEpochDay() else null
        )

        val items = listOf(
            sub(1L, "Overdue", today.minusDays(1)),
            sub(2L, "LaterA", today.plusDays(12)),
            sub(3L, "LaterB", today.plusDays(20)),
            sub(4L, "Paused", today.plusDays(5), active = false),
            sub(5L, "Cancelled", today.plusDays(6), active = false, cancelled = true)
        )
        val totals = SpendCalculator.totals(items, today)

        val uiState = buildHomeUiState(
            items = items,
            itemsLoaded = true,
            totals = totals,
            budgetMinor = 0L,
            draftCount = 0,
            permissionGranted = true,
            query = "",
            quickView = HomeQuickView.ALL,
            status = com.app.myapplication.domain.HomeStatusFilter.ALL,
            category = null,
            sort = com.app.myapplication.domain.HomeSort.DATE,
            selectedCurrency = "USD",
            selectedIds = emptySet(),
            selectionMode = false,
            today = today
        )

        assertEquals(listOf(1L, 2L, 3L), uiState.stripEntries.map { it.item?.id })
        assertEquals(listOf(true, false, false), uiState.stripEntries.map { it.isUrgent })
    }
}
