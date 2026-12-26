package com.app.myapplication

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Step 7 (Calendar flow) contracts: the migrated calendar screen consumes only
 * `ui/theme` + `ui/components`, drops the decorative progress bar for a factual
 * month summary, keeps 48dp day/navigation targets and localized TalkBack dates,
 * replaces the custom dialog with a stock Material 3 month/year dialog, renders
 * agenda occurrences through [ListRow], and keeps every occurrence/summary/bulk
 * selection contract.
 */
class LayerSevenCalendarTest {

    private val calendar = "app/src/main/java/com/app/myapplication/ui/screens/CalendarScreen.kt"
    private val listRow = "app/src/main/java/com/app/myapplication/ui/components/ListRow.kt"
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
    fun calendarUsesLayerOneTokensAndComponentsOnly() {
        val text = source(calendar)
        listOf(
            "ui.design.components",
            "ui.design.icons",
            "ui.design.effects",
            "ui.design.theme"
        ).forEach { legacy ->
            assertFalse("Calendar still imports legacy $legacy", text.contains("import com.app.myapplication.$legacy"))
        }
        assertTrue("Calendar must consume ui.theme", text.contains("import com.app.myapplication.ui.theme."))
        assertTrue("Calendar must consume ui.components", text.contains("import com.app.myapplication.ui.components."))

        val rawHex = Regex("0x[0-9A-Fa-f]{8}")
        assertEquals("raw ARGB hex in Calendar", emptyList<String>(), rawHex.findAll(text).map { it.value }.toList())
        assertFalse("raw Color(0x...) in Calendar", Regex("Color\\(0x").containsMatchIn(text))
        listOf(
            "\" · \"",
            "\" \\u00B7 \"",
            "\"USD\"",
            "TextOverflow.Ellipsis",
            "String.format(",
            " + \"%\""
        ).forEach { forbidden ->
            assertFalse("Calendar still contains $forbidden", text.contains(forbidden))
        }
    }

    @Test
    fun calendarHasNoLegacyControlsHapticsOrAdHocMotion() {
        val text = source(calendar)
        listOf(
            "AppTheme.",
            "AppThemeFamily",
            "SYSTEM_GLASS",
            "GlassCard(",
            "GlassTopBar(",
            "GlassSheet(",
            "HeroSurface(",
            "AppChip(",
            "Ios",
            "ui.window.Dialog",
            "LocalHapticFeedback",
            "HapticFeedbackType",
            "animateFloatAsState",
            "graphicsLayer",
            "RenewalListCard(",
            "collectAsState()"
        ).forEach { forbidden ->
            assertFalse("Calendar still contains $forbidden", text.contains(forbidden))
        }
        assertFalse("ad-hoc spring in Calendar", Regex("spring\\(").containsMatchIn(text))
        assertFalse("ad-hoc tween in Calendar", Regex("tween\\(").containsMatchIn(text))
    }

    @Test
    fun calendarReplacesDecorativeProgressWithFactualMonthSummary() {
        val text = source(calendar)
        listOf(
            "monthProgress",
            "31f",
            "height(3.dp)",
            "LinearProgressIndicator",
            "CircularProgressIndicator",
            "fillMaxWidth(monthProgress)"
        ).forEach { forbidden ->
            assertFalse("Calendar still contains $forbidden", text.contains(forbidden))
        }
        listOf(
            "calendar_month_count",
            "calendar_empty_month",
            "calendar_month_total",
            "calendar_no_paid",
            "compactCurrencyTotals(",
            "summary.byDay",
            "summary.totalMinorByCurrency"
        ).forEach { required ->
            assertTrue("Calendar is missing $required", text.contains(required))
        }
    }

    @Test
    fun calendarKeepsDomainGridSwipeAndLocalizedDaySemantics() {
        val text = source(calendar)
        listOf(
            "CalendarDayCell(",
            "heightIn(min = Layout.touchTarget)",
            "heightIn(min = Layout.touchTarget - Spacing.xxs)",
            "pointerInput(month)",
            "detectHorizontalDragGestures",
            "onSwipeMonth(1L)",
            "onSwipeMonth(-1L)",
            "DayOfWeek.SUNDAY",
            "month.lengthOfMonth()",
            "DateUtils.daysUntil",
            "rememberDateFormatter(\"EEEE, d MMMM yyyy\")",
            "contentDescription = description",
            "itemsLabel(",
            "MoneyUtils.format",
            "R.string.meta_pair",
            "R.string.a11y_card_summary",
            "R.string.calendar_urgent_dot",
            "R.string.calendar_prev_month",
            "R.string.calendar_next_month",
            "AppIconButton(",
            "AppIconButtonStyle.TONAL",
            "renewalPressScale",
            "RenewalTheme.haptics",
            "HapticSemantic.Selection"
        ).forEach { required ->
            assertTrue("Calendar is missing $required", text.contains(required))
        }
        assertFalse("day cells must not use fixed aspect ratio", text.contains("aspectRatio("))
        val touchTargets = Regex("heightIn\\(min = Layout\\.touchTarget").findAll(text).count()
        assertTrue("Calendar must enforce 48dp minimum targets on day and chrome cells", touchTargets >= 3)
    }

