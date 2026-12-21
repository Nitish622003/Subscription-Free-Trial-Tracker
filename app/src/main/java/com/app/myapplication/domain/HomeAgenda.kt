package com.app.myapplication.domain

import com.app.myapplication.data.RenewalItem
import java.time.LocalDate

/** Status filter used by the Home list/agenda. */
enum class HomeStatusFilter { ALL, ACTIVE, PAUSED, CANCELLED }

/** Ordering choices for the flat Home list. Agenda sections always remain date-ordered. */
enum class HomeSort { DATE, NAME, COST_HIGH_TO_LOW, COST_LOW_TO_HIGH }

/** Immutable Home query: text + status + categories + sort. Pure and JVM-testable. */
data class HomeQuery(
    val text: String = "",
    val status: HomeStatusFilter = HomeStatusFilter.ALL,
    val categories: Set<RenewalCategory> = emptySet(),
    val sort: HomeSort = HomeSort.DATE
) {
    val hasText: Boolean get() = text.isNotBlank()
    val hasCategoryFilter: Boolean get() = categories.isNotEmpty()
    val isFiltered: Boolean get() = hasText || status != HomeStatusFilter.ALL || hasCategoryFilter

    fun matches(item: RenewalItem): Boolean {
        val q = text.trim()
        val matchesText = q.isEmpty() || fuzzyContains(item.name, q) ||
            fuzzyContains(item.category.label, q) ||
            fuzzyContains(item.currencyCode, q)
        val matchesStatus = when (status) {
            HomeStatusFilter.ALL -> !item.isCancelled
            HomeStatusFilter.ACTIVE -> item.isActive
            HomeStatusFilter.PAUSED -> !item.isActive && !item.isCancelled
            HomeStatusFilter.CANCELLED -> item.isCancelled
        }
        val matchesCategory = categories.isEmpty() || item.category in categories
        return matchesText && matchesStatus && matchesCategory
    }

    /**
     * Case-insensitive substring first, then a forgiving fallback: every whitespace-separated
     * token must appear as a substring or as an in-order subsequence ("spfy" finds "Spotify").
     */
    private fun fuzzyContains(haystack: String, needle: String): Boolean {
        if (haystack.contains(needle, ignoreCase = true)) return true
        val h = haystack.lowercase()
        return needle.lowercase().split(Regex("\\s+")).filter { it.isNotEmpty() }.all { token ->
            h.contains(token) || token.isSubsequenceOf(h)
        }
    }

    private fun String.isSubsequenceOf(text: String): Boolean {
        var index = 0
        for (ch in text) {
            if (index < length && this[index] == ch) index++
            if (index == length) return true
        }
        return index == length
    }
}

enum class AgendaSection(val title: String) {
    OVERDUE("Overdue"),
    TODAY("Today"),
    NEXT_7_DAYS("Next 7 days"),
    NEXT_30_DAYS("Next 30 days"),
    LATER("Later"),
    PAUSED("Paused"),
    CANCELLED("Cancelled")
}

data class AgendaGroup(val section: AgendaSection, val items: List<RenewalItem>)

/** Pure Home ordering/grouping helpers. [today] is injectable for deterministic tests. */
object HomeAgenda {

    fun filter(items: List<RenewalItem>, query: HomeQuery): List<RenewalItem> =
        items.filter(query::matches)

    fun sort(items: List<RenewalItem>, sort: HomeSort): List<RenewalItem> = when (sort) {
        HomeSort.DATE -> items.sortedWith(compareBy<RenewalItem> { !it.isActive }.thenBy { it.nextRenewalEpochDay }.thenBy { it.name.lowercase() })
        HomeSort.NAME -> items.sortedWith(compareBy<RenewalItem> { it.name.lowercase() }.thenBy { it.nextRenewalEpochDay })
        HomeSort.COST_HIGH_TO_LOW -> items.sortedWith(compareByDescending<RenewalItem> { it.costMinor }.thenBy { it.nextRenewalEpochDay })
        HomeSort.COST_LOW_TO_HIGH -> items.sortedWith(compareBy<RenewalItem> { it.costMinor }.thenBy { it.nextRenewalEpochDay })
    }

    fun apply(items: List<RenewalItem>, query: HomeQuery): List<RenewalItem> = sort(filter(items, query), query.sort)

    fun sectionFor(item: RenewalItem, today: LocalDate): AgendaSection {
        if (item.isCancelled) return AgendaSection.CANCELLED
        if (!item.isActive) return AgendaSection.PAUSED
        val days = DateUtils.daysUntil(LocalDate.ofEpochDay(item.nextRenewalEpochDay), today)
        return when {
            days < 0 -> AgendaSection.OVERDUE
            days == 0L -> AgendaSection.TODAY
            days <= 7 -> AgendaSection.NEXT_7_DAYS
            days <= 30 -> AgendaSection.NEXT_30_DAYS
            else -> AgendaSection.LATER
        }
    }

    fun group(items: List<RenewalItem>, today: LocalDate = LocalDate.now()): List<AgendaGroup> =
        AgendaSection.entries.mapNotNull { section ->
            val sectionItems = items.filter { sectionFor(it, today) == section }
                .sortedWith(compareBy<RenewalItem> { it.nextRenewalEpochDay }.thenBy { it.name.lowercase() })
            sectionItems.takeIf { it.isNotEmpty() }?.let { AgendaGroup(section, it) }
        }
}
