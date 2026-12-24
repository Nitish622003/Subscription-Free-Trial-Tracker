package com.app.myapplication

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Step 6 (Insights flow) contracts: the migrated insights screen consumes only
 * `ui/theme` + `ui/components`, with the chart library owned by `ui/components`,
 * and all analytics logic, accessibility summaries and locale resources preserved.
 */
class LayerSixInsightsTest {

    private val insights = "app/src/main/java/com/app/myapplication/ui/screens/InsightsScreen.kt"
    private val charts = "app/src/main/java/com/app/myapplication/ui/components/Charts.kt"
    private val inputs = "app/src/main/java/com/app/myapplication/ui/components/Inputs.kt"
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
    fun insightsUsesLayerOneTokensAndComponentsOnly() {
        val text = source(insights)
        listOf(
            "ui.design.components",
            "ui.design.icons",
            "ui.design.effects",
            "ui.design.theme",
            "ui.design.charts"
        ).forEach { legacy ->
            assertFalse("Insights still imports legacy $legacy", text.contains("import com.app.myapplication.$legacy"))
        }
        val rawHex = Regex("0x[0-9A-Fa-f]{8}")
        assertEquals("raw ARGB hex in Insights", emptyList<String>(), rawHex.findAll(text).map { it.value }.toList())
        assertFalse("raw Color(0x...) in Insights", Regex("Color\\(0x").containsMatchIn(text))
        listOf(
            "\" · \"",
            "\" \\u00B7 \"",
            "\"USD\"",
            "TextOverflow.Ellipsis",
            "String.format(",
            " + \"%\""
        ).forEach { forbidden ->
            assertFalse("Insights still contains $forbidden", text.contains(forbidden))
        }
    }

    @Test
    fun insightsHasNoIosOrLegacyControls() {
        val text = source(insights)
        listOf(
            "SYSTEM_GLASS",
            "AppThemeFamily",
            "AppTheme.",
            "AppChip(",
            "GlassCard(",
            "GlassTopBar(",
            "GlassSheet(",
            "HeroSurface(",
            "glassSurface(",
            "dockClearanceWithInsets"
        ).forEach { forbidden ->
            assertFalse("Insights still contains $forbidden", text.contains(forbidden))
        }
    }

    @Test
    fun insightsUsesMaterialComponentsChartsAndLifecycle() {
        val text = source(insights)
        listOf(
            "AppTopBar(",
            "AppCard(",
            "AppSegmentedControl(",
            "AppButton(",
            "SectionTitle(",
            "IconTile(",
            "HorizontalDivider(",
            "ForecastChart(",
            "MonthlyBarsChart(",
            "CategoryDonutChart(",
            "BudgetGauge(",
            "CategorySpendRow(",
            "DonutSlice(",
            "BarDatum(",
            "ForecastSeries(",
            "collectAsStateWithLifecycle",
            "rememberSaveable",
            "buildForecastBuckets(",
            "ensureContrast(",
            "categoryLabel(",
            "chargesLabel(",
            "compactCurrencyTotals(",
            "MoneyUtils.defaultCurrencyCode()",
            "percent_value",
            "cancel_reason_count",
            "stats_per_year_biggest"
        ).forEach { required ->
            assertTrue("Insights is missing $required", text.contains(required))
        }
    }

    @Test
    fun insightsKeepsAllAnalyticsLogicAndExports() {
        val text = source(insights)
        listOf(
            "BudgetGuardrail.forecast(",
            "BudgetGuardrail.stateFor(",
            "BudgetGuardrail.events(",
            "TrialGuard.trialsEndingSoon(",
            "TrialGuard.priceRises(",
            "TrialGuard.exposureByCurrency(",
            "TrialGuard.totalRiseByCurrency(",
            "CancellationSavings.summarize(",
            "rememberPaymentTimestampFormatter()",
            "SpendCalculator.byCategory(",
            "AnnualReport.primaryCurrency(",
            "AnnualReport.build(",
            "ShareReport.buildYearRecap(",
            "ExcelExport.MIME_TYPE",
            "ActivityResultContracts.CreateDocument(",
            "vm.exportExcel()",
            "vm.loadPriceSummary(",
            "vm.postMessage(UiMessage.ExcelExported)",
            "vm.postMessage(UiMessage.ExportFailed)",
            "Intent.ACTION_SEND",
            "renewals-report-"
        ).forEach { required ->
            assertTrue("Insights lost $required", text.contains(required))
        }
    }

    @Test
    fun insightsHasAccessibilitySummariesAndToolbarActions() {
        val text = source(insights)
        listOf(
            "a11y_forecast_summary",
            "a11y_monthly_bars_summary",
            "a11y_chart_summary",
            "a11y_budget_progress",
            "contentDescription",
            "R.string.open_label"
        ).forEach { required ->
            assertTrue("Insights is missing $required", text.contains(required))
        }
    }

    @Test
    fun chartComponentsUseTokensMotionAndAccessibilityWithoutRawValues() {
        val text = source(charts)
        val rawHex = Regex("0x[0-9A-Fa-f]{8}")
        assertEquals("raw ARGB hex in Charts", emptyList<String>(), rawHex.findAll(text).map { it.value }.toList())
        assertFalse("raw Color(0x...) in Charts", Regex("Color\\(0x").containsMatchIn(text))
        assertFalse("ad-hoc spring in Charts", Regex("spring\\(").containsMatchIn(text))
        assertFalse("ad-hoc tween in Charts", Regex("tween\\(").containsMatchIn(text))
        assertFalse("ellipsis in Charts", text.contains("TextOverflow.Ellipsis"))
        listOf(
            "RenewalTheme",
            "LocalReducedMotion",
            "Motion.",
            "Layout.touchTarget",
            "heightIn(min = Layout.touchTarget)",
            "clearAndSetSemantics",
            "LiveRegionMode",
            "FlowRow",
            "a11y_chart_selected",
            "forecast_range_pair",
            "percent_value",
            "buildForecastBuckets("
        ).forEach { required ->
            assertTrue("Charts is missing $required", text.contains(required))
        }
    }

    @Test
    fun segmentedControlWrapsLabelsAtTouchTargetHeight() {
        val text = source(inputs)
        val start = text.indexOf("fun AppSegmentedControl(")
        assertTrue("AppSegmentedControl missing", start >= 0)
        val end = text.indexOf("/** Simple inline label", start)
        val block = text.substring(start, if (end > start) end else text.length)
        assertTrue("Segmented items must keep 48dp target", block.contains("heightIn(min = Layout.touchTarget)"))
        assertTrue("Segmented labels must center/wrap", block.contains("TextAlign.Center"))
        assertFalse("Segmented labels must not ellipsize", block.contains("Ellipsis"))
    }

    @Test
    fun insightsStepSixStringsExistInEveryLocale() {
        val root = repositoryRoot()
        val resources = listOf(
            "percent_value",
            "cancel_reason_count",
            "forecast_range_pair",
            "compact_currency_pair",
            "stats_per_year_biggest",
            "a11y_forecast_summary",
            "a11y_monthly_bars_summary",
            "a11y_chart_selected"
        )
        locales.forEach { locale ->
            val xml = File(root, "app/src/main/res/$locale/strings.xml").readText()
            resources.forEach { name ->
                assertTrue("$locale is missing $name", xml.contains("name=\"$name\""))
            }
        }
    }
}
