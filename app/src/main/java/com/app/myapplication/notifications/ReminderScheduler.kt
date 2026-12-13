package com.app.myapplication.notifications

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.app.myapplication.data.RenewalItem
import com.app.myapplication.domain.DateUtils
import java.time.Instant
import java.time.LocalDate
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
        val req = OneTimeWorkRequestBuilder<ReminderWorker>()
            .setInitialDelay(delayMs.coerceAtLeast(0L), TimeUnit.MILLISECONDS)
            .setInputData(buildData(item))
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
            .addTag("reminder_${item.id}")
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(uniqueName(item.id), ExistingWorkPolicy.REPLACE, req)
    }

    fun schedule(context: Context, item: RenewalItem) {
        if (!item.isActive) { cancel(context, item.id); return }
        val triggerDate = DateUtils.reminderDate(item.nextRenewalDate, item.reminderLeadDays)
        val trigger = triggerDate.atTime(LocalTime.of(9, 0)).atZone(ZoneId.systemDefault()).toInstant()
        val delay = (trigger.toEpochMilli() - System.currentTimeMillis()).coerceAtLeast(0L)
        val data = buildData(item)
        val req = OneTimeWorkRequestBuilder<ReminderWorker>()
            .setInitialDelay(delay, TimeUnit.MILLISECONDS)
            .setInputData(data)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
            .addTag("reminder_${item.id}")
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(uniqueName(item.id), ExistingWorkPolicy.REPLACE, req)
    }

    fun cancel(context: Context, itemId: Long) {
        WorkManager.getInstance(context).cancelUniqueWork(uniqueName(itemId))
    }

    fun rescheduleAll(context: Context, items: List<RenewalItem>) {
        items.filter { it.isActive }.forEach { schedule(context, it) }
    }

    fun uniqueName(itemId: Long): String = "reminder_$itemId"
    const val ACTION_MARK_PAID = "com.app.myapplication.ACTION_MARK_PAID"
    const val ACTION_SNOOZE = "com.app.myapplication.ACTION_SNOOZE"
    const val ACTION_OPEN_ITEM = "com.app.myapplication.ACTION_OPEN_ITEM"
}
