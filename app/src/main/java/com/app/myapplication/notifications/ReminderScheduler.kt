package com.app.myapplication.notifications

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.app.myapplication.data.Backup
import com.app.myapplication.data.RenewalItem
import com.app.myapplication.domain.ReminderPlan
import java.time.Instant
import java.time.ZoneId
import java.util.concurrent.TimeUnit

object ReminderScheduler {
    const val KEY_ITEM_ID = "item_id"
    const val KEY_NAME = "name"
    const val KEY_COST_MINOR = "cost_minor"
    const val KEY_CURRENCY = "currency"
    const val KEY_CATEGORY = "category"
    const val KEY_DATE_EPOCH = "date_epoch"
    const val KEY_LEAD_DAYS = "lead_days"
    const val KEY_TRIGGER_MS = "trigger_ms"

    const val SNOOZE_SLOT = -1

    fun buildData(
        item: RenewalItem,
        leadDays: Int = item.reminderLeadDays,
        triggerMs: Long = 0L
    ): Data = Data.Builder()
        .putLong(KEY_ITEM_ID, item.id)
        .putString(KEY_NAME, item.name)
        .putLong(KEY_COST_MINOR, item.costMinor)
        .putString(KEY_CURRENCY, item.currencyCode)
        .putString(KEY_CATEGORY, item.category.name)
        .putLong(KEY_DATE_EPOCH, item.nextRenewalEpochDay)
        .putInt(KEY_LEAD_DAYS, leadDays)
        .putLong(KEY_TRIGGER_MS, triggerMs)
        .build()

    private fun enqueue(context: Context, item: RenewalItem, leadDays: Int, triggerMs: Long, delayMs: Long) {
        val req = OneTimeWorkRequestBuilder<ReminderWorker>()
            .setInitialDelay(delayMs.coerceAtLeast(0L), TimeUnit.MILLISECONDS)
            .setInputData(buildData(item, leadDays, triggerMs))
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
            .addTag(workTag(item.id))
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            slotUniqueName(item.id, leadDays),
            ExistingWorkPolicy.REPLACE,
            req
        )
    }

    /**
     * Schedules every lead-day reminder for [item] at the item's chosen local time.
     * Any previously scheduled slots / snoozes for the item are cancelled first so removed
     * lead days never fire stale work.
     */
    fun schedule(context: Context, item: RenewalItem) {
        WorkManager.getInstance(context).cancelAllWorkByTag(workTag(item.id))
        if (!isSchedulable(item)) return
        val now = Instant.now()
        val slots = ReminderPlan.plan(
            nextRenewal = item.nextRenewalDate,
            leadDays = item.reminderLeads,
            timeMinutes = item.reminderTimeMinutes,
            zone = ZoneId.systemDefault(),
            now = now,
            primaryLeadDays = item.reminderLeadDays
        )
        val nowMs = System.currentTimeMillis()
        slots.forEach { slot ->
            val triggerMs = slot.triggerAt.toEpochMilli()
            val delay = if (slot.immediate) 0L else (triggerMs - nowMs).coerceAtLeast(0L)
            enqueue(context, item, slot.leadDays, triggerMs, delay)
        }
    }

    /** Schedules a one-shot snooze reminder without disturbing the item's regular slots. */
    fun scheduleSnooze(context: Context, item: RenewalItem, days: Int) {
        if (!isSchedulable(item)) return
        val safeDays = days.coerceIn(1, 30)
        val nowMs = System.currentTimeMillis()
        val triggerMs = nowMs + safeDays * 24L * 60L * 60L * 1000L
        enqueue(context, item, SNOOZE_SLOT, triggerMs, triggerMs - nowMs)
    }

    /** Backwards-compatible helper: schedules a single explicit-delay reminder for [item]. */
    fun scheduleWithDelay(context: Context, item: RenewalItem, delayMs: Long) {
        if (!isSchedulable(item)) { cancel(context, item.id); return }
        val nowMs = System.currentTimeMillis()
        enqueue(context, item, SNOOZE_SLOT, nowMs + delayMs.coerceAtLeast(0L), delayMs)
    }

    fun cancel(context: Context, itemId: Long) {
        WorkManager.getInstance(context).cancelAllWorkByTag(workTag(itemId))
    }

    /**
     * Reconciliation used at boot and whenever reminders are rebuilt: stale work for
     * inactive/cancelled items is cancelled first, then each active item is scheduled.
     */
    fun rescheduleAll(context: Context, allItems: List<RenewalItem>) {
        allItems.forEach { item ->
            if (isSchedulable(item)) schedule(context, item) else cancel(context, item.id)
        }
    }

    fun isSchedulable(item: RenewalItem): Boolean =
        item.id > 0L && item.isActive && !item.isCancelled &&
            Backup.isValidEpochDay(item.nextRenewalEpochDay) &&
            item.costMinor in 0L..com.app.myapplication.domain.Validation.MAX_COST_MINOR

    fun uniqueName(itemId: Long): String = "reminder_$itemId"
    fun slotUniqueName(itemId: Long, leadDays: Int): String = "reminder_${itemId}_$leadDays"
    fun workTag(itemId: Long): String = "reminder_$itemId"
    const val ACTION_MARK_PAID = "com.app.myapplication.ACTION_MARK_PAID"
    const val ACTION_SNOOZE = "com.app.myapplication.ACTION_SNOOZE"
    const val ACTION_OPEN_ITEM = "com.app.myapplication.ACTION_OPEN_ITEM"
}
