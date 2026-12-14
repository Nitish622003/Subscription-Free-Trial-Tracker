package com.app.myapplication

import com.app.myapplication.data.RenewalItem
import com.app.myapplication.domain.CsvExport
import com.app.myapplication.domain.HomeAgenda
import com.app.myapplication.domain.HomeQuery
import com.app.myapplication.domain.HomeSort
import com.app.myapplication.domain.HomeStatusFilter
import com.app.myapplication.domain.Recurrence
import com.app.myapplication.domain.RenewalCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class V14ProductivityTest {

    private val today: LocalDate = LocalDate.of(2026, 7, 27)

    private fun item(
        name: String,
        days: Long,
        cost: Long = 0,
        category: RenewalCategory = RenewalCategory.SUBSCRIPTION,
        active: Boolean = true,
        currency: String = "USD"
    ) = RenewalItem(
        name = name,
        category = category,
        costMinor = cost,
        currencyCode = currency,
        startEpochDay = today.minusMonths(1).toEpochDay(),
        nextRenewalEpochDay = today.plusDays(days).toEpochDay(),
        recurrence = Recurrence.MONTHLY,
        isActive = active
    )

    @Test fun queryFiltersTextStatusAndCategoryAndSorts() {
        val items = listOf(
            item("Music", 10, cost = 1199),
            item("Music Pro", 2, cost = 1999),
            item("Video", 1, cost = 1549, category = RenewalCategory.OTHER),
            item("Paused Music", -1, cost = 999, active = false)
        )

        val music = HomeAgenda.apply(items, HomeQuery(text = "music"))
        assertEquals(listOf("Music Pro", "Music", "Paused Music"), music.map { it.name })

        val activeMusic = HomeAgenda.apply(items, HomeQuery(text = "music", status = HomeStatusFilter.ACTIVE))
        assertEquals(listOf("Music Pro", "Music"), activeMusic.map { it.name })

        val subscriptions = HomeAgenda.apply(items, HomeQuery(categories = setOf(RenewalCategory.SUBSCRIPTION), sort = HomeSort.COST_HIGH_TO_LOW))
        assertEquals(listOf("Music Pro", "Music", "Paused Music"), subscriptions.map { it.name })

        assertTrue(HomeQuery(text = "music", status = HomeStatusFilter.PAUSED).isFiltered)
        assertFalse(HomeQuery().isFiltered)
    }

    @Test fun agendaGroupsByDueWindow() {
        val items = listOf(
            item("Later", 45),
            item("Overdue", -2),
            item("Tomorrow", 1),
            item("Today", 0),
            item("Paused soon", 1, active = false),
            item("In month", 20),
            item("In week", 7)
        )
        val groups = HomeAgenda.group(items, today)
        assertEquals(
            listOf("Overdue", "Today", "Next 7 days", "Next 30 days", "Later", "Paused"),
            groups.map { it.section.title }
        )
        assertEquals(listOf("Tomorrow", "In week"), groups[2].items.map { it.name })
    }

    @Test fun csvEscapesAndGuardsFormulas() {
        val csv = CsvExport.export(
            listOf(
                item("=SUM(A1:A2)", 3, cost = 1299).copy(notes = "Line one, \"quoted\"\nLine two"),
                item("Plain", 4, cost = 0, category = RenewalCategory.TRIAL, active = false)
            )
        )
        val lines = csv.lines()
        assertEquals(CsvExport.HEADER.joinToString(","), lines[0])
        assertTrue(lines.any { it.contains("\"=SUM(A1:A2)\"") || it.contains("'=SUM(A1:A2)") })
        assertTrue(csv.contains("\"Line one, \"\"quoted\"\"\nLine two\""))
        assertTrue(csv.contains(",12.99,USD,2026-07-30,2026-06-27,"))
        assertTrue(csv.contains("TRIAL,MONTHLY,0.00,USD,2026-07-31"))
        assertTrue(csv.endsWith("\r\n"))
    }
}
