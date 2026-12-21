package com.app.myapplication.notifications

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.app.myapplication.data.Backup
import com.app.myapplication.data.RenewalItem
import com.app.myapplication.domain.DateUtils
import java.time.LocalTime
import java.time.ZoneId
import java.util.concurrent.TimeUnit

object ReminderScheduler {
    const val KEY_ITEM_ID = "item_id"
    const val KEY_NAME = "name"
    const val KEY_COST_MINOR = "cost_minor"
    const val KEY_CURRENCY = "currency"
    const val KEY_CATEGORY = "category"
    const val KEY_DATE_EPOCH = "date_epoch"

    fun buildData(item: RenewalItem): Data = Data.Builder()
        .putLong(KEY_ITEM_ID, item.id)
        .putString(KEY_NAME, item.name)
        .putLong(KEY_COST_MINOR, item.costMinor)
        .putString(KEY_CURRENCY, item.currencyCode)
        .putString(KEY_CATEGORY, item.category.name)
        .putLong(KEY_DATE_EPOCH, item.nextRenewalEpochDay)
        .build()

    fun scheduleWithDelay(context: Context, item: RenewalItem, delayMs: Long) {
        if (!isSchedulable(item)) { cancel(context, item.id); return }
        val req = OneTimeWorkRequestBuilder<ReminderWorker>()
            .setInitialDelay(delayMs.coerceAtLeast(0L), TimeUnit.MILLISECONDS)
            .setInputData(buildData(item))
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
            .addTag(workTag(item.id))
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(uniqueName(item.id), ExistingWorkPolicy.REPLACE, req)
    }

    fun schedule(context: Context, item: RenewalItem) {
        if (!isSchedulable(item)) { cancel(context, item.id); return }
        val triggerDate = DateUtils.reminderDate(item.nextRenewalDate, item.reminderLeadDays)
        val trigger = triggerDate.atTime(LocalTime.of(9, 0)).atZone(ZoneId.systemDefault()).toInstant()
        val delay = (trigger.toEpochMilli() - System.currentTimeMillis()).coerceAtLeast(0L)
        scheduleWithDelay(context, item, delay)
    }

    fun cancel(context: Context, itemId: Long) {
        WorkManager.getInstance(context).cancelUniqueWork(uniqueName(itemId))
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
    fun workTag(itemId: Long): String = "reminder_$itemId"
    const val ACTION_MARK_PAID = "com.app.myapplication.ACTION_MARK_PAID"
    const val ACTION_SNOOZE = "com.app.myapplication.ACTION_SNOOZE"
    const val ACTION_OPEN_ITEM = "com.app.myapplication.ACTION_OPEN_ITEM"
}
