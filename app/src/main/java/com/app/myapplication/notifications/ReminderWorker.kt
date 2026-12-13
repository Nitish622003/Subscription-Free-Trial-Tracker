package com.app.myapplication.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.app.myapplication.MainActivity
import com.app.myapplication.R
import com.app.myapplication.data.AppDatabase
import com.app.myapplication.domain.DateUtils
import com.app.myapplication.domain.MoneyUtils
import com.app.myapplication.domain.RenewalCategory
import java.time.LocalDate

class ReminderWorker(appContext: Context, params: WorkerParameters) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        val id = inputData.getLong(ReminderScheduler.KEY_ITEM_ID, 0L)
        val name = inputData.getString(ReminderScheduler.KEY_NAME) ?: "Renewal"
        val cost = inputData.getLong(ReminderScheduler.KEY_COST_MINOR, 0L)
        val currency = inputData.getString(ReminderScheduler.KEY_CURRENCY) ?: "USD"
        val catName = inputData.getString(ReminderScheduler.KEY_CATEGORY) ?: ""
        val dateEpoch = inputData.getLong(ReminderScheduler.KEY_DATE_EPOCH, LocalDate.now().toEpochDay())
        val date = LocalDate.ofEpochDay(dateEpoch)
        val days = DateUtils.daysUntil(date)
        val isTrial = catName == RenewalCategory.TRIAL.name
        val costText = if (cost > 0) MoneyUtils.format(cost, currency) else ""
        val title = when {
            isTrial -> "$name trial ${if (days == 0L) "ends today" else "ends in $days days"}"
            days == 0L -> "$name renews today"
            days == 1L -> "$name renews tomorrow"
            days > 0 -> "$name renews in $days days"
            else -> "$name is overdue"
        }
        val body = if (cost > 0) {
            if (isTrial) "It converts to $costText on ${date}. Cancel before then if you don't want to pay."
            else "Upcoming charge: $costText on ${date}."
        } else "Date: $date. Tap to open details."

        ensureChannel(applicationContext)
        val openIntent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("item_id", id)
        }
        val openPi = PendingIntent.getActivity(
            applicationContext, id.toInt(), openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val markIntent = Intent(applicationContext, MarkPaidReceiver::class.java).apply {
            action = ReminderScheduler.ACTION_MARK_PAID
            putExtra("item_id", id)
        }
        val markPi = PendingIntent.getBroadcast(
            applicationContext, (id * 2).toInt(), markIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val snoozeIntent = Intent(applicationContext, SnoozeReceiver::class.java).apply {
            action = ReminderScheduler.ACTION_SNOOZE
            putExtra("item_id", id)
            putExtra("snooze_days", 1)
        }
        val snoozePi = PendingIntent.getBroadcast(
            applicationContext, (id * 2 + 1).toInt(), snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notif = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_reminder)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(openPi)
            .addAction(0, "Mark paid", markPi)
            .addAction(0, "Snooze 1 day", snoozePi)
            .build()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ActivityCompat.checkSelfPermission(applicationContext, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return Result.success()
        NotificationManagerCompat.from(applicationContext).notify(id.toInt(), notif)
        return Result.success()
    }

    companion object {
        const val CHANNEL_ID = "renewal_reminders"
        fun ensureChannel(context: Context) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channel = NotificationChannel(CHANNEL_ID, "Renewal reminders", NotificationManager.IMPORTANCE_HIGH)
            channel.description = "Alerts before trials end and subscriptions renew"
            nm.createNotificationChannel(channel)
        }
    }
}