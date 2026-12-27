package com.app.myapplication.data

import android.content.Context
import com.app.myapplication.domain.CancellationSavings
import com.app.myapplication.domain.Recurrence
import com.app.myapplication.domain.RenewalAnchor
import com.app.myapplication.domain.RenewalCategory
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
    private val draftDao: DetectedDraftDao = AppDatabase.getInstance(context).detectedDraftDao(),
    private val paymentDao: PaymentDao = AppDatabase.getInstance(context).paymentDao(),
    private val templateDao: CustomTemplateDao = AppDatabase.getInstance(context).customTemplateDao()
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
    val payments: Flow<List<PaymentRecord>> = paymentDao.observeAll()
    val templates: Flow<List<CustomTemplate>> = templateDao.observeAll()
    fun itemById(id: Long): Flow<RenewalItem?> = dao.observeById(id)
    suspend fun getById(id: Long): RenewalItem? = dao.getById(id)
    fun paymentHistoryFor(itemId: Long): Flow<List<PaymentRecord>> = paymentDao.observeForItem(itemId)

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

    /** Payment history is intentionally retained when an item is deleted (archive). */
    suspend fun delete(item: RenewalItem) {
        dao.delete(item)
        priceHistoryDao.deleteForItem(item.id)
        ReminderScheduler.cancel(appContext, item.id)
        updateAllWidgets(appContext)
    }

    suspend fun deleteMany(items: List<RenewalItem>) {
        items.forEach { item ->
            dao.delete(item)
            priceHistoryDao.deleteForItem(item.id)
            ReminderScheduler.cancel(appContext, item.id)
        }
        updateAllWidgets(appContext)
    }

    /** Writes [item] back under its existing id, used by undo after delete / mark paid / cancel. */
    suspend fun restore(item: RenewalItem, recordPriceHistory: Boolean = false) {
        restoreAll(listOf(item), recordPriceHistory)
    }

    /**
     * Erase all local content for the Data & Privacy screen: items, price history,
     * payment ledger, detected drafts and custom templates. Cached preferences
     * (theme, currency, lock) are deliberately preserved.
     */
    suspend fun eraseAllLocalData() {
        dao.getAllOnce().forEach { item -> ReminderScheduler.cancel(appContext, item.id) }
        dao.deleteAll()
        priceHistoryDao.deleteAll()
        paymentDao.deleteAll()
        draftDao.deleteAll()
        templateDao.deleteAll()
        updateAllWidgets(appContext)
    }

    /**
     * Restores one or more items under their original ids (undo). Options:
     * - [recordPriceHistory] re-creates the baseline row removed by a delete (and records price if changed)
     * - [deletePaymentIds] removes payment rows that were created by the action being undone
     */
    suspend fun restoreAll(
        items: List<RenewalItem>,
        recordPriceHistory: Boolean = false,
        deletePaymentIds: List<Long> = emptyList()
    ) {
        if (deletePaymentIds.isNotEmpty()) paymentDao.deleteByIds(deletePaymentIds)
        items.forEach { item ->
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
        }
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

    suspend fun cancel(item: RenewalItem, reasonKey: String?, note: String? = null) {
        val safeReason = reasonKey?.takeIf { it in CancellationSavings.ALL_REASONS }
        val cleanNote = note?.trim()
            ?.filter { !it.isISOControl() || it == '\n' || it == '\t' }
            ?.takeIf { it.isNotEmpty() }
        val updatedNotes = if (cleanNote == null) {
            item.notes
        } else {
            val existing = item.notes?.trim().orEmpty()
            val combined = if (existing.isEmpty()) cleanNote else "$existing\nCancel note: $cleanNote"
            Validation.cleanNotes(combined.take(Validation.MAX_NOTES_LEN))
        }
        val updated = stamped(
            item.copy(
                isActive = false,
                cancelledAtEpochDay = LocalDate.now().toEpochDay(),
                cancelReason = safeReason,
                notes = updatedNotes
            )
        )
        dao.update(updated)
        ReminderScheduler.cancel(appContext, item.id)
        updateAllWidgets(appContext)
    }

    suspend fun cancelMany(items: List<RenewalItem>, reasonKey: String? = null) {
        val today = LocalDate.now().toEpochDay()
        val safeReason = reasonKey?.takeIf { it in CancellationSavings.ALL_REASONS }
        items.forEach { item ->
            val updated = stamped(
                item.copy(isActive = false, cancelledAtEpochDay = today, cancelReason = safeReason)
            )
            dao.update(updated)
            ReminderScheduler.cancel(appContext, item.id)
        }
        updateAllWidgets(appContext)
    }

    suspend fun pauseMany(items: List<RenewalItem>) {
        items.forEach { item ->
            val updated = stamped(item.copy(isActive = false))
            dao.update(updated)
            ReminderScheduler.schedule(appContext, updated)
        }
        updateAllWidgets(appContext)
    }

    /** Advances the renewal and records an immutable payment row at the old due date. */
    suspend fun markPaid(item: RenewalItem): Long {
        val now = System.currentTimeMillis()
        val advanced = RenewalAnchor.advance(item, item.nextRenewalDate)
        val updated = stamped(
            if (advanced == null) item.copy(isActive = false)
            else item.copy(nextRenewalEpochDay = RenewalAnchor.rollForward(item, advanced).toEpochDay())
        )
        val recordId = paymentDao.insert(
            PaymentRecord(
                itemId = item.id,
                itemClientId = updated.clientId,
                itemName = item.name,
                amountMinor = item.costMinor,
                currencyCode = item.currencyCode,
                paidAtEpochMs = now,
                dueEpochDay = item.nextRenewalEpochDay
            )
        )
        dao.update(updated)
        ReminderScheduler.schedule(appContext, updated)
        updateAllWidgets(appContext)
        return recordId
    }

    suspend fun markPaidMany(items: List<RenewalItem>): List<Long> =
        items.filter { it.isActive && !it.isCancelled }.map { markPaid(it) }

    /** Legacy add-all import kept for callers that merge item rows only. */
    suspend fun importAll(items: List<RenewalItem>) {
        items.forEach { add(it.copy(id = 0, clientId = "", updatedAtEpochMs = 0L)) }
        updateAllWidgets(appContext)
    }

    data class ImportStats(val added: Int, val updated: Int, val skipped: Int)

    /** Full replace: clears current data and restores the backup (items, history, templates). */
    suspend fun replaceAll(
        importedItems: List<RenewalItem>,
        importedPayments: List<PaymentRecord>,
        importedTemplates: List<CustomTemplate>
    ): Int {
        val previous = dao.getAllOnce()
        dao.deleteAll()
        priceHistoryDao.deleteAll()
        paymentDao.deleteAll()
        templateDao.deleteAll()
        previous.forEach { ReminderScheduler.cancel(appContext, it.id) }
        val clientToId = HashMap<String, Long>()
        val nameToId = HashMap<String, Long>()
        importedItems.forEach { imp ->
            val id = add(imp.copy(id = 0, updatedAtEpochMs = 0L))
            if (imp.clientId.isNotBlank()) clientToId[imp.clientId] = id
            nameToId.putIfAbsent(imp.name.lowercase(), id)
        }
        importedPayments.forEach { p ->
            val resolved = clientToId[p.itemClientId] ?: nameToId[p.itemName.lowercase()] ?: 0L
            paymentDao.insert(p.copy(id = 0, itemId = resolved))
        }
        importedTemplates.forEach { templateDao.insert(it.copy(id = 0)) }
        updateAllWidgets(appContext)
        return importedItems.size
    }

    /** Merge: updates matching clientIds when newer, adds new rows, skips duplicates. */
    suspend fun mergeAll(
        importedItems: List<RenewalItem>,
        importedPayments: List<PaymentRecord>,
        importedTemplates: List<CustomTemplate>
    ): ImportStats {
        val existing = dao.getAllOnce()
        val byClient = existing.filter { it.clientId.isNotBlank() }.associateBy { it.clientId }.toMutableMap()
        val keys = existing.map { Backup.duplicateKey(it) }.toMutableSet()
        val clientToId = existing.filter { it.clientId.isNotBlank() }.associate { it.clientId to it.id }.toMutableMap()
        val nameToId = HashMap<String, Long>()
        existing.forEach { nameToId.putIfAbsent(it.name.lowercase(), it.id) }
        var added = 0
        var updated = 0
        var skipped = 0
        importedItems.forEach { imp ->
            val match = imp.clientId.takeIf { it.isNotBlank() }?.let { byClient[it] }
            if (match != null) {
                clientToId[imp.clientId] = match.id
                nameToId.putIfAbsent(imp.name.lowercase(), match.id)
                if (imp.updatedAtEpochMs > match.updatedAtEpochMs) {
                    val stampedItem = stamped(imp.copy(id = match.id))
                    dao.update(stampedItem)
                    recordPriceIfChanged(match, stampedItem)
                    ReminderScheduler.schedule(appContext, stampedItem)
                    updated++
                } else {
                    skipped++
                }
            } else {
                val key = Backup.duplicateKey(imp)
                val keyMatch = existing.firstOrNull { Backup.duplicateKey(it) == key }
                if (!keys.add(key)) {
                    skipped++
                    if (keyMatch != null) {
                        nameToId.putIfAbsent(imp.name.lowercase(), keyMatch.id)
                        if (imp.clientId.isNotBlank()) clientToId[imp.clientId] = keyMatch.id
                    }
                } else {
                    val toAdd = imp.copy(id = 0, updatedAtEpochMs = 0L)
                    val id = add(toAdd)
                    added++
                    if (imp.clientId.isNotBlank()) {
                        clientToId[imp.clientId] = id
                        byClient[imp.clientId] = toAdd.copy(id = id)
                    }
                    nameToId.putIfAbsent(imp.name.lowercase(), id)
                }
            }
        }
        val seenPayments = paymentDao.getAll()
            .map { "${it.itemId}|${it.paidAtEpochMs}|${it.amountMinor}|${it.currencyCode}" }
            .toMutableSet()
        importedPayments.forEach { p ->
            val resolved = clientToId[p.itemClientId] ?: nameToId[p.itemName.lowercase()] ?: 0L
            val key = "$resolved|${p.paidAtEpochMs}|${p.amountMinor}|${p.currencyCode}"
            if (seenPayments.add(key)) paymentDao.insert(p.copy(id = 0, itemId = resolved))
        }
        val seenTemplates = templateDao.getAll()
            .map { it.name.lowercase() + "|" + it.costMinor + "|" + it.currencyCode }
            .toMutableSet()
        importedTemplates.forEach { t ->
            val key = t.name.lowercase() + "|" + t.costMinor + "|" + t.currencyCode
            if (seenTemplates.add(key)) templateDao.insert(t.copy(id = 0))
        }
        updateAllWidgets(appContext)
        return ImportStats(added, updated, skipped)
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
    suspend fun exportAllPriceHistory(): List<PriceHistoryItem> = priceHistoryDao.getAll()
    suspend fun exportAllPayments(): List<PaymentRecord> = paymentDao.getAll()
    suspend fun exportAllTemplates(): List<CustomTemplate> = templateDao.getAll()

    suspend fun addTemplate(template: CustomTemplate): Long = templateDao.insert(
        template.copy(
            id = 0,
            name = Validation.cleanName(template.name).take(Validation.MAX_NAME_LEN),
            createdAtEpochMs = template.createdAtEpochMs.takeIf { it > 0L } ?: System.currentTimeMillis()
        )
    )

    suspend fun deleteTemplate(id: Long) { templateDao.deleteById(id) }

    /** Cancels work for inactive/cancelled rows and schedules every active one. */
    suspend fun rescheduleAll() = ReminderScheduler.rescheduleAll(appContext, dao.getAllOnce())

    fun observePendingDrafts(): Flow<List<DetectedDraft>> = draftDao.observePending()
    fun observePendingDraftCount(): Flow<Int> = draftDao.observePendingCount()
    suspend fun insertDraft(draft: DetectedDraft): Long = draftDao.insert(draft)
    suspend fun setDraftStatus(id: Long, status: String) { draftDao.setStatus(id, status) }
    suspend fun deleteDraft(id: Long) { draftDao.delete(id) }
    suspend fun priceHistoryFor(itemId: Long): List<PriceHistoryItem> = priceHistoryDao.getForItem(itemId)
    fun observePriceHistory(itemId: Long): Flow<List<PriceHistoryItem>> = priceHistoryDao.observeForItem(itemId)

    /**
     * First-run showcase ledger mirroring the Stitch flagship mocks: two bills due
     * today (Netflix, iCloud+), Figma / 1Password / ChatGPT Plus inside the week,
     * an overdue Adobe CC, a Spotify free trial converting in two days, three
     * cancelled plans totalling $53.97/mo saved, ten Netflix payments ($154.90
     * spent to date) and the two saved drafts (Midjourney, Linear Plus). Dates are
     * relative to [today] so the Home agenda matches the mock on any install day.
     * Returns false without touching anything when the ledger is not empty.
     */
    suspend fun seedShowcaseDataIfEmpty(today: LocalDate = LocalDate.now()): Boolean {
        if (dao.getAllOnce().isNotEmpty()) return false
        val nowMs = System.currentTimeMillis()
        fun day(date: LocalDate): Long = date.toEpochDay()
        fun item(
            name: String,
            category: RenewalCategory,
            costMinor: Long,
            recurrence: Recurrence,
            start: LocalDate,
            next: LocalDate,
            payment: String = "Apple Pay",
            active: Boolean = true,
            cancelledAt: LocalDate? = null,
            reason: String? = null,
            notes: String? = null
        ) = RenewalItem(
            name = name,
            category = category,
            costMinor = costMinor,
            currencyCode = "USD",
            startEpochDay = day(start),
            nextRenewalEpochDay = day(next),
            recurrence = recurrence,
            reminderLeadDays = 2,
            isActive = active,
            notes = notes,
            cancelledAtEpochDay = cancelledAt?.let { day(it) },
            cancelReason = reason,
            paymentMethod = payment
        )

        val netflixId = add(
            item(
                name = "Netflix",
                category = RenewalCategory.ENTERTAINMENT,
                costMinor = 1549L,
                recurrence = Recurrence.MONTHLY,
                start = today.minusMonths(33),
                next = today,
                notes = "Standard HD"
            )
        )
        val netflixClientId = dao.getById(netflixId)?.clientId.orEmpty()
        val payments = (9 downTo 0).map { monthsAgo ->
            val due = today.minusMonths(monthsAgo.toLong())
            PaymentRecord(
                itemId = netflixId,
                itemClientId = netflixClientId,
                itemName = "Netflix",
                amountMinor = 1549L,
                currencyCode = "USD",
                paidAtEpochMs = due.toEpochDay() * 86_400_000L + 9L * 3_600_000L,
                dueEpochDay = day(due)
            )
        }
        paymentDao.insertAll(payments)

        add(item("iCloud+", RenewalCategory.CLOUD_STORAGE, 299L, Recurrence.MONTHLY, today.minusMonths(14), today))
        add(item("Figma", RenewalCategory.PRODUCTIVITY, 1500L, Recurrence.MONTHLY, today.minusMonths(8), today.plusDays(3)))
        add(item("1Password", RenewalCategory.SECURITY, 3588L, Recurrence.YEARLY, today.minusMonths(7), today.plusDays(5)))
        add(item("ChatGPT Plus", RenewalCategory.AI_ASSISTANT, 2000L, Recurrence.MONTHLY, today.minusMonths(4), today.plusDays(6)))
        add(
            item(
                name = "Spotify Premium",
                category = RenewalCategory.TRIAL,
                costMinor = 1199L,
                recurrence = Recurrence.ONE_TIME,
                start = today.minusDays(12),
                next = today.plusDays(2),
                payment = "Visa Card"
            )
        )
        // One-time so the overdue pass shows on Home without inflating monthly spend totals.
        add(item("Adobe CC", RenewalCategory.PHOTOGRAPHY, 2299L, Recurrence.ONE_TIME, today.minusMonths(11), today.minusDays(2)))

        add(
            item(
                name = "Adobe Creative Cloud",
                category = RenewalCategory.PHOTOGRAPHY,
                costMinor = 2299L,
                recurrence = Recurrence.MONTHLY,
                start = LocalDate.of(2025, 11, 18),
                next = LocalDate.of(2026, 11, 18),
                active = false,
                cancelledAt = LocalDate.of(2026, 11, 18),
                reason = CancellationSavings.REASON_SWITCHED
            )
        )
        add(
            item(
                name = "Hulu No-Ads",
                category = RenewalCategory.ENTERTAINMENT,
                costMinor = 1799L,
                recurrence = Recurrence.MONTHLY,
                start = LocalDate.of(2025, 10, 4),
                next = LocalDate.of(2026, 10, 4),
                active = false,
                cancelledAt = LocalDate.of(2026, 10, 4),
                reason = CancellationSavings.REASON_NOT_USED
            )
        )
        add(
            item(
                name = "Headspace",
                category = RenewalCategory.HEALTH,
                costMinor = 1299L,
                recurrence = Recurrence.MONTHLY,
                start = LocalDate.of(2025, 9, 12),
                next = LocalDate.of(2026, 9, 12),
                active = false,
                cancelledAt = LocalDate.of(2026, 9, 12),
                reason = CancellationSavings.REASON_TOO_EXPENSIVE
            )
        )

        insertDraft(
            DetectedDraft(
                title = "Midjourney",
                text = "Monthly \u00b7 Productivity & AI",
                sourcePackage = "com.android.systemui",
                parsedName = "Midjourney",
                parsedCostMinor = 1000L,
                parsedCurrencyCode = "USD",
                parsedEpochDay = day(today.plusDays(7)),
                createdAtEpochMs = nowMs - 2L * 60_000L
            )
        )
        insertDraft(
            DetectedDraft(
                title = "Linear Plus",
                text = "Free trial \u00b7 Monthly",
                sourcePackage = "",
                parsedName = "Linear Plus",
                parsedCostMinor = 800L,
                parsedCurrencyCode = "USD",
                parsedEpochDay = day(today.plusDays(14)),
                createdAtEpochMs = nowMs - 86_400_000L
            )
        )
        updateAllWidgets(appContext)
        return true
    }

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
