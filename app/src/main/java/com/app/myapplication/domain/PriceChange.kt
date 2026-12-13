package com.app.myapplication.domain

import com.app.myapplication.data.PriceHistoryItem

/** Pure price-change analytics over price-history rows. JVM-testable, no Android deps. */
object PriceChange {

    data class Summary(
        val itemId: Long,
        val currentMinor: Long,
        val previousMinor: Long?,
        val firstMinor: Long?,
        val changeMinor: Long,
        val firstChangeMinor: Long,
        val percentChangeFromPrevious: Double?,
        val percentChangeFromFirst: Double?
    ) {
        val hasIncreased: Boolean get() = changeMinor > 0L
        val hasDecreased: Boolean get() = changeMinor < 0L
        val hasChanged: Boolean get() = changeMinor != 0L
    }

    fun summarize(itemId: Long, history: List<PriceHistoryItem>): Summary {
        val sorted = history.filter { it.itemId == itemId }
            .sortedBy { it.recordedAtEpochMs }
        if (sorted.isEmpty()) {
            return Summary(itemId, 0L, null, null, 0L, 0L, null, null)
        }
        val current = sorted.last()
        val previous = if (sorted.size >= 2) sorted[sorted.size - 2] else null
        val first = sorted.first()
        val change = previous?.let { current.costMinor - it.costMinor } ?: 0L
        val firstChange = current.costMinor - first.costMinor
        return Summary(
            itemId = itemId,
            currentMinor = current.costMinor,
            previousMinor = previous?.costMinor,
            firstMinor = first.costMinor,
            changeMinor = change,
            firstChangeMinor = firstChange,
            percentChangeFromPrevious = percent(previous?.costMinor, change),
            percentChangeFromFirst = percent(first.costMinor, firstChange)
        )
    }

    fun detectIncrease(itemId: Long, history: List<PriceHistoryItem>): Summary =
        summarize(itemId, history)

    private fun percent(base: Long?, delta: Long): Double? {
        if (base == null || base == 0L) return null
        return delta.toDouble() * 100.0 / base.toDouble()
    }
}