    @Test
    fun monthPickerUsesMaterialDialogAndLocalizedMonths() {
        val text = source(calendar)
        listOf(
            "private fun MonthYearPickerDialog(",
            "AlertDialog(",
            "FlowRow(",
            "AppFilterChip(",
            "calendar_month_picker",
            "calendar_prev_year",
            "calendar_next_year",
            "rememberDateFormatter(\"MMM\")",
            "(1..12)",
            "rememberSaveable(initial)",
            "verticalScroll(rememberScrollState())",
            "R.string.cancel_label"
        ).forEach { required ->
            assertTrue("Month picker is missing $required", text.contains(required))
        }
        assertFalse("Month picker must not use the custom Dialog host", text.contains("ui.window.Dialog"))
    }

    @Test
    fun agendaUsesListRowAndSharedBulkSelectionBar() {
        val text = source(calendar)
        listOf(
            "ListRow(",
            "BulkSelectionBar(",
            "rememberBulkSelectionState()",
            "bulk.prune(",
            "bulk.start(",
            "bulk.toggle(",
            "bulk.selectedIds",
            "vm.markPaid(",
            "R.string.mark_paid",
            "titleMaxLines = Int.MAX_VALUE",
            "subtitleMaxLines = Int.MAX_VALUE",
            "Checkbox(checked = selected, onCheckedChange = null)",
            "UrgencyPill(item)",
            "onLongClick = { onStartSelection(item.id) }"
        ).forEach { required ->
            assertTrue("Calendar agenda is missing $required", text.contains(required))
        }

        val row = source(listRow)
        listOf(
            "onLongClick: (() -> Unit)? = null",
            "selected: Boolean = false",
            "titleMaxLines: Int = 2",
            "subtitleMaxLines: Int = 2",
            "combinedClickable(",
            "HapticSemantic.LongPress",
            "this.selected = true",
            "heightIn(min = minHeight)"
        ).forEach { required ->
            assertTrue("ListRow is missing $required", row.contains(required))
        }
    }

    @Test
    fun calendarKeepsDomainOccurrenceRecurrenceAndSummaryLogic() {
        val text = source(calendar)
        listOf(
            "CalendarOccurrences.summarize(items, month)",
            "summary.byDay",
            "summary.totalMinorByCurrency",
            "summary.repeats",
            "monthEpochDay",
            "selectedEpochDay",
            "showMonthPicker",
            "rememberSaveable",
            "YearMonth.from(LocalDate.ofEpochDay(monthEpochDay))",
            "today.withDayOfMonth(1)",
            "R.string.calendar_repeat_row",
            "R.string.calendar_repeats_title",
            "R.string.calendar_empty_day",
            "onOpenItem",
            "onOpenInsights",
            "val items by vm.items.collectAsStateWithLifecycle()",
            "collectAsStateWithLifecycle"
        ).forEach { required ->
            assertTrue("Calendar lost $required", text.contains(required))
        }
    }

    @Test
    fun calendarAvoidsClippingAt360dpAndLargeFontScale() {
        val text = source(calendar)
        assertFalse("day cells must not use fixed aspect ratio", text.contains("aspectRatio("))
        assertFalse("Calendar must not re-add a fixed-height progress bar", text.contains("height(3.dp)"))
        val dayStart = text.indexOf("private fun CalendarDayCell(")
        assertTrue("CalendarDayCell missing", dayStart >= 0)
        val dayEnd = text.indexOf("private fun RepeatsSection(", dayStart)
        val dayBlock = text.substring(dayStart, if (dayEnd > dayStart) dayEnd else text.length)
        assertTrue("day cells must grow from a 48dp minimum", dayBlock.contains("heightIn(min = Layout.touchTarget)"))
        assertFalse("day cells must not clip with fixed aspect ratio", dayBlock.contains("aspectRatio("))
        assertFalse("day cells must not clip day numbers with ellipsis", dayBlock.contains("Ellipsis"))

        val dialogStart = text.indexOf("private fun MonthYearPickerDialog(")
        assertTrue("MonthYearPickerDialog missing", dialogStart >= 0)
        val dialogBlock = text.substring(dialogStart)
        assertTrue(
            "Month picker content must scroll rather than clip at large font scale",
            dialogBlock.contains("verticalScroll(rememberScrollState())")
        )
        assertFalse("Month picker must not use fixed aspect ratio tiles", dialogBlock.contains("aspectRatio("))
    }

    @Test
    fun calendarStepSevenStringsExistInEveryLocale() {
        val root = repositoryRoot()
        val requiredStrings = listOf(
            "calendar_month_picker",
            "calendar_title",
            "calendar_prev_month",
            "calendar_next_month",
            "calendar_today",
            "calendar_month_total",
            "calendar_empty_day",
            "calendar_empty_month",
            "calendar_no_paid",
            "calendar_urgent_dot",
            "calendar_paused_note",
            "calendar_day_selected",
            "calendar_repeats_title",
            "calendar_repeat_row",
            "calendar_prev_year",
            "calendar_next_year"
        )
        locales.forEach { locale ->
            val xml = File(root, "app/src/main/res/$locale/strings.xml").readText()
            requiredStrings.forEach { name ->
                assertTrue("$locale is missing $name", xml.contains("name=\"$name\""))
            }
            assertTrue("$locale is missing calendar_month_count", xml.contains("name=\"calendar_month_count\""))
            assertTrue("$locale calendar_month_count lost its count arg", xml.contains("%1\$d"))
        }
    }
}
