package com.app.myapplication.notifications

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.app.myapplication.MainActivity
import com.app.myapplication.R
import com.app.myapplication.data.AppDatabase
import com.app.myapplication.data.RenewalItem
import com.app.myapplication.data.SettingsRepository
import com.app.myapplication.domain.DateUtils
import com.app.myapplication.domain.MoneyUtils
import com.app.myapplication.domain.RenewalCategory
import com.app.myapplication.domain.Validation
import com.app.myapplication.ui.theme.AccentKey
import com.app.myapplication.ui.theme.RenewalColorResolver
import com.app.myapplication.ui.theme.ThemeKey
import kotlinx.coroutines.flow.first
import java.time.format.DateTimeFormatter

class ReminderWorker(appContext: Context, params: WorkerParameters) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        val id = inputData.getLong(ReminderScheduler.KEY_ITEM_ID, 0L)
        if (id <= 0L) return Result.success()
        val ctx = applicationContext
        // The database is the source of truth: stale work (deleted, paused, cancelled,
        // snoozed or rescheduled) exits quietly instead of notifying with old payload data.
        val item: RenewalItem = runCatching {
            AppDatabase.getInstance(ctx).renewalDao().getById(id)
        }.getOrNull() ?: return Result.success()
        if (!ReminderScheduler.isSchedulable(item)) return Result.success()
        val payloadDate = inputData.getLong(ReminderScheduler.KEY_DATE_EPOCH, item.nextRenewalEpochDay)
        if (payloadDate != item.nextRenewalEpochDay) return Result.success()
        val leadDays = inputData.getInt(ReminderScheduler.KEY_LEAD_DAYS, item.reminderLeadDays)
        // A lead day removed from the item must not notify even if old work slipped through.
        if (leadDays != ReminderScheduler.SNOOZE_SLOT && leadDays !in item.reminderLeads) return Result.success()
        if (Validation.validateName(item.name) != null) return Result.success()
        if (Validation.validateCurrencyCode(item.currencyCode) != null) return Result.success()

        val name = item.name
        val cost = item.costMinor
        val currency = item.currencyCode
        val date = item.nextRenewalDate
        val days = DateUtils.daysUntil(date)
        val isTrial = item.category == RenewalCategory.TRIAL
        val costText = if (cost > 0) MoneyUtils.format(cost, currency) else ""
        val locale = androidx.core.os.ConfigurationCompat.getLocales(ctx.resources.configuration).get(0) ?: java.util.Locale.ROOT
        val dateText = date.format(DateTimeFormatter.ofPattern("d MMM yyyy", locale))
        val title = when {
            isTrial && days == 0L -> ctx.getString(R.string.notif_trial_today, name)
            isTrial -> ctx.getString(R.string.notif_trial_in_days, name, days.coerceAtLeast(0L))
            days == 0L -> ctx.getString(R.string.notif_renews_today, name)
            days == 1L -> ctx.getString(R.string.notif_renews_tomorrow, name)
            days > 0 -> ctx.getString(R.string.notif_renews_in_days, name, days)
            else -> ctx.getString(R.string.notif_overdue, name)
        }
        val body = if (cost > 0) {
            if (isTrial) ctx.getString(R.string.notif_trial_convert, costText, dateText)
            else ctx.getString(R.string.notif_upcoming_charge, costText, dateText)
        } else {
            ctx.getString(R.string.notif_date_open, dateText)
        }

        ensureChannel(ctx)
        val primaryArgb = runCatching { themedAccentArgb(ctx) }.getOrDefault(fallbackAccentArgb(ctx))

        val openIntent = Intent(ctx, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("item_id", id)
            data = Uri.parse("renewals://item/$id/open")
        }
        val openPi = PendingIntent.getActivity(
            ctx, requestCode(id, 0), openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val markIntent = Intent(ctx, MarkPaidReceiver::class.java).apply {
            action = ReminderScheduler.ACTION_MARK_PAID
            putExtra("item_id", id)
            data = Uri.parse("renewals://item/$id/mark_paid")
        }
        val markPi = PendingIntent.getBroadcast(
            ctx, requestCode(id, 1), markIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val snoozeIntent = Intent(ctx, SnoozeReceiver::class.java).apply {
            action = ReminderScheduler.ACTION_SNOOZE
            putExtra("item_id", id)
            putExtra("snooze_days", 1)
            data = Uri.parse("renewals://item/$id/snooze")
        }
        val snoozePi = PendingIntent.getBroadcast(
            ctx, requestCode(id, 2), snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notif = NotificationCompat.Builder(ctx, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_reminder)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setColor(primaryArgb)
            .setColorized(false)
            .setGroup(GROUP_KEY)
            .setGroupAlertBehavior(NotificationCompat.GROUP_ALERT_CHILDREN)
            .setAutoCancel(true)
            .setContentIntent(openPi)
            .addAction(0, ctx.getString(R.string.notif_mark_paid), markPi)
            .addAction(0, ctx.getString(R.string.notif_snooze_1d), snoozePi)
            .build()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ActivityCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return Result.success()
        val slotKey = if (leadDays == ReminderScheduler.SNOOZE_SLOT) "snooze" else leadDays.toString()
        val notifId = requestCode(id, 100 + (if (leadDays == ReminderScheduler.SNOOZE_SLOT) 99 else leadDays.coerceIn(0, 60)))
        runCatching { NotificationManagerCompat.from(ctx).notify(slotTag(id, slotKey), notifId, notif) }
        postGroupSummary(ctx, primaryArgb)
        return Result.success()
    }

    private suspend fun themedAccentArgb(ctx: Context): Int {
        val settings = SettingsRepository(ctx)
        val mode = settings.themeMode.first()
        val dark = when (mode) {
            SettingsRepository.THEME_DARK -> true
            SettingsRepository.THEME_LIGHT -> false
            else -> isNightMode(ctx)
        }
        return RenewalColorResolver.primaryArgb(settings.appThemeKey.first(), settings.accentKey.first(), dark)
    }

    companion object {
        const val CHANNEL_ID = "renewal_reminders"
        const val TAG_PREFIX = "renewal_reminder_"
        const val GROUP_KEY = "renewal_reminders_group"
        private const val SUMMARY_TAG = "renewal_reminders_summary"
        private const val SUMMARY_ID = 999_001

        private fun fallbackAccentArgb(ctx: Context): Int =
            RenewalColorResolver.primaryArgb(ThemeKey.SAGE.key, AccentKey.DEFAULT.key, isNightMode(ctx))

        private fun isNightMode(ctx: Context): Boolean =
            (ctx.resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK) ==
                android.content.res.Configuration.UI_MODE_NIGHT_YES

        /** Prefix shared by every notification belonging to one item (used for bulk cancel). */
        fun tag(itemId: Long): String = "$TAG_PREFIX$itemId"

        fun slotTag(itemId: Long, slotKey: String): String = "${tag(itemId)}_$slotKey"

        /** Deterministic, well-mixed 32-bit PendingIntent request code (paired with unique data URIs). */
        fun requestCode(itemId: Long, action: Int): Int {
            var z = itemId xor (itemId ushr 32) xor (action.toLong() * -0x61c88647L)
            z = (z xor (z ushr 30)) * -0x40a7b892L
            z = (z xor (z ushr 27)) * -0x6b2fb644L
            return (z xor (z ushr 31)).toInt()
        }

        private fun activeGroupNotifications(context: Context): List<android.service.notification.StatusBarNotification> =
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    NotificationManagerCompat.from(context).activeNotifications
                        .filter { it.notification.group == GROUP_KEY && it.tag != SUMMARY_TAG }
                } else emptyList()
            }.getOrDefault(emptyList())

        fun cancelNotification(context: Context, itemId: Long) {
            val prefix = tag(itemId) + "_"
            val nm = NotificationManagerCompat.from(context)
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    nm.activeNotifications
                        .filter { it.tag == tag(itemId) || (it.tag?.startsWith(prefix) == true) }
                        .forEach { nm.cancel(it.tag, it.id) }
                } else {
                    nm.cancel(tag(itemId), itemId.toInt())
                }
            }
            refreshGroupSummary(context)
        }

        /** Rebuilds (or clears) the grouped summary notification from currently active alerts. */
        fun refreshGroupSummary(context: Context) {
            val remaining = activeGroupNotifications(context)
            if (remaining.size <= 1) {
                runCatching { NotificationManagerCompat.from(context).cancel(SUMMARY_TAG, SUMMARY_ID) }
                return
            }
            val accent = fallbackAccentArgb(context)
            postGroupSummary(context, accent)
        }

        fun postGroupSummary(context: Context, primaryArgb: Int) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ActivityCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
            ) return
            val active = activeGroupNotifications(context)
            if (active.size <= 1) {
                runCatching { NotificationManagerCompat.from(context).cancel(SUMMARY_TAG, SUMMARY_ID) }
                return
            }
            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val openPi = PendingIntent.getActivity(
                context, requestCode(0L, 7), openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val style = NotificationCompat.InboxStyle()
            active.take(5).forEach { sbn ->
                sbn.notification.extras.getCharSequence(Notification.EXTRA_TITLE)?.let { style.addLine(it) }
            }
            if (active.size > 5) style.setSummaryText("+${active.size - 5}")
            val summary = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_stat_reminder)
                .setContentTitle(context.getString(R.string.notif_group_summary_title, active.size))
                .setContentText(context.getString(R.string.notif_group_summary_text))
                .setStyle(style)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setCategory(NotificationCompat.CATEGORY_REMINDER)
                .setColor(primaryArgb)
                .setGroup(GROUP_KEY)
                .setGroupAlertBehavior(NotificationCompat.GROUP_ALERT_CHILDREN)
                .setGroupSummary(true)
                .setAutoCancel(true)
                .setContentIntent(openPi)
                .build()
            runCatching { NotificationManagerCompat.from(context).notify(SUMMARY_TAG, SUMMARY_ID, summary) }
        }

        fun ensureChannel(context: Context) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channel = NotificationChannel(CHANNEL_ID, context.getString(R.string.notif_channel_name), NotificationManager.IMPORTANCE_HIGH)
            channel.description = context.getString(R.string.notif_channel_desc)
            channel.enableLights(true)
            nm.createNotificationChannel(channel)
        }
    }
}
