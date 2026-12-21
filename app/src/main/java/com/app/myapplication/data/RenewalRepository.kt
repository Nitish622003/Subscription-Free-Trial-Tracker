package com.app.myapplication.data

import android.content.Context
import com.app.myapplication.domain.CancellationSavings
import com.app.myapplication.domain.RenewalAnchor
import com.app.myapplication.domain.Validation
import com.app.myapplication.notifications.ReminderScheduler
import com.app.myapplication.widget.updateAllWidgets
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.util.UUID

class RenewalRepository(
    context: Context,
    private val dao: RenewalDao = AppDatabase.getInstance(context).renewalDao(),
    private val priceHistoryDao: PriceHistoryDao = AppDatabase.getInstance(context).priceHistoryDao(),
    private val draftDao: DetectedDraftDao = AppDatabase.getInstance(context).detectedDraftDao()
) {
    private val appContext = context.applicationContext

    /**
     * Single stamping helper for every write path: assigns a stable sync identity when
     * missing and always refreshes [RenewalItem.updatedAtEpochMs] for last-write-wins merge.
     * Monotonic within the process so two rapid edits never share a timestamp.
     */
    private val stampLock = Any()
    private var lastStampMs = 0L
    private fun stamped(item: RenewalItem, nowMs: Long = System.currentTimeMillis()): RenewalItem {
        val stamp = synchronized(stampLock) {
            val next = if (nowMs > lastStampMs) nowMs else lastStampMs + 1L
            lastStampMs = next
            next
        }
        return item.copy(
            clientId = item.clientId.ifBlank { UUID.randomUUID().toString() },
            updatedAtEpochMs = stamp
        )
    }

    private suspend fun recordPriceIfChanged(before: RenewalItem?, after: RenewalItem) {
        if (before == null || before.costMinor != after.costMinor || before.currencyCode != after.currencyCode) {
            priceHistoryDao.insert(
                PriceHistoryItem(
                    itemId = after.id,
                    costMinor = after.costMinor,
                    currencyCode = after.currencyCode,
                    recordedAtEpochMs = after.updatedAtEpochMs
                )
            )
        }
    }

    val items: Flow<List<RenewalItem>> = dao.observeAll()
    fun itemById(id: Long): Flow<RenewalItem?> = dao.observeById(id)
    suspend fun getById(id: Long): RenewalItem? = dao.getById(id)

    suspend fun add(item: RenewalItem): Long {
        val stampedItem = stamped(item)
        val id = dao.insert(stampedItem)
        priceHistoryDao.insert(
            PriceHistoryItem(
                itemId = id,
                costMinor = stampedItem.costMinor,
                currencyCode = stampedItem.currencyCode,
                recordedAtEpochMs = stampedItem.updatedAtEpochMs
            )
        )
        ReminderScheduler.schedule(appContext, stampedItem.copy(id = id))
        updateAllWidgets(appContext)
        return id
    }

    suspend fun update(item: RenewalItem) {
        val before = dao.getById(item.id)
        val stampedItem = stamped(item)
        dao.update(stampedItem)
        recordPriceIfChanged(before, stampedItem)
        ReminderScheduler.schedule(appContext, stampedItem)
        updateAllWidgets(appContext)
    }

    suspend fun delete(item: RenewalItem) {
        dao.delete(item)
        priceHistoryDao.deleteForItem(item.id)
        ReminderScheduler.cancel(appContext, item.id)
        updateAllWidgets(appContext)
    }

    /** Writes [item] back under its existing id, used by undo after delete / mark paid / cancel. */
    suspend fun restore(item: RenewalItem, recordPriceHistory: Boolean = false) {
        val restored = stamped(item)
        dao.insertWithId(restored)
        if (recordPriceHistory) {
            priceHistoryDao.insert(
                PriceHistoryItem(
                    itemId = restored.id,
                    costMinor = restored.costMinor,
                    currencyCode = restored.currencyCode,
                    recordedAtEpochMs = restored.updatedAtEpochMs
                )
            )
        }
        ReminderScheduler.schedule(appContext, restored)
        updateAllWidgets(appContext)
    }

    suspend fun deleteById(id: Long) {
        dao.deleteById(id)
        priceHistoryDao.deleteForItem(id)
        ReminderScheduler.cancel(appContext, id)
        updateAllWidgets(appContext)
    }

    suspend fun setActive(item: RenewalItem, active: Boolean) {
        val updated = if (active) {
            item.copy(
                isActive = true,
                cancelledAtEpochDay = null,
                cancelReason = null,
                nextRenewalEpochDay = RenewalAnchor.rollForward(item, item.nextRenewalDate).toEpochDay()
            )
        } else {
            item.copy(isActive = false)
        }
        val stampedUpdate = stamped(updated)
        dao.update(stampedUpdate)
        ReminderScheduler.schedule(appContext, stampedUpdate)
        updateAllWidgets(appContext)
    }

    suspend fun cancel(item: RenewalItem, reasonKey: String?) {
        val safeReason = reasonKey?.takeIf { it in CancellationSavings.ALL_REASONS }
        val updated = stamped(
            item.copy(
                isActive = false,
                cancelledAtEpochDay = LocalDate.now().toEpochDay(),
                cancelReason = safeReason
            )
        )
        dao.update(updated)
        ReminderScheduler.cancel(appContext, item.id)
        updateAllWidgets(appContext)
    }

    suspend fun markPaid(item: RenewalItem) {
        val advanced = RenewalAnchor.advance(item, item.nextRenewalDate)
        val updated = stamped(
            if (advanced == null) item.copy(isActive = false)
            else item.copy(nextRenewalEpochDay = RenewalAnchor.rollForward(item, advanced).toEpochDay())
        )
        dao.update(updated)
        ReminderScheduler.schedule(appContext, updated)
        updateAllWidgets(appContext)
    }

    suspend fun importAll(items: List<RenewalItem>) {
        items.forEach { add(it.copy(id = 0, clientId = "", updatedAtEpochMs = 0L)) }
        updateAllWidgets(appContext)
    }

    suspend fun duplicate(item: RenewalItem): Long {
        val sourceName = Validation.cleanName(item.name).ifBlank { "Subscription" }
        val suffix = " copy"
        val copiedName = if (sourceName.length + suffix.length <= Validation.MAX_NAME_LEN) {
            sourceName + suffix
        } else {
            sourceName.take(Validation.MAX_NAME_LEN - suffix.length) + suffix
        }
        val copy = item.copy(id = 0, name = copiedName, clientId = "", updatedAtEpochMs = 0L)
        return add(copy)
    }

    suspend fun exportAll(): List<RenewalItem> = dao.getAllOnce()

    /** Cancels work for inactive/cancelled rows and schedules every active one. */
    suspend fun rescheduleAll() = ReminderScheduler.rescheduleAll(appContext, dao.getAllOnce())

    fun observePendingDrafts(): Flow<List<DetectedDraft>> = draftDao.observePending()
    fun observePendingDraftCount(): Flow<Int> = draftDao.observePendingCount()
    suspend fun insertDraft(draft: DetectedDraft): Long = draftDao.insert(draft)
    suspend fun setDraftStatus(id: Long, status: String) { draftDao.setStatus(id, status) }
    suspend fun deleteDraft(id: Long) { draftDao.delete(id) }
    suspend fun priceHistoryFor(itemId: Long): List<PriceHistoryItem> = priceHistoryDao.getForItem(itemId)
    fun observePriceHistory(itemId: Long): Flow<List<PriceHistoryItem>> = priceHistoryDao.observeForItem(itemId)

    suspend fun snooze(item: RenewalItem, days: Int) {
        val safeDays = days.coerceIn(1, 30)
        val updated = stamped(
            item.copy(nextRenewalEpochDay = item.nextRenewalDate.plusDays(safeDays.toLong()).toEpochDay())
        )
        dao.update(updated)
        ReminderScheduler.schedule(appContext, updated)
        updateAllWidgets(appContext)
    }
}
