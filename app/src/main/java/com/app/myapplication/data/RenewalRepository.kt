package com.app.myapplication.data

import android.content.Context
import com.app.myapplication.domain.RenewalAnchor
import com.app.myapplication.domain.Validation
import com.app.myapplication.notifications.ReminderScheduler
import com.app.myapplication.widget.updateAllWidgets
import kotlinx.coroutines.flow.Flow

class RenewalRepository(
    context: Context,
    private val dao: RenewalDao = AppDatabase.getInstance(context).renewalDao(),
    private val priceHistoryDao: PriceHistoryDao = AppDatabase.getInstance(context).priceHistoryDao(),
    private val draftDao: DetectedDraftDao = AppDatabase.getInstance(context).detectedDraftDao()
) {
    private val appContext = context.applicationContext

    // v1.1: stamp sync identity + timestamp, and record price history when cost changes.
    private fun stamped(item: RenewalItem, nowMs: Long = System.currentTimeMillis()): RenewalItem =
        item.copy(
            clientId = item.clientId.ifEmpty { java.util.UUID.randomUUID().toString() },
            updatedAtEpochMs = nowMs
        )

    private suspend fun recordPriceIfChanged(before: RenewalItem?, after: RenewalItem) {
        if (before == null || before.costMinor != after.costMinor || before.currencyCode != after.currencyCode) {
            priceHistoryDao.insert(
                PriceHistoryItem(
                    itemId = after.id,
                    costMinor = after.costMinor,
                    currencyCode = after.currencyCode,
                    recordedAtEpochMs = after.updatedAtEpochMs.ifEmptyZero(System.currentTimeMillis())
                )
            )
        }
    }

    private fun Long.ifEmptyZero(fallback: Long): Long = if (this == 0L) fallback else this
    val items: Flow<List<RenewalItem>> = dao.observeAll()
    fun itemById(id: Long): Flow<RenewalItem?> = dao.observeById(id)
    suspend fun getById(id: Long): RenewalItem? = dao.getById(id)
    suspend fun add(item: RenewalItem): Long {
        val stampedItem = stamped(item)
        val id = dao.insert(stampedItem)
        val saved = stampedItem.copy(id = id)
        priceHistoryDao.insert(PriceHistoryItem(itemId = id, costMinor = saved.costMinor, currencyCode = saved.currencyCode, recordedAtEpochMs = saved.updatedAtEpochMs))
        ReminderScheduler.schedule(appContext, saved)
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
    suspend fun delete(item: RenewalItem) { dao.delete(item); priceHistoryDao.deleteForItem(item.id); ReminderScheduler.cancel(appContext, item.id); updateAllWidgets(appContext) }
    /** Writes [item] back verbatim under its existing id, used by undo after delete or mark paid. */
    suspend fun restore(item: RenewalItem, recordPriceHistory: Boolean = false) {
        dao.insertWithId(item)
        if (recordPriceHistory) {
            priceHistoryDao.insert(
                PriceHistoryItem(
                    itemId = item.id,
                    costMinor = item.costMinor,
                    currencyCode = item.currencyCode,
                    recordedAtEpochMs = System.currentTimeMillis()
                )
            )
        }
        if (item.isActive) ReminderScheduler.schedule(appContext, item) else ReminderScheduler.cancel(appContext, item.id)
        updateAllWidgets(appContext)
    }
    suspend fun deleteById(id: Long) { dao.deleteById(id); priceHistoryDao.deleteForItem(id); ReminderScheduler.cancel(appContext, id); updateAllWidgets(appContext) }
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
        dao.update(updated); if (active) ReminderScheduler.schedule(appContext, updated) else ReminderScheduler.cancel(appContext, item.id)
        updateAllWidgets(appContext)
    }
    suspend fun cancel(item: RenewalItem, reasonKey: String?) {
        val safeReason = reasonKey?.takeIf { it in com.app.myapplication.domain.CancellationSavings.ALL_REASONS }
        val updated = item.copy(
            isActive = false,
            cancelledAtEpochDay = java.time.LocalDate.now().toEpochDay(),
            cancelReason = safeReason,
            updatedAtEpochMs = System.currentTimeMillis()
        )
        dao.update(updated)
        ReminderScheduler.cancel(appContext, item.id)
        updateAllWidgets(appContext)
    }
    suspend fun markPaid(item: RenewalItem) {
        val advanced = RenewalAnchor.advance(item, item.nextRenewalDate)
        val updated = if (advanced == null) item.copy(isActive = false) else item.copy(nextRenewalEpochDay = RenewalAnchor.rollForward(item, advanced).toEpochDay())
        dao.update(updated); if (updated.isActive) ReminderScheduler.schedule(appContext, updated) else ReminderScheduler.cancel(appContext, item.id)
        updateAllWidgets(appContext)
    }
    suspend fun importAll(items: List<RenewalItem>) { items.forEach { add(it.copy(id = 0, clientId = "", updatedAtEpochMs = 0L)) }; updateAllWidgets(appContext) }
    suspend fun duplicate(item: RenewalItem): Long {
        val sourceName = Validation.cleanName(item.name).ifBlank { "Subscription" }
        val suffix = " copy"
        val copiedName = if (sourceName.length + suffix.length <= Validation.MAX_NAME_LEN) sourceName + suffix else (sourceName.take(Validation.MAX_NAME_LEN - suffix.length) + suffix)
        val copy = item.copy(id = 0, name = copiedName, clientId = "", updatedAtEpochMs = 0L)
        return add(copy)
    }
    suspend fun exportAll(): List<RenewalItem> = dao.getAllOnce()
    suspend fun rescheduleAll() { ReminderScheduler.rescheduleAll(appContext, dao.getActive()) }
    fun observePendingDrafts(): Flow<List<DetectedDraft>> = draftDao.observePending()
    fun observePendingDraftCount(): Flow<Int> = draftDao.observePendingCount()
    suspend fun insertDraft(draft: DetectedDraft): Long = draftDao.insert(draft)
    suspend fun setDraftStatus(id: Long, status: String) { draftDao.setStatus(id, status) }
    suspend fun deleteDraft(id: Long) { draftDao.delete(id) }
    suspend fun priceHistoryFor(itemId: Long): List<PriceHistoryItem> = priceHistoryDao.getForItem(itemId)
    fun observePriceHistory(itemId: Long) = priceHistoryDao.observeForItem(itemId)
    suspend fun snooze(item: RenewalItem, days: Int) {
        val updated = item.copy(nextRenewalEpochDay = item.nextRenewalDate.plusDays(days.toLong()).toEpochDay())
        dao.update(updated)
        ReminderScheduler.schedule(appContext, updated)
        updateAllWidgets(appContext)
    }
}